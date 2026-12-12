<!--
La description des pages Modrinth et CurseForge (les deux acceptent ce Markdown). À coller dans la description du
projet ; le résumé court est en tête de chaque langue. Captures conseillées (build/run/clientGameTest/screenshots,
après ./gradlew runClientGameTest) : l'éditeur, une famille, le livre de famille, le menu d'un enfant, la troisième
génération.

Résumé court (Modrinth, 256 caractères max) :
Customisable humans, couples and families: children inherit a visible genome from both parents, grow up, help at home and start families of their own.

Catégories : Social, Game Mechanics, Mobs. Environnement : client et serveur requis. Licence : MIT.
-->

# Hearthborn

**Customisable humans, couples and families.** Children inherit a visible genome from both parents, grow up, help at
home and start families of their own. *(Version française plus bas.)*

## Features

- **Character editor** on first join: sex, shoulders, hips, a chest slider for every body (trans characters
  welcome), height, skin, hair, eyes, face, haircut, facial hair, outfit. Vanilla 64×64 style; everyone sees everyone
  else's look in multiplayer.
- **Genetics you can see**: height, skin, hair, eyes and face are genes. Children blend their parents with a little
  mutation; rare Mendelian traits (left-handedness, heterochromia, infertility) skip generations.
- **Couples**: bouquet, engagement ring, wedding ring, and divorce papers. Marriage is not required to have a child.
- **Nine-day pregnancy** with a growing belly, daily effects and food cravings, then naming the baby. Same-body
  couples and single players can adopt.
- **Children** grow from baby to adult, follow you or stay home, and **do chores**: harvesting (and replanting),
  chopping wood, fishing, mining exposed ores, guarding the house. Everything goes to the household chest.
- **Generations**: adult children court and marry each other, on their own or through an arranged marriage, and have
  children of their own. The family book shows the whole tree.
- **Kinship and inbreeding**: close relatives (first cousins by default) cannot marry; children of related parents
  show recessive traits more often.
- **Server settings** for realism: mutation, allele frequencies, disabled genes, pregnancy length, growth speed,
  kinship threshold, NPC birth rate and population cap, child permadeath.
- **English and French.**

## For mod developers

A public, separately versioned API (`hearthborn-api`): register genes, races (also from data packs), body parts and
texture layers (resource packs), editor constraints, events (birth, marriage, coming of age, look change), and turn
your own NPCs into full humans who can marry, carry a child and pass on their genes.
[API documentation](https://github.com/Ajustor/Hearthborn/blob/main/docs/API.en.md).

Integration with **Mushoku** (its races, hybrids and racial traits) is coming with its next release.

## Requirements

Minecraft 26.3, Fabric Loader 0.19.5+, Fabric API. **Required on both server and clients.** Mod Menu is optional.

---

# Hearthborn (français)

**Des humains personnalisables, des couples et des familles.** Les enfants héritent d'un génome visible de leurs deux
parents, grandissent, aident au foyer et fondent leur propre famille.

## Ce que fait le mod

- **Éditeur de personnage** à la première connexion : sexe, épaules, hanches, poitrine réglable pour tous les corps
  (personnages trans bienvenus), taille, peau, cheveux, yeux, visage, coupe, pilosité, tenue. Style vanilla 64×64 ;
  chacun voit l'apparence des autres en multijoueur.
- **Une génétique qui se voit** : taille, peau, cheveux, yeux et visage sont des gènes. Les enfants mélangent leurs
  parents avec une légère mutation ; les traits mendéliens rares (gaucher, hétérochromie, infertilité) sautent des
  générations.
- **Les couples** : bouquet, bague de fiançailles, alliance, et papiers de divorce. Pas besoin d'être mariés pour
  avoir un enfant.
- **Neuf jours de grossesse** : ventre qui grandit, effets quotidiens et envies, puis le prénom du bébé. Les couples de
  même corps et les joueurs seuls adoptent.
- **Les enfants** grandissent du bébé à l'adulte, vous suivent ou restent à la maison, et **aident au foyer** :
  récolte (et replantation), bois, pêche, minerais à découvert, garde de la maison. Tout va au coffre du foyer.
- **Les générations** : les enfants adultes se fréquentent et se marient entre eux, d'eux-mêmes ou par un mariage
  arrangé, et ont leurs propres enfants. Le livre de famille montre tout l'arbre.
- **Parenté et consanguinité** : les proches (jusqu'aux cousins germains par défaut) ne peuvent pas se marier ; les
  enfants de parents apparentés montrent plus souvent les traits récessifs.
- **Réglages serveur** pour doser le réalisme : mutation, fréquences d'allèles, gènes désactivés, durée de grossesse,
  croissance, seuil de parenté, natalité et population des PNJ, mort définitive des enfants.
- **En français et en anglais.**

## Pour les développeurs de mods

Une API publique versionnée à part (`hearthborn-api`) : gènes, races (aussi en data pack), parties du corps et couches
de texture (packs de ressources), contraintes de l'éditeur, événements (naissance, mariage, passage à l'âge adulte,
changement d'apparence), et vos propres PNJ deviennent des humains qui se marient, portent un enfant et transmettent
leurs gènes. [Documentation de l'API](https://github.com/Ajustor/Hearthborn/blob/main/docs/API.md).

L'intégration avec **Mushoku** (ses races, hybrides et traits raciaux) arrive avec sa prochaine version.

## Prérequis

Minecraft 26.3, Fabric Loader 0.19.5+, Fabric API. **Requis sur le serveur et sur les clients.** Mod Menu est
facultatif.
