# simpleSER

A small Android app for Cadena SER: the live stream and a few podcasts, nothing else.

- **En directo**: one tap plays the Cadena SER live stream (Triton Digital MP3).
- **Podcasts**: Hoy por Hoy, La Ventana, Hora 25, Las noticias de la SER (hourly bulletins),
  Todo Concostrina (both of Nieves Concostrina's programmes together), Acontece que no es poco,
  Cualquier tiempo pasado fue anterior and Sastre y Maldonado, from their public RSS feeds.
  "Solo programas completos" hides the short sections and keeps whole programmes / hours.
- **Ajustes** (the gear in the top bar): tick which programmes to show. Besides the ones above,
  the catalog has El Larguero, A vivir que son dos días, Carrusel Deportivo, El Faro,
  Nadie Sabe Nada, Punto de fuga, La Hora Extra, Hoy por Hoy Madrid and Matinal SER (off by default).
- The lists update every time the app is opened, if there is internet. The last list of each
  programme is saved on the phone (a few dozen KB each), so without internet the app still
  shows it, with your downloaded episodes, and says it couldn't update.
- Remembers where you left each episode; marks finished ones.
- **Al terminar un episodio** (Ajustes): stop (default), or go on with the same programme,
  to the next older or the next newer episode, skipping the ones already heard.
- **Downloads**: the arrow on an episode downloads it for offline listening (Android shows the
  progress in a notification). Downloaded episodes play from the phone. Tap the done mark to
  delete one. Downloads are kept 1, 3, 5 (default), 7 or 14 days after they finish
  (Ajustes) and then deleted in the background, whether the app is open or not. Without downloads, nothing is
  stored: episodes stream.
- Playback speed button for podcasts: x1, x1,25, x1,50, x2, x2,25, x2,50.
- Sort the shows as you like (the arrows button in the top bar). News shows only the last 5 bulletins.
- The bottom of the screen always shows the version, build number (git commit count) and commit.
- Background playback with notification, lock screen and headset controls (Media3).

To add a programme to the catalog, edit `app/src/main/java/com/simpleser/app/Shows.kt`
(the id is the slug in `https://fapi-top.prisasd.com/podcast/playser/<id>/itunestfp/podcast.xml`).

## Install

There is no store release; you build the APK yourself and install it over USB.

1. Requirements: Android Studio (it brings the Android SDK, `adb` and a JDK 17/21) and an
   Android phone with Android 8.0 or later.
2. On the phone: Settings → About phone → tap "Build number" 7 times to enable developer
   options, then Settings → System → Developer options → turn on **USB debugging**.
3. Connect the phone by USB and accept the "Allow USB debugging?" prompt.
4. In this folder, build and install:

   ```sh
   ./gradlew assembleDebug
   ~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

   With more than one device connected, add `-s <serial>` after `adb` (see `adb devices`).
5. Open **simpleSER** from the app drawer. Updating is the same command; your positions and
   settings are kept.

## Build

```sh
./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Not affiliated with Cadena SER or PRISA. Audio and feeds belong to them.

What's in each version: [CHANGELOG.md](CHANGELOG.md).

## License

GPL-3.0, see [LICENSE](LICENSE).
