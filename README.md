# Hearthborn

Des humains personnalisables, des couples et des familles dans Minecraft **26.3** (Fabric, Java 25).
[English version](README.en.md)

- **Un corps à soi** : sexe, carrure (épaules, hanches, poitrine pour tous les corps), taille, peau, cheveux, yeux,
  visage, coupe (et sa teinture), pilosité, tenue (et sa couleur), accessoire et marques du visage, dans un éditeur
  qui s'ouvre à la première connexion ; on y tourne son personnage pour le voir sous tous les angles. Les coupes sont
  en 3D (une option les remet à plat). Le style reste celui de
  Minecraft (skins 64×64), et chacun voit l'apparence des autres en multijoueur.
- **Un génome visible** : la taille, la peau, les cheveux, les yeux et le visage viennent de gènes. Un enfant hérite de
  ses deux parents : mélange et légère mutation pour les traits continus, Mendel pour les traits rares (gaucher, yeux
  de deux couleurs, infertilité).
- **Les couples** : un bouquet pour se fréquenter, une bague pour se fiancer, une alliance pour se marier. Un couple,
  marié ou non, peut avoir un enfant.
- **Neuf jours de grossesse** : un ventre qui grandit, des effets au fil des jours (nausées, fatigue, envies de
  certains aliments), puis la naissance et le choix du prénom. Les couples de même corps et les joueurs seuls adoptent.
- **Les enfants** grandissent (bébé, enfant, adolescent, adulte), suivent leurs parents ou gardent la maison, et
  aident au foyer : récolte, bois, pêche, mine. Ils rapportent tout au coffre du foyer.
- **Les générations** : les enfants devenus adultes se marient entre eux, d'eux-mêmes ou par un mariage arrangé, et
  fondent leur propre famille. Le livre de famille montre l'arbre ; la consanguinité est calculée, les mariages trop
  proches sont refusés et les enfants de parents apparentés ont plus de chances de montrer un trait récessif.
- **Une API** pour les autres mods : gènes, races, parties du corps, couches de texture, contraintes de l'éditeur,
  événements, et des PNJ qui deviennent des humains à part entière. Voir [docs/API.md](docs/API.md).

Le mod est en français et en anglais. Il doit être installé sur le serveur **et** sur chaque client.

## Installation

