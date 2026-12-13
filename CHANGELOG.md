# Changelog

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
