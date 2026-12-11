# Nagham

An Android music player. It reads the audio files already on the phone and plays them
with a dark, cover-art-first interface.

This is build 0.4.x. Each push to `main` builds the app on GitHub
Actions and attaches a debug APK to a release, so the phone can download it from a link.

## What works in this version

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
- Mini player above the bottom bar, dark theme, one accent colour, Arabic and English
  text both render correctly.

## Not in this version yet

- Lyrics, genre browsing, equaliser, widgets, Android Auto, a queue screen.
- Playback is confirmed working on the phone it was built for, but notification
  controls, Bluetooth and headphone-unplug behaviour are still unverified there.

## Project layout

```
app/src/main/java/com/saged/nagham/
  MainActivity.kt          permissions, then the app
  NaghamApplication.kt     owns the PlayerManager
  data/Song.kt             one audio file
  data/MusicRepository.kt  MediaStore query
  data/LibraryStore.kt     favourites + playlist in DataStore
  playback/PlaybackService.kt  foreground service + media session
  playback/PlayerManager.kt    the app's handle on playback
  ui/MainViewModel.kt      library state for the screens
  ui/NaghamApp.kt          navigation, bottom bar, mini player
  ui/screens/              Library, Search, Liked, Settings, Now Playing
  ui/theme/                colours and type
  ui/components/           shared pieces (album art, song row, tabs)
```

## Build it yourself

```bash
gradle :app:assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`. You can also open the
folder in Android Studio and press Run.