1. Fabric Loader 0.19.5 ou plus, et [Fabric API](https://modrinth.com/mod/fabric-api).
2. Le jar de Hearthborn dans `mods/`, côté serveur comme côté client.
3. Facultatif : [Mod Menu](https://modrinth.com/mod/modmenu), pour ouvrir les réglages du client depuis la liste
   des mods.

## Jouer

| Objet | Recette | Usage |
| --- | --- | --- |
| Miroir | lingot de fer, vitre, bâton (en colonne) | Rouvre l'éditeur de personnage (aussi : touche `H`) |
| Ciseaux de barbier | cisailles, pépite d'or (sans forme) | Chez le barbier : sa coupe, réglage par réglage (longueur, frange, volume, arrière, crête), sa teinture et sa pilosité |
| Bouquet | 3 petites fleurs + ficelle | Proposer de se fréquenter (il est donné) |
| Bague de fiançailles | diamant sur un anneau de pépites d'or | Proposer de se fiancer |
| Alliance | anneau de pépites d'or | Proposer de se marier |
| Livre de famille | livre + pousse d'arbre | L'arbre, la demande d'enfant ; sur un coffre ou un tonneau : le coffre du foyer |
| Papiers d'adoption | 2 papiers + pépite d'or | Accueillir un bébé |
| Papiers de divorce | 2 papiers + poche d'encre | Défaire son couple |

Une demande à un autre joueur s'affiche dans son chat, avec des boutons Accepter et Refuser. Pour un enfant devenu
adulte, c'est un joueur de sa famille (un parent, puis un grand-parent) qui répond.

**Le menu d'un enfant** s'ouvre d'un clic droit, main vide, par un de ses parents ou grands-parents :

- Suis-moi / Reste ici.
- Une tâche, à partir du stade enfant : jouer, récolter (cultures mûres, replantées), couper du bois (arbres
  naturels), pêcher, miner (minerais à découvert), garder la maison (adolescent et plus). Les tâches qui cassent des
  blocs respectent la règle `mobGriefing`.
- Donne-moi ça : récupérer ce qu'il porte.
- Arranger un mariage (adulte) : pendant une minute, le bouquet ou la bague que vous offrez l'est en son nom.

Les enfants portent leur récolte au **coffre du foyer** (le livre de famille utilisé sur un coffre), à moins de 64
blocs. Un enfant sans coffre vous prévient quand ses poches sont pleines.

## Réglages

**Client** (Mod Menu, ou `config/hearthborn-client.json`) : la langue du mod (celle du jeu, français ou anglais) et
le plastron masqué pendant la grossesse.

**Serveur** (`config/hearthborn.json`, écrit au premier démarrage ; les clés absentes prennent leur valeur par
défaut) :

| Clé | Défaut | Rôle |
| --- | --- | --- |
| `mutationSigma` | 0.05 | Écart-type de la mutation des gènes continus à chaque naissance |
| `recessiveFrequencies` | gaucher 0.32, hétérochromie 0.07, fertilité 0.1 | Fréquence de l'allèle récessif chez les nouveaux venus, par gène |
| `disabledGenes` | `[]` | Gènes désactivés : valeur neutre pour les nouveaux venus et les nouveau-nés (ex. `["hearthborn:fertility"]`) |
| `pregnancyDays` | 9 | Durée d'une grossesse, en jours du monde |
| `laborTicks` | 6000 | Heure de la naissance le dernier jour (6000 = midi) |
| `keepPregnancyOnDeath` | true | La grossesse continue après la mort |
| `pregnancyCooldownDays` | 2 | Délai entre une naissance et la grossesse suivante |
| `daysPerStage` | 4 | Durée de chaque stade de croissance, en jours |
| `childPermadeath` | false | Les enfants meurent pour de bon (sinon ils reviennent chez eux) |
| `sharedRespawn` | true | Deux joueurs mariés partagent leur point de réapparition : quand l'un dort dans un lit (ou règle une ancre), l'autre reçoit le même (à sa prochaine venue s'il est absent) |
| `maxKinship` | 0.0625 | Parenté à partir de laquelle deux humains ne peuvent plus se fréquenter (1/16 : cousins germains exclus ; 0.125 les autorise) |
| `inbreedingEffects` | true | La consanguinité fait ressortir les traits récessifs et augmente la mutation |
| `inbreedingMutationFactor` | 4 | Mutation d'un enfant consanguin : écart-type × (1 + facteur × consanguinité) |
| `spontaneousCouples` | true | Les PNJ adultes célibataires qui se côtoient forment des couples d'eux-mêmes |
| `courtshipRadius` | 12 | Distance (blocs) à laquelle deux PNJ se côtoient |
| `npcChildChancePerDay` | 0.35 | Chance quotidienne qu'un couple de PNJ attende un enfant |
| `maxNpcChildrenPerCouple` | 3 | Au-delà, un couple de PNJ n'a plus d'enfant de lui-même |
| `maxNpcPopulation` | 48 | Au-delà de ce nombre d'enfants dans un monde, les PNJ n'en ont plus d'eux-mêmes |

Commandes (opérateurs) : `/hearthborn genome [cibles]` affiche un génome, `/hearthborn genome reroll [cibles]` le
retire au hasard, `/hearthborn race <cibles> <race>` change de race.

Les effets de chaque jour de grossesse se règlent en data pack : `data/<namespace>/hearthborn/pregnancy/<nom>.json`
(voir [docs/API.md](docs/API.md#data-packs)).

## Avec d'autres mods

- **Mushoku** (sa prochaine version) : les races de Mushoku deviennent des races de Hearthborn (avec leurs hybrides), leurs traits des
  parties du corps ; l'écran de race passe avant l'éditeur.
- **MineCities** : prévu, pour que ses villageois deviennent des humains de Hearthborn.
- Les villageois vanilla ne sont pas modifiés.

## Développement

```
./gradlew build               # le mod, l'API et les tests unitaires
./gradlew runClientGameTest   # les scènes en jeu (client + serveur dédié), avec captures d'écran
./gradlew publishToMavenLocal # pour compiler un mod compagnon contre la version en cours
```

## Licence

[MIT](LICENSE) © 2026 Alexandre Gambier (Ajustor).
