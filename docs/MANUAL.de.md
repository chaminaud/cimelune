# Cimélune – Benutzerhandbuch

[🇫🇷 Français](MANUEL.md) · [🇬🇧 English](MANUAL.en.md) · [🇪🇸 Español](MANUAL.es.md) · 🇩🇪 Deutsch

Cimélune zeigt, wo Sonne und Mond stehen – für jeden Ort, jedes Datum und jede Uhrzeit, **unter Berücksichtigung der Berge**.
So wissen Sie, wann die Sonne tatsächlich über den Grat steigt, wann eine Terrasse im Schatten liegt oder an welchem Abend der Mond genau hinter einem Gipfel aufgeht.

Die Bildschirmfotos wurden am 9. Dezember 2026 in Chamonix aufgenommen, mit der App auf Deutsch.

---

## Inhalt

1. [Erste Schritte](#1-erste-schritte)
2. [Einen Ort wählen](#2-einen-ort-wählen)
3. [2D-Karte](#3-2d-karte)
4. [3D-Gelände und Ansicht vor Ort](#4-3d-gelände-und-ansicht-vor-ort)
5. [Horizont](#5-horizont)
6. [Ausrichtung auf einen Gipfel](#6-ausrichtung-auf-einen-gipfel)
7. [Kamera](#7-kamera)
8. [Zeiten](#8-zeiten)
9. [Monde, Nebel und Benachrichtigungen](#9-monde-nebel-und-benachrichtigungen)
10. [Ort exportieren und Sprache ändern](#10-ort-exportieren-und-sprache-ändern)
11. [Offline-Nutzung](#11-offline-nutzung)
12. [Häufige Fragen](#12-häufige-fragen)

---

## 1. Erste Schritte

Der obere Bildschirmbereich ist auf allen Tabs gleich.

<img src="captures/de/heures.png" width="300" align="right" alt="Gemeinsame Kopfzeile und Tab Zeiten">

**Ortszeile**
- Name des Orts, Zeitzone, Höhe und Status des Geländes („Gelände berücksichtigt“, sobald die Berge geladen sind).
- ♡: fügt den Ort zu den Favoriten hinzu oder entfernt ihn (siehe [Offline-Nutzung](#11-offline-nutzung)).
- 🔍: sucht einen Ort.
- ⋮: exportiert den Ort und ändert die Sprache (siehe [Abschnitt 10](#10-ort-exportieren-und-sprache-ändern)).
- ⊙: verwendet Ihre GPS-Position.

**Datum und Uhrzeit**
- `‹` `›`: vorheriger oder nächster Tag. `«` `»`: vorheriger oder nächster Monat.
- Ein Tippen auf das Datum öffnet einen Kalender.
- **Jetzt** springt zur aktuellen Zeit zurück.
- Der Schieberegler stellt die Uhrzeit ein. Der orange Teil ist der Tag, der blaue die Nacht.
- ▶ spielt den Tag im Zeitraffer ab.

**Blaues Band**
- ☀: Richtung (Azimut) und Höhe der Sonne sowie „sichtbar“ oder „verdeckt“, wenn das Gelände sie verdeckt.
- Mond: Position, beleuchteter Anteil sowie „sichtbar“ oder „verdeckt“.
- Wettervorhersage für die gewählte Uhrzeit. „Sonne verhangen“ bedeutet: Die Sonne steht über dem Horizont, ist aber von Wolken oder Nebel verdeckt.

Unten gibt es fünf Tabs: **Karte**, **Horizont**, **Kamera**, **Zeiten** und **Monde**.
Jeder Tab behält seine Einstellungen und seinen Bildausschnitt, wenn Sie zu einem anderen wechseln.

<br clear="right">

---

## 2. Einen Ort wählen

<img src="captures/de/recherche.png" width="300" align="right" alt="Suche, Favoriten und zuletzt verwendete Orte">

**Über die Suche** (🔍)
- Tippen Sie ein paar Buchstaben: Vorschläge erscheinen während der Eingabe.
- Adressen, Gemeinden und **Gipfel** in Frankreich stammen vom IGN, dem französischen Vermessungsamt. Städte weltweit stammen von Open-Meteo.
- Orte in der Nähe des aktuellen Orts stehen oben.
- Ohne Eingabe zeigt das Fenster Ihre **Favoriten** und die **zuletzt verwendeten** Orte (die letzten 15).
  - ✕ entfernt einen Ort aus dem Verlauf.
  - **Löschen** leert den ganzen Verlauf.
  - Das Herz fügt einen Ort zu den Favoriten hinzu.

**Auf der Karte**: **Lange drücken** wählt den berührten Punkt, in 2D wie in 3D.

**Per GPS**: Die Schaltfläche ⊙ übernimmt Ihre Position. Die App fragt zuerst nach der Standortberechtigung.

<br clear="right">

---

## 3. 2D-Karte

<img src="captures/de/carte-2d.png" width="300" align="right" alt="2D-Karte mit den Bahnen von Sonne und Mond">

Die OpenStreetMap-Karte zeigt rund um den Ort (rote Markierung):
- **die Sonnenbahn**: dicke orange Linie, mit einem Punkt pro Stunde;
- **die Mondbahn**: weiße Striche;
- **die Richtungen des tatsächlichen Auf- und Untergangs**, mit Gelände: gelb für den Aufgang, orange für den Untergang;
- **Sonne und Mond zur gewählten Uhrzeit**;
- **den Schattenwurf** eines Objekts mit wählbarer Höhe, im Maßstab der Karte. Praktisch für einen Baum, ein Haus oder eine Mauer.

**Gesten**
- Ziehen: Karte verschieben.
- Zwei Finger zusammenziehen oder spreizen: zoomen.
- Mit zwei Fingern drehen: Karte drehen.
- Lange drücken: Ort wählen.

**Kompass** (oben rechts), bei jedem Tippen:
1. Norden oben.
2. **Die Karte folgt dem Kompass**: Sie dreht sich mit dem Telefon, flach oder aufrecht gehalten.
3. Zurück zu Norden oben.

<br clear="right">

### Das Menü ☰

<img src="captures/de/menu-carte.png" width="300" align="right" alt="Kartenmenü">

Die Schaltfläche oben links zeigt die aktuelle Ansicht („2D“, „3D“ oder „3D · vor Ort“) und öffnet das Menü:
- **Ansicht**: 2D, 3D oder 👁 Vor Ort.
- **Bahnen**: die Bahn der ☀ Sonne und die des ☾ Mondes ein- oder ausblenden.
- **Schattenwurf** (in 2D): keiner, Person (1,8 m), Haus (10 m), Baum oder Gebäude (30 m), Turm oder Felswand (100 m).
- **Kartenhintergrund** und **Relief** (in 3D): siehe unten.
- **Hilfe**: Übersicht der Gesten und Farben.

Ein Tippen neben das Menü schließt es.

<br clear="right">

---

## 4. 3D-Gelände und Ansicht vor Ort

<img src="captures/de/carte-3d.png" width="300" align="right" alt="3D-Gelände, von der Sonne beleuchtet">

### 3D-Ansicht

Das Gelände wird auf einem Quadrat von 10 km Seitenlänge dargestellt, auf einem Sockel.
- Die Karte (**Straße** oder **Topo**) liegt auf dem Gelände.
- Das Gelände wird **von der Sonne zur gewählten Uhrzeit beleuchtet**. Dunkle Bereiche liegen im Schatten der Berge: Verschieben Sie die Uhrzeit, um die Schatten wandern zu sehen.
- Die **Kuppel** über dem Ort zeigt die Bahnen der Sonne (gelbe Punkte) und des Mondes (weiße Punkte) mit den Uhrzeiten.

**Gesten**
- Waagerecht ziehen: um den Ort kreisen.
- Senkrecht ziehen: die Ansicht neigen.
- Zwei Finger: näher heran oder weiter weg.
- Lange auf das Gelände drücken: diesen Punkt als Ort wählen.

Die Kamera bleibt über dem Gelände und behält den Ort im Blick: Verdeckt ihn ein Hang, steigt sie von selbst höher.

**Einstellungen** (Menü ☰)
- **Kartenhintergrund**: Straße (OpenStreetMap) oder Topo (OpenTopoMap, mit Höhenlinien).
- **Relief**: Überhöhung ×1, ×1,5 oder ×2, um flaches Gelände besser zu erkennen.

<br clear="right">

### Ansicht vor Ort

<img src="captures/de/vue-sur-place.png" width="300" align="right" alt="Ansicht vor Ort, in Augenhöhe">

**👁 Vor Ort** setzt die Kamera in Augenhöhe auf den Ort:
- Das Gelände ist maßstabsgetreu, ohne Überhöhung.
- Ferne Berge jenseits der angezeigten 5 km erscheinen als Silhouette am Horizont.
- Ziehen, um sich umzusehen; mit zwei Fingern zoomen.
- Im Kompassmodus „folgen“ richtet sich die Ansicht nach dem Telefon aus.

### Nebel und Nebelmeer

Sind zur gewählten Uhrzeit Nebel oder ein Nebelmeer vorhergesagt, erscheint eine weiße Schicht in der Höhe der Wolkenschicht. Im Nebel wird die Ansicht vor Ort je nach vorhergesagter Sichtweite getrübt.

<br clear="right">

---

## 5. Horizont

<img src="captures/de/horizon.png" width="300" align="right" alt="Horizontdiagramm">

Das Diagramm zeigt **den Himmel, wie man ihn vom Ort aus sieht**:
- waagerecht die Richtung (Azimut: O, SO, S, SW …);
- senkrecht die Höhe über dem Horizont in Grad.

Was zu sehen ist:
- **in Dunkelgrün** das Profil der Berge, berechnet im Umkreis von 40 km mit der Erdkrümmung;
- **als durchgezogene gelbe Linie** die Sonnenbahn am gewählten Tag, mit den Uhrzeiten;
- **gestrichelt** die Bahnen an den Sonnenwenden (orange im Sommer, blau im Winter), die alle Bahnen des Jahres einrahmen;
- **gepunktet** die Mondbahn.

Die Sonne scheint nur dann auf den Ort, wenn ihre Bahn **über** dem grünen Profil verläuft. Im Bildschirmfoto, im Dezember in Chamonix, steht sie nur zwischen etwa 12 und 16 Uhr über den Bergen.

**Gesten**
- Ziehen: drehen.
- Zwei Finger: Blickfeld vergrößern oder verkleinern.

<br clear="right">

---

## 6. Ausrichtung auf einen Gipfel

Finden Sie die Tage, an denen **die Sonne oder der Mond genau hinter einem Gipfel vorbeizieht** – für ein Foto oder einfach für das Schauspiel.

<img src="captures/de/alignement.png" width="300" align="right" alt="Ausrichtungsfenster: Mont Blanc von Chamonix aus">

1. Tippen Sie im Tab **Horizont** auf **🎯 Ausrichtung**.
2. Wählen Sie das Ziel:
   - **Im Gelände tippen**: Tippen Sie auf den gewünschten Punkt im Horizontprofil.
   - **oder einen Gipfel suchen**, zum Beispiel „Mont Blanc“. Die App liest seine Höhe aus dem Geländemodell und berechnet seine Richtung und Höhe vom Ort aus, einschließlich der Erdkrümmung.
3. Wählen Sie die Himmelskörper: ☀ Sonne, ☾ Mond oder beide.
4. Die App durchsucht die nächsten **12 Monate** nach allen Durchgängen innerhalb von 1,5° um das Ziel.

Für jeden Durchgang zeigt die Liste:
- Datum und Uhrzeit;
- ob der Himmelskörper **steigt** oder **sinkt**;
- seine Lage zum Ziel: **mittig auf dem Ziel**, **Scheibe auf dem Ziel** oder der Abstand in Grad darüber oder darunter;
- beim Mond den beleuchteten Anteil.

Fett gedruckte Durchgänge sind die, bei denen die Scheibe das Ziel bedeckt.

<br clear="right">

<img src="captures/de/horizon-alignement.png" width="300" align="right" alt="Die Sonne knapp über dem Mont Blanc">

**Tippen Sie auf einen Durchgang**, um zu seinem Datum und seiner Uhrzeit zu springen. Das Diagramm zentriert sich dann auf das Ziel, das mit einem **roten Fadenkreuz** markiert ist.

Im Beispiel zieht die Sonne am 9. Dezember um 12:33 Uhr etwa 1° über dem Mont Blanc vorbei, von Chamonix aus gesehen.

Ist der gewählte Gipfel durch einen näheren Berg verdeckt, weist eine Warnung darauf hin: Die Ausrichtung ist von diesem Ort aus nicht zu sehen.

> Tipp: In der Nähe der Sonnenwenden ändert sich die Sonnenhöhe von Tag zu Tag kaum, sodass mehrere Tage hintereinander passen können. Wählen Sie den mit „mittig“ markierten.

<br clear="right">

---

## 7. Kamera

Der Tab **Kamera** legt über das Kamerabild:
- die Bahnen von Sonne und Mond;
- die berechnete Horizontlinie.

Halten Sie das Telefon vor sich und richten Sie es auf die Landschaft. Ein Pfeil zeigt, in welche Richtung Sie sich drehen müssen, um Sonne oder Mond zu finden.

Der Zugriff auf die Kamera muss erlaubt werden. Dieser Tab benötigt außerdem die Lagesensoren des Telefons (Kompass und Beschleunigungssensor). Ist der Kompass ungenau, kalibrieren Sie ihn, indem Sie das Telefon in Form einer Acht bewegen.

---

## 8. Zeiten

<img src="captures/de/heures.png" width="300" align="right" alt="Tab Zeiten">

Die Daten des gewählten Tages:
- **Sonne**: **theoretischer** Auf- und Untergang (flacher Horizont) und **mit Gelände**, Sonnenscheindauer. Im Beispiel geht die Sonne theoretisch um 08:02 Uhr auf, steigt aber erst um 12:08 Uhr über den Berg.
- **Sonnenmittag**: Uhrzeit, maximale Höhe, Azimut.
- **Mond**: Phase, beleuchteter Anteil, Auf- und Untergang (mit Gelände), Kulmination.
- **Durchgänge hinter dem Gelände**: jedes Verschwinden und Wiederauftauchen der Sonne hinter einem Gipfel.
- **Wetter des Tages**: Himmel, Wolken und Sichtweite, alle zwei Stunden.
- **Licht**: Dämmerungen, goldene und blaue Stunde, nützlich für die Fotografie.
- **Folgende Tage (mit Gelände)**: tatsächlicher Auf- und Untergang der nächsten 7 Tage.

<br clear="right">

---

## 9. Monde, Nebel und Benachrichtigungen

<img src="captures/de/lunes.png" width="300" align="right" alt="Tab Monde">

### Mondkalender

Über 12 Monate listet der Tab auf:
- die **Phasen**: Neumond, erstes Viertel, Vollmond, letztes Viertel;
- die **besonderen Monde**:
  - Supermond (Vollmond in größter Erdnähe);
  - Minimond;
  - Blauer Mond (zweiter Vollmond im selben Monat);
  - **Blutmond** (totale Finsternis);
  - partielle Finsternisse und Halbschattenfinsternisse, mit ihrer Sichtbarkeit vom Ort aus.

Der Filter **Besondere Monde** blendet die gewöhnlichen Phasen aus. Tippen Sie auf ein Ereignis, um zu seinem Datum und seiner Uhrzeit zu springen.

### Benachrichtigungen zu besonderen Monden

Ist **Bei besonderen Monden benachrichtigen** eingeschaltet, erhalten Sie bei jedem Supermond, Blutmond, jeder partiellen Finsternis und jedem Blauen Mond eine Benachrichtigung:
- am Vorabend um 20 Uhr;
- am Tag selbst um 8 Uhr;
- etwa eine Stunde vorher.

Finsternisse, die vom Ort aus nicht zu sehen sind, werden übersprungen. **Testbenachrichtigung** prüft, ob Benachrichtigungen ankommen.

### Nebel und Nebelmeere

Die Karte **Nebel und Nebelmeere** listet die vorhergesagten Morgen der nächsten 16 Tage auf:
- **Nebel**: Sie befinden sich in der Wolkenschicht (geringe Sicht).
- **Nebelmeer**: Die Schicht liegt unter Ihnen – Zeit, hinaufzusteigen und sie von oben zu sehen.

Die Höhe der Schicht wird angegeben. Der Schalter aktiviert eine Benachrichtigung am Vorabend um 20 Uhr. Die Vorhersagen werden zweimal täglich geprüft, auch wenn die App geschlossen ist.

<br clear="right">

---

## 10. Ort exportieren und Sprache ändern

<img src="captures/de/menu-plus.png" width="300" align="right" alt="Menü ⋮: Export und Sprache">

Das Menü **⋮** in der Kopfzeile bietet zuerst den Export des Orts an:
- **GPX teilen**: der Punkt mit den Richtungen von Sonnenauf- und -untergang, zum Öffnen in OsmAnd, IGNrando …
- **GPX speichern** in einem Ordner auf dem Telefon.
- **In einer Karten-App öffnen**, in **Google Maps** oder im **Géoportail IGN** (offizielle französische Karten).
- **Koordinaten kopieren**.

Unten im selben Menü stellt **Sprache** die Sprache der App ein: Französisch, Englisch (britisch oder amerikanisch), Spanisch oder Deutsch. Standardmäßig folgt Cimélune der Sprache des Telefons; bei jeder anderen Sprache erscheint die App auf Englisch. Im amerikanischen Englisch werden Uhrzeiten im 12-Stunden-Format angezeigt (2:53 PM). Ab Android 13 lässt sich die Sprache auch in den Telefoneinstellungen auf der Seite der App festlegen.

<br clear="right">

---

## 11. Offline-Nutzung

**Favoriten** (♡) bleiben **ohne Netzwerk** verfügbar, was in den Bergen nützlich ist. Beim Hinzufügen eines Favoriten speichert die App auf dem Telefon:
- das Gelände: Horizont und 3D;
- die 3D-Karte, als Straßenkarte und Topo;
- die 2D-Karte rund um den Ort (bis Zoomstufe 16);
- die letzte Wettervorhersage;
- die Zeitzone.

Rechnen Sie mit etwa 8 MB pro Favorit.

In der Suche zeigt jeder Favorit seinen Status:
- **✓ Offline verfügbar**;
- **Offline-Nutzung wird vorbereitet …**;
- **Offline: Warten auf Netzwerk**: Es fehlen Daten, die heruntergeladen werden, sobald das Netzwerk zurück ist.

Die Daten eines Favoriten werden bei jedem Start mit Netzwerk aktualisiert. Sie werden gelöscht, wenn Sie den Ort aus den Favoriten entfernen.

Die Berechnungen für Sonne, Mond und Kalender laufen immer auf dem Telefon: Sie funktionieren überall, auch für einen Ort, der kein Favorit ist. Ohne Netzwerk fehlen nur Gelände und Karten eines Orts, der kein Favorit ist.

---

## 12. Häufige Fragen

**Warum ist der Aufgang „mit Gelände“ so spät?**
Es ist die Uhrzeit, zu der die Sonne tatsächlich über die Berge steigt, vom Ort aus in Augenhöhe gesehen. Am Talgrund kann der Abstand zum theoretischen Aufgang im Winter mehrere Stunden betragen.

**Die Sonne ist „sichtbar“, aber ich sehe sie nicht.**
„Sichtbar“ bedeutet, dass kein Berg sie verdeckt. Das Band zeigt „Sonne verhangen“, wenn vorhergesagte Wolken oder Nebel sie verdecken.

**Der Kompass weicht ab.**
Kalibrieren Sie ihn, indem Sie das Telefon in Form einer Acht bewegen, fern von Metallgegenständen. Die App korrigiert bereits die Missweisung, also den Unterschied zwischen magnetischem und geografischem Norden.

**Das Gelände wird nicht geladen.**
Beim ersten Mal ist ein Netzwerk nötig, außer der Ort ist ein Favorit. Bei einem Fehler startet die Schaltfläche ↻ in der Kopfzeile den Ladevorgang erneut.

**Wie genau ist das?**
- Sonnenposition: etwa 0,01° (Algorithmus der NOAA, der US-Behörde für Ozeane und Atmosphäre).
- Mondposition: wenige Hundertstel Grad (Verfahren nach Meeus).
- Gelände: Geländemodell mit etwa 30 m Auflösung. Ein sehr spitzer Gipfel kann leicht unterschätzt werden: Die Zeiten, zu denen die Sonne hinter Graten verschwindet, sind auf wenige Minuten genau.
