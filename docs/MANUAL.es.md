# Manual de usuario de Cimélune

[🇫🇷 Français](MANUEL.md) · [🇬🇧 English](MANUAL.en.md) · 🇪🇸 Español · [🇩🇪 Deutsch](MANUAL.de.md)

Cimélune muestra dónde están el sol y la luna, para cualquier lugar, fecha y hora, **teniendo en cuenta las montañas**.
Así sabe a qué hora el sol supera realmente la cresta, cuándo una terraza quedará a la sombra o qué noche saldrá la luna justo detrás de una cumbre.

Las capturas se tomaron en Chamonix el 9 de diciembre de 2026, con la aplicación en español.

---

## Índice

1. [Primeros pasos](#1-primeros-pasos)
2. [Elegir un lugar](#2-elegir-un-lugar)
3. [Mapa 2D](#3-mapa-2d)
4. [Relieve 3D y vista in situ](#4-relieve-3d-y-vista-in-situ)
5. [Horizonte](#5-horizonte)
6. [Alineación con una cumbre](#6-alineación-con-una-cumbre)
7. [Cámara](#7-cámara)
8. [Horas](#8-horas)
9. [Lunas, niebla y notificaciones](#9-lunas-niebla-y-notificaciones)
10. [Exportar un lugar y cambiar de idioma](#10-exportar-un-lugar-y-cambiar-de-idioma)
11. [Uso sin conexión](#11-uso-sin-conexión)
12. [Preguntas frecuentes](#12-preguntas-frecuentes)

---

## 1. Primeros pasos

La parte superior de la pantalla es común a todas las pestañas.

<img src="captures/es/heures.png" width="300" align="right" alt="Cabecera común y pestaña Horas">

**Línea del lugar**
- Nombre del lugar, zona horaria, altitud y estado del relieve («relieve incluido» cuando las montañas se han cargado).
- ♡: añade el lugar a favoritos o lo quita (ver [Uso sin conexión](#11-uso-sin-conexión)).
- 🔍: busca un lugar.
- ⋮: exporta el lugar y cambia el idioma (ver [capítulo 10](#10-exportar-un-lugar-y-cambiar-de-idioma)).
- ⊙: usa su posición GPS.

**Fecha y hora**
- `‹` `›`: día anterior o siguiente. `«` `»`: mes anterior o siguiente.
- Al pulsar la fecha se abre un calendario.
- **Ahora** vuelve al momento actual.
- El control deslizante ajusta la hora. La parte naranja corresponde al día, la azul a la noche.
- ▶ reproduce el día a cámara rápida.

**Banda azul**
- ☀: dirección (acimut) y altura del sol, y «visible» u «oculto» si el relieve lo tapa.
- Luna: posición, fracción iluminada, y «visible» u «oculta».
- Tiempo previsto a la hora elegida. «sol velado» indica que el sol está sobre el horizonte pero tapado por nubes o niebla.

Abajo hay cinco pestañas: **Mapa**, **Horizonte**, **Cámara**, **Horas** y **Lunas**.
Cada pestaña conserva sus ajustes y su encuadre al pasar a otra.

<br clear="right">

---

## 2. Elegir un lugar

<img src="captures/es/recherche.png" width="300" align="right" alt="Búsqueda, favoritos y lugares recientes">

**Con la búsqueda** (🔍)
- Escriba unas letras: las sugerencias aparecen mientras escribe.
- Las direcciones, municipios y **cumbres** de Francia proceden del IGN, el instituto cartográfico francés. Las ciudades del mundo proceden de Open-Meteo.
- Los lugares cercanos al lugar actual aparecen primero.
- Sin texto, la ventana muestra sus **Favoritos** y sus **Recientes** (los 15 últimos lugares elegidos).
  - ✕ quita un lugar del historial.
  - **Borrar** vacía todo el historial.
  - El corazón añade un lugar a favoritos.

**En el mapa**: una **pulsación larga** elige el punto tocado, en 2D o en 3D.

**Con el GPS**: el botón ⊙ toma su posición. La aplicación pide antes permiso de ubicación.

<br clear="right">

---

## 3. Mapa 2D

<img src="captures/es/carte-2d.png" width="300" align="right" alt="Mapa 2D con las trayectorias del sol y de la luna">

El mapa de OpenStreetMap muestra, alrededor del lugar (marcador rojo):
- **la trayectoria del sol**: trazo naranja grueso, con un punto por hora;
- **la trayectoria de la luna**: guiones blancos;
- **las direcciones de la salida y la puesta reales**, con el relieve: amarillo para la salida, naranja para la puesta;
- **el sol y la luna a la hora elegida**;
- **la sombra proyectada** de un objeto cuya altura usted elige, a la escala del mapa. Útil para un árbol, una casa o un muro.

**Gestos**
- Arrastrar: mover el mapa.
- Pellizcar: zoom.
- Dos dedos: girar el mapa.
- Pulsación larga: elegir el lugar.

**Brújula** (arriba a la derecha), en cada pulsación:
1. Norte arriba.
2. **El mapa sigue la brújula**: gira con el teléfono, en horizontal o en vertical.
3. Vuelta al norte.

<br clear="right">

### El menú ☰

<img src="captures/es/menu-carte.png" width="300" align="right" alt="Menú del mapa">

El botón de arriba a la izquierda indica la vista actual («2D», «3D» o «3D · in situ») y abre el menú:
- **Vista**: 2D, 3D o 👁 In situ.
- **Trayectorias**: mostrar u ocultar la del ☀ sol y la de la ☾ luna.
- **Sombra proyectada** (en 2D): ninguna, persona (1,8 m), casa (10 m), árbol o edificio (30 m), torre o acantilado (100 m).
- **Mapa base** y **Relieve** (en 3D): ver más abajo.
- **Ayuda**: recordatorio de los gestos y los colores.

Una pulsación fuera del menú lo cierra.

<br clear="right">

---

## 4. Relieve 3D y vista in situ

<img src="captures/es/carte-3d.png" width="300" align="right" alt="Relieve 3D iluminado por el sol">

### Vista 3D

El relieve se muestra en un cuadrado de 10 km de lado, sobre un zócalo.
- El mapa (**Plano** o **Topo**) se proyecta sobre el relieve.
- El relieve está **iluminado por el sol a la hora elegida**. Las zonas oscuras están a la sombra de las montañas: mueva la hora para ver cómo se desplazan las sombras.
- La **cúpula** sobre el lugar muestra las trayectorias del sol (puntos amarillos) y de la luna (puntos blancos), con las horas.

**Gestos**
- Arrastrar en horizontal: girar alrededor del lugar.
- Arrastrar en vertical: inclinar la vista.
- Pellizcar: acercarse o alejarse.
- Pulsación larga sobre el relieve: elegir ese punto como lugar.

La cámara se mantiene por encima del relieve y conserva el lugar a la vista: si una ladera lo tapa, sube sola.

**Ajustes** (menú ☰)
- **Mapa base**: Plano (OpenStreetMap) o Topo (OpenTopoMap, con curvas de nivel).
- **Relieve**: exageración vertical ×1, ×1,5 o ×2, para leer mejor un relieve suave.

<br clear="right">

### Vista in situ

<img src="captures/es/vue-sur-place.png" width="300" align="right" alt="Vista in situ, a la altura de los ojos">

**👁 In situ** coloca la cámara a la altura de los ojos, en el lugar:
- el relieve está a escala real, sin exageración;
- las montañas lejanas, más allá de los 5 km mostrados, se dibujan como una silueta en el horizonte;
- arrastre para mirar alrededor y pellizque para hacer zoom;
- con la brújula en modo «seguir», la vista sigue la orientación del teléfono.

### Niebla y mar de nubes

Si se prevé niebla o un mar de nubes a la hora elegida, aparece una capa blanca a la altitud de la capa de nubes. En la niebla, la vista in situ se difumina según la visibilidad prevista.

<br clear="right">

---

## 5. Horizonte

<img src="captures/es/horizon.png" width="300" align="right" alt="Diagrama del horizonte">

El diagrama representa **el cielo tal como se ve desde el lugar**:
- en horizontal, la dirección (acimut: E, SE, S, SO…);
- en vertical, la altura sobre el horizonte, en grados.

Lo que se ve:
- **en verde oscuro**, el perfil de las montañas, calculado en 40 km a la redonda con la curvatura de la Tierra;
- **en trazo continuo amarillo**, la trayectoria del sol el día elegido, con las horas;
- **en guiones**, las trayectorias de los solsticios (naranja para el verano, azul para el invierno), que enmarcan todas las trayectorias del año;
- **en puntos**, la trayectoria de la luna.

El sol solo ilumina el lugar cuando su trayectoria pasa **por encima** del perfil verde. En la captura, en diciembre en Chamonix, solo supera las montañas entre las 12 h y las 16 h aproximadamente.

**Gestos**
- Arrastrar: girar.
- Pellizcar: ampliar o reducir el campo de visión.

<br clear="right">

---

## 6. Alineación con una cumbre

Encuentre los días en que **el sol o la luna pasa justo detrás de una cumbre**, para una foto o simplemente por el espectáculo.

<img src="captures/es/alignement.png" width="300" align="right" alt="Panel de alineación: el Mont Blanc visto desde Chamonix">

1. En la pestaña **Horizonte**, pulse **🎯 Alineación**.
2. Elija el objetivo:
   - **Tocar el relieve**: toque el punto deseado en el perfil del horizonte.
   - **o buscar una cumbre** por su nombre, por ejemplo «Mont Blanc». La aplicación lee su altitud en el modelo del terreno y calcula su dirección y su altura vistas desde el lugar, con la curvatura de la Tierra.
3. Elija los astros: ☀ Sol, ☾ Luna o ambos.
4. La aplicación busca en los **12 meses** siguientes todos los pasos del astro a menos de 1,5° del objetivo.

Para cada paso, la lista indica:
- la fecha y la hora;
- si el astro **sube** o **baja**;
- su posición respecto al objetivo: **centrado en el objetivo**, **disco sobre el objetivo**, o los grados por encima o por debajo;
- para la luna, su fracción iluminada.

Los pasos en negrita son aquellos en los que el disco cubre el objetivo.

<br clear="right">

<img src="captures/es/horizon-alignement.png" width="300" align="right" alt="El sol justo encima del Mont Blanc">

**Pulse un paso** para situarse en su fecha y hora. El diagrama se centra entonces en el objetivo, marcado con una **mira roja**.

En el ejemplo, el 9 de diciembre a las 12:33, el sol pasa aproximadamente 1° por encima del Mont Blanc visto desde Chamonix.

Si la cumbre elegida queda oculta por una montaña más cercana, un aviso lo indica: la alineación no se verá desde este lugar.

> Consejo: cerca de los solsticios, la altura del sol apenas cambia de un día a otro, así que varios días seguidos pueden alinearse. Elija el marcado como «centrado».

<br clear="right">

---

## 7. Cámara

La pestaña **Cámara** superpone a la imagen de la cámara:
- las trayectorias del sol y de la luna;
- la línea del horizonte calculada.

Sostenga el teléfono delante de usted y apunte al paisaje. Una flecha indica hacia qué lado girar para encontrar el sol o la luna.

Hay que permitir el acceso a la cámara. Esta pestaña también necesita los sensores de orientación del teléfono (brújula y acelerómetro). Si la brújula es imprecisa, calíbrela trazando un «8» con el teléfono.

---

## 8. Horas

<img src="captures/es/heures.png" width="300" align="right" alt="Pestaña Horas">

Los datos del día elegido:
- **Sol**: salida y puesta **teóricas** (horizonte plano) y **con relieve**, y duración de la insolación. En el ejemplo, el sol sale a las 08:02 en teoría, pero no supera la montaña hasta las 12:08.
- **Mediodía solar**: hora, altura máxima, acimut.
- **Luna**: fase, fracción iluminada, salida y puesta (con relieve), culminación.
- **Pasos tras el relieve**: cada vez que el sol desaparece tras una cumbre y vuelve a aparecer.
- **El tiempo del día**: cielo, nubes y visibilidad, cada dos horas.
- **Luz**: crepúsculos, hora dorada y hora azul, útiles en fotografía.
- **Días siguientes (con relieve)**: salida y puesta reales de los 7 días siguientes.

<br clear="right">

---

## 9. Lunas, niebla y notificaciones

<img src="captures/es/lunes.png" width="300" align="right" alt="Pestaña Lunas">

### Calendario lunar

En 12 meses, la pestaña muestra:
- las **fases**: luna nueva, cuarto creciente, luna llena, cuarto menguante;
- las **lunas destacadas**:
  - superluna (luna llena en su punto más cercano a la Tierra);
  - microluna;
  - luna azul (segunda luna llena de un mismo mes);
  - **luna de sangre** (eclipse total);
  - eclipses parciales y penumbrales, con su visibilidad desde el lugar.

El filtro **Lunas destacadas** oculta las fases normales. Pulse un evento para situarse en su fecha y hora.

### Notificaciones de lunas destacadas

Con **Avisarme de las lunas destacadas** activado, recibirá una notificación en cada superluna, luna de sangre, eclipse parcial o luna azul:
- la víspera a las 20 h;
- el mismo día a las 8 h;
- aproximadamente una hora antes.

Los eclipses que no se ven desde el lugar no se notifican. **Notificación de prueba** comprueba que las notificaciones llegan bien.

### Niebla y mares de nubes

La tarjeta **Niebla y mares de nubes** muestra las mañanas previstas en los próximos 16 días:
- **Niebla**: está dentro de la capa (visibilidad reducida).
- **Mar de nubes**: la capa está por debajo de usted; es el momento de subir para verla desde arriba.

Se indica la altitud de la capa. El interruptor activa un aviso la víspera a las 20 h. Las previsiones se comprueban dos veces al día, aunque la aplicación esté cerrada.

<br clear="right">

---

## 10. Exportar un lugar y cambiar de idioma

<img src="captures/es/menu-plus.png" width="300" align="right" alt="Menú ⋮: exportar e idioma">

El menú **⋮** de la cabecera ofrece primero exportar el lugar:
- **Compartir un GPX**: el punto, con las direcciones de la salida y la puesta, para abrir en OsmAnd, IGNrando…
- **Guardar el GPX** en una carpeta del teléfono.
- **Abrir en una app de mapas**, en **Google Maps** o en el **Géoportail IGN** (mapas oficiales franceses).
- **Copiar las coordenadas**.

Al final del mismo menú, **Idioma** elige el idioma de la aplicación: francés, inglés (británico o estadounidense), español o alemán. Por defecto, Cimélune sigue el idioma del teléfono; con cualquier otro idioma se muestra en inglés. En inglés estadounidense, las horas se muestran en formato de 12 horas (2:53 PM). En Android 13 y posteriores, el idioma también se puede ajustar en los ajustes del teléfono, en la página de la aplicación.

<br clear="right">

---

## 11. Uso sin conexión

Los **lugares favoritos** (♡) siguen disponibles **sin conexión**, algo útil en la montaña. Al añadir un favorito, la aplicación guarda en el teléfono:
- el relieve: horizonte y 3D;
- el mapa 3D, en Plano y en Topo;
- el mapa 2D alrededor del lugar (hasta el zoom 16);
- la última previsión meteorológica;
- la zona horaria.

Calcule unos 8 MB por favorito.

En la búsqueda, cada favorito muestra su estado:
- **✓ Disponible sin conexión**;
- **Preparando el uso sin conexión…**;
- **Sin conexión: esperando la red**: faltan datos, que se descargarán en cuanto vuelva la red.

Los datos de un favorito se actualizan cada vez que la aplicación se abre con conexión. Se borran al quitar el lugar de favoritos.

Los cálculos del sol, de la luna y del calendario se hacen siempre en el teléfono: funcionan en cualquier lugar, aunque no sea favorito. Sin conexión, solo faltarán el relieve y los mapas de un lugar que no sea favorito.

---

## 12. Preguntas frecuentes

**¿Por qué la salida «con relieve» es tan tardía?**
Es la hora a la que el sol supera realmente las montañas, visto desde el lugar a la altura de los ojos. En el fondo de un valle, la diferencia con la salida teórica puede superar varias horas en invierno.

**El sol está «visible», pero no lo veo.**
«Visible» significa que ninguna montaña lo tapa. La banda indica «sol velado» cuando las nubes o la niebla previstas lo ocultan.

**La brújula está desviada.**
Calíbrela trazando un «8» con el teléfono, lejos de objetos metálicos. La aplicación ya corrige la declinación magnética, es decir, la diferencia entre el norte magnético y el norte geográfico.

**El relieve no se carga.**
Hace falta conexión la primera vez, salvo que el lugar sea favorito. Si hay un error, el botón ↻ de la cabecera vuelve a intentarlo.

**¿Qué precisión tiene?**
- Posición del sol: unos 0,01° (algoritmo de la NOAA, la agencia estadounidense de océanos y atmósfera).
- Posición de la luna: unas centésimas de grado (método de Meeus).
- Relieve: modelo del terreno con una resolución de unos 30 m. Una cumbre muy afilada puede quedar algo subestimada: las horas de paso tras las crestas son precisas a unos minutos.
