# Cimélune user guide

[🇫🇷 Français](MANUEL.md) · 🇬🇧 English · [🇪🇸 Español](MANUAL.es.md) · [🇩🇪 Deutsch](MANUAL.de.md)

Cimélune shows where the sun and the moon are, for any place, date and time, **taking the mountains into account**.
It tells you what time the sun actually clears the ridge, when a terrace will fall into shade, or which evening the moon will rise right behind a summit.

The screenshots were taken in Chamonix on 9 December 2026, with the app in English (UK).

---

## Contents

1. [Getting started](#1-getting-started)
2. [Choosing a place](#2-choosing-a-place)
3. [2D map](#3-2d-map)
4. [3D terrain and on-site view](#4-3d-terrain-and-on-site-view)
5. [Horizon](#5-horizon)
6. [Alignment with a summit](#6-alignment-with-a-summit)
7. [Camera](#7-camera)
8. [Times](#8-times)
9. [Moons, fog and notifications](#9-moons-fog-and-notifications)
10. [Exporting a place and changing the language](#10-exporting-a-place-and-changing-the-language)
11. [Offline use](#11-offline-use)
12. [Frequently asked questions](#12-frequently-asked-questions)

---

## 1. Getting started

The top of the screen is the same on every tab.

<img src="captures/en/heures.png" width="300" align="right" alt="Common header and the Times tab">

**Place line**
- Name of the place, time zone, elevation and terrain status ("terrain included" once the mountains are loaded).
- ♡: adds the place to your favourites or removes it (see [Offline use](#11-offline-use)).
- 🔍: searches for a place.
- ⋮: exports the place and changes the language (see [section 10](#10-exporting-a-place-and-changing-the-language)).
- ⊙: uses your GPS position.

**Date and time**
- `‹` `›`: previous or next day. `«` `»`: previous or next month.
- Tapping the date opens a calendar.
- **Now** goes back to the current time.
- The slider sets the time. The orange part is daytime, the blue part is night.
- ▶ plays the day in fast motion.

**Blue banner**
- ☀: direction (azimuth) and elevation of the sun, and "visible" or "hidden" when the terrain hides it.
- Moon: position, illuminated fraction, and "visible" or "hidden".
- Weather forecast for the chosen time. "sun veiled" means the sun is up but hidden by cloud or fog.

Five tabs at the bottom: **Map**, **Horizon**, **Camera**, **Times**, **Moons**.
Each tab keeps its settings and framing when you switch to another one.

<br clear="right">

---

## 2. Choosing a place

<img src="captures/en/recherche.png" width="300" align="right" alt="Search, favourites and recent places">

**By searching** (🔍)
- Type a few letters: suggestions appear as you type.
- Addresses, towns and **summits** in France come from IGN, the French mapping agency. Towns worldwide come from Open-Meteo.
- Places near the current one are listed first.
- With an empty search box, the window shows your **Favourites** and **Recent** places (the last 15 chosen).
  - ✕ removes a place from the history.
  - **Clear** empties the whole history.
  - The heart adds a place to your favourites.

**On the map**: a **long press** chooses the point you touched, in 2D or 3D.

**By GPS**: the ⊙ button uses your position. The app first asks for location permission.

<br clear="right">

---

## 3. 2D map

<img src="captures/en/carte-2d.png" width="300" align="right" alt="2D map with the paths of the sun and moon">

The OpenStreetMap map shows, around the place (red marker):
- **the sun's path**: thick orange line, with a dot for every hour;
- **the moon's path**: white dashes;
- **the directions of the actual sunrise and sunset**, terrain included: yellow for sunrise, orange for sunset;
- **the sun and the moon at the chosen time**;
- **the cast shadow** of an object whose height you choose, to the map's scale. Handy for a tree, a house or a wall.

**Gestures**
- Drag: move the map.
- Pinch: zoom.
- Two fingers: rotate the map.
- Long press: choose the place.

**Compass** (top right), on each tap:
1. North up.
2. **The map follows the compass**: it turns with the phone, held flat or upright.
3. Back to north up.

<br clear="right">

### The ☰ menu

<img src="captures/en/menu-carte.png" width="300" align="right" alt="Map menu">

The button at the top left shows the current view ("2D", "3D" or "3D · on site") and opens the menu:
- **View**: 2D, 3D or 👁 On site.
- **Paths**: show or hide the ☀ sun's path and the ☾ moon's path.
- **Cast shadow** (in 2D): none, person (1.8 m), house (10 m), tree or building (30 m), tower or cliff (100 m).
- **Base map** and **Relief** (in 3D): see below.
- **Help**: a reminder of the gestures and colours.

Tap outside the menu to close it.

<br clear="right">

---

## 4. 3D terrain and on-site view

<img src="captures/en/carte-3d.png" width="300" align="right" alt="3D terrain lit by the sun">

### 3D view

The terrain is shown over a 10 km square, resting on a base.
- The map (**Street** or **Topo**) is draped over the terrain.
- The terrain is **lit by the sun at the chosen time**. Dark areas lie in the shadow of the mountains: drag the time slider to watch the shadows move.
- The **dome** above the place shows the paths of the sun (yellow dots) and the moon (white dots), with the hours.

**Gestures**
- Drag sideways: orbit around the place.
- Drag up or down: tilt the view.
- Pinch: move closer or further away.
- Long press on the terrain: make that point the place.

The camera stays above the terrain and keeps the place in view: if a slope hides it, the camera rises by itself.

**Settings** (☰ menu)
- **Base map**: Street (OpenStreetMap) or Topo (OpenTopoMap, with contour lines).
- **Relief**: vertical exaggeration ×1, ×1.5 or ×2, to read gentle terrain more easily.

<br clear="right">

### On-site view

<img src="captures/en/vue-sur-place.png" width="300" align="right" alt="On-site view at eye level">

**👁 On site** puts the camera at eye level, on the place:
- the terrain is at its true scale, without exaggeration;
- distant mountains, beyond the 5 km shown, appear as a silhouette on the horizon;
- drag to look around, pinch to zoom;
- with the compass in "follow" mode, the view follows the direction the phone is facing.

### Fog and sea of clouds

If fog or a sea of clouds is forecast at the chosen time, a white layer appears at the altitude of the cloud layer. In fog, the on-site view is dimmed according to the forecast visibility.

<br clear="right">

---

## 5. Horizon

<img src="captures/en/horizon.png" width="300" align="right" alt="Horizon chart">

The chart shows **the sky as seen from the place**:
- horizontally, the direction (azimuth: E, SE, S, SW…);
- vertically, the elevation above the horizon, in degrees.

What you see:
- **in dark green**, the outline of the mountains, computed over 40 km around, with the Earth's curvature;
- **solid yellow line**, the sun's path on the chosen day, with the hours;
- **dashes**, the paths at the solstices (orange for summer, blue for winter), which bound every path of the year;
- **dots**, the moon's path.

The sun only shines on the place when its path runs **above** the green outline. In the screenshot, in December in Chamonix, it only clears the mountains between about 12:00 and 16:00.

**Gestures**
- Drag: rotate.
- Pinch: widen or narrow the field of view.

<br clear="right">

---

## 6. Alignment with a summit

Find the days when **the sun or the moon passes right behind a summit**, for a photo or simply for the show.

<img src="captures/en/alignement.png" width="300" align="right" alt="Alignment panel: Mont Blanc seen from Chamonix">

1. In the **Horizon** tab, tap **🎯 Alignment**.
2. Choose the target:
   - **Tap the terrain**: tap the point you want on the horizon outline.
   - **or search for a summit** by name, for example "Mont Blanc". The app reads its elevation from the terrain model and works out its direction and elevation as seen from the place, Earth's curvature included.
3. Choose the bodies: ☀ Sun, ☾ Moon, or both.
4. The app searches the next **12 months** for every pass of the body within 1.5° of the target.

For each pass, the list shows:
- the date and time;
- whether the body is **rising** or **setting**;
- its position relative to the target: **centred on the target**, **disc on the target**, or how many degrees above or below;
- for the moon, its illuminated fraction.

Passes in bold are those where the disc covers the target.

<br clear="right">

<img src="captures/en/horizon-alignement.png" width="300" align="right" alt="The sun just above Mont Blanc">

**Tap a pass** to jump to its date and time. The chart then centres on the target, marked with a **red crosshair**.

In the example, on 9 December at 12:33, the sun passes about 1° above Mont Blanc as seen from Chamonix.

If the chosen summit is hidden by a closer mountain, a warning says so: the alignment will not be visible from this place.

> Tip: near the solstices, the sun's elevation barely changes from one day to the next, so several days in a row may line up. Pick the one marked "centred".

<br clear="right">

---

## 7. Camera

The **Camera** tab overlays on the camera image:
- the paths of the sun and the moon;
- the computed horizon line.

Hold the phone in front of you and point it at the landscape. An arrow shows which way to turn to find the sun or the moon.

The app needs permission to use the camera. This tab also relies on the phone's orientation sensors (compass and accelerometer). If the compass is inaccurate, calibrate it by moving the phone in a figure of eight.

---

## 8. Times

<img src="captures/en/heures.png" width="300" align="right" alt="Times tab">

The figures for the chosen day:
- **Sun**: **theoretical** sunrise and sunset (flat horizon) and **with terrain**, and hours of sunshine. In the example, the sun rises at 08:02 in theory, but only clears the mountain at 12:08.
- **Solar noon**: time, maximum elevation, azimuth.
- **Moon**: phase, illuminated fraction, moonrise and moonset (with terrain), transit.
- **Passes behind the terrain**: each time the sun disappears behind a summit and reappears.
- **Weather for the day**: sky, cloud and visibility, every two hours.
- **Light**: twilights, golden hour and blue hour, useful for photography.
- **Following days (with terrain)**: actual sunrise and sunset for the next 7 days.

<br clear="right">

---

## 9. Moons, fog and notifications

<img src="captures/en/lunes.png" width="300" align="right" alt="Moons tab">

### Lunar calendar

Over 12 months, the tab lists:
- the **phases**: new moon, first quarter, full moon, last quarter;
- **notable moons**:
  - supermoon (full moon at its closest to the Earth);
  - micromoon;
  - blue moon (second full moon in the same month);
  - **blood moon** (total eclipse);
  - partial and penumbral eclipses, with whether they can be seen from the place.

The **Notable moons** filter hides the ordinary phases. Tap an event to jump to its date and time.

### Notable moon notifications

With **Notify me of notable moons** switched on, you get a notification for each supermoon, blood moon, partial eclipse or blue moon:
- the evening before at 8 pm;
- on the day at 8 am;
- about an hour before.

Eclipses that cannot be seen from the place are skipped. **Test notification** checks that notifications get through.

### Fog and seas of clouds

The **Fog and seas of clouds** card lists the mornings forecast over the next 16 days:
- **Fog**: you are inside the cloud layer (poor visibility).
- **Sea of clouds**: the layer lies below you, so it is time to climb and see it from above.

The altitude of the layer is given. The switch turns on a notification the evening before at 8 pm. The forecasts are checked twice a day, even when the app is closed.

<br clear="right">

---

## 10. Exporting a place and changing the language

<img src="captures/en/menu-plus.png" width="300" align="right" alt="⋮ menu: export and language">

The **⋮** menu in the header first offers to export the place:
- **Share a GPX**: the point, with the directions of sunrise and sunset, to open in OsmAnd, IGNrando…
- **Save the GPX** to a folder on the phone.
- **Open in a map app**, in **Google Maps** or on **Géoportail IGN** (French official maps).
- **Copy coordinates**.

At the bottom of the same menu, **Language** sets the app's language: French, English (UK or US), Spanish or German. By default, Cimélune follows the phone's language; any other language gives English. In US English, times use the 12-hour clock (2:53 PM). On Android 13 and later, the language can also be set in the phone's settings, on the app's page.

<br clear="right">

---

## 11. Offline use

**Favourite places** (♡) remain available **without a network**, which is handy in the mountains. When you add a favourite, the app keeps on the phone:
- the terrain: horizon and 3D;
- the 3D map, in Street and Topo;
- the 2D map around the place (up to zoom 16);
- the latest weather forecast;
- the time zone.

Allow about 8 MB per favourite.

In the search window, each favourite shows its status:
- **✓ Available offline**;
- **Preparing for offline use…**;
- **Offline: waiting for the network**: some data is missing and will be downloaded as soon as the network is back.

A favourite's data is refreshed every time the app starts with a network. It is deleted when you remove the place from your favourites.

Sun, moon and calendar calculations always run on the phone: they work everywhere, even for a place that is not a favourite. Without a network, only the terrain and maps of a non-favourite place will be missing.

---

## 12. Frequently asked questions

**Why is the sunrise "with terrain" so late?**
It is the time when the sun actually rises above the mountains, as seen from the place at eye level. At the bottom of a valley, it can be several hours later than the theoretical sunrise in winter.

**The sun is "visible" but I can't see it.**
"Visible" means that no mountain hides it. The banner says "sun veiled" when the forecast cloud or fog hides it.

**The compass is off.**
Calibrate it by moving the phone in a figure of eight, away from metal objects. The app already corrects for magnetic declination, the difference between magnetic north and true north.

**The terrain doesn't load.**
It needs a network the first time, unless the place is a favourite. If there is an error, the ↻ button in the header retries.

**How accurate is it?**
- Sun position: about 0.01° (algorithm from NOAA, the US National Oceanic and Atmospheric Administration).
- Moon position: a few hundredths of a degree (Meeus's method).
- Terrain: elevation model with a resolution of about 30 m. A very sharp summit may be slightly underestimated: times when the sun passes behind ridges are accurate to within a few minutes.
