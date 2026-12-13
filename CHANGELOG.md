# Novedades

Las versiones son `mayor.menor.parche`, fijadas en `app/build.gradle.kts` (`versionName`).
El número de build (el `versionCode` de Android) se fija con ella: mayor × 10000 +
menor × 100 + parche (0.3.0 es 300); hasta la 0.2.1 era el número de commits de git. Cada
build guarda el id de su commit; versión, build y commit aparecen abajo en la pantalla
principal.

## Sin publicar

## 0.5.0 - 2026-12-13

- El APK pesa unos 2 MB en vez de 19: ahora es una versión de publicación que deja fuera
  el código que la app no usa. Va firmado con una clave nueva de simpleSER, así que quien
  tenga la 0.4.0 o una anterior debe desinstalarla una vez antes de instalar esta (se
  pierden las posiciones, las descargas y los ajustes).

## 0.4.0 - 2026-12-06

- "Abrir carpeta de descargas", en los ajustes, abre los episodios descargados en la app
  Archivos de Android, donde simpleSER aparece ahora como una ubicación; los archivos
  muestran el título del episodio.
- "Compartir enlace", en el menú de pulsación larga de un episodio, comparte su título y el
  enlace directo a su MP3, para enviarlo por Signal o cualquier otra app.
- Mantén pulsado un episodio (o toca su marca) para marcarlo como escuchado o no escuchado.
  Uno marcado como no escuchado empieza desde el principio y suena de nuevo cuando acaba el
  anterior.
- Al volver a escuchar un episodio terminado con "Al terminar un episodio" activado, los
  siguientes episodios también suenan, aunque ya estuvieran terminados. Hasta ahora la
  reproducción se paraba tras ese episodio.

## 0.3.0 - 2026-12-05

- Cuando el siguiente episodio empieza solo ("Al terminar un episodio"), hay una pausa de 2
  segundos entre los dos.
- El botón de adelantar salta 15 segundos, como el de retroceder, en vez de 30.
- Los títulos de episodio que empiezan por el nombre del programa y una "|" se muestran sin
  ellos, en la lista y en el reproductor, porque el nombre del programa ya aparece
  ("Nadie Sabe Nada | 14x13 | …" se ve como "14x13 | …").
- Un programa añadido a la app (como Acontece que no es poco) ya no desaparece de la lista
  en el segundo arranque, para quien ya había elegido sus programas.
- Programas nuevos, visibles de entrada: Sofá Sonoro y A las bravas.
- El número de build se fija ahora con la versión (0.3.0 es el build 300) en vez de contar
  los commits de git, como necesita F-Droid.
- La ficha de la tienda (título, descripciones, novedades, capturas) está en
  `fastlane/metadata/android/`, en inglés y en español, para F-Droid.
- "Acerca de" y el principio del README dicen que simpleSER es una app no oficial, sin
  relación con la Cadena SER ni con PRISA.

## 0.2.1 - 2026-12-04

- Ajustes termina con una sección "Acerca de", con la misma disposición que en yolibro y
  yoreader: versión, build, commit y "Licencia GPL-3.0", y "Código fuente en GitHub", un
  enlace al código fuente.

## 0.2.0 - 2026-12-04

- La app se llama ahora simpleSER.
- Seguir con el mismo programa: en Ajustes, "Al terminar un episodio" puede parar (como
  antes) o seguir con el siguiente episodio más antiguo o más reciente del mismo programa,
  saltando los terminados y retomando cada uno donde se dejó.
- Añadido "Acontece que no es poco" a los programas. Los programas que vienen activados de
  entrada en una versión nueva se activan también para ti, sin cambiar el resto de tu
  elección.
- Las descargas también se pueden guardar 30 días.
- Corregido: las descargas ya no se eliminan al abrir la app. Se guardan los días elegidos
  en Ajustes y luego se eliminan en segundo plano.
- Corregido: una descarga eliminada en segundo plano con la app abierta seguía apareciendo
  como descargada (y contando en Ajustes) hasta volver a abrir la app.
- Corregido: los títulos largos de los episodios se cortaban. Ahora caben en una línea que
  se desplaza sin parar, en las listas y en el reproductor de abajo.
- Corregido: la lista de programas de Ajustes empujaba las demás opciones muy abajo. Ahora
  es un desplegable, cerrado hasta que se toca, que dice cuántos programas hay elegidos.
- Corregido: las opciones de Ajustes quedaban desiguales a la izquierda; ahora están
  centradas.
- "Borrar" es ahora "Eliminar" en la app ("Eliminar descargas después de", "¿Eliminar la
  descarga?").
- Las velocidades de reproducción son x1, x1,25, x1,50 y x2; x2,25 y x2,50 desaparecen (una
  guardada pasa a x2).

## 0.1.0 - 2026-12-03

- Directo de la Cadena SER y podcasts de sus feeds públicos, con "Solo programas
  completos" para quedarse con los programas y horas enteros.
- Ajustes: elegir los programas que se muestran de un catálogo de programas de la SER.
- Descarga de episodios para escucharlos sin conexión; las descargas se eliminan tras 1, 3,
  5, 7 o 14 días.
- Las listas se actualizan cada vez que se abre la app con internet, y se guarda la última
  lista de cada programa para usarla sin conexión.
- Recuerda dónde dejaste cada episodio, marca los terminados, botón de velocidad,
  programas ordenables, reproducción en segundo plano con controles en la pantalla de
  bloqueo y en los auriculares.
