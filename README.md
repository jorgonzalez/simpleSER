# simpleSER

A small Android app for Cadena SER: the live stream and a few podcasts, nothing else. No
accounts, no tracking, and no ads of its own (the audio keeps SER's ads, untouched).

**Unofficial:** simpleSER is not made by, affiliated with or endorsed by Cadena SER or
PRISA. The audio, the podcast feeds and the SER name belong to them; the app only plays
what they publish.

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1-main-0.3.0.png" alt="Main screen: live card, programmes, an episode playing" width="270">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2-settings-0.3.0.png" alt="Ajustes: programmes, what to play next, how long to keep downloads, downloads folder, Acerca de" width="270">
</p>

## Download

**[simpleSER-0.4.0.apk](https://github.com/jorgonzalez/simpleSER/raw/main/releases/simpleSER-0.4.0.apk)**
(Android 8.0 or newer). What's in each version: [CHANGELOG.md](CHANGELOG.md). All versions are
in [releases/](releases/).

SHA-256 of simpleSER-0.4.0.apk: `7ec40bf5054d777196cd0a06b41e7686312c7038829c7f50017d70342f98b180`

## Install

1. Download the APK above on the phone (or copy it there).
2. Open it. Android asks to allow installing apps from that source (the browser or file
   manager): allow it, go back and tap **Install**.
3. Open **simpleSER** from the app drawer.

To update, install the newer APK the same way: your positions, downloads and settings are kept.

## What it does

- **En directo**: one tap plays the Cadena SER live stream.
- **Podcasts**: Hoy por Hoy, La Ventana, Hora 25, Las noticias de la SER (the last 5 hourly
  bulletins), Todo Concostrina (both of Nieves Concostrina's programmes together), Acontece
  que no es poco, Cualquier tiempo pasado fue anterior, Sastre y Maldonado, Sofá Sonoro and
  A las bravas, from their public RSS feeds. "Solo programas completos" hides the short
  sections and keeps whole programmes or hours. Titles that start with the programme's name
  and a "|" are shown without them, since the name is already there.
- **Ajustes** (the gear in the top bar):
  - **Programas** (a drop-down): tick which programmes to show. Besides the ones above, the
    catalog has El Larguero, A vivir que son dos días, Carrusel Deportivo, El Faro, Nadie Sabe Nada, Punto de fuga,
    La Hora Extra, Hoy por Hoy Madrid and Matinal SER (off by default);
  - **Al terminar un episodio**: stop (default), or go on with the same programme, to the
    next older or the next newer episode, skipping the ones already heard (unless the one
    you start was heard too: then you are listening again and none are skipped), with a
    2-second pause in between;
  - **Eliminar descargas después de**: 1, 3, 5 (default), 7, 14 or 30 days;
  - **Abrir carpeta de descargas**: opens the downloaded episodes in Android's Files app,
    where the app appears as a "simpleSER" location (files named after the episode), to
    play them with another app, share or delete them.
- **Downloads**: the arrow on an episode downloads it for offline listening (Android shows the
  progress in a notification); downloaded episodes play from the phone. Tap the yellow mark
  to delete one. They are deleted in the background once the chosen days have passed,
  whether the app is open or not. Without downloads nothing is stored: episodes stream.
- The lists update every time the app is opened, if there is internet. The last list of each
  programme is kept on the phone, so without internet the app still shows it (with your
  downloads) and says it couldn't update.
- **Compartir enlace**: long-press an episode to share its title and the direct link to its
  MP3 (with Signal, email…); the link plays in any browser.
- Remembers where you left each episode and marks finished ones. Long-press an episode (or
  tap its check mark) to mark it as heard or not heard; one marked not heard starts from the
  beginning and is no longer skipped by "Al terminar un episodio".
- Long titles scroll so they can be read.
- Playback speed button for podcasts: x1, x1,25, x1,50, x2. Back and forward buttons skip
  15 seconds.
- Sort the programmes as you like (the arrows button in the top bar).
- Background playback with notification, lock screen and headset controls.
- The bottom of the screen shows the version, build number and commit. "Acerca de", at the
  end of Ajustes, also shows the licence and links to this source code.

## Build

For developers. Requirements: Android Studio (it brings the Android SDK, `adb` and a JDK 17
or 21); `./gradlew` finds Android Studio's JDK by itself.

```sh
./gradlew :app:testDebugUnitTest     # unit tests
./gradlew :app:assembleDebug         # app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk   # phone with USB debugging on
```

The app's store listing (title, descriptions, changelogs, screenshots) is in
`fastlane/metadata/android/`, in English and Spanish, in the layout F-Droid reads.

The version and build number are set by hand in `app/build.gradle.kts` (`versionName`, and
`versionCode` = major × 10000 + minor × 100 + patch); the commit id comes from git. To add
a programme to the catalog, edit `app/src/main/java/com/simpleser/app/Shows.kt` (the id is
the slug in `https://fapi-top.prisasd.com/podcast/playser/<id>/itunestfp/podcast.xml`).

## License

GPL-3.0, see [LICENSE](LICENSE).
