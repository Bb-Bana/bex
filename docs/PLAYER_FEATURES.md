# Bex Player Feature Update

## Synchronized lyrics
Bex looks up timed LRC lyrics through LRCLIB using the current track title, artist metadata when available, and duration. The active lyric line follows playback position and is shown in the audio player and lyrics sheet. Network access is required; availability and matching depend on LRCLIB's catalogue.

## Headphone-aware equalizer
Bex monitors Android audio output device changes. When wired or supported Bluetooth/USB headphones are connected, it applies a neutral studio EQ profile. When headphones disconnect, it restores the EQ settings that were active before the automatic profile was applied. The profile uses Android's audio effects and depends on device/effect support.

## Track fade transitions
The player has an optional transition fade. When enabled, the current queued track fades down near its end and the next track fades in. This is a fade-out/fade-in transition, not simultaneous overlapping playback; actual overlapping crossfade requires two synchronized playback pipelines and is not claimed here.

## M3U playlists
The player can import .m3u/.m3u8 text playlists through Android's document picker and load valid entries into the playback queue. It can export the current queue as an extended M3U file with titles and media URIs.

## Music source policy
YouTube Music opens the official app or web player. YouTube, CeeNaija, Audius, Bandcamp and SoundCloud open their official search destinations. Spotify remains omitted. Bex only downloads direct media files exposed for download by their source; it does not rip protected streams or bypass DRM.

## Automated verification
The Android build workflow runs JVM tests for synchronized LRC parsing and M3U import/export, builds the debug APK, and launches the app in an Android emulator through an instrumentation smoke test. A successful CI run verifies those automated checks; headphone behavior and playback quality still require physical-device listening tests.
