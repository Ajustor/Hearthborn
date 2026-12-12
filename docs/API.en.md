# The Hearthborn API

[Version française](API.md)

A companion mod adds genes, races, body parts and human NPCs **without touching Hearthborn's code**: everything goes
through the public packages `com.ajustor.hearthborn.api` (server and common), `com.ajustor.hearthborn.genetics`
(plain Java) and `com.ajustor.hearthborn.client.api` (client). The rest of the mod is internal and may change at any
time.

The test mod in this repository is a complete example that only uses the API:
[`src/gametest/java/.../testmod`](../src/gametest/java/com/ajustor/hearthborn/gametest/testmod) and
[`src/gametest/resources`](../src/gametest/resources).

## Dependency

The API is published separately, with its own version (`hearthborn-api`, semver: no signature breaks within a major
version from 1.0.0 on). You compile against it; at runtime the full mod provides it.

```kotlin
repositories {
	// GitHub Packages needs a token (read:packages), even for a public package.
	maven("https://maven.pkg.github.com/Ajustor/Hearthborn") {
		credentials {
			username = providers.gradleProperty("gpr.user").orNull ?: System.getenv("GITHUB_ACTOR")
			password = providers.gradleProperty("gpr.key").orNull ?: System.getenv("GITHUB_TOKEN")
		}
	}
	// Or the full mod from Modrinth: maven("https://api.modrinth.com/maven")
}

dependencies {
	compileOnly("com.ajustor.hearthborn:hearthborn-api:0.1.0+26.3")
	// To run the game in development with Hearthborn:
	// runtimeOnly("maven.modrinth:hearthborn:0.1.0+26.3")
}
```

Locally, `./gradlew publishToMavenLocal` in this repository publishes the mod (`com.ajustor.hearthborn:hearthborn`)
and the API to `mavenLocal()`.

Keep Hearthborn an **optional** dependency: list it under `suggests` (or `recommends`) in your `fabric.mod.json`, and
only touch its classes when `FabricLoader.getInstance().isModLoaded("hearthborn")`. The `hearthborn` entrypoint is
only called when it is installed anyway.

## The entrypoint

```json
"entrypoints": {
	"hearthborn": ["my.mod.MyHearthbornPlugin"]
}
```

```java
public class MyHearthbornPlugin implements HearthbornPlugin {
	@Override
	public void register(HearthbornRegistrar registrar) {
		registrar.gene(new Gene.ContinuousGene("mymod:tail_length"));
		registrar.race(Race.of("mymod:feline")
				.withSkinPalette(0xF6E4CC, 0xE2B98C, 0xB98256, 0x7A5236)
				.withBounds(BaseGenes.MELANIN, 0.0, 0.6)
				.withHeight(0.85, 1.0)
				.withBodyParts("mymod:cat_ears", "mymod:cat_tail")
				.withFixed(BaseGenes.EYE_HUE, new GeneValue.Continuous(0.3))
				.withDominance(1));
		registrar.race(Race.of("mymod:half_feline").withBodyParts("mymod:cat_ears").withSelectable(false));
		registrar.hybrid("mymod:feline", HearthbornApi.HUMAN, "mymod:half_feline");
	}
}
```

`register` is called once at startup, on the client and on the server: declare the same things on both sides.

## Genes

A genome (`Genome`) maps each gene id to a value (`GeneValue`):

| Kind | Value | Default inheritance |
| --- | --- | --- |
| `Continuous` | a number from 0 to 1 | parents' average + mutation (`mutationSigma`) |
| `Alleles` | two alleles, dominant (`true`) or recessive | Mendel: one allele from each parent at random; the trait shows in `aa` |
| `Category` | an id (the race) | one parent's at random (race: the most dominant, or the declared hybrid) |

Hearthborn's genes are in `BaseGenes` (`hearthborn:height`, `melanin`, `hair_dark`, `hair_red`, `eye_hue`,
`eye_shade`, `face`, `build`, and the Mendelian `left_handed`, `heterochromia`, `fertility`). Declare your own with
`Gene.ContinuousGene`, `Gene.MendelianGene` (with the frequency of the recessive allele in newcomers), or your own
`Gene` implementation for a custom inheritance rule (`inherit`).

Gene ids are written into saves: never change them once published. A gene whose mod is removed stays in genomes and
comes back with the mod. Existing humans' genomes are completed when a new gene appears.

Reading and writing a human's genome (server side; it is then sent to clients):

```java
Humans.of(entity).ifPresent(human -> {
	Genome genome = human.genome();
	double tail = genome == null ? 0.5 : genome.continuous("mymod:tail_length", 0.5);
	human.setGenome(genome.with("mymod:tail_length", new GeneValue.Continuous(0.8)));
});
```

## Races

A race is the value of the `hearthborn:race` gene (`HearthbornApi.RACE_GENE`). It can:

- bound continuous genes (`withBounds`, and `withHeight` for height as a body scale from 0.75 to 1.15);
- fix genes (`withFixed`);
- impose a skin palette (`withSkinPalette`, lightest to darkest; melanin picks within it);
- add body parts (`withBodyParts`) and texture layers (`withLayers`);
- win over another race at birth (`withDominance`; on a tie, at random), unless a hybrid is declared;
- stay out of the editor (`withSelectable(false)`): a race given by a mod (race choice, command,
  `HearthbornApi.get().setRace(entity, id)`) or by birth.

### In a data pack

A race can also be declared without code, in `data/<namespace>/hearthborn/races/<name>.json` (the id comes from the
path). A data pack race replaces a code race with the same id. An invalid file is skipped with a warning.

