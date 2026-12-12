package com.ajustor.hearthborn.data;

import com.ajustor.hearthborn.genetics.BaseGenes;
import com.ajustor.hearthborn.genetics.GeneRegistry;
import com.ajustor.hearthborn.genetics.GeneValue;
import com.ajustor.hearthborn.genetics.Genome;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GenomeCodecsTest {
	@Test
	void roundTripKeepsUnknownGenes() {
		GeneRegistry registry = new GeneRegistry();
		BaseGenes.register(registry, id -> 0.3);
		Genome genome = registry.randomGenome(new SplittableRandom(4))
				.with("removedmod:race", GeneValue.Alleles.CARRIER)
				.with("removedmod:mana", new GeneValue.Continuous(0.75))
				.with("removedmod:species", new GeneValue.Category("elf"));
		JsonElement json = GenomeCodecs.GENOME.encodeStart(JsonOps.INSTANCE, genome).getOrThrow();
		Genome back = GenomeCodecs.GENOME.parse(JsonOps.INSTANCE, json).getOrThrow();
		assertEquals(genome, back);
		assertEquals("Aa", json.getAsJsonObject().get("removedmod:race").getAsString());
		assertEquals("elf", json.getAsJsonObject().get("removedmod:species").getAsString());
	}
}
