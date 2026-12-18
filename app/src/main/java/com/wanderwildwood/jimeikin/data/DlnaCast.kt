package com.wanderwildwood.jimeikin.data

import android.content.Context
import android.net.wifi.WifiManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

/**
 * Playing a station on a speaker on the home network instead of on the phone.
 *
 * The speaker is found by asking the network (SSDP) and is given the station's stream address,
 * which it then fetches and plays itself: the sound does not pass through the phone, and the
 * phone's own player is paused meanwhile. Nothing leaves the home network but what the speaker
 * itself fetches from the station. See [Upnp] for the messages.
 */
object DlnaCast {

    private const val SEARCH_MS = 3_000L

    private val http = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    private val _playingOn = MutableStateFlow<DlnaRenderer?>(null)

    /** The speaker a station was last sent to and not yet stopped; null when the phone plays. */
    val playingOn: StateFlow<DlnaRenderer?> = _playingOn

    /**
     * The renderers that answer within about three seconds, by name. The Wi-Fi's multicast
     * lock is held only for that long: without it some phones drop the packets a search
     * needs, and holding it longer costs battery.
     */
    suspend fun discover(context: Context): List<DlnaRenderer> = withContext(Dispatchers.IO) {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val lock = wifi?.createMulticastLock("musicbox-dlna")?.apply { setReferenceCounted(false) }
        val locations = LinkedHashSet<String>()
        try {
            lock?.acquire()
            DatagramSocket().use { socket ->
                val message = Upnp.searchMessage().toByteArray(Charsets.US_ASCII)
                val group = InetAddress.getByName(Upnp.SSDP_ADDRESS)
                // Sent twice, as UDP may lose one; the answers are told apart by LOCATION.
                repeat(2) { socket.send(DatagramPacket(message, message.size, group, Upnp.SSDP_PORT)) }
                val deadline = System.currentTimeMillis() + SEARCH_MS
                val buffer = ByteArray(2048)
                while (true) {
                    val left = deadline - System.currentTimeMillis()
                    if (left <= 0) break
                    socket.soTimeout = left.toInt().coerceAtLeast(1)
                    val packet = DatagramPacket(buffer, buffer.size)
                    try {
                        socket.receive(packet)
                    } catch (e: SocketTimeoutException) {
                        break
                    }
                    val text = String(packet.data, packet.offset, packet.length, Charsets.UTF_8)
                    Upnp.parseSearchAnswer(text)?.let { locations += it.location }
                }
            }
        } catch (e: Exception) {
            android.util.Log.w("DlnaCast", "search failed: ${e.javaClass.simpleName}")
        } finally {
            runCatching { if (lock?.isHeld == true) lock.release() }
        }
        locations.mapNotNull { location -> describe(location) }
            .distinctBy { it.udn }
            .sortedBy { it.name.lowercase() }
    }

    private fun describe(location: String): DlnaRenderer? = try {
        http.newCall(Request.Builder().url(location).build()).execute().use { response ->
            if (!response.isSuccessful) null
            else response.body?.string()?.let { Upnp.parseDescription(it, location) }
        }
    } catch (e: Exception) {
        null
    }

    private val XML = "text/xml; charset=\"utf-8\"".toMediaType()

    /** One SOAP call; the answer's body on a 200, null on anything else. */
    private fun call(url: String, serviceType: String, action: String, envelope: String): String? = try {
        val request = Request.Builder()
            .url(url)
            .header("SOAPACTION", Upnp.soapAction(serviceType, action))
            .post(envelope.toRequestBody(XML))
            .build()
        http.newCall(request).execute().use { response ->
            if (response.isSuccessful) response.body?.string().orEmpty() else {
                android.util.Log.w("DlnaCast", "$action answered ${response.code}")
                null
            }
        }
    } catch (e: Exception) {
        android.util.Log.w("DlnaCast", "$action failed: ${e.javaClass.simpleName}")
        null
    }

    /** Hands [streamUrl] to [renderer] and starts it. True when the speaker took both. */
    suspend fun play(renderer: DlnaRenderer, streamUrl: String, title: String): Boolean = withContext(Dispatchers.IO) {
        val type = renderer.avTransportType
        // A speaker already playing something may refuse a new address until it has stopped.
        call(renderer.avTransportUrl, type, "Stop", Upnp.stop(type))
        val ok = call(renderer.avTransportUrl, type, "SetAVTransportURI", Upnp.setUri(type, streamUrl, title)) != null &&
            call(renderer.avTransportUrl, type, "Play", Upnp.play(type)) != null
        _playingOn.value = if (ok) renderer else null
        ok
    }

    /** Stops the speaker it is playing on, if any. Safe to call when nothing is. */
    suspend fun stop() = withContext(Dispatchers.IO) {
        val renderer = _playingOn.value ?: return@withContext
        _playingOn.value = null
        call(renderer.avTransportUrl, renderer.avTransportType, "Stop", Upnp.stop(renderer.avTransportType))
    }

    /** The same, from code that is not in a coroutine (the player's service). */
    fun stopSoon() {
        if (_playingOn.value == null) return
        Thread { kotlinx.coroutines.runBlocking { stop() } }.start()
    }

    /** Moves the speaker's own volume by [step] (out of 100); the new volume, or null. */
    suspend fun nudgeVolume(step: Int): Int? = withContext(Dispatchers.IO) {
        val renderer = _playingOn.value ?: return@withContext null
        val url = renderer.renderingControlUrl ?: return@withContext null
        val type = renderer.renderingControlType ?: return@withContext null
        val now = call(url, type, "GetVolume", Upnp.getVolume(type))?.let(Upnp::parseVolume) ?: return@withContext null
        val next = (now + step).coerceIn(0, 100)
        if (call(url, type, "SetVolume", Upnp.setVolume(type, next)) != null) next else null
    }
}
