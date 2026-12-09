# Cimélune

Application Android (Kotlin + Jetpack Compose) pour visualiser et anticiper la position du soleil
en un lieu donné, à n'importe quelle date et heure, en tenant compte du relief.

## Vues

- **Recherche de lieu** : suggestions au fil de la saisie (adresses, communes et sommets en France via l'IGN, villes du monde via Open-Meteo), historique des derniers lieux et favoris (cœur dans le bandeau ou dans la liste). Les **favoris sont disponibles hors ligne** : relief, carte 3D (plan et topo), carte 2D autour du lieu (zooms 12 à 16), dernière prévision météo et fuseau horaire sont gardés sur le téléphone (environ 8 Mo par lieu), et rafraîchis à chaque lancement quand le réseau est là.
- **Carte** : diagramme polaire du soleil et de la lune sur fond OpenStreetMap. Directions du lever et du coucher réels, soleil et lune à l'heure choisie. Ombre portée, à l'échelle, d'un objet de hauteur choisie (1,8 à 100 m). La rose des vents passe de « nord en haut » à « suit la boussole » : la carte tourne avec le téléphone, à plat ou tenu droit. On peut aussi la tourner à deux doigts. Un appui long choisit le lieu.
  - Le mode **3D** affiche le relief à ±5 km en volume, avec la carte OSM ou OpenTopoMap plaquée dessus. Il est éclairé par le soleil à l'heure choisie, avec les ombres portées des montagnes, et le dôme des courses du soleil et de la lune. Glisser pour tourner et incliner, pincer pour zoomer. Le relief peut être exagéré (×1, ×1,5, ×2).
  - Le bouton **Vue sur place** place la caméra à hauteur d'homme sur le lieu, sans exagération du relief, avec la silhouette des montagnes lointaines. Glisser pour regarder autour, pincer pour zoomer. Un appui long sur le relief, en 3D, choisit un autre lieu.
  - Brouillard et mer de nuages prévus à l'heure choisie : nappe à l'altitude de la couche ; en vue sur place dans le brouillard, la visibilité est réduite.
  - Les boutons **Soleil** et **Lune** affichent ou masquent les courses du soleil et de la lune, en 2D comme en 3D.
- **Horizon** : diagramme azimut/hauteur avec le profil du relief, la trajectoire du jour et celles des solstices.
- **Alignement avec un sommet** (onglet Horizon, bouton 🎯) : on vise un point du relief (en le touchant sur le profil d'horizon) ou un sommet par son nom (altitude lue sur le modèle de terrain, courbure terrestre comprise). L'application liste sur 12 mois les passages du soleil et de la lune juste derrière (à moins de 1,5°), en indiquant s'ils sont centrés ; un appui place la date et l'heure dessus. Un avertissement signale un sommet caché par un relief plus proche.
- **Caméra** : réalité augmentée, avec la course du soleil et la ligne d'horizon par-dessus l'image de la caméra.
- **Heures** : lever et coucher théoriques et réels, midi solaire, crépuscules, golden et blue hour, 7 jours suivants. Lune : phase, illumination, lever et coucher (avec relief), culmination.
- **Lunes** : calendrier sur 12 mois des phases et des lunes remarquables (super lune, micro lune, lune bleue, lune de sang et éclipses de Lune, avec leur visibilité depuis le lieu). Un appui sur un événement place la date et l'heure dessus. Notifications en option pour les lunes remarquables : la veille à 20 h, le jour même à 8 h et environ 1 h avant. La même page liste les matins de brouillard ou de mer de nuages prévus sur 16 jours, avec une notification en option la veille à 20 h.
- **Météo** : temps prévu à l'heure choisie dans le bandeau (ciel, nuages, brouillard, « soleil voilé ») et prévisions de la journée dans Heures.
- Sur toutes les vues, le bandeau donne la position du soleil et de la lune. L'horizon et la caméra tracent aussi la course de la lune.
- **Export** (bouton partager) : fichier GPX avec le point et les directions de lever et de coucher, à partager (IGNrando, OsmAnd…) ou à enregistrer. Ouverture dans une application de carte (`geo:`), dans Google Maps ou sur le Géoportail IGN. Copie des coordonnées.

## Structure
- `core/` : Kotlin/JVM pur, testable sans Android.
  - `astro/SolarPosition` : algorithme NOAA (environ 0,01°) et réfraction.
  - `astro/SunEvents` : événements de la journée, y compris les passages derrière le relief.
  - `astro/MoonPosition`, `astro/MoonEvents` : lune d'après Meeus (chap. 47), avec parallaxe, phase, lever et coucher.
  - `astro/LunarCalendar` : phases, super lunes, lunes bleues, éclipses de Lune (règle de Danjon).
  - `terrain/TerrainMesh` : grille d'altitudes pour la 3D et ombres portées par lancer de rayon.
  - `export/Gpx` : écriture GPX 1.1.
  - `terrain/` : décodage des tuiles Terrarium, mosaïque d'altitudes, calcul d'horizon par lancer de rayons (avec courbure terrestre et réfraction).
- `app/` : l'application Android. Données (tuiles, fuseau, GPS, géocodage) et interface Compose.

## Sources de données (gratuites, sans clé)
- Altitudes : AWS Terrain Tiles (format Terrarium), mises en cache dans `cacheDir/terrarium`.
- Recherche : autocomplétion de la Géoplateforme IGN (`data.geopf.fr/geocodage/completion`) et géocodage Open-Meteo ; repli sur le géocodeur Android.
- Météo : Open-Meteo (prévisions horaires sur 16 jours, couverture nuageuse par niveau de pression pour situer les couches basses).
- Fond de carte : OpenStreetMap (osmdroid). En 3D : tuiles OpenStreetMap ou OpenTopoMap, mises en cache dans `cacheDir/maptiles`.
- Fuseau horaire du lieu : Open-Meteo (`timezone=auto`), avec repli sur le fuseau de l'appareil hors ligne.

## Compiler
1. Ouvrir le dossier dans Android Studio. Le SDK Android 37 est requis. Le wrapper Gradle 9.9.3 est déclaré dans `gradle/wrapper/gradle-wrapper.properties`.
2. Si `gradlew` manque, exécuter `gradle wrapper` une fois, ou laisser Android Studio s'en charger.
3. Lancer les tests unitaires avec `./gradlew :core:test`, compiler avec `./gradlew assembleDebug`.
