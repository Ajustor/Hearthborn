# L'API de Hearthborn

[English version](API.en.md)

Un mod compagnon ajoute des gènes, des races, des parties du corps et des PNJ humains **sans toucher au code de
Hearthborn** : tout passe par les paquets publics `com.ajustor.hearthborn.api` (serveur et commun),
`com.ajustor.hearthborn.genetics` (Java pur) et `com.ajustor.hearthborn.client.api` (client). Le reste du mod est
interne et peut changer à tout moment.

Le mod de test de ce dépôt est un exemple complet qui n'utilise que l'API :
[`src/gametest/java/.../testmod`](../src/gametest/java/com/ajustor/hearthborn/gametest/testmod) et
[`src/gametest/resources`](../src/gametest/resources).

## Dépendance

L'API est publiée à part, avec sa propre version (`hearthborn-api`, semver : aucune signature cassée au sein d'une
même version majeure à partir de 1.0.0). On compile contre elle ; à l'exécution, c'est le mod complet qui la fournit.

```kotlin
repositories {
	// GitHub Packages demande un jeton (read:packages), même pour un paquet public.
	maven("https://maven.pkg.github.com/Ajustor/Hearthborn") {
		credentials {
			username = providers.gradleProperty("gpr.user").orNull ?: System.getenv("GITHUB_ACTOR")
			password = providers.gradleProperty("gpr.key").orNull ?: System.getenv("GITHUB_TOKEN")
		}
	}
	// Ou le mod complet depuis Modrinth : maven("https://api.modrinth.com/maven")
}

dependencies {
	compileOnly("com.ajustor.hearthborn:hearthborn-api:0.1.0+26.3")
	// Pour lancer le jeu en développement avec Hearthborn :
	// runtimeOnly("maven.modrinth:hearthborn:0.1.0+26.3")
}
```

En local, `./gradlew publishToMavenLocal` dans ce dépôt publie le mod (`com.ajustor.hearthborn:hearthborn`) et l'API
dans `mavenLocal()`.

Hearthborn doit rester une dépendance **facultative** : déclarez-le dans `suggests` (ou `recommends`) de votre
`fabric.mod.json`, et ne touchez à ses classes que si `FabricLoader.getInstance().isModLoaded("hearthborn")`.
L'entrypoint `hearthborn` n'est de toute façon appelé que s'il est installé.

## Le point d'entrée

```json
"entrypoints": {
	"hearthborn": ["mon.mod.MonPluginHearthborn"]
}
```

```java
public class MonPluginHearthborn implements HearthbornPlugin {
	@Override
	public void register(HearthbornRegistrar registrar) {
		registrar.gene(new Gene.ContinuousGene("monmod:tail_length"));
		registrar.race(Race.of("monmod:feline")
				.withSkinPalette(0xF6E4CC, 0xE2B98C, 0xB98256, 0x7A5236)
				.withBounds(BaseGenes.MELANIN, 0.0, 0.6)
				.withHeight(0.85, 1.0)
				.withBodyParts("monmod:cat_ears", "monmod:cat_tail")
				.withFixed(BaseGenes.EYE_HUE, new GeneValue.Continuous(0.3))
				.withDominance(1));
		registrar.race(Race.of("monmod:half_feline").withBodyParts("monmod:cat_ears").withSelectable(false));
		registrar.hybrid("monmod:feline", HearthbornApi.HUMAN, "monmod:half_feline");
	}
}
```

`register` est appelé une fois au démarrage, côté client comme côté serveur : déclarez-y la même chose des deux
côtés.

## Gènes

Un génome (`Genome`) associe à chaque identifiant de gène une valeur (`GeneValue`) :

| Sorte | Valeur | Héritage par défaut |
| --- | --- | --- |
| `Continuous` | un nombre de 0 à 1 | moyenne des parents + mutation (`mutationSigma`) |
| `Alleles` | deux allèles, dominant (`true`) ou récessif | Mendel : un allèle de chaque parent au hasard ; le trait se voit chez `aa` |
| `Category` | un identifiant (la race) | celle d'un parent au hasard (la race : la plus dominante, ou l'hybride déclaré) |

