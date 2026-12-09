# Cimélune

[🇬🇧 English](README.md) · 🇫🇷 Français · [🇪🇸 Español](README.es.md) · [🇩🇪 Deutsch](README.de.md)

**Le soleil et la lune, montagnes comprises.**

Cimélune est une application Android qui montre où sont le soleil et la lune pour n'importe quel lieu, date et heure, **en tenant compte du relief**.
Elle répond par exemple aux questions suivantes :
- À quelle heure le soleil passera-t-il vraiment la crête ce matin ?
- Quand la terrasse sera-t-elle à l'ombre ?
- Quel soir la pleine lune se lèvera-t-elle juste derrière ce sommet ?

📖 **Manuel d'utilisation** : [Français](docs/MANUEL.md) · [English](docs/MANUAL.en.md) · [Español](docs/MANUAL.es.md) · [Deutsch](docs/MANUAL.de.md)

> ⚠️ **Projet personnel, entièrement « vibe codé »** : tout le code a été écrit par un assistant de programmation IA (Claude Code), à partir de demandes en langage naturel. L'application n'a été testée que sur quelques appareils, et il n'est pas prévu de la publier sur le Play Store.

📦 **Téléchargement** : inutile de la compiler soi-même, un APK prêt à installer est joint à chaque [release](https://github.com/chaminaud/cimelune/releases/latest) (Android 8.0 ou plus). Ouvrez-le sur le téléphone et autorisez l'installation depuis cette source. On peut aussi la [compiler](#compiler) à partir du code source.

🌐 L'application existe en **français, anglais (UK et US), espagnol et allemand**. Elle suit la langue du téléphone ; on peut en changer dans le menu ⋮.

<p align="center">
  <img src="docs/captures/fr/carte-2d.png" width="240" alt="Carte 2D">
  <img src="docs/captures/fr/carte-3d.png" width="240" alt="Relief 3D">
  <img src="docs/captures/fr/horizon-alignement.png" width="240" alt="Horizon et alignement">
</p>

## Fonctionnalités

| | |
|---|---|
| <img src="docs/captures/fr/carte-2d.png" width="220"> | **Carte**<br>Courses du soleil et de la lune sur fond OpenStreetMap, directions du lever et du coucher **réels**, ombre portée à l'échelle d'un objet de 1,8 à 100 m. La carte peut suivre la boussole. |
| <img src="docs/captures/fr/carte-3d.png" width="220"> | **Relief 3D**<br>Le relief sur 10 km de côté, avec la carte plan ou topo plaquée dessus. Il est éclairé par le soleil de l'heure choisie, avec les ombres des montagnes, sous le dôme des courses du soleil et de la lune. |
| <img src="docs/captures/fr/vue-sur-place.png" width="220"> | **Vue sur place**<br>À hauteur d'homme sur le lieu, avec la silhouette des montagnes lointaines. On voit où le soleil passera derrière les crêtes. |
| <img src="docs/captures/fr/horizon.png" width="220"> | **Horizon**<br>Le ciel vu du lieu : profil des montagnes calculé sur 40 km avec la courbure terrestre, course du jour, solstices et lune. |
| <img src="docs/captures/fr/alignement.png" width="220"> | **Alignement avec un sommet**<br>On vise un sommet par son nom ou en touchant le relief. L'application liste sur 12 mois les passages du soleil et de la lune juste derrière, à l'heure près. |
| <img src="docs/captures/fr/heures.png" width="220"> | **Heures**<br>Lever et coucher théoriques **et avec relief**, midi solaire, passages derrière les crêtes, heure dorée et heure bleue, météo du jour, 7 jours suivants. |
| <img src="docs/captures/fr/lunes.png" width="220"> | **Lunes et brouillard**<br>Calendrier sur 12 mois des phases, super lunes, lunes bleues et lunes de sang, avec notifications. Matins de brouillard et de mer de nuages prévus sur 16 jours. |
| <img src="docs/captures/fr/recherche.png" width="220"> | **Recherche, favoris et hors ligne**<br>Autocomplétion des adresses, communes et sommets, historique et favoris. Les favoris restent consultables **sans réseau**. |

L'application propose aussi :
- **Caméra** : la course du soleil et de la lune en réalité augmentée sur l'image de l'appareil photo.
- **Météo** : le temps prévu à l'heure choisie, avec le brouillard et la mer de nuages, jusque dans la vue 3D.
- **Export** (menu ⋮) : fichier GPX (IGNrando, OsmAnd…), Google Maps, Géoportail IGN.
- **Langues** (menu ⋮) : français, anglais (UK, US), espagnol, allemand ; par défaut, la langue du téléphone.

## Structure du code

- `core/` : Kotlin/JVM pur, testable sans Android.
  - `astro/SolarPosition` : algorithme de la NOAA (environ 0,01°) et réfraction.
  - `astro/SunEvents` : événements de la journée, y compris les passages derrière le relief.
  - `astro/MoonPosition` et `astro/MoonEvents` : position de la lune d'après Meeus (chap. 47), avec parallaxe, phase, lever et coucher.
  - `astro/LunarCalendar` : phases, super lunes, lunes bleues, éclipses de Lune (règle de Danjon).
  - `astro/Alignment` : passages du soleil et de la lune devant un point du relief.
  - `terrain/` : tuiles d'altitude Terrarium, calcul d'horizon par lancer de rayons (courbure terrestre et réfraction), maillage 3D et ombres portées.
  - `weather/` : analyse du brouillard et des mers de nuages.
  - `export/Gpx` : écriture GPX 1.1.
- `app/` : l'application Android. Les textes sont dans `res/values*/strings.xml`, générés par `tools/i18n/gen.py` à partir de la table `tools/i18n/strings.py`.
  - Données : tuiles, météo, géocodage, GPS, stockage hors ligne.
  - Interface : Jetpack Compose, carte osmdroid, rendu 3D OpenGL ES 3 maison.

## Sources de données (gratuites, sans clé)

- Altitudes : AWS Terrain Tiles (format Terrarium).
- Cartes : © les contributeurs d'[OpenStreetMap](https://www.openstreetmap.org/copyright), [OpenTopoMap](https://opentopomap.org) (CC-BY-SA).
- Recherche : Géoplateforme IGN (`data.geopf.fr/geocodage/completion`) et géocodage Open-Meteo, avec repli sur le géocodeur Android.
- Météo et fuseau horaire : [Open-Meteo](https://open-meteo.com).

## Compiler

1. Ouvrir le dossier dans Android Studio. Le SDK Android 37 est requis, et le wrapper Gradle est fourni.
2. Lancer les tests unitaires avec `./gradlew :core:test`.
3. Compiler avec `./gradlew assembleDebug`, ou installer sur un téléphone branché avec `./gradlew installDebug`.
