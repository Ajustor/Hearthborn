# Journal des versions

## 0.7.0 — 2026-12-20

API `hearthborn-api` 0.7.0 : `HearthbornClientApi.bellyLayer` et `extractBelly`, pour dessiner le ventre d'une future
mère sur le modèle d'un PNJ d'un autre mod, avec sa propre texture.

### Corrections

- Les compagnes de Mushoku enceintes montrent leur ventre (il restait plat)

## 0.6.1 — 2026-12-15

### Changements

- Avec les coupes en 3D, le skin n'a plus de cheveux peints : on ne voit que la coupe en 3D (un crâne rasé garde son
  ombre). Les coupes courtes couvrent maintenant la nuque.

## 0.6.0 — 2026-12-14

API `hearthborn-api` 0.6.0 : `HearthbornClientApi.humanLayer` et `extractHuman`, pour dessiner la coupe en 3D (et
l'accessoire, les parties de race) sur le modèle d'un PNJ d'un autre mod.

### Nouveautés

- Les citoyens de MineCities portent leur coupe en 3D

## 0.5.0 — 2026-12-14

### Nouveautés

- Les coupes sont en 3D : mèches, frange, queue de cheval, chignon et tresses dépassent de la tête ; elles prennent la
  couleur des cheveux et leur teinture, et s'effacent sous un casque. Une option du client les remet à plat
- Ciseaux de barbier (cisailles et pépite d'or) : un écran pour les cheveux seulement, où l'on fait sa coupe réglage
  par réglage (longueur, frange, volume, arrière, crête), sa teinture et sa pilosité

## 0.4.0 — 2026-12-14

API `hearthborn-api` 0.4.0 : `Appearance` gagne `accessory`, `marks`, `hairDye` et `outfitColor` (l'ancien
constructeur reste).

### Nouveautés

- Éditeur : cinq coupes (tresses, chignon, carré, bouclés, crête), trois pilosités (bouc, barbe de trois jours,
  favoris), trois tenues (robe longue, tablier, cape de voyage)
- Accessoires : lunettes, boucles d'oreilles, bandeau, fleur, écharpe
- Marques du visage : taches de rousseur, grain de beauté, cicatrice, joues rosées
- Teinture des cheveux (elle ne s'hérite pas) et couleur de la tenue, parmi les seize couleurs du jeu
- L'éditeur est centré ; le personnage ne suit plus la souris, on le tourne en le faisant glisser ou avec les flèches

## 0.3.0 — 2026-12-13

API `hearthborn-api` 0.3.0 (sans changement depuis 0.2.0).

### Nouveautés

- Deux joueurs mariés partagent leur point de réapparition (réglage `sharedRespawn`)

## 0.2.0 — 2026-12-13

API `hearthborn-api` 0.2.0 (ajouts seulement).

### Nouveautés

- Les mods compagnons font de leurs PNJ des humains par un adaptateur, sans que leurs entités dépendent de Hearthborn
- Un mod qui décide lui-même de ses couples et de ses naissances (comme MineCities) peut les inscrire : Hearthborn
  tient l'arbre et transmet les gènes
- Le skin génétique d'un humain peut se poser sur le modèle propre d'un mod
- Un PNJ humain mort pour de bon laisse son ou sa partenaire libre
- Les PNJ humains reçoivent leur génome et leur apparence dès leur apparition, éventuellement fixés par leur mod

## 0.1.0 — 2026-12-12

Première version, pour Minecraft 26.3 (Fabric). API `hearthborn-api` 0.1.0.

### Nouveautés

- Éditeur de personnage à la première connexion (puis miroir ou touche `H`) : sexe, carrure, poitrine réglable pour
  tous les corps, taille, peau, cheveux, yeux, visage, coupe, pilosité, tenue
- Un génome visible hérité des deux parents : mélange et mutation pour les traits continus, Mendel pour les traits rares
- Les couples : bouquet, bague de fiançailles, alliance, papiers de divorce ; tout couple peut avoir un enfant
- Neuf jours de grossesse avec ventre, effets quotidiens et envies ; naissance, prénom, adoption
- Les enfants grandissent, suivent leurs parents et aident au foyer (récolte, bois, pêche, mine, garde) jusqu'au coffre
  du foyer
- Les enfants adultes se marient entre eux, d'eux-mêmes ou par un mariage arrangé ; générations successives
- La parenté calculée sur l'arbre : les proches ne peuvent pas se marier, la consanguinité fait ressortir les récessifs
- Réglages serveur (config/hearthborn.json), réglages client (Mod Menu), français et anglais
- API publique : gènes, races (code ou data packs), parties du corps, couches de texture, contraintes de l'éditeur,
  événements, PNJ humains, choix de l'entité qui naît
