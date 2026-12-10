<p align="center"><img src="docs/logos/logo-b-horizontal-fondo-oscuro.png" alt="JustAnotherPlayer" width="560"></p>

# JustAnotherPlayer

[English](README.md) · **Español**

**El reproductor de video para Android TV con panel de sonido propio: potenciador, balance por Bluetooth, voces, graves, agudos, eco, sincronía de audio y elección entre Dolby Vision y HDR10.**

Basado en [Just (Video) Player](https://github.com/moneytoo/Player), de Marcel Dopita (moneytoo), de dominio público. Pensado primero para **Android TV**, y también funciona en teléfono.

> Creado por **@Sr.BernS - Bernardo Soage - Corrientes Argentina**

## 🤝 Mejor con FlareBelt

Just es el reproductor recomendado de **[FlareBelt](https://github.com/bersoage/FlareBelt)**, la biblioteca de videos del mismo autor. Juntos:

- **Se instala solo:** FlareBelt descarga Just y lo mantiene actualizado, sin buscar APKs.
- **Abre y sigue:** eliges la película o el capítulo en FlareBelt y Just arranca con el título y desde donde lo dejaste.
- **Avisa qué viste:** al salir, Just le dice a FlareBelt hasta dónde llegaste. Lo marca como visto, lo pone en «Seguir viendo» y lo sincroniza con **Simkl**.
- **Videos de la red:** lo que está en la PC o el NAS (SMB) llega a Just por FlareBelt, con búfer grande para archivos pesados.
- **Subtítulos traducidos:** si el video trae subtítulos en otro idioma, Just los traduce solo a tu idioma en el propio aparato. La primera vez descarga ese idioma una sola vez; después funciona sin conexión.

## 🆕 Novedades (lo que no tiene ningún otro reproductor)

### 🔊 Panel de sonido (quinto botón de la barra)
- **Potenciador de volumen por software:** de 0 a +12 dB.
- **Balance izquierda / derecha:** funciona también con **auriculares y altavoces Bluetooth**, donde Android no tiene balance propio, porque lo hace el propio reproductor.
- **Voces:** refuerza el canal central de las películas 5.1 / 7.1, que suele ser donde están los diálogos, y mezcla todo a estéreo.
- **Estéreo siempre:** el audio se decodifica y se mezcla dentro del reproductor, sin pasar a hardware que no lo soporte.
- **Línea de diagnóstico** para ver qué audio está llegando y confirmar que el procesamiento está activo.

![Panel de sonido](docs/capturas/es-panel-sonido.jpg)

### 🎚️ Efectos: graves, agudos y eco
Pantalla propia, abierta desde el panel de sonido. **Graves** y **Agudos** de -12 a +12 dB, y **Eco** de 0 a 100 %, con tiempo ajustable (150 a 600 ms) y modo **rebote** que va de izquierda a derecha. Sin reverb, a propósito, para no hacer lento el procesador en videos 4K.

![Efectos](docs/capturas/es-efectos.jpg)

### ⏱️ Sincronía de audio flotante, de ±3000 ms
Se ajusta como una tira flotante **sobre el video**, para ver los labios mientras corriges. Se mantiene 60 segundos y se cierra con OK. Si mantienes presionado el botón, avanza rápido.

![Sincronía de audio sobre el video](docs/capturas/es-sincronia.jpg)

### 🧠 Recuerda cada video
Al volver a un video, retoma su pista de audio, subtítulo, modo de pantalla, velocidad, sincronías, balance, voces, potenciador y efectos.

### 💬 Subtítulos
Sincronía de subtítulos flotante sobre el video (±10 s) y lectura correcta de archivos en ANSI (acentos y ñ), con opción manual en ajustes.

**Idioma detectado:** si una pista de subtítulos viene sin idioma, Just lo reconoce leyendo las primeras líneas y la muestra como «Inglés (SRT) (detectado)».

**Altura y tamaño** de los subtítulos desde el mismo menú, con un texto de ejemplo y el video en pausa mientras ajustas.

**Traducción automática** de los subtítulos incorporados al idioma que elijas (con Google ML Kit, sin conexión una vez descargado el idioma), con la opción de ver el original en pequeño debajo. Todo desde el menú propio del botón de subtítulos: pistas, «Ninguno», traducir y mostrar el original.

![Subtítulos en inglés traducidos al español, con el original debajo](docs/capturas/es-subtitulos.jpg)

### 🎛️ Barra pensada para el control remoto
Pista de audio y velocidad a la vista, menú de subtítulos propio y **Ajustes con un click**, que pausa el video y lo deja como estaba al volver. En el teléfono parado, la barra muestra solo Subtítulos y Pista de audio, y el resto va en el menú ⋮.

![Barra de controles](docs/capturas/es-barra.jpg)

### 🛟 Salvavidas
Si la reproducción queda atascada 15 segundos (pasa por red al adelantar), Just avisa y rearma el reproductor en el mismo punto, sin que tengas que salir y volver a entrar.

### 📡 Búfer de red y actualizaciones
Búfer Normal / Grande / Máximo para archivos pesados por red, con los segundos cargados al lado del tiempo cuando el video viene por red. La app avisa cuando hay una beta nueva y la descarga desde GitHub (siempre con tu confirmación).

### 🌈 Dolby Vision o HDR10, a elección
Si el archivo trae ambos, eliges cuál reproducir. En HDR10 no hay parpadeo.

### 🌍 En 13 idiomas
Inglés, español, portugués de Brasil, chino simplificado, japonés, coreano, alemán, francés, italiano, ruso, turco, indonesio e hindi. Se elige en **Ajustes › General › Idioma** (o «Igual que el sistema»). ¿Ves un error de traducción? Abre un [*issue*](https://github.com/bersoage/JustAnotherPlayer/issues) con la frase y la corrección; también desde **Ajustes › Acerca de › ¿Error de traducción?**.

### 🎨 Diseño propio
Barra de reproducción roja con punto blanco de centro rojo, íconos rediseñados, **ecualizador animado** en el botón de sonido (se mueve solo mientras reproduce), ajustes oscuros con acento rojo, y la barra se muestra **3 segundos al iniciar cada video**.

## Lo que conserva de Just Player

- Pistas de audio y subtítulos, control de velocidad
- Deslizar y doble toque para adelantar/retroceder; brillo y volumen con gestos
- Zoom con pellizco, ajuste de pantalla (ajustar / recortar), Picture in Picture
- Ajuste automático de tasa de cuadros en Android TV
- Formatos: audio (AC3, EAC3, DTS, TrueHD, Opus, FLAC, AAC...), video (H.264, H.265, VP9, AV1...), contenedores MP4, MKV, WebM, TS y más, y streaming DASH, HLS y RTSP
- Sin publicidad, sin rastreo y sin permisos de más

## Instalación

1. Descarga el último APK desde [**Releases → beta**](https://github.com/bersoage/JustAnotherPlayer/releases/tag/beta) o directo con este link fijo, que siempre descarga la última beta: [`JustAnotherPlayer.apk`](https://github.com/bersoage/JustAnotherPlayer/releases/download/beta/JustAnotherPlayer.apk). Después, la app avisa sola cuando hay una nueva.
2. Instálalo en el TV o teléfono. Es una app **aparte**: no pisa a Just Player.
3. Abre un video; el botón de sonido es el quinto de la barra.

En Android TV es práctico pasar el APK por pendrive o con una app como Downloader.

## Estado

Versión beta, en desarrollo. Los cambios se prueban en un TV TCL con audio por Bluetooth. Si algo no funciona, abre un *issue* contando el modelo del dispositivo.

## Ayuda a que JustAnotherPlayer siga creciendo

JustAnotherPlayer es gratuito y libre de publicidad. Tu apoyo nos ayuda a mantener el proyecto, incorporar mejoras y desarrollar nuevas funcionalidades.

<p>
  <a href="https://paypal.me/bersoage"><img src="docs/apoyo/paypal.svg" height="44" alt="PayPal"></a>&nbsp;
  <a href="https://cafecito.app/bersoage"><img src="docs/apoyo/cafecito.svg" height="44" alt="Cafecito"></a>
</p>

**PayPal:** desde cualquier país, con tarjeta o cuenta PayPal · **Cafecito:** desde Argentina, con Mercado Pago

## Créditos y licencia

- Desarrollo y diseño: **@Sr.BernS - Bernardo Soage - Corrientes Argentina**
- Base: [Just (Video) Player](https://github.com/moneytoo/Player) de Marcel Dopita (moneytoo), licencia [Unlicense](LICENSE)
- Motor: [Media3 / ExoPlayer](https://github.com/androidx/media)
