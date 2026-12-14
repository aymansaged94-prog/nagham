# Nova

An Android music player. It reads the audio files already on the phone and plays them
with a dark, cover-art-first interface: a violet-to-magenta glow, a display serif for
the headlines, glass cards and thin light edges.

The app was called Nagham until this build. Only the name changed: the package id is
still `com.saged.nagham` and the signing key is the same, so this build installs over
the old one instead of sitting beside it as a second app.

This is build 0.5.x. Each push to `main` builds the app on GitHub Actions and attaches
the signed APK to a release, so the phone can download it from a link.

## What works in this version

- A splash: the Nova mark on the glow, fading into Home in about 600 ms.
- Home as the boards lay it out: the time-of-day greeting in the display serif, the
  listener's name under it, a settings glyph, circular portraits of the artists this
  phone plays most, a carousel of album cards with a play button on the album that is
  playing, and a two-column grid of cards holding real content (recently played,
  favourites, an album, a folder).
- A five-tab bottom bar: Home, Search, Library, Profile, Settings, with a small dot
  under the active tab. Nothing in it is a dead end.
- Now Playing: full-bleed artwork under a gradient, the title in the serif, a real
  draggable seek bar with elapsed on the left and -m:ss on the right, the transport
  row, and further down the artist's top songs, similar songs (last row highlighted
  with a round play button) and a row of playlist covers. A chevron collapses the
  player with the shared-element cover animation, and the ⋮ menu holds the equaliser,
  the sleep timer, the queue and sharing.
- Lyrics: full screen over the glow, the line being sung bright and bold with the rest
  dimmed and smaller, auto-scrolling with playback, the mini player pinned at the
  bottom. Sources, in order: a lyrics frame inside the file (ID3 USLT for MP3, a
  LYRICS tag for FLAC), then a `.lrc` or `.txt` beside the audio file with the same
  name (LRC timestamps are parsed and highlighted), otherwise "No lyrics for this song".
- The equaliser: five bands (or however many the phone reports) on Android's own audio
  effects, attached to the player's audio session, with presets (Flat, Bass, Vocal,
  Rock, Jazz, Classical), an on/off switch and bass boost when the device has it.
  Levels, preset and switch are kept in DataStore, and the effects are released when
  playback stops or the service ends. Devices without the effect, or without an audio
  session yet, get a plain sentence instead of a crash.
- A 4x2 home-screen widget (Glance) with the cover, title, artist and play/pause, next
  and previous buttons. It reads what the service writes to disk and its buttons reach
  the service through pending intents, so it keeps working with the app swiped away.
- Genre browsing: genres come from MediaStore's genre tables, a Genres tab in the
  Library lists them with counts, each opens its songs, and a file with no genre tag
  lands under "Unknown genre". A phone that exposes no genres simply shows nothing
  there.
- Profile: the badge, handle, library counts, a customer id generated once on this
  phone, and account rows that say plainly they are not available yet.
- Playback settings: autoplay (keeps going with similar songs when the queue ends) and
  hide unplayable songs are real; the volume level (Loud / Normal / Quiet) scales the
  player itself. Offline mode, gapless and audio normalisation say what they would
  need instead of pretending to work. Every preference is in DataStore and applied at
  startup.
- Scans the device library through MediaStore, with album artist where the phone
  exposes it, and hides duplicate copies of the same song by default.
- Library with Songs (name / recently added / longest, A-Z strip), Albums, Artists,
  Genres and a folder browser built from file paths.
- Search, favourites, one playlist, recently played, a queue screen with shuffle, and
  a sleep timer.
- Playback through Media3/ExoPlayer in a foreground service: media session,
  notification with a monochrome note icon, lock screen and Bluetooth controls, audio
  focus handling, pause on headphone unplug.
- Dark theme, one accent, Arabic and English text both render correctly, RTL included.

## Not in this build yet

- Android Auto, cloud backup, and any kind of account (password, email, social login).
- Audio normalisation: there is no loudness stage in the player, so the switch is
  shown disabled rather than lying.
- Offline mode and gapless: the app only plays local files and ExoPlayer is already
  gapless, so both switches are disabled with the reason written under them.
- A bundled display serif. The boards ask for a Playfair/EB Garamond style; dropping
  `displayserif` as `res/font/display_serif.ttf` switches every headline to it, and
  until then the platform serif (Noto Serif on most phones) is used.
- Real-device checks: the equaliser, the widget and the notification icon compile and
  are wired, but they have not been tried on a physical phone yet.

## Project layout

```
app/src/main/java/com/saged/nagham/
  MainActivity.kt          splash, permissions, then the app
  NaghamApplication.kt     owns the PlayerManager and the EqualizerController
  data/Song.kt             one audio file, plus genres and album artist
  data/MusicRepository.kt  MediaStore query, genre tables, unplayable filter
  data/LibraryStore.kt     favourites, playlist, recently played
  data/PreferencesStore.kt playback preferences and the customer id
  data/EqualizerStore.kt   the equaliser as the user left it
  data/NowPlayingStore.kt  what the widget draws, written by the service
  data/Lyrics.kt           the lyric model and the LRC parser
  data/LyricsRepository.kt embedded tag, then a .lrc/.txt beside the file
  data/Similar.kt          same artist, same album, shared genre
  playback/PlaybackService.kt  foreground service, media session, widget state
  playback/PlayerManager.kt    the app's handle on playback and the queue
  playback/EqualizerController.kt  the audio effects and their state
  widget/                  the Glance widget, its receiver and its commands
  ui/MainViewModel.kt      library, recents, queue, lyrics and settings state
  ui/NaghamApp.kt          navigation, five-tab bar, mini player, artwork morph
  ui/screens/              Splash, Home, Library, Search, Player, Lyrics, Queue,
                           Genres, Equaliser, Profile, Settings, Playback
  ui/components/           glass, board pieces, drawn glyphs, album art, rows
  ui/theme/                colours, type, the display serif lookup
```

## Build it yourself

```bash
gradle :app:assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`. You can also open the
folder in Android Studio and press Run.