Les gènes de Hearthborn sont dans `BaseGenes` (`hearthborn:height`, `melanin`, `hair_dark`, `hair_red`, `eye_hue`,
`eye_shade`, `face`, `build`, et les mendéliens `left_handed`, `heterochromia`, `fertility`). Un gène à vous se déclare
avec `Gene.ContinuousGene`, `Gene.MendelianGene` (avec la fréquence de l'allèle récessif chez les nouveaux venus), ou
votre propre implémentation de `Gene` pour une règle d'héritage à vous (`inherit`).

Les identifiants sont écrits dans les sauvegardes : ne les changez plus une fois publiés. Un gène dont le mod est
retiré reste dans les génomes et revient avec le mod. Les génomes des humains existants sont complétés quand un
nouveau gène apparaît.

Lire et écrire le génome d'un humain (côté serveur ; il est ensuite envoyé aux clients) :

```java
Humans.of(entity).ifPresent(human -> {
	Genome genome = human.genome();
	double tail = genome == null ? 0.5 : genome.continuous("monmod:tail_length", 0.5);
	human.setGenome(genome.with("monmod:tail_length", new GeneValue.Continuous(0.8)));
});
```

## Races

Une race est la valeur du gène `hearthborn:race` (`HearthbornApi.RACE_GENE`). Elle peut :

- borner des gènes continus (`withBounds`, `withHeight` pour la taille en échelle du corps, de 0,75 à 1,15) ;
- fixer des gènes (`withFixed`) ;
- imposer une palette de peau (`withSkinPalette`, de la plus claire à la plus foncée ; la mélanine choisit dedans) ;
- ajouter des parties du corps (`withBodyParts`) et des couches de texture (`withLayers`) ;
- l'emporter sur une autre race à la naissance (`withDominance`, à égalité : au hasard), sauf hybride déclaré ;
- ne pas être proposée dans l'éditeur (`withSelectable(false)`) : une race qu'on reçoit d'un mod (choix de race,
  commande, `HearthbornApi.get().setRace(entity, id)`) ou par la naissance.

### En data pack

Une race se déclare aussi sans code, dans `data/<namespace>/hearthborn/races/<nom>.json` (l'identifiant vient du
chemin). Une race de data pack remplace celle du code de même identifiant. Un fichier invalide est ignoré avec un
avertissement.

```json
{
	"bounds": { "hearthborn:melanin": [0.2, 0.8] },
	"fixed": { "hearthborn:heterochromia": "aa" },
	"skin_palette": ["#9ED08A", "#5E9E4E", "#2F5E2A"],
	"body_parts": ["monmod:cat_ears"],
	"layers": [{ "kind": "markings", "id": "monmod:scales", "tint": "skin" }],
	"dominance": 0,
	"selectable": true
}
```

## Parties du corps

Une partie du corps est un modèle en JSON dans un pack de ressources :
`assets/<namespace>/hearthborn/body_parts/<nom>.json`, nommée `<namespace>:<nom>`.

```json
{
	"texture": [32, 32],
	"image": "monmod:textures/entity/cat_parts.png",
	"tint": "hair",
	"bones": [
		{ "name": "head", "parent": null, "pivot": [0, 0, 0] },
		{ "name": "ear_left", "parent": "head", "pivot": [2.5, -8, -0.5], "rotation": [0, 0, 0.2],
			"cubes": [{ "uv": [0, 0], "origin": [-1.5, -2, -0.5], "size": [3, 2, 1] }] }
	]
}
```

- Les os sans parent nommés comme un membre (`head`, `body`, `right_arm`, `left_arm`, `right_leg`, `left_leg`) suivent
  ce membre ; les autres os s'y accrochent.
- `tint` : `skin` (la couleur de peau), `hair` (celle des cheveux) ou `none`.
- Les unités et les rotations (radians) sont celles des modèles de Minecraft ; le format est le même que les modèles
  de race de Mushoku, plus `image` et `tint`.

## Couches de texture

Une couche est un PNG 64×64 au format d'un skin, dans `assets/<namespace>/textures/hearthborn/<sorte>/<nom>.png`.
Les sortes de Hearthborn sont `hair`, `facial_hair` et `outfit` (proposées dans l'éditeur) ; une race peut ajouter des
couches de n'importe quelle sorte (`markings` par exemple) avec `Race.Layer(kind, id, tint)`. Un mod ou un pack de
ressources qui ajoute des coupes ou des tenues n'a besoin d'aucun code.

## Contraintes de l'éditeur

Une contrainte borne un gène continu selon le reste du génome. Elle s'applique aux curseurs de l'éditeur, au serveur
quand il reçoit l'éditeur, et à chaque génome créé ou hérité. Elle doit répondre la même chose côté client et côté
serveur.

```java
registrar.constraint((genome, gene) -> gene.equals(BaseGenes.HAIR_DARK)
		&& genome.get(HearthbornApi.RACE_GENE).equals(Optional.of(new GeneValue.Category("monmod:feline")))
				? Optional.of(new Race.Range(0, 0.5))
				: Optional.empty());
```

## Événements

Dans `HearthbornEvents`, côté serveur, avec l'API d'événements de Fabric :

| Événement | Quand |
| --- | --- |
| `LOOK_CHANGED` | l'apparence ou le génome d'un humain a changé (éditeur, race, commande) |
| `RELATION_ADVANCED` | deux humains se fréquentent, se fiancent ou se marient |
| `CHILD_BORN` | un enfant naît ou est adopté, avec ses parents |
| `CAME_OF_AGE` | un enfant de Hearthborn devient adulte |

```java
HearthbornEvents.CHILD_BORN.register((child, parents, adopted) -> {
	// un bonus de race à la naissance, par exemple
});
```

## Des PNJ humains

Une entité de votre mod devient un humain au même titre qu'un joueur (génome, apparence, couple, grossesse, enfants,
arbre généalogique) en implémentant `HearthbornHuman` :

