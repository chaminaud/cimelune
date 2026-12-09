# Cimélune

[🇬🇧 English](README.md) · [🇫🇷 Français](README.fr.md) · [🇪🇸 Español](README.es.md) · 🇩🇪 Deutsch

**Sonne und Mond, Berge inklusive.**

Cimélune ist eine Android-App, die zeigt, wo Sonne und Mond stehen – für jeden Ort, jedes Datum und jede Uhrzeit, **unter Berücksichtigung des Geländes**.
Sie beantwortet zum Beispiel Fragen wie:
- Wann steigt die Sonne heute Morgen wirklich über den Grat?
- Wann liegt die Terrasse im Schatten?
- An welchem Abend geht der Vollmond genau hinter diesem Gipfel auf?

📖 **Benutzerhandbuch**: [Deutsch](docs/MANUAL.de.md) · [English](docs/MANUAL.en.md) · [Français](docs/MANUEL.md) · [Español](docs/MANUAL.es.md)

> ⚠️ **Ein privates Projekt, komplett „vibe coded“**: Der gesamte Code wurde von einem KI-Programmierassistenten (Claude Code) nach Anweisungen in natürlicher Sprache geschrieben. Die App wurde nur auf wenigen Geräten getestet, und eine Veröffentlichung im Play Store ist nicht geplant.

📦 **Download**: Selbst bauen ist nicht nötig – jedem [Release](https://github.com/chaminaud/cimelune/releases/latest) liegt eine installationsfertige APK bei (ab Android 8.0). Öffnen Sie sie auf dem Telefon und erlauben Sie die Installation aus dieser Quelle. Alternativ lässt sich die App aus dem Quellcode [bauen](#bauen).

🌐 Die App gibt es auf **Deutsch, Englisch (UK und US), Französisch und Spanisch**. Sie folgt der Sprache des Telefons; im Menü ⋮ lässt sich die Sprache ändern.

<p align="center">
  <img src="docs/captures/de/carte-2d.png" width="240" alt="2D-Karte">
  <img src="docs/captures/de/carte-3d.png" width="240" alt="3D-Gelände">
  <img src="docs/captures/de/horizon-alignement.png" width="240" alt="Horizont und Ausrichtung">
</p>

## Funktionen

| | |
|---|---|
| <img src="docs/captures/de/carte-2d.png" width="220"> | **Karte**<br>Bahnen von Sonne und Mond auf OpenStreetMap, Richtungen des **tatsächlichen** Auf- und Untergangs und maßstabsgetreuer Schattenwurf eines 1,8 bis 100 m hohen Objekts. Die Karte kann dem Kompass folgen. |
| <img src="docs/captures/de/carte-3d.png" width="220"> | **3D-Gelände**<br>Ein Geländequadrat von 10 km mit der Straßen- oder Topokarte darauf. Es wird von der Sonne zur gewählten Uhrzeit beleuchtet, mit den Schatten der Berge, unter einer Kuppel mit den Bahnen von Sonne und Mond. |
| <img src="docs/captures/de/vue-sur-place.png" width="220"> | **Ansicht vor Ort**<br>In Augenhöhe am Ort, mit der Silhouette ferner Berge. Man sieht, wo die Sonne hinter den Graten vorbeizieht. |
| <img src="docs/captures/de/horizon.png" width="220"> | **Horizont**<br>Der Himmel vom Ort aus: Bergprofil, berechnet im Umkreis von 40 km mit der Erdkrümmung, Tagesbahn, Sonnenwenden und Mond. |
| <img src="docs/captures/de/alignement.png" width="220"> | **Ausrichtung auf einen Gipfel**<br>Gipfel per Name oder durch Tippen auf das Gelände wählen. Die App listet für die nächsten 12 Monate jeden Durchgang von Sonne und Mond genau dahinter auf, minutengenau. |
| <img src="docs/captures/de/heures.png" width="220"> | **Zeiten**<br>Theoretischer Auf- und Untergang **und mit Gelände**, Sonnenmittag, Durchgänge hinter Graten, goldene und blaue Stunde, Wetter des Tages und die nächsten 7 Tage. |
| <img src="docs/captures/de/lunes.png" width="220"> | **Monde und Nebel**<br>Kalender über 12 Monate mit Phasen, Supermonden, Blauen Monden und Blutmonden, mit Benachrichtigungen. Vorhergesagte Nebel- und Nebelmeer-Morgen für 16 Tage. |
| <img src="docs/captures/de/recherche.png" width="220"> | **Suche, Favoriten und Offline-Nutzung**<br>Autovervollständigung für Adressen, Gemeinden und Gipfel, Verlauf und Favoriten. Favoriten bleiben **ohne Netzwerk** verfügbar. |

Außerdem bietet die App:
- **Kamera**: die Bahnen von Sonne und Mond als Augmented Reality über dem Kamerabild.
- **Wetter**: die Vorhersage für die gewählte Uhrzeit, mit Nebel und Nebelmeer, bis in die 3D-Ansicht.
- **Export** (Menü ⋮): GPX-Datei (OsmAnd, IGNrando …), Google Maps, Géoportail IGN.
- **Sprachen** (Menü ⋮): Deutsch, Englisch (UK, US), Französisch, Spanisch; standardmäßig die Sprache des Telefons.

## Aufbau des Codes

- `core/`: reines Kotlin/JVM, ohne Android testbar.
  - `astro/SolarPosition`: NOAA-Algorithmus (etwa 0,01°) und Refraktion.
  - `astro/SunEvents`: Ereignisse des Tages, einschließlich Durchgängen hinter dem Gelände.
  - `astro/MoonPosition` und `astro/MoonEvents`: Mondposition nach Meeus (Kap. 47), mit Parallaxe, Phase, Auf- und Untergang.
  - `astro/LunarCalendar`: Phasen, Supermonde, Blaue Monde, Mondfinsternisse (Danjon-Regel).
  - `astro/Alignment`: Durchgänge von Sonne und Mond vor einem Geländepunkt.
  - `terrain/`: Terrarium-Höhenkacheln, Horizontberechnung per Raycasting (Erdkrümmung und Refraktion), 3D-Netz und Schattenwurf.
  - `weather/`: Analyse von Nebel und Nebelmeeren.
  - `export/Gpx`: Schreiben von GPX 1.1.
- `app/`: die Android-App. Die Texte liegen in `res/values*/strings.xml`, erzeugt von `tools/i18n/gen.py` aus der Tabelle `tools/i18n/strings.py`.
  - Daten: Kacheln, Wetter, Geocodierung, GPS, Offline-Speicher.
  - Oberfläche: Jetpack Compose, osmdroid-Karte, eigener 3D-Renderer mit OpenGL ES 3.

## Datenquellen (kostenlos, ohne API-Schlüssel)

- Höhen: AWS Terrain Tiles (Terrarium-Format).
- Karten: © [OpenStreetMap](https://www.openstreetmap.org/copyright)-Mitwirkende, [OpenTopoMap](https://opentopomap.org) (CC-BY-SA).
- Suche: IGN-Géoplateforme (`data.geopf.fr/geocodage/completion`) und Open-Meteo-Geocodierung, mit dem Android-Geocoder als Rückfall.
- Wetter und Zeitzone: [Open-Meteo](https://open-meteo.com).

## Bauen

1. Den Ordner in Android Studio öffnen. Android SDK 37 wird benötigt; der Gradle-Wrapper ist enthalten.
2. Die Unit-Tests mit `./gradlew :core:test` ausführen.
3. Mit `./gradlew assembleDebug` bauen oder mit `./gradlew installDebug` auf einem angeschlossenen Telefon installieren.
