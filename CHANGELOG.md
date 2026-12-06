# Changelog

Versions are `major.minor.patch`, set in `app/build.gradle.kts` (`versionName`). The
build number (Android `versionCode`) is set with it: major × 10000 + minor × 100 + patch
(0.3.0 is 300); until 0.2.1 it was the number of git commits. Every build records its
commit id; version, build and commit show at the bottom of the main screen.

## Unreleased

## 0.4.0 - 2026-12-06

- "Abrir carpeta de descargas" in the settings opens the downloaded episodes in Android's
  Files app, where simpleSER now appears as a location; files show the episode's title.
- "Compartir enlace" in the long-press menu of an episode shares its title and the direct
  link to its MP3, to send it with Signal or any other app.
- Long-press an episode (or tap its check mark) to mark it as heard or not heard. One
  marked not heard starts from the beginning and plays again when the previous one ends.
- Listening again to a finished episode with "Al terminar un episodio" on, the next
  episodes play too, even if they were finished before. Until now playback stopped after
  that one episode.

## 0.3.0 - 2026-12-05

- When the next episode starts by itself ("Al terminar un episodio"), there is a 2-second
  pause between the two.
- The forward button skips 15 seconds, like the back button, instead of 30.
- Episode titles that start with the programme's name and a "|" are shown without them, in
  the list and the player, since the programme's name is already there
  ("Nadie Sabe Nada | 14x13 | …" shows as "14x13 | …").
- A programme added to the app (like Acontece que no es poco) no longer disappears from the
  list at the second start, for users who had already picked their programmes.
- New programmes, shown by default: Sofá Sonoro and A las bravas.
- The build number is now set with the version (0.3.0 is build 300) instead of counting git
  commits, as F-Droid needs.
- The store listing (title, descriptions, changelogs, screenshots) is in
  `fastlane/metadata/android/`, in English and Spanish, for F-Droid.
- "Acerca de" and the top of the README say that simpleSER is an unofficial app, not
  related to Cadena SER or PRISA.

## 0.2.1 - 2026-12-04

- Ajustes ends with an "Acerca de" section, laid out as in yolibro and yoreader: version,
  build, commit and "Licencia GPL-3.0", and "Código fuente en GitHub", a link to the
  source code.

## 0.2.0 - 2026-12-04

- The app is now called simpleSER.
- Keep playing the same programme: in Ajustes, "Al terminar un episodio" can stop (as
  before), or go on to the next older or next newer episode of the same programme,
  skipping finished ones and resuming where each was left.
- Added "Acontece que no es poco" to the programmes. Programmes that are on by default
  in a new version are turned on for you too, without changing your other picks.
- Downloads can also be kept for 30 days.
- Fixed: downloads are no longer deleted when the app opens. They are kept for the
  days chosen in Ajustes and then deleted in the background.
- Fixed: a download deleted in the background while the app was open still showed as
  downloaded (and counted in Ajustes) until the app was reopened.
- Fixed: long episode titles were cut off. They now fit on one line that scrolls
  continuously, in the lists and in the player at the bottom.
- Fixed: the programme list in Ajustes pushed the other options far down. It is now a
  drop-down, closed until tapped, that says how many programmes are picked.
- Fixed: the options in Ajustes sat unevenly on the left; they are now centred.
- "Borrar" is now "Eliminar" in the app ("Eliminar descargas después de", "¿Eliminar
  la descarga?").
- Playback speeds are x1, x1,25, x1,50 and x2; x2,25 and x2,50 are gone (a saved one
  becomes x2).

## 0.1.0 - 2026-12-03

- Cadena SER live stream and podcasts from their public feeds, with "Solo programas
  completos" to keep whole programmes and hours.
- Ajustes: pick the programmes to show from a catalog of SER shows.
- Download episodes for offline listening; downloads are deleted after 1, 3, 5, 7 or
  14 days.
- The lists update each time the app opens with internet, and the last list of each
  programme is kept for offline use.
- Remembers where you left each episode, marks finished ones, playback speed button,
  sortable shows, background playback with lock screen and headset controls.
