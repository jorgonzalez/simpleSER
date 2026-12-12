# simpleSER

Una pequeña app de Android para la Cadena SER: el directo y unos cuantos podcasts, nada
más. Sin cuentas, sin seguimiento y sin anuncios propios (el audio mantiene los anuncios de
la SER, tal cual).

**No oficial:** simpleSER no está hecha por la Cadena SER ni por PRISA, ni tiene relación
con ellas ni su respaldo. El audio, los feeds de los podcasts y la marca SER son suyos; la
app solo reproduce lo que publican.

<p>
  <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/1-main-0.4.0.png" alt="Pantalla principal: directo, programas y un episodio sonando" width="270">
  <img src="fastlane/metadata/android/es-ES/images/phoneScreenshots/2-settings-0.4.0.png" alt="Ajustes: programas, qué suena después, cuánto se guardan las descargas, carpeta de descargas, Acerca de" width="270">
</p>

## Descarga

**[simpleSER-0.4.0.apk](https://github.com/jorgonzalez/simpleSER/raw/main/releases/simpleSER-0.4.0.apk)**
(Android 8.0 o posterior). Qué trae cada versión: [CHANGELOG.md](CHANGELOG.md). Todas las
versiones están en [releases/](releases/).

SHA-256 de simpleSER-0.4.0.apk: `efd9e46cd0bce02ace3a3bf157c38af4b514ecf4cecc0f0e174137b8256ecee2`

## Instalación

1. Descarga el APK de arriba en el móvil (o cópialo allí).
2. Ábrelo. Android pide permiso para instalar apps de ese origen (el navegador o el gestor
   de archivos): permítelo, vuelve atrás y toca **Instalar**.
3. Abre **simpleSER** desde el cajón de aplicaciones.

**Si tienes simpleSER 0.4.0 o anterior**, desinstálala antes de instalar una versión más
nueva: desde entonces el APK va firmado con otra clave y Android no deja actualizar encima.
Se pierden las posiciones, las descargas y los ajustes; solo hay que hacerlo una vez.

Para actualizar, instala el APK nuevo de la misma forma: se conservan las posiciones, las
descargas y los ajustes.

## Qué hace

- **En directo**: un toque y suena la emisión en directo de la Cadena SER.
- **Podcasts**: Hoy por Hoy, La Ventana, Hora 25, Las noticias de la SER (los 5 últimos
  boletines horarios), Todo Concostrina (los dos programas de Nieves Concostrina juntos),
  Acontece que no es poco, Cualquier tiempo pasado fue anterior, Sastre y Maldonado, Sofá
  Sonoro y A las bravas, de sus feeds RSS públicos. "Solo programas completos" oculta las
  secciones cortas y deja los programas u horas enteros. Los títulos que empiezan por el
  nombre del programa y una "|" se muestran sin ellos, porque el nombre ya aparece.
- **Ajustes** (la rueda de la barra superior):
  - **Programas** (desplegable): marca qué programas mostrar. Además de los de arriba, el
    catálogo tiene El Larguero, A vivir que son dos días, Carrusel Deportivo, El Faro, Nadie
    Sabe Nada, Punto de fuga, La Hora Extra, Hoy por Hoy Madrid y Matinal SER (desactivados
    de entrada);
  - **Al terminar un episodio**: parar (por defecto), o seguir con el mismo programa, con el
    siguiente más antiguo o el siguiente más reciente, saltando los ya escuchados (salvo si
    el que empiezas también estaba escuchado: entonces lo vuelves a escuchar y no se salta
    ninguno), con una pausa de 2 segundos entre ambos;
  - **Eliminar descargas después de**: 1, 3, 5 (por defecto), 7, 14 o 30 días;
  - **Abrir carpeta de descargas**: abre los episodios descargados en la app Archivos de
    Android, donde la app aparece como una ubicación "simpleSER" (los archivos llevan el
    nombre del episodio), para reproducirlos con otra app, compartirlos o eliminarlos.
- **Descargas**: la flecha de un episodio lo descarga para escucharlo sin conexión (Android
  muestra el progreso en una notificación); los episodios descargados suenan desde el
  móvil. Toca la marca amarilla para eliminar uno. Se eliminan en segundo plano cuando
  pasan los días elegidos, esté la app abierta o no. Sin descargas no se guarda nada: los
  episodios se reproducen en streaming.
- Las listas se actualizan cada vez que se abre la app, si hay internet. La última lista de
  cada programa se guarda en el móvil, así que sin internet la app la sigue mostrando (con
  tus descargas) y avisa de que no ha podido actualizar.
- **Compartir enlace**: mantén pulsado un episodio para compartir su título y el enlace
  directo a su MP3 (por Signal, correo…); el enlace se reproduce en cualquier navegador.
- Recuerda dónde dejaste cada episodio y marca los terminados. Mantén pulsado un episodio (o
  toca su marca) para marcarlo como escuchado o no escuchado; uno marcado como no escuchado
  empieza desde el principio y "Al terminar un episodio" ya no lo salta.
- Los títulos largos se desplazan para poder leerlos.
- Botón de velocidad para los podcasts: x1, x1,25, x1,50, x2. Los botones de atrás y adelante
  saltan 15 segundos.
- Ordena los programas a tu gusto (el botón de flechas de la barra superior).
- Reproducción en segundo plano con notificación, pantalla de bloqueo y controles de
  auriculares.
- La parte de abajo de la pantalla muestra la versión, el número de build y el commit.
  "Acerca de", al final de Ajustes, muestra también la licencia y enlaza a este código
  fuente.

## Compilar

Para desarrolladores. Requisitos: Android Studio (trae el SDK de Android, `adb` y un JDK 17
o 21); `./gradlew` encuentra solo el JDK de Android Studio.

```sh
./gradlew :app:testDebugUnitTest     # tests unitarios
./gradlew :app:assembleDebug         # app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk   # móvil con depuración USB activada
./gradlew :app:assembleRelease       # app/build/outputs/apk/release/, reducido con R8
```

La versión de publicación se firma con la clave de `signing/` (`keystore.properties` y el
`.jks`), que no está en el repositorio. Sin ella el APK de publicación sale sin firmar, que es
lo que usa F-Droid, porque firma con su propia clave.

La ficha de la tienda (título, descripciones, novedades, capturas) está en
`fastlane/metadata/android/es-ES/`, en español, con la estructura que lee F-Droid.

La versión y el número de build se fijan a mano en `app/build.gradle.kts` (`versionName`, y
`versionCode` = mayor × 10000 + menor × 100 + parche); el id del commit sale de git. Para
añadir un programa al catálogo, edita `app/src/main/java/com/simpleser/app/Shows.kt` (el id
es el slug de `https://fapi-top.prisasd.com/podcast/playser/<id>/itunestfp/podcast.xml`).

## Licencia

GPL-3.0, ver [LICENSE](LICENSE).
