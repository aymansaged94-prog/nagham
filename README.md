# Nagham

An Android music player. It reads the audio files already on the phone and plays them
with a dark, cover-art-first interface.

This is build 0.4.x. Each push to `main` builds the app on GitHub
Actions and attaches a debug APK to a release, so the phone can download it from a link.

## What works in this version

- A Home screen built around your own listening: a profile header, a RECENT wall of
  cover cards, and a SPACE view with the now-playing pill, recently played rows and
  your favourites. Liquid glass surfaces (translucent cards and pills, hairline light
  borders, a blurred body on Android 12 and newer) over a violet-to-rose glow.
- Recently played, saved on the device: every track that starts is remembered with its
  time, newest first, at most 50, and shown as "8 min ago" style rows.
- A queue screen: the running order, the playing item marked, tap to jump, and a
  shuffle toggle.
- Scans the device library through MediaStore, so every song, album and artist the phone
  knows about shows up on first launch. No folder picking.
- Asks for `READ_MEDIA_AUDIO` on Android 13+, `READ_EXTERNAL_STORAGE` below that, and
  `POST_NOTIFICATIONS` so playback controls can appear in the notification shade.
- Library with Songs, Albums, Artists and a folder browser built from file paths.
- Sort by name, date added or duration, with an A-Z strip for long lists.
- Duplicate copies of the same song are hidden by default (Settings has the switch),
  matched on title, artist and rounded duration, keeping the copy under Music/.
- Now Playing with artwork, seek bar, play/pause, next/previous, shuffle and repeat.
- Search across song titles, artists and albums.
- Playback through Media3/ExoPlayer in a foreground service, with a media session, a
  notification with controls, lock screen and Bluetooth controls, audio-focus handling
  (pauses for calls) and pause on headphone unplug.
- Favourites and a personal playlist, saved on the device with DataStore.
- Sleep timer with presets and a countdown.
- One shared artwork cache: single in-flight load per cover, memory cache sized in
  bytes, decoded at the size each row needs, and paused while a list is flung.
- One glass bottom bar with five items (Home, Library, Playing, History, Profile), an
  animated selection pill, slide and fade navigation, a mini player that slides up, and
  cover art that morphs from a card into the player. All of it runs at zero length when
  the phone asks for reduced motion.
- Dark theme, one accent colour, Arabic and English text both render correctly.

## Not in this version yet

- Lyrics, genre browsing, equaliser, widgets, Android Auto.
- Playback is confirmed working on the phone it was built for, but notification
  controls, Bluetooth and headphone-unplug behaviour are still unverified there.

## Project layout

```
app/src/main/java/com/saged/nagham/
  MainActivity.kt          permissions, then the app
  NaghamApplication.kt     owns the PlayerManager
  data/Song.kt             one audio file, plus the recently played entry
  data/MusicRepository.kt  MediaStore query
  data/LibraryStore.kt     favourites, playlist, recently played in DataStore
  playback/PlaybackService.kt  foreground service + media session
  playback/PlayerManager.kt    the app's handle on playback and the queue
  ui/MainViewModel.kt      library, recents and queue state for the screens
  ui/NaghamApp.kt          navigation, bottom bar, mini player, artwork morph
  ui/screens/              Home, Library, Search, Liked, History, Queue, Player, Settings
  ui/theme/                colours and type
  ui/components/           shared pieces (album art, song row, glass surfaces)
```

## Build it yourself

```bash
gradle :app:assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`. You can also open the
folder in Android Studio and press Run.
