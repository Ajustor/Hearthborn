package com.ajustor.hearthborn.race;

import com.ajustor.hearthborn.api.HearthbornApi;
import com.ajustor.hearthborn.api.race.Race;
import com.ajustor.hearthborn.data.RaceCodecs;
import com.ajustor.hearthborn.genetics.BaseGenes;
import com.ajustor.hearthborn.genetics.GeneRegistry;
import com.ajustor.hearthborn.genetics.GeneValue;
import com.ajustor.hearthborn.genetics.Genome;
import com.ajustor.hearthborn.genetics.Inheritance;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class RaceRulesTest {
	private static final Race FELINE = Race.of("test:feline").withBounds(BaseGenes.MELANIN, 0.1, 0.3)
			.withFixed(BaseGenes.HETEROCHROMIA, GeneValue.Alleles.RECESSIVE).withDominance(1);

	private static RaceStore store() {
		RaceStore store = new RaceStore();
		store.replace(List.of(FELINE, Race.of("test:elf")));
		return store;
	}

	private static Genome genome(String race, double melanin) {
		return Genome.EMPTY.with(HearthbornApi.RACE_GENE, new GeneValue.Category(race))
				.with(BaseGenes.MELANIN, new GeneValue.Continuous(melanin));
	}

	@Test
	void clampKeepsGenesInsideRaceBounds() {
		Genome g = RaceRules.normalize(genome("test:feline", 0.9), store(), List.of(), false);
		assertEquals(0.3, g.continuous(BaseGenes.MELANIN, -1), 1e-9);
		assertTrue(g.expressesRecessive(BaseGenes.HETEROCHROMIA), "gène fixé non appliqué");
	}

	@Test
	void rescaleKeepsRelativePosition() {
		Genome g = RaceRules.normalize(genome("test:feline", 0.5), store(), List.of(), true);
		assertEquals(0.2, g.continuous(BaseGenes.MELANIN, -1), 1e-9);
	}

	@Test
	void unknownRaceImposesNothingAndIsKept() {
		Genome g = RaceRules.normalize(genome("removed:orc", 0.9), store(), List.of(), false);
		assertEquals(0.9, g.continuous(BaseGenes.MELANIN, -1), 1e-9);
		assertEquals("removed:orc", RaceRules.raceId(g));
	}

	@Test
	void constraintsIntersectWithRaceBounds() {
		var constraint = (com.ajustor.hearthborn.api.EditorConstraint) (genome, gene) ->
				gene.equals(BaseGenes.MELANIN) ? Optional.of(new Race.Range(0.2, 1)) : Optional.empty();
		Race.Range range = RaceRules.bounds(genome("test:feline", 0.25), BaseGenes.MELANIN, store(), List.of(constraint));
		assertEquals(new Race.Range(0.2, 0.3), range);
	}

	@Test
	void fixedGenesAreNotEditable() {
		assertFalse(RaceRules.editable(genome("test:feline", 0.2), BaseGenes.HETEROCHROMIA, store()));
		assertTrue(RaceRules.editable(genome("test:feline", 0.2), BaseGenes.MELANIN, store()));
	}

	@Test
	void raceInheritanceUsesHybridThenDominanceThenChance() {
		RaceStore store = store();
		RaceGene gene = new RaceGene(store);
		var cat = new GeneValue.Category("test:feline");
		var elf = new GeneValue.Category("test:elf");
		var human = new GeneValue.Category(HearthbornApi.HUMAN);
		Inheritance.Context ctx = new Inheritance.Context(new SplittableRandom(1), 0.05);
		assertEquals(cat, gene.inherit(cat, elf, ctx), "la plus dominante l'emporte");
		java.util.Set<GeneValue> seen = new java.util.HashSet<>();
		for (int i = 0; i < 40; i++) {
			seen.add(gene.inherit(elf, human, ctx));
		}
		assertEquals(java.util.Set.of(elf, human), seen, "à égalité, au hasard");
		RaceStore.HYBRIDS.put(RaceStore.pair("test:elf", HearthbornApi.HUMAN), "test:half_elf");
		try {
			assertEquals(new GeneValue.Category("test:half_elf"), gene.inherit(human, elf, ctx));
		} finally {
			RaceStore.HYBRIDS.clear();
		}
	}

	@Test
	void raceCrossesThroughRegistry() {
		GeneRegistry registry = new GeneRegistry();
		BaseGenes.register(registry, id -> 0.3);
		registry.register(new RaceGene(store()));
		Genome child = Inheritance.cross(genome("test:feline", 0.2), genome("test:elf", 0.8), registry,
				new Inheritance.Context(new SplittableRandom(3), 0.05));
		assertEquals("test:feline", RaceRules.raceId(child));
	}

	@Test
	void raceJsonIsReadWithDefaults() {
		String json = """
				{ "bounds": { "hearthborn:melanin": [0.1, 0.3] }, "fixed": { "hearthborn:fertility": "AA" },
				  "skin_palette": ["#E8D0B0", "#A07850"], "body_parts": ["test:cat_ears"],
				  "layers": [{ "kind": "markings", "id": "test:stripes", "tint": "hair" }] }""";
		Race race = RaceCodecs.RACE.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow().withId("test:x");
		assertEquals(new Race.Range(0.1, 0.3), race.bounds().get(BaseGenes.MELANIN));
		assertEquals(List.of(0xE8D0B0, 0xA07850), race.skinPalette());
		assertEquals(GeneValue.Alleles.DOMINANT, race.fixed().get(BaseGenes.FERTILITY));
		assertTrue(race.selectable());
		assertEquals(0, race.dominance());
		Race back = RaceCodecs.RACE.parse(JsonOps.INSTANCE, RaceCodecs.RACE.encodeStart(JsonOps.INSTANCE, race).getOrThrow())
				.getOrThrow();
		assertEquals(race, back);
	}

	@Test
	void invalidRaceJsonIsAnErrorNotACrash() {
		assertTrue(RaceCodecs.RACE.parse(JsonOps.INSTANCE, JsonParser.parseString("{ \"bounds\": { \"x\": [1] } }"))
				.isError());
	}
}
