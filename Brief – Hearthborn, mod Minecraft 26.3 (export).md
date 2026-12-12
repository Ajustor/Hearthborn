# Brief – Hearthborn, mod Minecraft 26.3

Dec 12, 2026 · @Alexandre Gambier

## Vision

Un mod Fabric pour Minecraft Java 26.3 qui transforme les joueurs en personnages personnalisables, capables de se marier entre eux, d'avoir des enfants et de leur transmettre un héritage génétique visible sur plusieurs générations. Nom **: Hearthborn (identifiant de mod : hearthborn**).

La référence est [Minecraft Comes Alive Reborn](https://github.com/Luke100000/minecraft-comes-alive) pour le mariage, les enfants et la génétique. Contrairement à MCA, les villageois vanilla ne sont pas touchés : seul le modèle du joueur change. Le mod reprend ces concepts sans réutiliser le code ni les assets de MCA.

Quatre piliers :

- **Personnalisation du joueur** : le joueur modifie son propre corps et son apparence, pas seulement son skin.
- **Famille** : mariage entre joueurs, enfants PNJ nommables qui grandissent jusqu'à l'âge adulte.
- **Génétique** : chaque enfant hérite d'un génome issu de ses deux parents, ce qui rend chaque lignée unique.
- **Extensibilité** : une API permet à tes autres mods d'ajouter gènes, races et éléments visuels (oreilles animales, queues, teintes de peau imposées par la race).

## Cible technique

Le mod vise Minecraft Java 26.3 (game drop « Wilderness Bound », sorti le 15 septembre 2026) sur Fabric uniquement. Pas de port NeoForge prévu en v1.

| Élément | Choix | Remarque |
| --- | --- | --- |
| Loader | Fabric Loader 0.19.5+ | Version stable recommandée par Fabric pour 26.3 |
| Build | Fabric Loom 1.17, Gradle 9.6.0 | Selon l'annonce Fabric pour 26.3 |
| API | Fabric API (version 26.3) | Networking, data attachments, events, rendu des entités |
| Noms du code | Noms officiels de Mojang | Le jeu n'est plus obfusqué depuis la série 26.x |
| Java | Java 25 | À vérifier dans le template Fabric |
| Config | Fichier JSON + écran de config (Mod Menu en option) | Dépendance optionnelle |

Points d'attention propres à 26.x : les blocs et items doivent recevoir leur identifiant de registre avant construction, et 26.3 charge les recettes avec les registres (une recette invalide bloque le monde). Le rendu change à chaque version : isoler tout le code client derrière une couche d'abstraction.

Source : [Fabric for Minecraft 26.3](https://fabricmc.net/2026/09/15/263.html).

## Périmètre fonctionnel

La v1 couvre trois blocs : l'éditeur de personnage du joueur, les relations entre joueurs et les enfants. Les villageois vanilla ne sont pas modifiés. La génétique et l'intégration avec tes autres mods ont leurs propres sections.

### Éditeur de personnage du joueur

- Ouvert à la première connexion, puis via un objet (miroir) ou une touche.
- Corps : sexe, taille (ex. 0,85 à 1,10 × la taille vanilla), corpulence, largeur d'épaules et de hanches.
- Teintes : peau, cheveux, yeux, via des curseurs liés aux gènes (voir génétique). Une race fournie par un autre mod peut imposer ou borner ces teintes.
- Couches : coupe de cheveux, pilosité faciale, tenue, accessoires, choisis dans une bibliothèque extensible par resource pack et par d'autres mods (oreilles animales, queues, cornes).
- Option « utiliser mon skin Mojang » pour les joueurs qui ne veulent pas du système.
- Apparence synchronisée en multijoueur et visible par les clients qui ont le mod.

### Relations et mariage

1. Un joueur envoie une demande de relation à un autre joueur (objet bouquet), qui l'accepte ou la refuse.
2. Fiançailles avec une bague, puis mariage avec un anneau. Chaque étape exige la confirmation des deux joueurs.
3. Le mariage est inscrit dans l'arbre généalogique ; le couple peut partager un foyer et un point de réapparition.

Divorce possible via un objet, à l'initiative d'un seul des deux joueurs.

### Enfants

- Les enfants sont une nouvelle entité PNJ humaine qui utilise le même modèle que les joueurs. Ce ne sont pas des villageois.
- Les deux parents choisissent d'avoir un enfant : le joueur au corps féminin tombe enceinte (voir Grossesse). À la naissance, le bébé apparaît sous forme d'objet à porter, puis devient une entité.
- Les parents choisissent le prénom ; le sexe est tiré au sort.
- Croissance par stades : bébé, enfant, adolescent, adulte. Durée configurable (ex. 4 jours Minecraft par stade).
- Tâches pour les enfants et adolescents : récolter, couper du bois, pêcher, miner, garder la maison.
- Adulte : l'enfant reste un PNJ du foyer et peut se marier avec l'enfant adulte d'une autre famille, ce qui prolonge les lignées.
- Adoption d'un enfant PNJ possible, sans héritage génétique.
- Arbre généalogique consultable dans un livre.

### Grossesse

Quand un couple choisit d'avoir un enfant, le joueur qui a choisi un corps féminin tombe enceinte pour 9 jours Minecraft (configurable). Son ventre s'arrondit jour après jour et un effet lié à la grossesse s'applique chaque jour.

1. Les deux joueurs confirment la demande d'enfant (menu de couple). Option serveur : délai de recharge entre deux grossesses.
2. Le génome de l'enfant est calculé tout de suite et stocké avec la grossesse, pour que le résultat ne change pas d'ici la naissance.
3. Chaque matin du jeu, le stade de grossesse avance d'un jour : le ventre grossit et l'effet du jour s'applique.
4. Le jour 9, les contractions annoncent l'accouchement ; le bébé naît près de la mère, et le partenaire est prévenu s'il est connecté.

| Jour | Ventre | Effet appliqué | Exemple vanilla |
| --- | --- | --- | --- |
| 1 | Aucun changement | Nausées matinales courtes | Nausée 10 s au réveil |
| 2 | Aucun changement | Faim accrue | Faim légère 60 s |
| 3 | Très léger | Fatigue | Lenteur de minage I pendant 2 min |
| 4 | Léger | Envies alimentaires : un aliment au hasard donne un bonus | Régénération I 10 s en mangeant l'aliment voulu |
| 5 | Visible | Sautes d'humeur (message et particules) | Aucun effet de statut |
| 6 | Visible | Souffle court | Lenteur I en sprint |
| 7 | Marqué | Dos fatigué | Lenteur I permanente, saut réduit |
| 8 | Très marqué | Besoin de repos | Lenteur I ; dormir donne Régénération I |
| 9 | Maximal | Contractions puis accouchement | Lenteur II jusqu'à la naissance |

Les effets sont définis en JSON (data pack) : chaque serveur et chaque mod compagnon peut les modifier ou les désactiver, jour par jour. Un indicateur discret dans l'inventaire montre le jour en cours.

Cas particuliers :

- **Mort de la mère** : la grossesse est conservée (comportement par défaut, configurable).
- **Déconnexion** : le compteur avance selon les jours du monde, joueur connecté ou non (option : seulement quand elle est connectée).
- **Armure** : le plastron s'adapte au ventre ou se masque à partir du jour 5 (option).

## Système génétique

Chaque joueur et chaque enfant porte un génome stocké côté serveur. L'apparence est calculée à partir du génome, jamais l'inverse. L'éditeur du joueur modifie donc ses gènes, qu'il transmettra ensuite.

### Gènes de la v1

| Gène | Type | Effet visible | Règle d'héritage |
| --- | --- | --- | --- |
| Taille | Continu 0–1 | Échelle du modèle | Mélange + mutation |
| Corpulence | Continu 0–1 | Largeur du torse et des membres | Mélange + mutation |
| Mélanine | Continu 0–1 | Teinte de peau | Mélange + mutation |
| Pigment cheveux (foncé) | Continu 0–1 | Brun → noir | Mélange + mutation |
| Pigment cheveux (roux) | Continu 0–1 | Nuance rousse | Mélange + mutation |
| Couleur des yeux | Continu 0–1 (2 axes) | Teinte de l'iris | Mélange + mutation |
| Visage | Continu 0–1 | Variante de visage parmi N | Mélange + mutation |
| Gaucher | Allèles A/a | Main dominante | Mendélien, récessif |
| Hétérochromie | Allèles A/a | Yeux de deux couleurs | Mendélien, récessif rare |
| Fertilité | Allèles A/a | Infertile si aa | Mendélien, récessif |

Cette liste est la base : les mods compagnons ajoutent leurs propres gènes, comme la race ou la forme des oreilles (voir Intégration avec d'autres mods).

### Règles d'héritage

Pour un gène continu, l'enfant reçoit un point tiré au hasard entre ses deux parents, plus une petite mutation :

```latex
g_{enfant} = \mathrm{clamp}\big(\,g_A + t\,(g_B - g_A) + \varepsilon,\; 0,\; 1\big), \quad t \sim U(0,1),\ \varepsilon \sim \mathcal{N}(0,\ 0{,}05)
```

Pour un gène mendélien, chaque parent transmet un de ses deux allèles au hasard ; le trait apparaît si l'enfant reçoit deux allèles récessifs. Les fréquences d'allèles du génome de départ d'un joueur sont configurables.

### Consanguinité

- Le mariage est refusé entre parents proches (parent, enfant, frère ou sœur, demi-frère ou demi-sœur). Les conjoints ne comptent pas comme apparentés.
- Au-delà, un coefficient de consanguinité calculé sur l'arbre généalogique augmente la variance de mutation et la chance d'un trait récessif. Option pour désactiver.

### Paramètres serveur

Écart-type de mutation, fréquences d'allèles, liste des gènes actifs et degré de parenté interdit sont dans la config, pour que les serveurs ajustent le réalisme.

## Intégration avec d'autres mods

Le mod expose une API publique pour que tes autres mods ajoutent du contenu sans le modifier. Tout passe par des points d'extension déclarés, pas par des mixins dans le code du mod.

### Points d'extension

| Extension | Ce qu'un mod compagnon peut faire | Exemple |
| --- | --- | --- |
| Gènes | Déclarer un gène continu ou mendélien, avec sa règle d'héritage | Gène « race », gène « forme des oreilles » |
| Races | Définir une race : palette de peau imposée, gènes fixés ou bornés, parties du corps ajoutées | Race féline : oreilles et queue de chat, peau dans une palette donnée |
| Parties du corps | Ajouter des modèles attachés à des points d'ancrage (tête, dos, bas du dos) | Oreilles animales, queue de renard, cornes |
| Couches de texture | Ajouter des marques ou motifs de peau | Taches, rayures, écailles |
| Contraintes | Restreindre les valeurs proposées dans l'éditeur selon la race ou d'autres gènes | Curseur de peau limité à la palette de la race |
| Événements | Réagir à la naissance, au mariage, au passage à l'âge adulte, au changement d'apparence | Appliquer un bonus de race à la naissance |

### Mécanismes Fabric

- Entrypoint dédié (ex. `hearthborn`) déclaré dans le `fabric.mod.json` du mod compagnon, appelé au démarrage pour enregistrer gènes, races et contraintes.
- Races et parties du corps aussi déclarables en JSON via data packs, pour en ajouter sans code.
- Modèles et textures des parties du corps fournis en ressources (JSON + PNG), positionnés sur les points d'ancrage du modèle humain.
- Événements exposés avec l'API d'événements de Fabric.
- Module `api` publié à part (Maven) et versionné indépendamment ; aucune signature cassée au sein d'une même version majeure.

### Races et héritage

- La race est un gène enregistré par le mod de race. Elle peut fixer ou borner d'autres gènes (ex. mélanine entre 0,1 et 0,3).
- Entre deux races différentes, le mod de race choisit la règle : race d'un parent au hasard, race dominante ou hybride déclaré.
- Si un mod de race est retiré, ses gènes restent dans la sauvegarde mais ne sont plus affichés, pour ne rien perdre à sa réinstallation.

## Compatibilité avec MineCities et Mushoku Tensei

Les villageois de MineCities et les compagnons du mod Mushoku Tensei sont traités comme des joueurs : ils ont un génome, une apparence, peuvent se marier, porter un enfant et transmettre leurs gènes. Les villageois vanilla, eux, restent intacts.

### Principe : l'interface « humain »

L'API expose une interface (ex. `HearthbornHuman`) qu'une entité implémente pour devenir l'équivalent d'un joueur. Elle donne accès au génome, à l'apparence, au sexe choisi, à l'état de grossesse et à la place dans l'arbre généalogique. Tout le code du mod (mariage, grossesse, héritage, rendu) passe par cette interface, jamais par la classe du joueur directement.

La compatibilité vit dans tes deux mods : chacun déclare Hearthborn en dépendance optionnelle et n'active son intégration que si Hearthborn est installé. Hearthborn ne connaît ni MineCities ni Mushoku Tensei.

### Ce que chaque mod apporte

| Sujet | MineCities (villageois) | Mushoku Tensei (compagnons) |
| --- | --- | --- |
| Statut | Humain au même titre qu'un joueur | Humain au même titre qu'un joueur |
| Mariage | Avec un joueur, un compagnon ou un autre villageois | Avec un joueur, un villageois ou un autre compagnon |
| Grossesse | Oui, mêmes 9 jours ; effets adaptés à l'IA (déplacement ralenti, travail réduit) | Oui, mêmes 9 jours ; effets adaptés (moins de combat en fin de grossesse) |
| Génome de départ | Généré à l'apparition du villageois | Généré ou fixé par le type de compagnon |
| Gènes propres | Selon tes besoins (ex. métier préféré) | Traits et capacités héritables (tableau suivant) |
| Entité de l'enfant | Toujours un villageois MineCities dès qu'un des parents en est un | Compagnon si un parent en est un (règle à trancher) |

### Traits et capacités héritables (Mushoku Tensei)

Le mod Mushoku Tensei enregistre ses propres gènes via l'API. Seul le potentiel inné se transmet ; les sorts et compétences appris ne s'héritent pas.

| Gène (exemple à adapter) | Type | Héritage |
| --- | --- | --- |
| Race | Allèles ou catégorie | Règle fixée par le mod (race d'un parent, hybride) |
| Réserve de mana | Continu | Mélange des parents + mutation |
| Affinité par élément (feu, eau, vent, terre) | Continu, un gène par élément | Mélange + mutation |
| Capacité innée rare (ex. œil démoniaque) | Mendélien, récessif rare | Transmise si deux allèles reçus |

Les noms et valeurs ci-dessus sont des exemples : la liste réelle vient de ce que ton mod Mushoku Tensei définit déjà.

### Points à prévoir dans l'API

- Un hook « entité de l'enfant » : quand les parents sont d'espèces différentes, un mod compagnon décide quelle entité naît.
- Un hook « effets de grossesse » par type d'entité, pour adapter les effets à un PNJ.
- Un hook « consentement » : un PNJ accepte ou refuse une demande selon sa propre logique (affinité MineCities, relation du compagnon).
- Celui ou celle qui porte l'enfant est le partenaire au corps féminin, comme entre joueurs.

## Architecture technique

Le serveur est la source de vérité pour le génome, les relations et la famille ; le client ne fait que générer et afficher l'apparence.

### Données

| Donnée | Porteur | Stockage Fabric | Sync client |
| --- | --- | --- | --- |
| Génome (gènes de base + gènes des mods compagnons) | Joueur, enfant | Data attachment persistant (Fabric API) | Oui, à l'apparition de l'entité et à chaque changement |
| Apparence (couches, parties du corps, tenue) | Joueur, enfant | Data attachment persistant | Oui |
| Âge, stade, tâche en cours | Enfant | Data attachment persistant | Oui (âge, stade) |
| Relations entre joueurs (couple, fiancés, mariés) | Monde | Dans l'arbre généalogique | À l'ouverture du menu |
| Arbre généalogique | Monde | `SavedData` global, indexé par UUID | À la demande (livre) |
| Grossesse (jour, génome de l'enfant, autre parent) | Joueuse | Data attachment persistant | Oui (jour, pour le rendu du ventre) |

L'arbre est global car un joueur peut être déconnecté alors que ses descendants existent encore.

### Rendu

- Un modèle humain unique (adulte et enfant via mise à l'échelle) partagé par les joueurs et les enfants PNJ, avec des points d'ancrage pour les parties du corps des mods compagnons.
- La texture est composée côté client à partir de couches : peau teintée par la mélanine, visage, yeux, cheveux teintés par les pigments, puis couches des mods compagnons, puis vêtements. Le résultat est mis en cache par hash du génome et de l'apparence.
- Rendu du joueur : remplacement du modèle via le renderer d'entité joueur, avec un repli sur le skin Mojang si l'option est cochée.
- Les packs de ressources peuvent ajouter coupes, visages et tenues via des fichiers JSON déclaratifs.
- Ventre de grossesse : une partie du modèle dont la taille est interpolée selon le jour (0 à 9), avec la texture de peau et la tenue qui suivent sa forme.

### Modules du code

1. `api` : interfaces publiques, registres et événements pour les mods compagnons. Publié à part.
2. `genetics` : gènes, génome, algorithmes d'héritage. Java pur, testable sans Minecraft.
3. `family` : arbre généalogique, relations, mariage, consanguinité.
4. `child` : entité enfant, IA, croissance, tâches.
5. `appearance` : couches, parties du corps, bibliothèque d'assets.
6. `client` : rendu, composition de textures, écrans (éditeur, relations, arbre).
7. `network` : paquets de synchronisation (payloads Fabric).

Garder `genetics` et `family` sans dépendance à Minecraft facilite les tests unitaires et les montées de version.

## Roadmap

Six jalons, chacun jouable et testable avant de passer au suivant. Les durées sont à fixer selon le temps disponible.

1. **Socle** : projet Fabric 26.3, module `genetics` avec tests unitaires, data attachments et synchro réseau d'un génome.
   - Terminé quand : un génome attaché au joueur survit à une déconnexion et s'affiche en debug côté client.
2. **Modèle et éditeur** : modèle humain, composition de textures, écran d'édition du joueur.
   - Terminé quand : deux joueurs en multijoueur voient chacun l'apparence personnalisée de l'autre.
3. **API d'extension** : module `api`, registre de gènes et de races, parties du corps, contraintes de l'éditeur.
   - Terminé quand : un mod de test ajoute des oreilles de chat et une race à peau imposée sans toucher au code du mod.
4. **Mariage et enfants** : demande de relation, bague, mariage, grossesse de 9 jours avec ventre et effets quotidiens, bébé, croissance, arbre généalogique.
   - Terminé quand : un enfant ressemble visiblement à ses deux parents, race comprise, et devient adulte.
5. **Vie du foyer** : tâches des enfants, mariages entre enfants adultes, générations successives, consanguinité.
   - Terminé quand : une 3e génération naît sur un serveur de test sans crash ni chute de TPS.
6. **Finition et publication** : config, traductions FR/EN, documentation de l'API, page Modrinth et CurseForge.

## Risques, hors périmètre et questions ouvertes

### Risques

| Risque | Impact | Parade |
| --- | --- | --- |
| Changements de rendu à chaque version de Minecraft | Le code client casse à chaque mise à jour | Isoler le rendu dans `client`, cibler une seule version à la fois |
| Conflits avec d'autres mods qui modifient le modèle du joueur | Crash ou rendu incohérent | Tester avec les mods populaires (Sodium, Iris, Entity Texture Features) |
| Performance avec beaucoup de villageois et de textures composées | Chute de FPS et de TPS | Cache des textures, IA allégée hors du joueur |
| Ressemblance trop forte avec MCA | Problème de licence ou d'image | Code et assets écrits de zéro ; vérifier la licence de MCA avant toute inspiration directe |
| Contenu sensible (romance, enfants) | Signalement sur les plateformes | Romance limitée aux adultes, aucune interaction romantique avec un enfant |
| Évolution de l'API | Tes mods compagnons cassent à chaque mise à jour | API versionnée à part, dépréciation avant suppression |

### Hors périmètre v1

- Port NeoForge ou multi-loader.
- Voix de synthèse et dialogues générés par IA.
- Toute modification des villageois vanilla.
- Maladies et génétique de santé.

### Questions ouvertes

- Le mod doit-il être compatible avec les clients sans le mod (serveur seul) ?
- Sans MineCities ni Mushoku Tensei installés, comment un joueur seul fonde-t-il une famille (adoption seule, ou conjoint PNJ du mod) ?
- Les enfants peuvent-ils mourir de façon permanente ?
- Style graphique : fidèle au vanilla (pixels 64×64) ou plus détaillé ?
- Licence du mod (ex. MIT, LGPL, tous droits réservés) ?
- Comment tes mods existants (oreilles, races) sont-ils codés aujourd'hui, et faut-il les adapter à l'API ou écrire un pont de compatibilité ?
- Grossesse dans un couple de deux joueurs au corps masculin ou de deux joueuses : adoption seule, ou choix de la personne qui porte l'enfant ?
- Les 9 jours sont-ils des jours Minecraft (20 min chacun, soit 3 h de jeu) ou des jours réels ?
- Quand un joueur et un compagnon Mushoku Tensei ont un enfant, quelle entité naît : enfant Hearthborn ou compagnon ? Et entre un villageois MineCities et un compagnon ?
