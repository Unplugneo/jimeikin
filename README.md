# 自鳴琴 jimeikin — Music Box

A music player for the [Mudita Kompakt](https://mudita.com/products/mudita-kompakt), for a
local library, for a Navidrome, other Subsonic or Jellyfin server, and for YouTube Music search and
streaming.

*Jimeikin* is 自鳴琴 — a koto that sounds itself. It is what a music box was called before
オルゴール, the Dutch loanword, took the name over: 自 (self), 鳴 (to sound), 琴 (koto). It
names an instrument that plays with nobody sitting at it, which is what this is once it is on
the phone.

Fork of [CalmMusic](https://github.com/davidraywilson/CalmMusic) by
[David Ray Wilson](https://github.com/davidraywilson), adapted to the Kompakt's e-ink display
and Mudita's MMD design system. CalmMusic is no longer maintained upstream; its author moved
on to a different project.

| | |
|---|---|
| ![Everything on the phone, in one list](screenshots/1-songs.png) | ![The Radio tab: stations kept from anywhere](screenshots/2-radio.png) |
| ![Playing](screenshots/3-player.png) | ![Pointing it at a music server](screenshots/4-server.png) |

## Local music

The cog, top right → **Add a folder**. The picker opens on the memory card if there is one,
and on the phone's own Music folder if not. Supported audio files are indexed into songs,
albums, artists and playlists, and play offline.

Artists are grouped by album artist where the files carry one, so an album credited to a
single artist stays a single artist however many guests appear on its tracks. Songs with no
album in their tags are grouped by the folder they sit in, and a "CD 2" folder joins its album
as disc 2.

Albums with gaps in their tags (no album artist, no year, no track numbers) can be filled in
from MusicBrainz: Settings → **Fill in album details from MusicBrainz**, off to begin with.
Each such album's title and artist are looked up once on musicbrainz.org, about one album a
second, and a release is taken only when most of the album's song titles are on it. What it
finds fills the gaps in the app's library; a tag the file has always wins, and the files are
not changed. Switch it off and what it found is forgotten.

Any `.m3u` or `.m3u8` file inside a chosen folder becomes a playlist, in file order. Entries
naming files that are not on the phone are skipped. Editing the file on a computer and
scanning again rewrites that playlist rather than making a second one.

A song's tags can be changed from its long-press menu → **Edit details** (title, artist,
album, album artist, track number), and a whole album's name and album artist from the
pencil on its page. The change is written into the file itself. The tags go into a copy
first, the copy is read back to check them, and only then does it replace the original, so a
phone that dies partway leaves the old file or the new one, never half of either. Server
songs are the server's to change, and YouTube downloads cannot be tagged.

For any song, album or artist, local, streamed or from a server, hold it and choose **Edit
name**. The new name is kept in the app and shown everywhere in it; the file and the server
are left as they are. Leave the field empty to go back to the original. **File under** works
the same way for an artist whose songs are not files on the phone.

A song streamed from YouTube has a small cloud on its row, in every list and in the queue: it
is not on the phone and plays only with a signal. One streamed from your music server has the
server's mark instead. A downloaded song has a tick in a circle (one downloaded from your music
server keeps the server's mark beside it); a file you put on the phone yourself has no mark.

Hold a song and choose **Heart** to mark it; a small heart shows on its row, and a **Hearted**
list heads Playlists, to play, shuffle or download. Hearts stay on the phone.

Long listening keeps its place. A track of 20 minutes or more (a podcast episode, a talk, a
mix) starts again where you stopped it. So does a book: put its files in a folder with a
folder called **Audiobooks** or **Podcasts** (or Audiobook, Podcast, Books) somewhere above
it, such as Music/Audiobooks/Moby Dick/, and that folder remembers the file you were on and
where in it. The row of a file with a place says so ("Stopped at 12:34 of 45:00"); play it to
pick up there. A place is forgotten once the file plays to its end. Ordinary songs start from
the beginning as they always have.

A folder that cannot be read — a card that has not mounted yet, a folder that has gone away —
is reported as unread, and nothing under it leaves the library.

## A music server

Settings → **Music server**: a Subsonic, Navidrome or Jellyfin server, one server at a time.
Address, username, password, and it reads the whole library in one go — artists, albums and
songs appear beside the music on the card rather than in a room of their own. Anything
Subsonic answers works: Navidrome, Airsonic, Gonic. For Jellyfin, tap **Server type** at the
top of the page to switch to it; setting up one server replaces the other.
A swipe down at the top of Artists, Albums, Songs or Playlists reads the server again, where there is one, and the music folders on the phone.

A song held both on the server and on the card is shown once, and it is the copy on the card
that survives, because that one plays with no network. The server goes on earning its place
for everything the card does not have. A dotted rule under a row means it needs the network.

Long press a song for **Download**, or use the download button on an album, an artist or a
playlist to download the lot. A downloaded song stops being a pointer to the server and
becomes a file: solid rule, plays offline, and a later sync leaves it alone. Formats the phone
cannot decode are asked for as mp3 instead of raw, so a Windows Media or Musepack track arrives
playable.

The server's playlists come across too, pointing at the copy on the phone wherever there is
one. A playlist already here under the same name is left alone — a server that keeps its
library on disk has usually imported the very `.m3u` files this app reads off the card.

**The password is kept on this phone**, because Subsonic signs each request with it rather
than sending it. That signature keeps the password off the wire; it does not stop anyone on
the wire replaying a request, so a server reachable from outside the house wants https.
Jellyfin is sent the password once, to sign in; what is kept is the sign-in it hands back,
and forgetting the server ends that sign-in on the server too.

## YouTube Music

Start typing in Search. No account is needed to search or to stream. The toggles above the
results choose where a search looks: Phone, Server, YouTube, any of them. With YouTube off,
nothing is sent to it. The choice is remembered.

Artist pages list an artist's top songs, albums and singles. An album's page lists its tracks
in the album's own order, as YouTube Music's album page gives them. When you are looking at a
local album, missing tracks can be found and filled in from YouTube. Tracks can be downloaded
for offline playback, one at a time from a song's menu or Now Playing, or a whole album at once.

A song already downloaded is shown as its file wherever YouTube lists it again — an album, an
artist's songs — and is not offered for download a second time: the album's Download button
goes once every track on it is here, and pressing it fetches only the ones that are not. The app
remembers which video each download came from; one downloaded before it did is recognized by
its title and artist.

## Collections of albums

**Collections**, at the top of Albums, groups whole albums under a name of your own: jazz, cozy,
work. Hold an album, or open it and scroll to the foot, for **Add to a collection**; or open a
collection and choose its albums from the whole library. An album can be in more than one, and
deleting a collection leaves its albums alone.

## Backup, sound and dark mode

Settings → **Save a backup** writes the playlists you made here (each song's title, artist and
where it plays from), your collections of albums (each album's title and artist) and your kept
radio stations to one file you choose, only when you ask.
**Restore from a backup** reads such a file back, checks all of it first, and only then replaces
those playlists, collections and stations.

Settings → **Sound** is the phone's own equalizer: its presets, and five bands you can each
step up or down. You hear each change as you make it. A phone without an equalizer has no
Sound row.

Settings → **Dark mode** switches the app to white on black. It also follows the phone's dark
setting, and Home's dark switch if Home is installed.

## Downloads

Songs from the music server and from YouTube go into one queue and download one at a time, in
the order asked for. While anything is downloading, a line along the bottom of every screen
says which song and how far along ("Downloading 4 of 12 · River Song · 40%"), and when the
queue empties it says how it went for a few seconds. Pressing it opens Downloads, which is also
the download icon at the top of the library and a row in Settings.

Downloads lists what is waiting, what is underway, and what finished in the last week (up to a
hundred), with the reason when one did not download. Each can be canceled while it waits or
downloads, and tried again if it failed, was canceled, or was cut off when the app was closed.
**Clear** forgets the finished ones.

Downloaded songs are ordinary music files in **Music/Music Box** — on the memory card if one is
in, and in the phone's own storage if not. They stay there if Music Box is removed, and file
managers and other music players can see them. Deleting a download in the app deletes its file.
A YouTube download is named by its title, a music-server one "Artist - Title". YouTube
downloads are AAC .m4a files, copied as YouTube sent them with nothing re-encoded, with their
title, artist and album in their tags, and the address of the video they came from in the
comment; covers are not put in the files. After a reinstall, choosing a folder in Settings that
holds Music/Music Box brings them back as downloads again: the address in each file's tags
tells the app which video it was, so YouTube's albums and search show it as on the phone, not
to be streamed or downloaded again. A file with no address in its tags comes back as one of
your own songs.
Downloads made before 2.18.0 are moved there once, the first time 2.18.0 opens: each file is
copied, checked, and only then is the old copy removed, with its playlists and hearts kept. On
Android 9 and 10 downloads stay in the app's own folder, as before, and go with the app.
YouTube downloads made before 2.18.2 could be Opus — WebM files under a .m4a name, or .m4a
files holding Opus — which some players, Apple's among them, will not play. From 2.18.2 each is
fetched again from YouTube as AAC, once, in the background: it waits behind anything you asked
for, for a network that is not metered (unless Settings > Fetch older downloads again over
mobile data is on), and while nothing is streaming, and shows in Downloads
as "From YouTube again, as AAC". The new file is tagged, checked to play and to be as long as
the old one, and only then swapped in, playlists and hearts kept, and the old file removed.
Only if YouTube has no AAC for a video is its Opus encoded as AAC on the phone instead, at
160 kb/s. One saved before a reinstall is replaced only once it is known again through a
chosen folder, as above; otherwise it is left as it is.

Downloads carry on with the screen off or the app in the background: a quiet notification says
"Downloading 4 of 12" and has a Stop button, and when the app is not on screen a last
notification says how the run ended. On Android 13 and later the app asks once, the first time
something is downloaded, whether it may show notifications; downloads work the same without.

Connecting a YouTube account under Settings → YouTube → **Account** makes search reflect it.
Nothing else in the app needs one.

Respect artists' rights and your local laws when streaming or downloading from YouTube.

## Radio

Two radios, which are not the same thing.

**Stations** are on the internet, browsed by place — country, then town, then what is on the
air there — or found with the magnifying glass, which on this screen looks for station names,
towns, and postal codes. A postal code is answered with the towns nearest it, which is what somebody
typing one is actually asking. Both lists take a filter as well, because France alone has more
than eighteen hundred stations.

Tap a station to hear it. Hold one to put it in **Favorite stations**, at the top of the Radio
tab under the two ways in; hold it again while browsing to take it back out. Nothing is written
down until you hold a row, so a station can be listened to without joining a list. Holding a
favorite on the Radio tab asks where it goes: into a folder (one you have, or a new one by
name), out of any folder, or off the list. Folders sit above the loose favorites; tap one to
open it, hold one to rename it. A folder is gone once nothing is in it.

With a music server set up (Navidrome or another Subsonic server), favorite stations are kept
the same as the server's own radio list, so a station kept here is in its web player and desktop
apps too, and one added there turns up here. This happens when the Radio tab opens and after each
change; pull the list down to do it now. Folders stay on the phone, since the server's list has
none. Navidrome lets only its admin add to that list; for anyone else the server's stations come
to the phone and nothing goes back.

Settings → **Save stations as .m3u** writes your favorites, folders included, as a station list
any player reads (VLC, foobar2000 and the like). **Add stations from .m3u** reads one back,
adding the stations not kept yet. The list is [Radio Browser](https://www.radio-browser.info)'s, a community
directory, worth browsing rather than searching: by country and region, by language, or by
genre, most listened to first, forty at a time. Keep one and it sits at the top of the screen.
A kept station stores the address of the stream itself, so it goes on playing whatever becomes
of the directory. A search tries the name, then the genre, then the country; a US or Canadian
postal code is answered with the stations within about fifty kilometres of it.

**FM** is the phone's own tuner, if it has one, and the row opens it. The tuner shows the
frequency, holds the presets and scans; there is nothing to gain from a worse copy of it here.
Needs headphones — they are the aerial.

## The queue

One now-playing queue, mixing local files and YouTube tracks. Shuffle and repeat without
losing your place. The Now Playing screen is large type and little else.

The skip buttons on headphones, a Bluetooth speaker or the lock screen go through the same
queue: next plays the next song, and previous starts the song again, or goes back one when
pressed in its first three seconds. Settings can make them skip ahead 30 seconds and back 10
instead.

Play on headphones, in a car or in a navigation app works with Music Box closed: the last
queue carries on at the song and place it stopped. A song that is only on YouTube is passed
over, and a radio station starts live.

## Opening a file from another app

Music Box is offered for any audio file — "Open with" in a file manager, a download, an
attachment. The file plays at once, on its own, through the same player and notification as
everything else, named by its own title tag or else by its file name. It is not added to the
library; the library is the folders chosen in Settings. Audiobooks (m4b) are left to Audio
Reader.

## On Glance's lock screen

With [Glance](https://github.com/wanderwildwood/hitome) installed, and Settings → **Show what is
playing in Glance** turned on, the song playing or paused shows on its lock-screen panel as
"Song — Artist", and nothing once playback stops. It is off to begin with, since the app's own
strip on the lock screen, or the phone's own player, already shows the song.

Album covers stay inside the app. The song goes to the lock screen, the media notification and
a launcher's now-playing widget with no cover, so each draws its own plain look. A radio station
has no cover, so it goes out with this app's own icon, which says which app is playing.

## Installing

Android 9 (API 28) or newer. Download the APK from
[Releases](https://github.com/wanderwildwood/jimeikin/releases/latest) and open it; every
release is signed with the same key, so later ones install over it and keep your library,
playlists and settings. The newest release is always at
<https://github.com/wanderwildwood/jimeikin/releases/latest/download/jimeikin.apk>, with a
`.sha256` beside it.

For updates without doing this by hand, add this repository to
[Obtainium](https://github.com/ImranR98/Obtainium):

    https://github.com/wanderwildwood/jimeikin

## What it sends

Your settings and local library stay on the phone, and so do your downloads, in
Music/Music Box. The app goes online only for what you use: your own music server, at the
address you type in; Radio Browser (radio-browser.info), to browse and search stations, and each station's own stream while it
plays; api.zippopotam.us, only for a US or Canadian postal code typed into the radio search;
musicbrainz.org, only with Fill in album details from MusicBrainz switched on; and
YouTube and YouTube Music, to search, stream and download audio, to ask what plays next when
Keep playing similar songs is on, and once to fetch again as AAC a song downloaded as Opus
before 2.18.2. There are no ads, no analytics and no tracking SDKs. The same is said in the
app, under **Privacy** and **Terms** in About (the **i** at the top right of Settings), which
also lists the open-source parts it is built with and links to this source.

A music server's password and a connected YouTube account's cookie are sealed with a key held
in the phone's keystore, which cannot be exported. Nothing of the app goes into Android's backup
or a phone-to-phone transfer; to move playlists and kept stations to another phone, use **Save a
backup** in Settings.

If Home or Cabinet is installed, the app asks Home whether its dark mode is on, and asks Cabinet to
show the file picker; nothing is sent to either. A music file, a `jimeikin://song` link or a
shared YouTube link handed over from another app is played and nothing is sent back.

Plain http is allowed, because a music server at home is usually served that way and many radio
stations stream over nothing else. An address typed without a scheme is taken as https; http is
used only when you type `http://`, and the screen says so when the host is not on a home network.
Anything fetched over http can be read by others on that network. Where https is used, only the
phone's own certificates are trusted.

It declares these permissions, and each is used:

- Network (`INTERNET`, `ACCESS_NETWORK_STATE`): to reach YouTube Music, radio and your music
  server, and to know whether the connection is metered before fetching a song again.
- Foreground service (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`): so music keeps
  playing with the screen off, with its notification.
- Download service (`FOREGROUND_SERVICE_DATA_SYNC`): the downloader runs as a foreground service
  only while songs you asked for are arriving, with a notification and a Stop button.
- Stay awake (`WAKE_LOCK`): so playback and downloads are not cut off when the screen is off.
- Notifications (`POST_NOTIFICATIONS`): the player and download notifications.
- Battery (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`): asks that the system be less likely to stop
  playback, only when you tap Settings → Background playback. The row is there on a phone with
  DuraSpeed, the background manager MuditaOS has; KompaktOS has none.
- Music files (`READ_MEDIA_AUDIO`, and `READ_EXTERNAL_STORAGE` on Android 12 and older): asked
  for only when another app hands over a file by its path rather than sharing it, which is the
  one way a file opened from elsewhere cannot be read without it. You can refuse.

The library does not need storage access: folders are reached through the system picker, which
grants this app that folder and nothing else.

**That is all of them**, and one optional service besides. **Lock-screen controls** are an
accessibility service, off until you turn it on in Android's Accessibility settings (Settings →
Lock-screen controls goes there). On MuditaOS 1.x the Kompakt's own lock-screen music widget is
wired to Mudita's player and shows nothing else, and only an accessibility service may draw above the
lock screen, so that is what this has to be. It draws Music Box's controls where Mudita's widget
sits, listens only to the system lock screen, and reads one thing there — whether the PIN field
is showing, so the controls can make way for it. It reads no other app, and it stands aside
when gezimos's Katapult launcher, whose lock-screen widget this follows, is drawing its own.
Installed from a file on Android 13 or later, Android may refuse that switch at first; the row
then says to open App info, tap ⋮, then **Allow restricted settings**, and try again. MuditaOS 2.0,
KompaktOS and other Androids show whatever is playing in a player of their own; there these
controls never show, and neither the row nor the service is offered unless it is already on.

It does not read other apps' notifications: that existed once to show controls for whatever
else was playing, which meant this app putting a panel over its own screen about somebody
else's audiobook. It is gone from the app, not merely unused.

## For developers

Android Studio, JDK 21, Android SDK Platform 37+, and a device or emulator on Android 9
(API 28) or newer. Clone, open in Android Studio, let Gradle sync, run the `app`
configuration.

```sh
./gradlew :app:assembleFullDebug     # or :app:assembleFullRelease
./gradlew :app:installFullDebug
```

There are two apps, from one source. **Music Box** (flavor `full`, application id
`com.wanderwildwood.jimeikin`) is this one, the GitHub release, tagged `v2.18.x`.
**Music Box K** (flavor `store`, `:app:assembleStoreRelease`, application id
`com.wanderwildwood.jimeikin.k`) is the one offered in Mudita's store: the same app without
YouTube Music. Its code (`app/src/full`), NewPipeExtractor and the words about it are not in that
APK at all; `app/src/store` stands in for them. It has its own name, its own version line
(1.0.0 onward, offered only on the InkApps portal, never on GitHub), its own data and its own download folder (Music/Music Box K),
and installs beside Music Box; the two share only the signing key. Its description and privacy
policy are in [store-edition/](store-edition/). How a release of each is made is in
[RELEASING.md](RELEASING.md).

No signing key is kept in this repository. Both build types use the release key when it is in
the gitignored `signing/` folder; without it a debug build uses your own Android debug key and a
release build comes out unsigned (see `app/build.gradle.kts`). Releases are built locally and
uploaded to GitHub Releases with `gh`.

## Credits

- Built on [CalmMusic](https://github.com/davidraywilson/CalmMusic) by David Ray Wilson (GPL-3.0).
- Station listings from [Radio Browser](https://www.radio-browser.info), used as a directory only.
- YouTube stream resolution via [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) by TeamNewPipe (GPL-3.0).
- UI built with Mudita's MMD component library for Kompakt (Apache 2.0), with the Lato typeface (SIL OFL 1.1) and Material Symbols icons (Apache 2.0).
- Tags read and written with [jaudiotagger](https://bitbucket.org/ijabz/jaudiotagger) (LGPL 2.1). NewPipeExtractor brings jsoup (MIT), nanojson (MIT or Apache 2.0) and Rhino (MPL 2.0). AndroidX, Jetpack Compose, Media3, Room, OkHttp, Kotlin and kotlinx.coroutines are Apache 2.0.
- The dialog that says why a song is not playing, and the `jimeikin://song` link, began as an idea and a first version by [heavencanthandle](https://github.com/heavencanthandle/Music-box).

## Privacy

Privacy: what the app stores and what it sends is set out in [PRIVACY.md](PRIVACY.md).

Questions, ideas, or just saying hello: the wander the dev Discord, <https://discord.gg/UMW8yJg7dQ>

## License

GPL-3.0-only, © wander wildwood, a fork of CalmMusic (GPL-3.0). See [LICENSE](LICENSE).
