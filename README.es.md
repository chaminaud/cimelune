# Cimélune

[🇬🇧 English](README.md) · [🇫🇷 Français](README.fr.md) · 🇪🇸 Español · [🇩🇪 Deutsch](README.de.md)

**El sol y la luna, montañas incluidas.**

Cimélune es una aplicación Android que muestra dónde están el sol y la luna para cualquier lugar, fecha y hora, **teniendo en cuenta el relieve**.
Responde, por ejemplo, a preguntas como estas:
- ¿A qué hora superará realmente el sol la cresta esta mañana?
- ¿Cuándo quedará la terraza a la sombra?
- ¿Qué noche saldrá la luna llena justo detrás de esa cumbre?

📖 **Manual de usuario**: [Español](docs/MANUAL.es.md) · [English](docs/MANUAL.en.md) · [Français](docs/MANUEL.md) · [Deutsch](docs/MANUAL.de.md)

> ⚠️ **Proyecto personal, totalmente «vibe coded»**: todo el código lo ha escrito un asistente de programación con IA (Claude Code) a partir de peticiones en lenguaje natural. La aplicación solo se ha probado en unos pocos dispositivos y no está previsto publicarla en Play Store.

📦 **Descarga**: no hace falta compilarla, cada [release](https://github.com/chaminaud/cimelune/releases/latest) incluye un APK listo para instalar (Android 8.0 o posterior). Ábralo en el teléfono y permita instalar aplicaciones desde esta fuente. También se puede [compilar](#compilar) a partir del código fuente.

🌐 La aplicación está disponible en **español, inglés (Reino Unido y EE. UU.), francés y alemán**. Sigue el idioma del teléfono, y se puede cambiar en el menú ⋮.

<p align="center">
  <img src="docs/captures/es/carte-2d.png" width="240" alt="Mapa 2D">
  <img src="docs/captures/es/carte-3d.png" width="240" alt="Relieve 3D">
  <img src="docs/captures/es/horizon-alignement.png" width="240" alt="Horizonte y alineación">
</p>

## Funciones

| | |
|---|---|
| <img src="docs/captures/es/carte-2d.png" width="220"> | **Mapa**<br>Trayectorias del sol y de la luna sobre OpenStreetMap, direcciones de la salida y la puesta **reales**, y sombra proyectada a escala de un objeto de 1,8 a 100 m. El mapa puede seguir la brújula. |
| <img src="docs/captures/es/carte-3d.png" width="220"> | **Relieve 3D**<br>Un cuadrado de 10 km de relieve con el mapa plano o topográfico encima. Está iluminado por el sol a la hora elegida, con las sombras de las montañas, bajo una cúpula con las trayectorias del sol y de la luna. |
| <img src="docs/captures/es/vue-sur-place.png" width="220"> | **Vista in situ**<br>A la altura de los ojos en el lugar, con la silueta de las montañas lejanas. Se ve por dónde pasará el sol tras las crestas. |
| <img src="docs/captures/es/horizon.png" width="220"> | **Horizonte**<br>El cielo visto desde el lugar: perfil de las montañas calculado en 40 km con la curvatura terrestre, trayectoria del día, solsticios y luna. |
| <img src="docs/captures/es/alignement.png" width="220"> | **Alineación con una cumbre**<br>Elija una cumbre por su nombre o tocando el relieve. La aplicación lista en 12 meses todos los pasos del sol y de la luna justo detrás, al minuto. |
| <img src="docs/captures/es/heures.png" width="220"> | **Horas**<br>Salida y puesta teóricas **y con relieve**, mediodía solar, pasos tras las crestas, hora dorada y hora azul, el tiempo del día y los 7 días siguientes. |
| <img src="docs/captures/es/lunes.png" width="220"> | **Lunas y niebla**<br>Calendario de 12 meses con fases, superlunas, lunas azules y lunas de sangre, con notificaciones. Mañanas de niebla y mar de nubes previstas en 16 días. |
| <img src="docs/captures/es/recherche.png" width="220"> | **Búsqueda, favoritos y uso sin conexión**<br>Autocompletado de direcciones, municipios y cumbres, historial y favoritos. Los favoritos siguen disponibles **sin conexión**. |

La aplicación también ofrece:
- **Cámara**: las trayectorias del sol y de la luna en realidad aumentada sobre la imagen de la cámara.
- **Tiempo**: la previsión a la hora elegida, con niebla y mar de nubes, incluso en la vista 3D.
- **Exportar** (menú ⋮): archivo GPX (OsmAnd, IGNrando…), Google Maps, Géoportail IGN.
- **Idiomas** (menú ⋮): español, inglés (Reino Unido, EE. UU.), francés, alemán; por defecto, el idioma del teléfono.

## Estructura del código

- `core/`: Kotlin/JVM puro, comprobable sin Android.
  - `astro/SolarPosition`: algoritmo de la NOAA (unos 0,01°) y refracción.
  - `astro/SunEvents`: eventos del día, incluidos los pasos tras el relieve.
  - `astro/MoonPosition` y `astro/MoonEvents`: posición de la luna según Meeus (cap. 47), con paralaje, fase, salida y puesta.
  - `astro/LunarCalendar`: fases, superlunas, lunas azules, eclipses de Luna (regla de Danjon).
  - `astro/Alignment`: pasos del sol y de la luna delante de un punto del relieve.
  - `terrain/`: teselas de altitud Terrarium, cálculo del horizonte por trazado de rayos (curvatura terrestre y refracción), malla 3D y sombras proyectadas.
  - `weather/`: análisis de la niebla y los mares de nubes.
  - `export/Gpx`: escritura de GPX 1.1.
- `app/`: la aplicación Android. Los textos están en `res/values*/strings.xml`, generados por `tools/i18n/gen.py` a partir de la tabla `tools/i18n/strings.py`.
  - Datos: teselas, tiempo, geocodificación, GPS, almacenamiento sin conexión.
  - Interfaz: Jetpack Compose, mapa osmdroid, renderizado 3D propio con OpenGL ES 3.

## Fuentes de datos (gratuitas, sin clave)

- Altitudes: AWS Terrain Tiles (formato Terrarium).
- Mapas: © colaboradores de [OpenStreetMap](https://www.openstreetmap.org/copyright), [OpenTopoMap](https://opentopomap.org) (CC-BY-SA).
- Búsqueda: Géoplateforme del IGN (`data.geopf.fr/geocodage/completion`) y geocodificación de Open-Meteo, con el geocodificador de Android como respaldo.
- Tiempo y zona horaria: [Open-Meteo](https://open-meteo.com).

## Compilar

1. Abra la carpeta en Android Studio. Se necesita el SDK de Android 37; el wrapper de Gradle está incluido.
2. Ejecute las pruebas unitarias con `./gradlew :core:test`.
3. Compile con `./gradlew assembleDebug`, o instale en un teléfono conectado con `./gradlew installDebug`.