```java
public class Companion extends PathfinderMob implements HearthbornHuman {
	@Override
	public LivingEntity asEntity() {
		return this;
	}

	@Override
	public Consent consent(Request request, HearthbornHuman from) {
		return affinityWith(from) > 50 ? Consent.ACCEPT : Consent.REFUSE;
	}

	@Override
	public boolean adult() {
		return !isBaby();
	}
}
```

- `consent` décide de la réponse à une demande. `ASK` demande à un joueur : lui-même s'il en est un, sinon un joueur
  de sa famille connecté (un parent, puis un grand-parent) ; s'il n'y en a aucun, l'humain accepte. Les règles de
  Hearthborn (âge, parenté, étapes, grossesse) sont vérifiées avant.
- `adult` : seuls les adultes se fréquentent et ont des enfants.
- `tell` : les messages qui lui sont destinés (rien par défaut pour un PNJ).
- Le génome et l'apparence sont stockés par Hearthborn (data attachments) : rien à sauvegarder de votre côté.
  Sans génome, Hearthborn en tire un au hasard la première fois qu'il en a besoin (une demande, une grossesse) ; pour
  que vos PNJ aient leur apparence dès leur apparition, donnez-leur en un avec `setGenome(new Genome(Map.of(...)))`.
  Les gènes qui y manquent sont tirés au hasard la première fois que Hearthborn en a besoin.
- Pour proposer une étape depuis votre propre logique (un PNJ qui demande en mariage) :
  `HearthbornApi.get().propose(from, to, Request.MARRY)`.

**L'enfant qui naît** est un enfant de Hearthborn, sauf si un `ChildSpawner` en décide autrement (un villageois dès
qu'un parent en est un, par exemple) :

```java
registrar.childSpawner((level, pos, parents, genome, sex, name) -> {
	if (parents.stream().noneMatch(p -> p.asEntity() instanceof Companion)) {
		return Optional.empty(); // un autre spawner, ou l'enfant de Hearthborn
	}
	Companion child = MY_TYPE.create(level, EntitySpawnReason.BREEDING);
	child.snapTo(pos);
	level.addFreshEntity(child);
	return Optional.of(child); // Hearthborn lui donne ensuite son génome et son nom
});
```

## Côté client

`HearthbornClientApi` :

- `humanRenderer()` : le rendu d'un PNJ humain comme un joueur (skin composé de son génome, parties du corps, ventre) :
  `EntityRendererRegistry.register(MY_TYPE, HearthbornClientApi.humanRenderer())`.
- `holdEditor(() -> condition)` : retient l'éditeur de première connexion tant que votre écran (un choix de race par
  exemple) n'est pas passé.

## Data packs

Les effets de chaque jour de grossesse : `data/<namespace>/hearthborn/pregnancy/<nom>.json`. Plusieurs fichiers pour
un même jour s'ajoutent ; reprendre le chemin d'un fichier de Hearthborn le remplace.

```json
{
	"day": 3,
	"message": "hearthborn.pregnancy.day.3",
	"effects": [{ "effect": "minecraft:mining_fatigue", "duration": 2400, "amplifier": 0, "when": "morning" }],
	"craving": {
		"foods": ["minecraft:apple", "minecraft:bread"],
		"reward": { "effect": "minecraft:regeneration", "duration": 200, "amplifier": 0 }
	}
}
```

`when` : `morning` (au lever du jour), `always` (tout le jour), `sprinting` (en courant), `wake` (au réveil).
`craving` : au matin, un de ces aliments au hasard ; le manger ce jour-là donne la récompense.

## Le reste de l'API

`HearthbornApi.get()` donne aussi accès, côté serveur, à la race d'un humain (`raceOf`, `setRace`), aux races connues
(`races`, `race`), au jour de grossesse (`pregnancyDay`) et au couple (`partner`, `stage`). La Javadoc de chaque
classe (fournie dans le jar des sources) détaille le reste.
