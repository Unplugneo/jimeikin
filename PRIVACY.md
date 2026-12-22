# Music Box — Privacy Policy

Version 2.18.62. Last reviewed 22 December 2026.

## The short version

The developer collects nothing about you. There is no account, no sign-up, no analytics, no advertising and no crash reporting, and no server belonging to the developer that the app talks to. What the app stores, it stores on your phone. Where it contacts another service, that is listed below and happens because you asked for it.

## Where it comes from

Music Box is a fork of CalmMusic by David Ray Wilson (GPL-3.0), with YouTube stream resolution by NewPipeExtractor (TeamNewPipe), rebuilt on Mudita's public MMD library.

## What the app stores, and where

On the phone, in the app's own private storage: the library index, playlists, collections of albums, the queue, a list of the last week's downloads, the names you give songs, albums and artists, the songs you heart, where you stopped in long tracks and in audiobook and podcast folders (for each, the song and how far into it, up to 200 of them; a place is forgotten once its file is played to the end), and settings. These never leave the phone except as described under backups below.

**A music server's address, user name and password.** If you add a Navidrome or other Subsonic server, its address and user name are kept in the app's settings file, and the password is sealed with an AES-GCM key generated in the phone's hardware-backed keystore (a key that cannot be exported) before it is written. If the key is lost, as after a restore onto another phone, the password cannot be read back and the app asks again. Usually the password is not sent: each request carries a salted hash of it (Subsonic's token sign-in). A server that does not accept that, such as Nextcloud Music, is sent the password itself, hex-encoded and not encrypted, with each request, as its protocol requires; Music Box says so on the server page. Use https for such a server. The developer runs no server and receives nothing.

**A Jellyfin server's address, user name and sign-in.** If you add a Jellyfin server instead, the password is sent once, to the server's `/Users/AuthenticateByName`, and is not kept anywhere. The server hands back an access token, which is sealed with the same keystore key and kept in its place, with the address, the user name and the account's id. Every later request to the server carries that token, in a header or, in the address of each song so the player can open it, as a query parameter. The app also sends the server a name for itself, made up of "Music Box", the phone's model, the app's version and a random id made once on this phone, which is how Jellyfin lists the sign-in on its device page. Forgetting the server ends the sign-in on the server and deletes the token here. The developer runs no server and receives nothing.

**A YouTube Music sign-in**, if you choose to sign in. The sign-in cookie is stored the same way, sealed with the keystore key, and used only to make your own requests to YouTube.

