# simpleSer

A small Android app for Cadena SER: the live stream and a few podcasts, nothing else.

- **En directo**: one tap plays the Cadena SER live stream (Triton Digital MP3).
- **Podcasts**: Hoy por Hoy, La Ventana, Hora 25, Las noticias de la SER (hourly bulletins),
  Todo Concostrina, Cualquier tiempo pasado fue anterior and Sastre y Maldonado, from their public RSS feeds.
  "Solo programas completos" hides the short sections and keeps whole programmes / hours.
- Remembers where you left each episode; marks finished ones.
- Playback speed button for podcasts: x1, x1,25, x1,50, x2, x2,25, x2,50.
- Sort the shows as you like (the arrows button in the top bar). News shows only the last 5 bulletins.
- The bottom of the list shows the version, build number (git commit count) and commit.
- Background playback with notification, lock screen and headset controls (Media3).

To change the shows, edit `app/src/main/java/com/simpleser/app/Shows.kt`
(the id is the slug in `https://fapi-top.prisasd.com/podcast/playser/<id>/itunestfp/podcast.xml`).

## Build

```sh
./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Not affiliated with Cadena SER or PRISA. Audio and feeds belong to them.