```json
{
	"bounds": { "hearthborn:melanin": [0.2, 0.8] },
	"fixed": { "hearthborn:heterochromia": "aa" },
	"skin_palette": ["#9ED08A", "#5E9E4E", "#2F5E2A"],
	"body_parts": ["mymod:cat_ears"],
	"layers": [{ "kind": "markings", "id": "mymod:scales", "tint": "skin" }],
	"dominance": 0,
	"selectable": true
}
```

## Body parts

A body part is a JSON model in a resource pack: `assets/<namespace>/hearthborn/body_parts/<name>.json`, named
`<namespace>:<name>`.

```json
{
	"texture": [32, 32],
	"image": "mymod:textures/entity/cat_parts.png",
	"tint": "hair",
	"bones": [
		{ "name": "head", "parent": null, "pivot": [0, 0, 0] },
		{ "name": "ear_left", "parent": "head", "pivot": [2.5, -8, -0.5], "rotation": [0, 0, 0.2],
			"cubes": [{ "uv": [0, 0], "origin": [-1.5, -2, -0.5], "size": [3, 2, 1] }] }
	]
}
```

- Parentless bones named after a limb (`head`, `body`, `right_arm`, `left_arm`, `right_leg`, `left_leg`) follow that
  limb; the other bones hang from them.
- `tint`: `skin` (the skin colour), `hair` (the hair colour) or `none`.
- Units and rotations (radians) are Minecraft's model units; the format is the same as Mushoku's race models, plus
  `image` and `tint`.

## Texture layers

A layer is a 64×64 skin-format PNG in `assets/<namespace>/textures/hearthborn/<kind>/<name>.png`. Hearthborn's kinds
are `hair`, `facial_hair` and `outfit` (offered in the editor); a race can add layers of any kind (`markings`, for
instance) with `Race.Layer(kind, id, tint)`. A mod or resource pack that adds haircuts or outfits needs no code.

## Editor constraints

A constraint bounds a continuous gene depending on the rest of the genome. It applies to the editor's sliders, to the
server when it receives the editor, and to every genome created or inherited. It must give the same answer on the
client and on the server.

```java
registrar.constraint((genome, gene) -> gene.equals(BaseGenes.HAIR_DARK)
		&& genome.get(HearthbornApi.RACE_GENE).equals(Optional.of(new GeneValue.Category("mymod:feline")))
				? Optional.of(new Race.Range(0, 0.5))
				: Optional.empty());
```

## Events

In `HearthbornEvents`, server side, with Fabric's event API:

| Event | When |
| --- | --- |
| `LOOK_CHANGED` | a human's look or genome changed (editor, race, command) |
| `RELATION_ADVANCED` | two humans start courting, get engaged or marry |
| `CHILD_BORN` | a child is born or adopted, with its parents |
| `CAME_OF_AGE` | a Hearthborn child becomes an adult |

```java
HearthbornEvents.CHILD_BORN.register((child, parents, adopted) -> {
	// a race bonus at birth, for instance
});
```

## Human NPCs

An entity from your mod becomes a human just like a player (genome, look, couple, pregnancy, children, family tree) by
implementing `HearthbornHuman`:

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

- `consent` decides the answer to a request. `ASK` asks a player: themselves if they are one, otherwise an online
  player from their family (a parent, then a grandparent); if there is none, the human accepts. Hearthborn's rules
  (age, kinship, stages, pregnancy) are checked first.
- `adult`: only adults court and have children.
- `tell`: messages meant for them (ignored by default for an NPC).
- Genome and look are stored by Hearthborn (data attachments): nothing to save on your side. Without a genome,
  Hearthborn rolls one the first time it needs it (a request, a pregnancy); to have your NPCs look right as soon as
  they spawn, give them one with `setGenome(new Genome(Map.of(...)))`. Missing genes are rolled the first time
  Hearthborn needs them.
- To propose a step from your own logic (an NPC proposing marriage):
  `HearthbornApi.get().propose(from, to, Request.MARRY)`.

**The child that is born** is a Hearthborn child, unless a `ChildSpawner` decides otherwise (a villager as soon as a
parent is one, for instance):

```java
registrar.childSpawner((level, pos, parents, genome, sex, name) -> {
	if (parents.stream().noneMatch(p -> p.asEntity() instanceof Companion)) {
		return Optional.empty(); // another spawner, or the Hearthborn child
	}
	Companion child = MY_TYPE.create(level, EntitySpawnReason.BREEDING);
	child.snapTo(pos);
	level.addFreshEntity(child);
	return Optional.of(child); // Hearthborn then gives it its genome and name
});
```

## Client side

`HearthbornClientApi`:

- `humanRenderer()`: renders a human NPC like a player (skin composed from its genome, body parts, belly):
  `EntityRendererRegistry.register(MY_TYPE, HearthbornClientApi.humanRenderer())`.
- `holdEditor(() -> condition)`: holds back the first-join editor until your own screen (a race choice, for
  instance) is done.

## Data packs

Each pregnancy day's effects: `data/<namespace>/hearthborn/pregnancy/<name>.json`. Several files for the same day add
up; reusing the path of a Hearthborn file replaces it.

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

`when`: `morning` (at sunrise), `always` (all day), `sprinting` (while sprinting), `wake` (on waking up).
`craving`: in the morning, one of these foods at random; eating it that day gives the reward.

## The rest of the API

`HearthbornApi.get()` also gives, server side, a human's race (`raceOf`, `setRace`), the known races (`races`,
`race`), the pregnancy day (`pregnancyDay`) and the couple (`partner`, `stage`). Each class's Javadoc (shipped in the
sources jar) covers the rest.
