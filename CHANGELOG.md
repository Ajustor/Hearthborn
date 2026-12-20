# Changelog

## 0.7.0 — 2026-12-20

API `hearthborn-api` 0.7.0: `HearthbornClientApi.bellyLayer` and `extractBelly`, to draw a pregnant belly on another
mod's NPC model, with its own texture.

### Fixes

- Pregnant Mushoku companions now show their belly (it used to stay flat)

## 0.6.1 — 2026-12-15

### Changes

- With 3D haircuts, the skin no longer has painted hair: only the 3D haircut shows (a shaved scalp keeps its shading).
  Short haircuts now cover the nape.

## 0.6.0 — 2026-12-14

API `hearthborn-api` 0.6.0: `HearthbornClientApi.humanLayer` and `extractHuman`, to draw the 3D haircut (and the
accessory, the race parts) on another mod's NPC model.

### New features

- MineCities citizens wear their 3D haircut

## 0.5.0 — 2026-12-14

### New features

- Haircuts are 3D: locks, fringe, ponytail, bun and braids stand out from the head; they take the hair colour and its
  dye, and hide under a helmet. A client option flattens them
- Barber's scissors (shears and a gold nugget): a screen for hair only, where you make your haircut setting by setting
  (length, fringe, volume, back, crest), its dye and your facial hair

## 0.4.0 — 2026-12-14

API `hearthborn-api` 0.4.0: `Appearance` gains `accessory`, `marks`, `hairDye` and `outfitColor` (the old constructor
stays).

### New features

- Editor: five haircuts (braids, bun, bob, curly, mohawk), three facial hair styles (goatee, stubble, sideburns), three
  outfits (long robe, apron, travel cloak)
- Accessories: glasses, earrings, headband, flower, scarf
- Face marks: freckles, beauty mark, scar, rosy cheeks
- Hair dye (not inherited) and outfit colour, from the game's sixteen colours
- The editor is centred; the character no longer follows the mouse, you turn it by dragging or with the arrows

## 0.3.0 — 2026-12-13

API `hearthborn-api` 0.3.0 (no change since 0.2.0).

### New features

- Two married players share their respawn point (`sharedRespawn` setting)

## 0.2.0 — 2026-12-13

API `hearthborn-api` 0.2.0 (additions only).

### New features

- Companion mods can turn their NPCs into humans with an adapter, without their entity classes depending on Hearthborn
- A mod that decides its own couples and births (like MineCities) can record them: Hearthborn builds the tree and
  passes on the genes
- The genetic skin of any human can be put on a mod's own model
- A human NPC who dies for good leaves their partner free
- Human NPCs get their genome and look as soon as they spawn, possibly a fixed one from their mod

## 0.1.0 — 2026-12-12

First release, for Minecraft 26.3 (Fabric). API `hearthborn-api` 0.1.0.

### New features

- Character editor on first join (mirror or `H` key afterwards): sex, build, chest slider for every body, height,
  skin, hair, eyes, face, haircut, facial hair, outfit
- A visible genome inherited from both parents: blend and mutation for continuous traits, Mendel for rare ones
- Couples: bouquet, engagement ring, wedding ring, divorce papers; any couple can have a child
- Nine-day pregnancy with a growing belly, daily effects and cravings; birth, naming, adoption
- Children grow up, follow their parents and do chores (harvest, wood, fishing, mining, guarding) into the household
  chest
- Adult children marry each other, on their own or arranged by their parents; successive generations
- Kinship computed from the family tree: close relatives cannot marry, inbreeding brings out recessive traits
- Server settings (config/hearthborn.json), client settings (Mod Menu), English and French
- Public API: genes, races (code or data packs), body parts, texture layers, editor constraints, events, human NPCs,
  child spawners