**Downloaded songs.** Songs you download, from YouTube or from your music server, are saved as ordinary music files in Music/Music Box, on the memory card if there is one (on Android 9 and 10, in the app's own storage instead). They stay there if the app is uninstalled, and other apps on the phone can see them. A song downloaded from YouTube carries its title, artist, album and its YouTube address in the file's own tags, which other apps that read the file can see. After a reinstall, the app reads that address back from the files in Music/Music Box, when a folder you chose holds them, to know them as its own downloads again. Music files you put on the phone yourself are left alone. With "Keep server favorites on the phone" switched on, the app also asks your server which songs and albums you starred, and with "Keep server playlists on the phone" it takes every song on your server's playlists; it downloads those the same way, on Wi-Fi, after each library read, and deletes nothing. With "Keep recently played songs" on, a server song you play to the end on Wi-Fi is kept the same way (copied from what the player already holds when it has the whole song), and past the number you chose the least recently played of those are deleted again, never a song kept for any other reason. Each is off unless you turn it on.

**Backups.** Nothing of the app goes into Android's backup or a phone-to-phone transfer (`allowBackup="false"`, and data-extraction rules that leave out everything). Its library, playlists and settings stay on the phone; to move playlists and kept stations to another phone, use **Save a backup** in Settings. The developer holds no backup of any of it.

**Save a backup** (Settings) writes the playlists you made in the app, with each song's title, artist and where it plays from, your collections, with each album's title and artist, and your kept radio stations, to one JSON file you choose through the phone's own file picker, and only when you ask. **Restore from a backup** reads such a file the same way, checks all of it first, and only then replaces those playlists, collections and stations; a wrong file changes nothing.

Uninstalling the app deletes everything in its private storage. There is no cloud copy and no copy held by the developer.

## Permissions, and what each is for

From `app/src/main/AndroidManifest.xml`:

- `INTERNET`: for YouTube Music, radio and your music server.
- `ACCESS_NETWORK_STATE`: the app uses it to know whether a connection is metered before it fetches a song again, and to notice when the network comes back, so a radio station whose stream dropped can carry on.
- `CHANGE_WIFI_MULTICAST_STATE`: for the few seconds the app looks for speakers on your home network under **Play on**, so the Wi-Fi does not drop the speakers' answers.
- `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_MEDIA_PLAYBACK`: so music keeps playing with the screen off.
- `FOREGROUND_SERVICE_DATA_SYNC`: the kind of service the downloader is. It runs only while songs you asked for are arriving, or while a song downloaded as Opus before 2.18.2 is fetched again as AAC, with a notification and a Stop button.
- `WAKE_LOCK`: so playback and downloads are not interrupted.
- `POST_NOTIFICATIONS`: the player and download notifications.
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`: so the system does not stop playback. Asked for only when you tap Background playback in Settings, a row shown only on a phone that has DuraSpeed.
- `READ_MEDIA_AUDIO`, and `READ_EXTERNAL_STORAGE` on Android 12 and older (which is what the Kompakt runs): asked for only when another app hands over a music file by its path rather than sharing it, so the app can play it. A file shared from another app comes with that app's permission to read that one file. You can refuse.

The app's listing also shows `com.wanderwildwood.jimeikin.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` because it reads the APK. AndroidX declares it for its own internal receivers; it is signature-level and namespaced to this app, so nothing else can hold it and it grants no access to anything on the phone.

The manifest also names the FM radio apps that may be on the phone (`com.android.fmradio`, `com.mediatek.fmradio`, `com.caf.fmradio`), so the app can offer to open one; it reads nothing from them. It also names DuraSpeed (`com.mediatek.duraspeed`), the background manager on the Kompakt under MuditaOS, to see whether the phone has it; nothing is read from it or sent to it.

Cleartext http is permitted (network security config), because a music server on a home network is usually served over plain http and many radio stations stream over nothing else. An address you type without a scheme is taken as https; plain http is used only when you type `http://` yourself, and for a server or station that is not on a home network the screen says that what is sent can be read on the way. Anything fetched over http can be read by others on that network.

Nothing a permission grants access to is sent anywhere, except as described in the next section.

## Lock-screen controls (optional)

Lock-screen controls are an accessibility service, off until you turn them on in Android's Accessibility settings. On MuditaOS 1.x the phone's own lock-screen player shows only Mudita's music app, and only an accessibility service may draw above the lock screen, so that is what this has to be. It is limited in its configuration to one package, the system UI (`com.android.systemui`), and draws the app's play, pause, skip and stop buttons at the foot of the lock screen while something plays, standing aside for the PIN field and for anything another app shows over the lock screen. It reads no other app's content, and nothing it sees leaves the phone. Where the phone's own lock screen shows a player for every app (MuditaOS 2.0, KompaktOS and other Androids), these controls never show, and the service is not listed in Accessibility settings unless it is already on.

## Who else receives anything

Yes, where you ask for it. Each service is contacted only when that feature is used and operates under its own terms. No analytics, advertising or crash-reporting service is contacted at any point.

Hosts contacted:

- **YouTube Music**: `youtubei.googleapis.com`, `music.youtube.com`, `www.youtube.com`, Google's image and audio servers such as `i.ytimg.com` and `googlevideo.com`, and `accounts.google.com` when you sign in. Contacted when you search, stream, download, or sign in; once for each song downloaded as Opus before 2.18.2, to fetch it again as AAC, only on a network that is not metered unless you allow mobile data for it in Settings; and, if you turn on "Keep playing similar songs" under YouTube in Settings (off to begin with), to ask what YouTube Music would play next, after a YouTube song or a song downloaded from YouTube. Google is an independent controller for what it then does.
- **Radio Browser** (`de1.api.radio-browser.info`, `de2.api.radio-browser.info`, `all.api.radio-browser.info`): when you browse stations by country, region, language or genre, and when you search. What you typed in the search, or the country, region, language or genre you opened, is sent, and for a US or Canadian postal code the point it stands for, with the app's name and version. Nothing is sent about what you play.
- **A station you add by its address**: when you add it (it is played once, silently, to check it) and whenever you play it. Its audio comes from the broadcaster's own stream server.
- **api.zippopotam.us**: when you type a US ZIP code or a Canadian postal code into the radio search, to turn it into a place. Only what you typed is sent.
- **A speaker on your home network**: only when you open **Play on** for a radio station. The app asks the home network which speakers can play (an SSDP search, which stays on the home network) and reads each answering speaker's description of itself. When you choose one, that speaker is sent the station's stream address and name, and it then fetches the stream from the station itself.
- **Your own music server**: whichever Navidrome or other Subsonic server, or Jellyfin server, you configure, at the address you type, and no other host. Each request carries your sign-in to it: a salted hash of the password for Subsonic (or the password itself for a server that asks for it, as above), the access token for Jellyfin. Jellyfin is sent the password once, when you connect. With a Navidrome or other Subsonic server, your favorite radio stations are kept the same as the server's own radio list: each station's name and stream address go to the server, and the server's stations come back. This happens when the Radio tab opens, after you keep or remove a station, and when you pull the station list down. Folders stay on the phone.
- **MusicBrainz** (`musicbrainz.org`): only if you turn on Settings, "Fill in album details from MusicBrainz" (it is off to begin with), and then only for albums on the phone whose tags have no album artist, year or track numbers. For each such album, once, its title and its artist (or, for an album of many artists, its number of tracks) are sent in a search, and then the identifier of a release that may be it, with the app's name and version; no more than one request a second. Nothing about what you play is sent, and nothing is sent again for that album unless its songs change. What comes back fills the gaps in the app's own library; your files are not changed. Turning the switch off deletes what was found. MusicBrainz is run by the MetaBrainz Foundation, an independent controller under its own policy.

On the phone: with Glance (`com.wanderwildwood.hitome`, the author's lock-screen app) installed, and Settings, "Show what is playing in Glance", turned on (it is off to begin with), the song playing is handed to Glance, and only to Glance, to show on the lock screen, where anyone holding the phone can read it.

The app also asks Home (`com.wanderwildwood.iori`), if it is installed, whether its dark mode is on, and when you open, choose or save a file it asks Cabinet (`com.wanderwildwood.tana`), if that is installed, to show the file picker. Nothing is sent to either.

Other apps can hand Music Box something to play: a music file, a `jimeikin://song` link to a song already in its library, or, in this edition, a YouTube or YouTube Music link or text shared from another app. It plays only what it was handed and sends nothing back.

In About, "feed the llamas" opens a donation page (square.link), wanderthe.dev opens the author's website and the source code link opens this app's page on GitHub, in your browser and only when you press them. The app does not fetch any of these pages and learns nothing about whether you went.

No data is sold, rented, or shared for advertising. There is no profiling, no personalization, and no automated decision-making about you.

## Legal basis (EU / EEA and UK)

Processing on the device is carried out for your own purposes and at your own direction. Where the app contacts an outside service, that request is made at your request and is necessary to provide the feature you asked for (Article 6(1)(b) GDPR); that operator is an independent controller for what it then does, under its own policy.

## Children

The app is suitable for all ages and does not knowingly collect anything from anyone, of any age, because the developer does not collect anything.

<!-- shared-about privacy section -->
## Who we are

Music Box is made by wander wildwood, an independent developer: one person, not a company. wander wildwood is the data controller for anything the app itself handles, and that is very little. What you put in Music Box stays on your phone. The only things that go out are the requests described above: your searches, plays, downloads and sign-in to YouTube Music; the words of a radio search, or the country, region, language or genre you browse, to Radio Browser; a ZIP or postal code to Zippopotam.us; requests to your own music server (Navidrome, Subsonic or Jellyfin), if you add one; and, only if you turn it on, an album's title and artist to MusicBrainz. Nothing is sent to the developer, so the developer holds no data about you.

## How to contact us

Write to email@wanderthe.dev about your data, this policy or anything else. The same address is in the app, under About.

## Your rights

If you are in the EU, the EEA or the UK, the GDPR gives you the right to:

- see the personal data held about you (access)
- have it corrected (rectification) or deleted (erasure)
- limit how it is used (restriction)
- object to its use (objection)
- get a copy to take elsewhere (portability)
- withdraw your consent at any time, where something rests on it
- complain to a data protection supervisory authority, for example the one where you live

Similar laws elsewhere, such as the CCPA in California, give you the right to know, delete and correct, and to opt out of the sale or sharing of your data. Nothing from Music Box is sold or shared.

Since Music Box keeps what it stores only on your phone, you can exercise most of these rights yourself: remove songs, playlists and stations in the app, save your playlists and stations with Save a backup, delete downloaded songs in Music/Music Box (ordinary files that stay after an uninstall), clear the app's data in Android's settings, or uninstall the app, which deletes all of it. For anything you cannot do yourself, write to the address above.

Music Box connects to YouTube Music, Radio Browser, Zippopotam.us and MusicBrainz. They are separate from this app and from its developer, and what they receive is covered by their own privacy policies; ask them about what they hold.
If you point Music Box at a server of your own, what that server keeps is yours to manage.
<!-- /shared-about privacy section -->

## Changes

If a later version changes what the app stores or which hosts it contacts, this policy is updated in the same release and the change is described in the release notes. The source is public, so any claim here can be checked against the code: <https://github.com/wanderwildwood/jimeikin>. GitHub reports its license as GPL-3.0.
