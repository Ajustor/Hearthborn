# Hearthborn

Customisable humans, couples and families in Minecraft **26.3** (Fabric, Java 25).
[Version française](README.md)

- **A body of your own**: sex, build (shoulders, hips, and a chest slider for every body), height, skin, hair, eyes,
  face, haircut (and its dye), facial hair, outfit (and its colour), accessory and face marks, in an editor that opens on
  your first join, where you can turn your character to see it from every side. Haircuts are 3D (an option flattens
  them). The style stays Minecraft's own
  (64×64 skins), and everyone sees everyone else's look in multiplayer.
- **A visible genome**: height, skin, hair, eyes and face come from genes. A child inherits from both parents: a blend
  plus a small mutation for continuous traits, Mendel for rare ones (left-handedness, two-coloured eyes, infertility).
- **Couples**: a bouquet to start courting, a ring to get engaged, a wedding ring to marry. Any couple, married or
  not, can have a child.
- **Nine days of pregnancy**: a growing belly, day-by-day effects (nausea, fatigue, food cravings), then the birth and
  choosing a name. Same-body couples and single players adopt.
- **Children** grow up (baby, child, teenager, adult), follow their parents or guard the house, and help at home:
  harvesting, chopping wood, fishing, mining. They bring everything back to the household chest.
- **Generations**: grown-up children marry each other, on their own or through an arranged marriage, and start their
  own families. The family book shows the tree; kinship is computed, marriages between close relatives are refused,
  and children of related parents are more likely to show a recessive trait.
- **An API** for other mods: genes, races, body parts, texture layers, editor constraints, events, and NPCs that
  become full humans. See [docs/API.en.md](docs/API.en.md).

The mod is in English and French. It must be installed on the server **and** on every client.

## Installing

1. Fabric Loader 0.19.5 or later, and [Fabric API](https://modrinth.com/mod/fabric-api).
2. The Hearthborn jar in `mods/`, on the server and on each client.
3. Optional: [Mod Menu](https://modrinth.com/mod/modmenu), to open the client settings from the mod list.

## Playing

| Item | Recipe | Use |
| --- | --- | --- |
| Mirror | iron ingot, glass pane, stick (in a column) | Reopens the character editor (also: `H` key) |
| Barber's Scissors | shears, gold nugget (shapeless) | At the barber's: your haircut, setting by setting (length, fringe, volume, back, crest), its dye and your facial hair |
| Bouquet | 3 small flowers + string | Ask to court (it is given away) |
| Engagement ring | diamond on a ring of gold nuggets | Ask to get engaged |
| Wedding ring | ring of gold nuggets | Ask to marry |
| Family book | book + sapling | The family tree, asking for a child; on a chest or barrel: the household chest |
| Adoption papers | 2 paper + gold nugget | Welcome a baby |
| Divorce papers | 2 paper + ink sac | End your couple |

A request to another player shows up in their chat with Accept and Refuse buttons. For a grown-up child, a player
from their family (a parent, then a grandparent) answers.

**A child's menu** opens with a right-click, empty-handed, by one of their parents or grandparents:

- Follow me / Stay here.
- A task, from the child stage: play, harvest (ripe crops, replanted), chop wood (natural trees), fish, mine (exposed
  ores), guard the house (teenager and older). Tasks that break blocks follow the `mobGriefing` game rule.
- Hand over: take what they carry.
- Arrange a marriage (adult): for one minute, the bouquet or ring you offer is offered on their behalf.

Children bring their harvest to the **household chest** (use the family book on a chest), up to 64 blocks away. A
child with no chest tells you when their pockets are full.

## Settings

**Client** (Mod Menu, or `config/hearthborn-client.json`): the mod's language (the game's, English or French) and
hiding the chestplate during pregnancy.

**Server** (`config/hearthborn.json`, written on first start; missing keys take their default):

| Key | Default | Effect |
| --- | --- | --- |
| `mutationSigma` | 0.05 | Standard deviation of continuous-gene mutation at each birth |
| `recessiveFrequencies` | left-handed 0.32, heterochromia 0.07, fertility 0.1 | Frequency of the recessive allele in newcomers, per gene |
| `disabledGenes` | `[]` | Disabled genes: neutral value for newcomers and newborns (e.g. `["hearthborn:fertility"]`) |
| `pregnancyDays` | 9 | Pregnancy length, in world days |
| `laborTicks` | 6000 | Time of birth on the last day (6000 = noon) |
| `keepPregnancyOnDeath` | true | The pregnancy goes on after death |
| `pregnancyCooldownDays` | 2 | Delay between a birth and the next pregnancy |
| `daysPerStage` | 4 | Length of each growth stage, in days |
| `childPermadeath` | false | Children die for good (otherwise they come back home) |
| `sharedRespawn` | true | Two married players share their respawn point: when one sleeps in a bed (or sets an anchor), the other gets the same one (on their next login if away) |
| `maxKinship` | 0.0625 | Kinship from which two humans can no longer court (1/16: first cousins excluded; 0.125 allows them) |
| `inbreedingEffects` | true | Inbreeding brings out recessive traits and raises mutation |
| `inbreedingMutationFactor` | 4 | Mutation of an inbred child: sigma × (1 + factor × inbreeding) |
| `spontaneousCouples` | true | Single adult NPCs who spend time together form couples on their own |
| `courtshipRadius` | 12 | Distance (blocks) at which two NPCs spend time together |
| `npcChildChancePerDay` | 0.35 | Daily chance that an NPC couple expects a child |
| `maxNpcChildrenPerCouple` | 3 | Beyond this, an NPC couple has no more children on its own |
| `maxNpcPopulation` | 48 | Beyond this many children in a world, NPCs have no more on their own |

Commands (operators): `/hearthborn genome [targets]` shows a genome, `/hearthborn genome reroll [targets]` rerolls
it, `/hearthborn race <targets> <race>` changes race.

Each pregnancy day's effects are set in data packs: `data/<namespace>/hearthborn/pregnancy/<name>.json` (see
[docs/API.en.md](docs/API.en.md#data-packs)).

## With other mods

- **Mushoku** (its next release): Mushoku's races become Hearthborn races (with their hybrids), and their traits become body parts; the
  race screen comes before the editor.
- **MineCities**: planned, so that its villagers become Hearthborn humans.
- Vanilla villagers are left untouched.

## Development

```
./gradlew build               # the mod, the API and unit tests
./gradlew runClientGameTest   # in-game scenes (client + dedicated server), with screenshots
./gradlew publishToMavenLocal # to build a companion mod against the current version
```

## License

[MIT](LICENSE) © 2026 Alexandre Gambier (Ajustor).
