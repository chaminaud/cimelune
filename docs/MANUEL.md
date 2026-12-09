# Manuel d'utilisation de Cimélune

🇫🇷 Français · [🇬🇧 English](MANUAL.en.md) · [🇪🇸 Español](MANUAL.es.md) · [🇩🇪 Deutsch](MANUAL.de.md)

Cimélune montre où se trouvent le soleil et la lune, pour un lieu, une date et une heure, **en tenant compte des montagnes**.
On sait ainsi à quelle heure le soleil passe réellement la crête, quand une terrasse sera à l'ombre, ou quel soir la lune se lèvera juste derrière un sommet.

Les captures ont été prises à Chamonix le 9 décembre 2026.

---

## Sommaire

1. [Prise en main](#1-prise-en-main)
2. [Choisir un lieu](#2-choisir-un-lieu)
3. [Carte 2D](#3-carte-2d)
4. [Relief 3D et vue sur place](#4-relief-3d-et-vue-sur-place)
5. [Horizon](#5-horizon)
6. [Alignement avec un sommet](#6-alignement-avec-un-sommet)
7. [Caméra](#7-caméra)
8. [Heures](#8-heures)
9. [Lunes, brouillard et notifications](#9-lunes-brouillard-et-notifications)
10. [Exporter un lieu et changer de langue](#10-exporter-un-lieu-et-changer-de-langue)
11. [Utilisation hors ligne](#11-utilisation-hors-ligne)
12. [Questions fréquentes](#12-questions-fréquentes)

---

## 1. Prise en main

Le haut de l'écran est commun à tous les onglets.

<img src="captures/fr/heures.png" width="300" align="right" alt="Bandeau commun et onglet Heures">

**Ligne du lieu**
- Nom du lieu, fuseau horaire, altitude, et état du relief (« relief pris en compte » une fois les montagnes chargées).
- ♡ : ajoute le lieu aux favoris ou l'en retire (voir [Utilisation hors ligne](#11-utilisation-hors-ligne)).
- 🔍 : recherche un lieu.
- ⋮ : exporte le lieu et change la langue (voir [chapitre 10](#10-exporter-un-lieu-et-changer-de-langue)).
- ⊙ : utilise votre position GPS.

**Date et heure**
- `‹` `›` : jour précédent ou suivant. `«` `»` : mois précédent ou suivant.
- Un appui sur la date ouvre un calendrier.
- **Maint.** revient à maintenant.
- Le curseur règle l'heure. La partie orange correspond au jour, la partie bleue à la nuit.
- ▶ anime la journée en accéléré.

**Bandeau bleu**
- ☀ : direction (azimut) et hauteur du soleil, et « visible » ou « masqué » s'il est caché par le relief.
- Lune : position, part éclairée, et « visible » ou « masquée ».
- Temps prévu à l'heure choisie. « soleil voilé » signale un soleil levé mais caché par les nuages ou le brouillard.

En bas, cinq onglets : **Carte**, **Horizon**, **Caméra**, **Heures**, **Lunes**.
Chaque onglet garde ses réglages et son cadrage quand on passe à un autre.

<br clear="right">

---

## 2. Choisir un lieu

<img src="captures/fr/recherche.png" width="300" align="right" alt="Recherche, favoris et lieux récents">

**Par la recherche** (🔍)
- Tapez quelques lettres : les suggestions arrivent pendant la frappe.
- Adresses, communes et **sommets** en France viennent de l'IGN. Les villes du monde viennent d'Open-Meteo.
- Les lieux proches du lieu actuel sont proposés en premier.
- Sans saisie, la fenêtre affiche vos **Favoris** et vos **Récents** (les 15 derniers lieux choisis).
  - ✕ retire un lieu de l'historique.
  - **Effacer** vide tout l'historique.
  - Le cœur ajoute un lieu aux favoris.

**Sur la carte** : un **appui long** choisit le point touché, en 2D comme en 3D.

**Par le GPS** : le bouton ⊙ prend votre position. L'application demande d'abord l'autorisation de localisation.

<br clear="right">

---

## 3. Carte 2D

<img src="captures/fr/carte-2d.png" width="300" align="right" alt="Carte 2D avec les courses du soleil et de la lune">

La carte OpenStreetMap montre, autour du lieu (repère rouge) :
- **la course du soleil** : trait orange épais, avec un point par heure ;
- **la course de la lune** : tirets blancs ;
- **les directions du lever et du coucher réels**, relief compris : jaune pour le lever, orange pour le coucher ;
- **le soleil et la lune à l'heure choisie** ;
- **l'ombre portée** d'un objet dont on choisit la hauteur, à l'échelle de la carte. Pratique pour un arbre, une maison ou un mur.

**Gestes**
- Glisser : déplacer la carte.
- Pincer : zoomer.
- Deux doigts : tourner la carte.
- Appui long : choisir le lieu.

**Boussole** (en haut à droite), à chaque appui :
1. Nord en haut.
2. **La carte suit la boussole** : elle tourne avec le téléphone, à plat ou tenu droit.
3. Retour au nord.

<br clear="right">

### Le menu ☰

<img src="captures/fr/menu-carte.png" width="300" align="right" alt="Menu de la carte">

Le bouton en haut à gauche indique la vue en cours (« 2D », « 3D » ou « 3D · sur place ») et ouvre le menu :
- **Vue** : 2D, 3D ou 👁 Sur place.
- **Courses** : afficher ou masquer celle du ☀ soleil et celle de la ☾ lune.
- **Ombre portée** (en 2D) : aucune, personne (1,8 m), maison (10 m), arbre ou immeuble (30 m), tour ou falaise (100 m).
- **Fond de carte** et **Relief** (en 3D) : voir plus bas.
- **Aide** : rappel des gestes et des couleurs.

Un appui à côté du menu le referme.

<br clear="right">

---

## 4. Relief 3D et vue sur place

<img src="captures/fr/carte-3d.png" width="300" align="right" alt="Relief 3D éclairé par le soleil">

### Vue 3D

Le relief est affiché sur 10 km de côté, posé sur un socle.
- La carte (**Plan** ou **Topo**) est plaquée sur le relief.
- Le relief est **éclairé par le soleil à l'heure choisie**. Les zones sombres sont à l'ombre des montagnes : faites glisser l'heure pour voir les ombres bouger.
- Le **dôme** au-dessus du lieu montre les courses du soleil (points jaunes) et de la lune (points blancs), avec les heures.

**Gestes**
- Glisser horizontalement : tourner autour du lieu.
- Glisser verticalement : incliner la vue.
- Pincer : se rapprocher ou s'éloigner.
- Appui long sur le relief : choisir ce point comme lieu.

La caméra reste au-dessus du relief et garde le lieu en vue : si un versant le cache, elle monte d'elle-même.

**Réglages** (menu ☰)
- **Fond de carte** : Plan (OpenStreetMap) ou Topo (OpenTopoMap, avec courbes de niveau).
- **Relief** : exagération verticale ×1, ×1,5 ou ×2, pour mieux lire un relief doux.

<br clear="right">

### Vue sur place

<img src="captures/fr/vue-sur-place.png" width="300" align="right" alt="Vue sur place, à hauteur d'homme">

**👁 Sur place** place la caméra à hauteur d'homme, sur le lieu :
- le relief est à l'échelle réelle, sans exagération ;
- les montagnes lointaines, au-delà des 5 km affichés, se dessinent en silhouette sur l'horizon ;
- glisser pour regarder autour de soi, pincer pour zoomer ;
- avec la boussole en mode « suit », la vue suit l'orientation du téléphone.

### Brouillard et mer de nuages

Si la météo prévoit du brouillard ou une mer de nuages à l'heure choisie, une nappe blanche s'affiche à l'altitude de la couche. Dans le brouillard, la vue sur place est voilée selon la visibilité prévue.

<br clear="right">

---

## 5. Horizon

<img src="captures/fr/horizon.png" width="300" align="right" alt="Diagramme d'horizon">

Le diagramme représente **le ciel tel qu'on le voit depuis le lieu** :
- en abscisse, la direction (azimut : E, SE, S, SO…) ;
- en ordonnée, la hauteur au-dessus de l'horizon, en degrés.

Ce qu'on y voit :
- **en vert foncé**, le profil des montagnes, calculé sur 40 km à la ronde avec la courbure de la Terre ;
- **en trait plein jaune**, la course du soleil le jour choisi, avec les heures ;
- **en tirets**, les courses aux solstices (orange pour l'été, bleu pour l'hiver), qui encadrent toutes les courses de l'année ;
- **en pointillés**, la course de la lune.

Le soleil n'éclaire le lieu que lorsque sa course passe **au-dessus** du profil vert. Sur la capture, en décembre à Chamonix, il ne dépasse les montagnes qu'entre 12 h et 16 h environ.

**Gestes**
- Glisser : tourner.
- Pincer : élargir ou resserrer le champ.

<br clear="right">

---

## 6. Alignement avec un sommet

Trouvez les jours où **le soleil ou la lune passe juste derrière un sommet**, pour une photo ou simplement pour le spectacle.

<img src="captures/fr/alignement.png" width="300" align="right" alt="Panneau d'alignement : Mont Blanc vu de Chamonix">

1. Dans l'onglet **Horizon**, appuyez sur **🎯 Alignement**.
2. Choisissez la cible :
   - **Toucher le relief** : touchez le point visé sur le profil d'horizon.
   - **ou chercher un sommet** par son nom, par exemple « Mont Blanc ». L'application lit son altitude sur le modèle de terrain et calcule sa direction et sa hauteur vues du lieu, courbure de la Terre comprise.
3. Choisissez les astres : ☀ Soleil, ☾ Lune, ou les deux.
4. L'application cherche sur **12 mois** tous les passages de l'astre à moins de 1,5° de la cible.

Pour chaque passage, la liste indique :
- la date et l'heure ;
- si l'astre **monte** ou **descend** ;
- sa position par rapport à la cible : **centré sur la cible**, **disque sur la cible**, ou l'écart en degrés au-dessus ou au-dessous ;
- pour la lune, sa part éclairée.

Les passages en gras sont ceux où le disque recouvre la cible.

<br clear="right">

<img src="captures/fr/horizon-alignement.png" width="300" align="right" alt="Soleil juste au-dessus du Mont Blanc">

Un **appui sur un passage** place la date et l'heure dessus. Le diagramme se centre alors sur la cible, marquée d'une **mire rouge**.

Sur l'exemple, le 9 décembre à 12 h 33, le soleil passe environ 1° au-dessus du Mont Blanc vu de Chamonix.

Si le sommet choisi est caché par une montagne plus proche, un avertissement l'indique : l'alignement ne se verra pas depuis ce lieu.

> Astuce : près des solstices, le soleil change peu de hauteur d'un jour à l'autre. Plusieurs jours de suite peuvent donc s'aligner : choisissez celui marqué « centré ».

<br clear="right">

---

## 7. Caméra

L'onglet **Caméra** superpose à l'image de l'appareil photo :
- la course du soleil et de la lune ;
- la ligne d'horizon calculée.

Tenez le téléphone devant vous et visez le paysage. Une flèche indique de quel côté tourner pour trouver le soleil ou la lune.

Il faut autoriser l'accès à l'appareil photo. Cet onglet a aussi besoin des capteurs d'orientation du téléphone (boussole et accéléromètre). Si la boussole est imprécise, calibrez-la en décrivant un « 8 » avec le téléphone.

---

## 8. Heures

<img src="captures/fr/heures.png" width="300" align="right" alt="Onglet Heures">

Les chiffres du jour choisi :
- **Soleil** : lever et coucher **théoriques** (horizon plat) et **avec relief**, durée d'ensoleillement. Sur l'exemple, le soleil se lève à 8 h 02 en théorie, mais ne passe la montagne qu'à 12 h 08.
- **Midi solaire** : heure, hauteur maximale, azimut.
- **Lune** : phase, part éclairée, lever et coucher (avec relief), culmination.
- **Passages derrière le relief** : chaque disparition et réapparition du soleil derrière un sommet.
- **Météo du jour** : ciel, nuages et visibilité, toutes les deux heures.
- **Lumière** : crépuscules, heure dorée et heure bleue, utiles en photo.
- **Jours suivants (avec relief)** : lever et coucher réels des 7 jours suivants.

<br clear="right">

---

## 9. Lunes, brouillard et notifications

<img src="captures/fr/lunes.png" width="300" align="right" alt="Onglet Lunes">

### Calendrier lunaire

Sur 12 mois, l'onglet liste :
- les **phases** : nouvelle lune, premier quartier, pleine lune, dernier quartier ;
- les **lunes remarquables** :
  - super lune (pleine lune au plus près de la Terre) ;
  - micro lune ;
  - lune bleue (deuxième pleine lune d'un même mois) ;
  - **lune de sang** (éclipse totale) ;
  - éclipses partielles et par la pénombre, avec leur visibilité depuis le lieu.

Le filtre **Lunes remarquables** masque les simples phases. Un appui sur un événement place la date et l'heure dessus.

### Notifications des lunes remarquables

Avec **Me prévenir des lunes remarquables** activé, vous recevez une notification à chaque super lune, lune de sang, éclipse partielle ou lune bleue :
- la veille à 20 h ;
- le jour même à 8 h ;
- environ une heure avant.

Les éclipses invisibles depuis le lieu ne sont pas notifiées. **Notification de test** vérifie que les notifications arrivent bien.

### Brouillard et mers de nuages

La carte **Brouillard et mers de nuages** liste les matins prévus sur 16 jours :
- **Brouillard** : vous êtes dans la couche (visibilité réduite).
- **Mer de nuages** : la couche est sous vous, le moment de monter pour la voir d'en haut.

L'altitude de la couche est indiquée. L'interrupteur active une notification la veille à 20 h. Les prévisions sont vérifiées deux fois par jour, même application fermée.

<br clear="right">

---

## 10. Exporter un lieu et changer de langue

<img src="captures/fr/menu-plus.png" width="300" align="right" alt="Menu ⋮ : export et langue">

Le menu **⋮** du bandeau propose d'abord d'exporter le lieu :
- **Partager un GPX** : le point, avec les directions du lever et du coucher, à ouvrir dans IGNrando, OsmAnd…
- **Enregistrer le GPX** dans un dossier du téléphone.
- **Ouvrir dans une app de carte**, dans **Google Maps** ou sur le **Géoportail IGN**.
- **Copier les coordonnées**.

En bas du même menu, **Langue** choisit la langue de l'application : français, anglais (britannique ou américain), espagnol ou allemand. Par défaut, Cimélune suit la langue du téléphone ; une autre langue que celles-ci donne l'anglais. En anglais américain, les heures s'affichent sur 12 heures (2:53 PM). Sur Android 13 et plus, la langue se règle aussi dans les paramètres du téléphone, à la page de l'application.

<br clear="right">

---

## 11. Utilisation hors ligne

Les **lieux favoris** (♡) restent consultables **sans réseau**, ce qui est utile en montagne. En ajoutant un favori, l'application garde sur le téléphone :
- le relief : horizon et 3D ;
- la carte 3D, en Plan et en Topo ;
- la carte 2D autour du lieu (jusqu'au zoom 16) ;
- la dernière prévision météo ;
- le fuseau horaire.

Comptez environ 8 Mo par favori.

Dans la recherche, chaque favori indique son état :
- **✓ Disponible hors ligne** ;
- **Préparation hors ligne…** ;
- **Hors ligne : en attente du réseau** : il manque des données, elles seront téléchargées dès que le réseau revient.

Les données d'un favori sont mises à jour à chaque lancement avec réseau. Elles sont supprimées quand on retire le lieu des favoris.

Les calculs du soleil, de la lune et du calendrier se font toujours sur le téléphone : ils marchent partout, même pour un lieu qui n'est pas en favori. Sans réseau, seuls le relief et les cartes d'un lieu non favori manqueront.

---

## 12. Questions fréquentes

**Pourquoi le lever « avec relief » est-il si tard ?**
C'est l'heure où le soleil passe réellement au-dessus des montagnes, vu depuis le lieu, à hauteur d'yeux. En fond de vallée, l'écart avec le lever théorique peut dépasser plusieurs heures en hiver.

**Le soleil est « visible » mais je ne le vois pas.**
« Visible » signifie qu'aucune montagne ne le cache. Le bandeau indique « soleil voilé » quand les nuages ou le brouillard prévus le masquent.

**La boussole est décalée.**
Calibrez-la en décrivant un « 8 » avec le téléphone, loin des objets métalliques. L'application corrige déjà la déclinaison magnétique, c'est-à-dire l'écart entre le nord magnétique et le nord géographique.

**Le relief ne se charge pas.**
Il faut du réseau la première fois, ou que le lieu soit en favori. En cas d'erreur, le bouton ↻ du bandeau relance le chargement.

**Quelle précision ?**
- Position du soleil : environ 0,01° (algorithme de la NOAA, l'agence américaine d'océanographie et de météorologie).
- Position de la lune : quelques centièmes de degré (méthode de Meeus).
- Relief : modèle de terrain d'environ 30 m de résolution. Un sommet très effilé peut être un peu sous-estimé : les heures de passage derrière les crêtes sont précises à quelques minutes près.
