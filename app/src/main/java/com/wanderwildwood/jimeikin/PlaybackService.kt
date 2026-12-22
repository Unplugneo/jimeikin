package com.wanderwildwood.jimeikin

import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.AudioAttributes
import androidx.media3.common.DeviceInfo
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Timeline
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import android.view.KeyEvent
import com.wanderwildwood.jimeikin.data.ArtistNames
import com.wanderwildwood.jimeikin.data.MusicServerClient
import com.wanderwildwood.jimeikin.data.ServerLogin
import com.wanderwildwood.jimeikin.data.serverClient
import com.wanderwildwood.jimeikin.glance.NowPlaying
import com.wanderwildwood.jimeikin.playback.ButtonAction
import com.wanderwildwood.jimeikin.playback.QueueSkips
import com.wanderwildwood.jimeikin.playback.SkipButtonMode
import com.wanderwildwood.jimeikin.playback.SkipButtons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Media3-based playback service.
 */
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    // Where long tracks and book folders stopped (ResumeRules). Kept here, beside the player,
    // rather than in the screen's loop, so a place is kept while the app is closed and the
    // music plays on.
    private val placeTicker = android.os.Handler(android.os.Looper.getMainLooper())
    private var placeMediaId: String? = null
    private val placeTick = object : Runnable {
        override fun run() {
            val player = mediaSession?.player ?: return
            keepPlace(player, settle = false)
            if (player.isPlaying) placeTicker.postDelayed(this, PLACE_TICK_MS)
        }
    }

    // The player lets its own wake lock go when an item ends, but the next item is started by
    // the queue a moment later. This short lock keeps the phone awake through that gap with
    // the screen off, and is let go as soon as something plays again.
    private var gapLock: android.os.PowerManager.WakeLock? = null

    private fun holdThroughGap() {
        val lock = gapLock ?: (getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager)
            ?.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "jimeikin:queue-gap")
            ?.apply { setReferenceCounted(false) }
            ?.also { gapLock = it }
            ?: return
        lock.acquire(GAP_LOCK_MS)
    }

    private fun releaseGapLock() {
        gapLock?.takeIf { it.isHeld }?.release()
    }

    // A live station whose stream dropped is asked for again here (RejoinBudget), and the
    // screen is told it is reconnecting instead of being shown the error.
    private var exo: ExoPlayer? = null
    private val rejoin = com.wanderwildwood.jimeikin.playback.RejoinBudget()
    private var rejoinMediaId: String? = null
    private var gaveUpOn: String? = null
    private var gaveUpAt: Long? = null
    private val rejoinRun = Runnable { tryRejoin() }
    private var networkCallback: android.net.ConnectivityManager.NetworkCallback? = null

    /** True when the drop was taken quietly and a rejoin is on its way; false to say it. */
    private fun quietlyRejoin(player: Player, error: PlaybackException): Boolean {
        val id = player.currentMediaItem?.mediaId
        val status = generateSequence<Throwable>(error) { it.cause }
            .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
            .firstOrNull()?.responseCode
        if (!isRadio(id) || !player.playWhenReady ||
            !com.wanderwildwood.jimeikin.playback.RejoinBudget.countsAsDrop(error.errorCode, status)
        ) {
            stopRejoining()
            return false
        }
        val now = android.os.SystemClock.elapsedRealtime()
        val gap = rejoin.next(now)
        if (gap == null) {
            stopRejoining()
            gaveUpOn = id
            gaveUpAt = now
            return false
        }
        rejoinMediaId = id
        _reconnecting.value = true
        placeTicker.removeCallbacks(rejoinRun)
        placeTicker.postDelayed(rejoinRun, gap)
        return true
    }

    private fun tryRejoin() {
        val player = exo ?: return stopRejoining()
        if (player.currentMediaItem?.mediaId != rejoinMediaId || !player.playWhenReady ||
            player.playbackState != Player.STATE_IDLE
        ) {
            return stopRejoining()
        }
        // From the station's now, not from where the dropped stream had got to.
        player.seekToDefaultPosition()
        player.prepare()
    }

    private fun stopRejoining() {
        placeTicker.removeCallbacks(rejoinRun)
        rejoinMediaId = null
        _reconnecting.value = false
    }

    /** The phone is on a network again: a station waiting to rejoin, or given up on lately, comes back. */
    private fun onNetworkBack() {
        val player = exo ?: return
        val id = player.currentMediaItem?.mediaId ?: return
        if (_reconnecting.value && id == rejoinMediaId) {
            placeTicker.removeCallbacks(rejoinRun)
            tryRejoin()
            return
        }
        val now = android.os.SystemClock.elapsedRealtime()
        if (id == gaveUpOn && player.playbackState == Player.STATE_IDLE && player.playerError != null &&
            com.wanderwildwood.jimeikin.playback.RejoinBudget.rejoinOnNetwork(now, gaveUpAt)
        ) {
            gaveUpOn = null
            rejoin.reset()
            player.seekToDefaultPosition()
            player.prepare()
            player.play()
        }
    }

    private fun watchNetwork() {
        val cm = getSystemService(android.net.ConnectivityManager::class.java) ?: return
        val callback = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) {
                placeTicker.post { onNetworkBack() }
            }
        }
        runCatching { cm.registerDefaultNetworkCallback(callback) }
            .onSuccess { networkCallback = callback }
            .onFailure { android.util.Log.w("PlaybackService", "cannot watch the network: ${it.javaClass.simpleName}") }
    }

    // The sleep timer. It runs here, beside the player, so it carries on with the app's screen
    // closed; the screen only reads [sleepMinutesLeft] and asks [setSleepTimer].
    private var sleepEndsAt: Long? = null
    private val sleepRun = Runnable { sleepTick() }

    private fun startSleep(minutes: Int?) {
        placeTicker.removeCallbacks(sleepRun)
        exo?.volume = 1f
        if (minutes == null || minutes <= 0) {
            sleepEndsAt = null
            _sleepMinutesLeft.value = null
            return
        }
        sleepEndsAt = android.os.SystemClock.elapsedRealtime() + minutes * com.wanderwildwood.jimeikin.playback.SleepClock.MINUTE_MS
        sleepTick()
    }

    private fun sleepTick() {
        val end = sleepEndsAt ?: return
        val clock = com.wanderwildwood.jimeikin.playback.SleepClock(end)
        val now = android.os.SystemClock.elapsedRealtime()
        val player = exo
        if (clock.isDone(now)) {
            player?.pause()
            player?.volume = 1f
            sleepEndsAt = null
            _sleepMinutesLeft.value = null
            // A station sent to a speaker goes quiet too.
            com.wanderwildwood.jimeikin.data.DlnaCast.stopSoon()
            return
        }
        player?.volume = clock.volumeAt(now)
        _sleepMinutesLeft.value = clock.minutesLeft(now)
        placeTicker.postDelayed(sleepRun, clock.nextTickIn(now))
    }

    private fun keepSpot(player: Player) {
        val id = player.currentMediaItem?.mediaId?.takeIf { it.isNotEmpty() } ?: return
        val at = if (player.isCurrentMediaItemLive) 0L else player.currentPosition
        (application as? CalmMusic)?.nowPlayingStorage?.saveSpot(id, at)
    }

    private fun keepPlace(player: Player, settle: Boolean) {
        if (player.playbackState != Player.STATE_READY || player.isCurrentMediaItemLive) return
        val id = player.currentMediaItem?.mediaId?.takeIf { it.isNotEmpty() } ?: return
        (application as? CalmMusic)?.resumePlaces?.record(id, player.currentPosition, player.duration, settle)
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val PLACE_TICK_MS = 2_000L
        private const val GAP_LOCK_MS = 10_000L
        private const val CHANNEL_ID = "calmmusic_playback_channel"
        private var errorCallback: ((PlaybackException) -> Unit)? = null

        /**
         * True while what the player was given is a live station. Read on the loading thread,
         * written on the app's, so it is volatile. A station's playlist and streams bypass the
         * cache: see [LiveAwareDataSource].
         */
        @Volatile
        private var playingLive = false

        private const val STREAM_USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"

        /**
         * The session while the service is alive, for the lock-screen controls, which run in
         * this same process and follow the player directly rather than binding to it.
         */
        private val _activeSession = MutableStateFlow<MediaSession?>(null)
        val activeSession: StateFlow<MediaSession?> = _activeSession

        fun registerErrorCallback(callback: ((PlaybackException) -> Unit)?) {
            errorCallback = callback
        }

        private val _reconnecting = MutableStateFlow(false)

        private val _sleepMinutesLeft = MutableStateFlow<Int?>(null)

        /** Whole minutes until the sleep timer pauses the music; null with no timer set. */
        val sleepMinutesLeft: StateFlow<Int?> = _sleepMinutesLeft

        private var running: java.lang.ref.WeakReference<PlaybackService>? = null

        /** Sets the sleep timer to [minutes] from now, or turns it off with null. Main thread. */
        fun setSleepTimer(minutes: Int?) {
            running?.get()?.startSleep(minutes)
        }

        /** True while a dropped station is being asked for again; see [RejoinBudget]. */
        val reconnecting: StateFlow<Boolean> = _reconnecting
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                30_000,
                120_000,
                500,
                1000
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val mediaSourceFactory = DefaultMediaSourceFactory(createDataSourceFactory())

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            // Keeps the phone and its Wi-Fi awake while something plays, and only then, so a
            // stream does not starve with the screen off.
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        val audioAttributes = androidx.media3.common.AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        player.setAudioAttributes(audioAttributes, true)

        player.setHandleAudioBecomingNoisy(true)
        exo = player
        running = java.lang.ref.WeakReference(this)
        watchNetwork()

        // The equalizer chosen under Settings -> Sound, laid over this player's sound.
        com.wanderwildwood.jimeikin.playback.SoundShaping.attach(this, player.audioSessionId)

        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                super.onPlayerError(error)
                if (quietlyRejoin(player, error)) return
                errorCallback?.invoke(error)
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                super.onPlayWhenReadyChanged(playWhenReady, reason)
                // Paused, by the listener or after the error was said: nothing rejoins on its own
                // until the network comes back (onNetworkBack) or play is pressed.
                if (!playWhenReady) {
                    stopRejoining()
                    rejoin.reset()
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                com.wanderwildwood.jimeikin.playback.SoundShaping.attach(this@PlaybackService, audioSessionId)
            }

            // Whatever changed - a new song, play, pause, a stop - Glance's line is worked out
            // again, and Glance is told only if the line is now different.
            override fun onEvents(player: Player, events: Player.Events) {
                publishNowPlaying(player)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                super.onIsPlayingChanged(isPlaying)
                if (isPlaying) {
                    // One place sound comes from: the phone playing again takes a station back
                    // from a speaker it was sent to.
                    com.wanderwildwood.jimeikin.data.DlnaCast.stopSoon()
                    rejoin.playing(android.os.SystemClock.elapsedRealtime())
                    gaveUpOn = null
                    stopRejoining()
                }
                (application as? CalmMusic)?.playbackStateManager?.updatePlaybackStatus(isPlaying)
                // Where the player stopped, for a play button pressed after the app is closed
                // (playback/Resumption). A change of song keeps it too (onMediaItemTransition).
                if (!isPlaying) keepSpot(player)
                placeTicker.removeCallbacks(placeTick)
                if (isPlaying) placeTicker.postDelayed(placeTick, PLACE_TICK_MS) else keepPlace(player, settle = true)
                if (isPlaying) releaseGapLock()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                super.onPlaybackStateChanged(playbackState)
                if (playbackState == Player.STATE_ENDED) {
                    holdThroughGap()
                    player.currentMediaItem?.mediaId?.let { (application as? CalmMusic)?.resumePlaces?.finished(it) }
                    // Played to its end: "Keep recently played songs" may keep it.
                    player.currentMediaItem?.mediaId?.takeIf { it.isNotEmpty() }?.let { id ->
                        (application as? CalmMusic)?.let { RecentKeeping.finished(it, id, mediaIdsIn(player)) }
                    }
                }
            }

            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                super.onMediaItemTransition(mediaItem, reason)
                stopRejoining()
                rejoin.reset()
                gaveUpOn = null
                keepSpot(player)
                // Played through into the next file, or round again: the one before is finished.
                val places = (application as? CalmMusic)?.resumePlaces
                val before = placeMediaId
                if (before != null && (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                        reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)
                ) {
                    places?.finished(before)
                    // Played through to the next: "Keep recently played songs" may keep it.
                    (application as? CalmMusic)?.let { RecentKeeping.finished(it, before, mediaIdsIn(player)) }
                }
                mediaItem?.mediaId?.takeIf { it.isNotEmpty() }?.let { id ->
                    (application as? CalmMusic)?.let { RecentKeeping.started(it, id) }
                }
                places?.publish()
                placeMediaId = mediaItem?.mediaId
                // The player moved on by itself (played into the next file, or took a Next the
                // queue did not): a long track or a book's file starts at its kept place, as it
                // does when the app starts it. A new list of songs (the app's own start) has
                // already been given its place, or the one its caller named.
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK
                ) {
                    val id = mediaItem?.mediaId?.takeIf { it.isNotEmpty() }
                    if (id != null && !player.isCurrentMediaItemLive) {
                        places?.seekOnArrival(id, player.currentPosition)?.let { player.seekTo(it) }
                    }
                }
                val meta = mediaItem?.mediaMetadata
                if (meta != null) {
                    val uri = mediaItem.localConfiguration?.uri
                    val inferredSourceType = when (uri?.scheme) {
                        "content", "file" -> "LOCAL_FILE"
                        else -> "ONLINE_SEARCH"
                    }

                    (application as? CalmMusic)?.playbackStateManager?.updateState(
                        songId = mediaItem.mediaId,
                        title = meta.title?.toString() ?: "Unknown Title",
                        artist = meta.artist?.toString() ?: "Unknown Artist",
                        isPlaying = player.isPlaying,
                        sourceType = inferredSourceType,
                    )
                }
            }
        })

        val sessionActivityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            sessionActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        // What the session publishes, which is what a launcher's now-playing widget, the lock
        // screen and the media notification all draw from. A song's cover, embedded or fetched,
        // is stripped here, so covers stay inside the app and the home and lock screens stay
        // calmer, each drawing its own plain look. The one picture it carries is this app's own
        // icon, and only while a radio station plays: a station has no cover to keep inside, and
        // the icon is what tells a glance at the home screen which app the sound is coming from.
        //
        // It has to be stripped twice. The notification, the platform session and the
        // lock-screen strip ask the player for the song, so getMediaMetadata covers them. But
        // a controller that connects to the session is sent the song as it changes, straight
        // from the listener callback, and that would still carry the cover - so every
        // listener is wrapped and handed the stripped song too.
        val stationIcon = runCatching { assets.open("station-icon.png").use { it.readBytes() } }.getOrNull()
        val sessionPlayer = object : ForwardingPlayer(player) {
            private val wrapped = HashMap<Player.Listener, Player.Listener>()

            private fun publishable(metadata: MediaMetadata): MediaMetadata =
                metadata.forSession(isRadio(player.currentMediaItem?.mediaId), stationIcon)

            override fun getMediaMetadata(): MediaMetadata =
                publishable(super.getMediaMetadata())

            override fun addListener(listener: Player.Listener) {
                super.addListener(wrapped.getOrPut(listener) { NoArtworkListener(listener, ::publishable, ::withQueueSkips) })
            }

            override fun removeListener(listener: Player.Listener) {
                super.removeListener(wrapped.remove(listener) ?: listener)
            }

            // A station picks up where it is now, not where it was paused. Resumed from the
            // pause, it played on from that moment, so after a while in another app it ran
            // minutes behind the same station anywhere else. Every play comes through here:
            // the app's own button, the notification and the lock screen.
            override fun play() {
                catchUpIfLive()
                super.play()
            }

            // What is being set is what the loading thread will ask about, so it is noted first.
            override fun setMediaItem(mediaItem: MediaItem) {
                playingLive = isLiveSet(listOf(mediaItem))
                super.setMediaItem(mediaItem)
            }

            override fun setMediaItem(mediaItem: MediaItem, startPositionMs: Long) {
                playingLive = isLiveSet(listOf(mediaItem))
                super.setMediaItem(mediaItem, startPositionMs)
            }

            override fun setMediaItem(mediaItem: MediaItem, resetPosition: Boolean) {
                playingLive = isLiveSet(listOf(mediaItem))
                super.setMediaItem(mediaItem, resetPosition)
            }

            override fun setMediaItems(mediaItems: MutableList<MediaItem>) {
                playingLive = isLiveSet(mediaItems)
                super.setMediaItems(mediaItems)
            }

            override fun setMediaItems(mediaItems: MutableList<MediaItem>, resetPosition: Boolean) {
                playingLive = isLiveSet(mediaItems)
                super.setMediaItems(mediaItems, resetPosition)
            }

            override fun setMediaItems(mediaItems: MutableList<MediaItem>, startIndex: Int, startPositionMs: Long) {
                playingLive = isLiveSet(mediaItems)
                super.setMediaItems(mediaItems, startIndex, startPositionMs)
            }

            override fun setPlayWhenReady(playWhenReady: Boolean) {
                if (playWhenReady) catchUpIfLive()
                super.setPlayWhenReady(playWhenReady)
            }

            // Next and previous mean the app's queue, not the part of it the player holds:
            // see QueueSkips. Every route comes through here - a headset or Bluetooth button
            // in "Next and previous song", the notification, and the lock-screen strip.
            override fun seekToNext() {
                if (!QueueSkips.next()) super.seekToNext()
            }

            override fun seekToNextMediaItem() {
                if (!QueueSkips.next()) super.seekToNextMediaItem()
            }

            override fun seekToPrevious() {
                if (!QueueSkips.previousOrRestart()) super.seekToPrevious()
            }

            override fun seekToPreviousMediaItem() {
                if (!QueueSkips.previousOrRestart()) super.seekToPreviousMediaItem()
            }

            // The player offers next only when it holds a song after this one, and the session
            // refuses a skip the player does not offer - so with the queue's next song outside
            // what the player held, the button did nothing at all. While the queue is attached
            // it decides, so both are always offered.
            // The session is told of a change with the player's own set, so the listeners are
            // handed it with the queue's added too.
            override fun getAvailableCommands(): Player.Commands = withQueueSkips(super.getAvailableCommands())

            private fun withQueueSkips(own: Player.Commands): Player.Commands =
                if (QueueSkips.isAttached) own.buildUpon().addAll(*QUEUE_SKIP_COMMANDS).build() else own

            override fun isCommandAvailable(command: Int): Boolean =
                (QueueSkips.isAttached && command in QUEUE_SKIP_COMMANDS) || super.isCommandAvailable(command)

            private fun catchUpIfLive() {
                if (player.playWhenReady || player.playbackState == Player.STATE_IDLE) return
                // An HLS station says it is live; a plain stream has no length to say anything.
                // But nothing has a length before it is prepared: asked then, a file just handed
                // over with a place to start from (ResumeRules) was taken for a stream and sent
                // back to its beginning. Only a prepared item's missing length counts.
                val timeline = player.currentTimeline
                val prepared = !timeline.isEmpty &&
                    !timeline.getWindow(player.currentMediaItemIndex, Timeline.Window()).isPlaceholder
                val live = player.isCurrentMediaItemLive ||
                    (prepared && player.duration == C.TIME_UNSET && !player.isCurrentMediaItemSeekable)
                if (live) player.seekToDefaultPosition()
            }
        }

        mediaSession = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(object : MediaSession.Callback {
                // A play button pressed while nothing is loaded, usually with the app closed:
                // carry on with the saved queue (Resumption). Read off the main thread.
                override fun onPlaybackResumption(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo,
                ): com.google.common.util.concurrent.ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
                    val result = com.google.common.util.concurrent.SettableFuture
                        .create<MediaSession.MediaItemsWithStartPosition>()
                    val app = application as? CalmMusic
                    Thread {
                        val saved = runCatching {
                            app?.let { runBlocking { com.wanderwildwood.jimeikin.playback.Resumption.saved(it) } }
                        }
                        saved.getOrNull()?.let { result.set(it) }
                            ?: result.setException(saved.exceptionOrNull() ?: UnsupportedOperationException("nothing to resume"))
                    }.start()
                    return result
                }

                override fun onMediaButtonEvent(
                    session: MediaSession,
                    controllerInfo: MediaSession.ControllerInfo,
                    intent: Intent,
                ): Boolean = isDismissalWhilePlaying(session.player, intent) || onSkipButton(sessionPlayer, intent)
            })
            .build()
        _activeSession.value = mediaSession

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(CHANNEL_ID)
            .setNotificationId(NOTIFICATION_ID)
            .build()

        setMediaNotificationProvider(notificationProvider)
    }

    /**
     * A headset's or a Bluetooth speaker's next and previous, as Settings says they should
     * act. Anything else - play, pause, and the fast-forward and rewind a long press usually
     * sends - is left to Media3, which is what false says.
     */
    /**
     * The media notification's delete intent, arriving while the music plays. Media3 sends it as a
     * Stop key from the app's own notification, so it stops the player. Nobody can swipe the
     * notification away while it plays (it belongs to the foreground service), but a notification
     * listener can cancel it, and Mudita's Kalm launcher does when Home is pressed, which ended
     * the music (#12). While playing, the dismissal is taken and nothing is stopped; once paused,
     * dismissing the notification still stops as before. A real Stop key carries no such extra.
     */
    @OptIn(UnstableApi::class)
    private fun isDismissalWhilePlaying(player: Player, intent: Intent): Boolean =
        player.playWhenReady &&
            intent.getBooleanExtra(MediaNotification.NOTIFICATION_DISMISSED_EVENT_KEY, false)

    /** When the last skip key seen going down went down; see [SkipButtons.forKey]. */
    private var lastSkipKeyDown = Long.MIN_VALUE

    @Suppress("DEPRECATION")
    private fun onSkipButton(player: Player, intent: Intent): Boolean {
        val key = intent.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT) ?: return false
        val mode = (application as? CalmMusic)?.settingsManager?.getSkipButtonModeSync() ?: SkipButtonMode.SONGS
        // A press is told by when it went down: the up that ends a press whose down came here
        // is not a second press.
        val downSeen = key.action == KeyEvent.ACTION_UP && key.downTime == lastSkipKeyDown
        val action = SkipButtons.forKey(
            key.keyCode, key.action, key.repeatCount, mode,
            downSeen = downSeen,
            canceled = key.flags and KeyEvent.FLAG_CANCELED != 0,
        ) ?: return false
        if (key.action == KeyEvent.ACTION_DOWN) lastSkipKeyDown = key.downTime
        // The key and what it came to, and nothing else: enough to tell from a log what a
        // particular headset sends.
        android.util.Log.d("PlaybackService", "media button ${KeyEvent.keyCodeToString(key.keyCode)} action=${key.action} repeat=${key.repeatCount} -> $action (queue ${if (QueueSkips.isAttached) "attached" else "absent"})")
        when (action) {
            ButtonAction.NextSong -> player.seekToNext()
            ButtonAction.PreviousOrRestart -> player.seekToPrevious()
            is ButtonAction.SeekBy -> if (player.isCurrentMediaItemSeekable && !isRadio(player.currentMediaItem?.mediaId)) {
                player.seekTo(SkipButtons.seekTarget(player.currentPosition, player.duration, action.deltaMs))
            }
            ButtonAction.Swallow -> Unit
        }
        return true
    }

    /**
     * A client for the server set up now, to sign a song's address with. Made afresh each time,
     * which costs a few preference reads and nothing on the network, so a changed login or what
     * the server has since turned out to want is always the one used.
     */
    private fun serverSigner(): MusicServerClient? =
        (application as CalmMusic).settingsManager.serverClient(resources)

    @OptIn(UnstableApi::class)
    private fun createDataSourceFactory(): DataSource.Factory {
        val app = application as CalmMusic

        val okHttpClient = OkHttpClient.Builder()
            .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
            .followRedirects(true)
            .followSslRedirects(true)
            .addNetworkInterceptor(ServerLogin.noPlainRedirectWithLogin)
            .build()

        val upstreamFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent(STREAM_USER_AGENT)

        val resolvingFactory = ResolvingDataSource.Factory(upstreamFactory) { dataSpec ->
            val uri = dataSpec.uri
            val scheme = uri.scheme
            if (scheme == "content" || scheme == "file") {
                return@Factory dataSpec
            }

            // Everything below resolves a YouTube video id into a playable stream. Only a
            // YouTube song should go through it: its uri is a bare video id with no scheme
            // at all. Anything that arrives already addressed — a music server on the local
            // network, most obviously — is played as given.
            //
            // This used to pass through only file and content, so a Subsonic stream url was
            // handed to the extractor as though the whole url were a video id, and playback
            // failed with "No service can handle the url".
            val isCatalogue = app.online.isCatalogueHost(uri.host.orEmpty())
            if (scheme != null && !isCatalogue) {
                // A live radio stream has no end and no length, and handing one to the cache
                // stalls it before a note is heard - it sat on "Loading" for ever. This flag
                // is exactly for that case: cache what has a length, stream what does not. A
                // song from a music server still has a length and is still cached.
                //
                // A song from the music server set up now gets its login here, as it is opened,
                // and nowhere earlier: the library keeps its address without one (ServerLogin).
                // The cache sits above this, so it knows the song by that unsigned address.
                val signed = serverSigner()?.signed(uri.toString())
                return@Factory dataSpec.buildUpon()
                    .apply { if (signed != null && signed != uri.toString()) setUri(signed.toUri()) }
                    .setFlags(dataSpec.flags or DataSpec.FLAG_DONT_CACHE_IF_LENGTH_UNKNOWN)
                    .build()
            }

            val videoId = dataSpec.key
                ?: uri.getQueryParameter("v")
                ?: uri.lastPathSegment
                ?: return@Factory dataSpec

            val (resolvedUrl, resolverLabel) = app.online.resolveStream(videoId)
            app.playbackStateManager.updateStreamResolverLabel(resolverLabel)

            // YouTube's consent cookie and referer go with YouTube's streams only, not to a
            // music server or a radio station.
            dataSpec.withUri(resolvedUrl.toUri()).withAdditionalHeaders(app.online.streamHeaders)
        }

        val networkAndCacheStack = CacheDataSource.Factory()
            .setCache(app.mediaCache)
            .setUpstreamDataSourceFactory(resolvingFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        val cached = DefaultDataSource.Factory(this, networkAndCacheStack)
        val straightThrough = DefaultDataSource.Factory(this, resolvingFactory)
        // A live station's HLS playlist is a small file with a length, and the cache kept the
        // first copy of it: every later fetch of the "moving" playlist came back the same, the
        // player decided the stream was stuck after the ten seconds or so the first copy held,
        // and stopped; playing again was handed the same copy and stopped again. Anything
        // played live goes straight to the network instead.
        return DataSource.Factory { LiveAwareDataSource(cached.createDataSource(), straightThrough.createDataSource()) { playingLive } }
    }

    /** What is loaded, for Glance's lock-screen panel; nothing while stopped or finished. */
    private fun publishNowPlaying(player: Player) {
        val item = player.currentMediaItem
        val idle = player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED
        val meta = player.mediaMetadata
        val title = meta.title?.toString()?.takeIf { it.isNotBlank() }
        NowPlaying.set(
            this,
            if (item == null || idle || title == null) {
                null
            } else {
                NowPlaying.Now(
                    title = title,
                    artist = meta.artist?.toString()?.takeIf { it.isNotBlank() }
                        ?.let { ArtistNames.shown(it, getString(R.string.library_artist_unknown)) },
                    isPlaying = player.playWhenReady,
                )
            },
        )
    }

    private fun createNotificationChannel() {
        val name = getString(R.string.service_playback_channel_name)
        val descriptionText = getString(R.string.service_playback_channel_description)
        val importance = NotificationManager.IMPORTANCE_LOW
        val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
            description = descriptionText
        }
        val notificationManager: NotificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    /** Swiped out of the recent apps: what is playing goes on, with its notification to pause it. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        player?.let { keepPlace(it, settle = true) }
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            player?.stop()
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }


    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onDestroy() {
        placeTicker.removeCallbacks(placeTick)
        stopRejoining()
        placeTicker.removeCallbacks(sleepRun)
        sleepEndsAt = null
        _sleepMinutesLeft.value = null
        running = null
        networkCallback?.let { cb ->
            runCatching { getSystemService(android.net.ConnectivityManager::class.java)?.unregisterNetworkCallback(cb) }
        }
        networkCallback = null
        exo = null
        releaseGapLock()
        mediaSession?.player?.let { keepPlace(it, settle = true) }
        _activeSession.value = null
        NowPlaying.set(this, null)
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        com.wanderwildwood.jimeikin.playback.SoundShaping.detach()
        super.onDestroy()
    }
}

/** What the queue offers in place of the player whenever it is attached. */
private val QUEUE_SKIP_COMMANDS = intArrayOf(
    Player.COMMAND_SEEK_TO_NEXT,
    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
    Player.COMMAND_SEEK_TO_PREVIOUS,
    Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
)

/** The songs in the player's own queue, by id. */
private fun mediaIdsIn(player: Player): Set<String> =
    (0 until player.mediaItemCount).mapNotNullTo(HashSet()) { player.getMediaItemAt(it).mediaId.takeIf { id -> id.isNotEmpty() } }

/** Whether a set of queue entries is a live station: stations are queued on their own. */
internal fun isLiveSet(items: List<MediaItem>): Boolean = items.any { isRadio(it.mediaId) }

/**
 * Reads through [cached] for a song and straight from [direct] for a live station. [isLive] is
 * asked at every open, so a station's playlist is fetched fresh each time the player asks.
 */
@androidx.annotation.OptIn(UnstableApi::class)
internal class LiveAwareDataSource(
    private val cached: DataSource,
    private val direct: DataSource,
    private val isLive: () -> Boolean,
) : DataSource {
    private var current: DataSource? = null

    override fun addTransferListener(transferListener: androidx.media3.datasource.TransferListener) {
        cached.addTransferListener(transferListener)
        direct.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        val chosen = if (isLive()) direct else cached
        current = chosen
        return chosen.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int = current!!.read(buffer, offset, length)

    override fun getUri(): android.net.Uri? = current?.uri

    override fun getResponseHeaders(): Map<String, List<String>> = current?.responseHeaders ?: emptyMap()

    override fun close() {
        try {
            current?.close()
        } finally {
            current = null
        }
    }
}

/** A radio station's queue entry is the only one whose id starts this way. */
internal fun isRadio(mediaId: String?): Boolean = mediaId?.startsWith("RADIO:") == true

/**
 * What the session may show of this song. A radio station gets this app's own icon as its
 * picture; everything else gets none - no embedded cover and no link to one.
 */
internal fun MediaMetadata.forSession(radio: Boolean, icon: ByteArray?): MediaMetadata {
    if (radio && icon != null) {
        return buildUpon()
            .setArtworkData(icon, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
            .setArtworkUri(null)
            .build()
    }
    if (artworkData == null && artworkUri == null) return this
    return buildUpon()
        .setArtworkData(null, null)
        .setArtworkUri(null)
        .build()
}

/**
 * Passes every player callback on unchanged, except that a song changing arrives with no
 * picture, and the commands on offer arrive with the queue's skips added (see QueueSkips). Every callback is written out by hand, so none is quietly dropped: each one has a
 * default that does nothing, and a callback left out here would never reach the session.
 */
@Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
private class NoArtworkListener(
    private val inner: Player.Listener,
    private val publishable: (MediaMetadata) -> MediaMetadata,
    private val commands: (Player.Commands) -> Player.Commands,
) : Player.Listener {
    override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) =
        inner.onMediaMetadataChanged(publishable(mediaMetadata))

    override fun onEvents(player: Player, events: Player.Events) = inner.onEvents(player, events)
    override fun onTimelineChanged(timeline: Timeline, reason: Int) = inner.onTimelineChanged(timeline, reason)
    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = inner.onMediaItemTransition(mediaItem, reason)
    override fun onTracksChanged(tracks: Tracks) = inner.onTracksChanged(tracks)
    override fun onPlaylistMetadataChanged(mediaMetadata: MediaMetadata) = inner.onPlaylistMetadataChanged(mediaMetadata)
    override fun onIsLoadingChanged(isLoading: Boolean) = inner.onIsLoadingChanged(isLoading)
    override fun onLoadingChanged(isLoading: Boolean) = inner.onLoadingChanged(isLoading)
    override fun onAvailableCommandsChanged(availableCommands: Player.Commands) = inner.onAvailableCommandsChanged(commands(availableCommands))
    override fun onTrackSelectionParametersChanged(parameters: TrackSelectionParameters) = inner.onTrackSelectionParametersChanged(parameters)
    override fun onPlayerStateChanged(playWhenReady: Boolean, playbackState: Int) = inner.onPlayerStateChanged(playWhenReady, playbackState)
    override fun onPlaybackStateChanged(playbackState: Int) = inner.onPlaybackStateChanged(playbackState)
    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = inner.onPlayWhenReadyChanged(playWhenReady, reason)
    override fun onPlaybackSuppressionReasonChanged(reason: Int) = inner.onPlaybackSuppressionReasonChanged(reason)
    override fun onIsPlayingChanged(isPlaying: Boolean) = inner.onIsPlayingChanged(isPlaying)
    override fun onRepeatModeChanged(repeatMode: Int) = inner.onRepeatModeChanged(repeatMode)
    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = inner.onShuffleModeEnabledChanged(shuffleModeEnabled)
    override fun onPlayerError(error: PlaybackException) = inner.onPlayerError(error)
    override fun onPlayerErrorChanged(error: PlaybackException?) = inner.onPlayerErrorChanged(error)
    override fun onPositionDiscontinuity(reason: Int) = inner.onPositionDiscontinuity(reason)
    override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) =
        inner.onPositionDiscontinuity(oldPosition, newPosition, reason)
    override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) = inner.onPlaybackParametersChanged(playbackParameters)
    override fun onSeekBackIncrementChanged(seekBackIncrementMs: Long) = inner.onSeekBackIncrementChanged(seekBackIncrementMs)
    override fun onSeekForwardIncrementChanged(seekForwardIncrementMs: Long) = inner.onSeekForwardIncrementChanged(seekForwardIncrementMs)
    override fun onMaxSeekToPreviousPositionChanged(maxSeekToPreviousPositionMs: Long) = inner.onMaxSeekToPreviousPositionChanged(maxSeekToPreviousPositionMs)
    override fun onAudioSessionIdChanged(audioSessionId: Int) = inner.onAudioSessionIdChanged(audioSessionId)
    override fun onAudioAttributesChanged(audioAttributes: AudioAttributes) = inner.onAudioAttributesChanged(audioAttributes)
    override fun onVolumeChanged(volume: Float) = inner.onVolumeChanged(volume)
    override fun onSkipSilenceEnabledChanged(skipSilenceEnabled: Boolean) = inner.onSkipSilenceEnabledChanged(skipSilenceEnabled)
    override fun onDeviceInfoChanged(deviceInfo: DeviceInfo) = inner.onDeviceInfoChanged(deviceInfo)
    override fun onDeviceVolumeChanged(volume: Int, muted: Boolean) = inner.onDeviceVolumeChanged(volume, muted)
    override fun onVideoSizeChanged(videoSize: VideoSize) = inner.onVideoSizeChanged(videoSize)
    override fun onSurfaceSizeChanged(width: Int, height: Int) = inner.onSurfaceSizeChanged(width, height)
    override fun onRenderedFirstFrame() = inner.onRenderedFirstFrame()
    override fun onCues(cues: List<Cue>) = inner.onCues(cues)
    override fun onCues(cueGroup: CueGroup) = inner.onCues(cueGroup)
    override fun onMetadata(metadata: Metadata) = inner.onMetadata(metadata)
}
