# Music Box K

A music player for the [Mudita Kompakt](https://mudita.com/products/mudita-kompakt): the music
on the phone and its card, a Navidrome, other Subsonic or Jellyfin server of your own, and internet
radio, on the e-ink screen and in Mudita's MMD design.

Music Box K has no streaming service in it: what it plays is on the phone and card, on a server of your own, or on internet radio. It is the one offered in Mudita's store, and an app of
its own: its own name, its own application id (`com.wanderwildwood.jimeikin.k`), its own
version line (1.0.0 onward), its own data and its own download folder, **Music/Music Box K**. It
installs beside Music Box, and does not replace it. It is built from the same source as Music
Box (`./gradlew :app:assembleStoreRelease`, from `app/src/main` and `app/src/store`) and signed
with the same key. It is offered only on the InkApps portal.

## Local music

Settings → **Add a folder**. Supported audio files are indexed into songs, albums, artists and
playlists, and play offline. Artists are grouped by album artist where the files carry one.
Any `.m3u` or `.m3u8` file inside a chosen folder becomes a playlist, in file order.
Songs with no album in their tags are grouped by the folder they sit in.

A song's tags can be changed from its long-press menu → **Edit details**, and a whole album's
name and album artist from the pencil on its page; the change is written into the file, through
a copy that is checked before it replaces the original. Any song, album or artist can be given
a name of your own with **Edit name**, kept in the app and leaving the file as it is.

Hold a song and choose **Heart** to mark it; a **Hearted** list heads Playlists.

## A music server

Settings → **Music server**. Address, username, password, and it reads the whole library in one
go, beside the music on the card. Anything Subsonic answers works: Navidrome, Airsonic, Gonic,
and so does Jellyfin (tap **Server type** at the top of the page).
A song held both on the server and on the card is shown once, as the copy on the card. A dotted
rule under a row means it needs the network.

Long press a song for **Download**, or use the download button on an album, an artist or a
playlist. Downloads go one at a time, in the order asked for, into **Music/Music Box K** as
ordinary music files, and keep going with the screen off. **Downloads** lists what is waiting,
underway and finished in the last week.

## Radio

**Stations** on the internet, browsed by country and region, language or genre, or found by name or postcode, from
[Radio Browser](https://www.radio-browser.info)'s directory. Hold a station to keep it in **Favorite
stations**. **FM** opens the phone's own tuner, if it has one.

## Also

One queue, with shuffle and repeat. Large-type Now Playing. Lock-screen controls on MuditaOS 1.x
(an optional accessibility service, off until you turn it on); newer systems show the song in a
lock-screen player of their own. "Open with" for any audio file. What is
playing can be shown on [Glance](https://github.com/wanderwildwood/hitome)'s lock screen, if you
turn that on.

## Permissions

Music Box K declares ten, and each is used. Network (`INTERNET`, `ACCESS_NETWORK_STATE`): your
music server and radio, and knowing whether the phone is online. A foreground service for
playback (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`) so music plays with the
screen off, and for downloads from your server (`FOREGROUND_SERVICE_DATA_SYNC`), which runs only
while songs are arriving. `WAKE_LOCK`, so playback and downloads are not cut off. Notifications
(`POST_NOTIFICATIONS`), for the player and downloads. `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`,
asking that the system be less likely to stop playback, only when you tap Settings → Background
playback, a row shown on a phone with DuraSpeed, the background manager MuditaOS has. Music files (`READ_MEDIA_AUDIO`, and
`READ_EXTERNAL_STORAGE` on Android 12 and older), asked for only when another app hands over a
file by its path rather than sharing it; you can refuse. Folders you add go through the system
picker, which grants only that folder. The same list, with reasons, is in
[PRIVACY.md](PRIVACY.md).

## What it sends

Your settings and library stay on the phone. The app goes online only for what you use: your
own music server, at the address you type in; Radio Browser (radio-browser.info), to browse and search stations, and each station's own stream while it plays; and api.zippopotam.us, only for a US or Canadian postcode
typed into the radio search. There are no ads, no analytics and no tracking. A music server's
password is sealed with a key in the phone's keystore. The full policy is in
[PRIVACY.md](PRIVACY.md); the same is said in the app, under **Privacy** and **Terms** in About.

## Credits and license

Built on [CalmMusic](https://github.com/davidraywilson/CalmMusic) by David Ray Wilson. UI with
Mudita's MMD library (Apache 2.0), the Lato typeface (SIL OFL 1.1) and Material Symbols icons
(Apache 2.0). Tags with jaudiotagger (LGPL 2.1). AndroidX, Jetpack Compose, Media3, Room,
OkHttp, Kotlin and kotlinx.coroutines are Apache 2.0.

GPL-3.0-only, © wander wildwood. Source: <https://github.com/wanderwildwood/jimeikin>.
