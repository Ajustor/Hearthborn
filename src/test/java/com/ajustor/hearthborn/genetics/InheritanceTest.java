package com.ajustor.hearthborn.genetics;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class InheritanceTest {
	private static GeneRegistry registry(double recessive) {
		GeneRegistry registry = new GeneRegistry();
		BaseGenes.register(registry, id -> recessive);
		return registry;
	}

	private static Inheritance.Context context(long seed, double sigma) {
		return new Inheritance.Context(new SplittableRandom(seed), sigma);
	}

	@Test
	void randomGenomeHasEveryDeclaredGene() {
		GeneRegistry registry = registry(0.3);
		Genome genome = registry.randomGenome(new SplittableRandom(1));
		for (Gene gene : registry.all()) {
			assertTrue(genome.get(gene.id()).isPresent(), gene.id());
		}
	}

	@Test
	void sameSeedGivesSameChild() {
		GeneRegistry registry = registry(0.3);
		Genome a = registry.randomGenome(new SplittableRandom(1));
		Genome b = registry.randomGenome(new SplittableRandom(2));
		assertEquals(Inheritance.cross(a, b, registry, context(7, 0.05)),
				Inheritance.cross(a, b, registry, context(7, 0.05)));
	}

	@Test
	void withoutMutationChildStaysBetweenParents() {
		GeneRegistry registry = registry(0.3);
		Genome a = new Genome(Map.of(BaseGenes.MELANIN, new GeneValue.Continuous(0.2)));
		Genome b = new Genome(Map.of(BaseGenes.MELANIN, new GeneValue.Continuous(0.6)));
		for (long seed = 0; seed < 200; seed++) {
			double m = Inheritance.cross(a, b, registry, context(seed, 0)).continuous(BaseGenes.MELANIN, -1);
			assertTrue(m >= 0.2 && m <= 0.6, "hors des parents : " + m);
		}
	}

	@Test
	void mutationStaysInRangeAndHasExpectedSpread() {
		Inheritance.Context ctx = context(3, 0.05);
		GeneValue.Continuous one = new GeneValue.Continuous(1.0);
		double sum = 0, sumSq = 0;
		int n = 20_000;
		GeneValue.Continuous half = new GeneValue.Continuous(0.5);
		for (int i = 0; i < n; i++) {
			assertTrue(Inheritance.blend(one, one, ctx).value() <= 1.0);
			double v = Inheritance.blend(half, half, ctx).value() - 0.5;
			sum += v;
			sumSq += v * v;
		}
		double mean = sum / n;
		double sd = Math.sqrt(sumSq / n - mean * mean);
		assertEquals(0, mean, 0.002);
		assertEquals(0.05, sd, 0.002);
	}

	@Test
	void mendelFollowsExpectedRatios() {
		RandomGeneratorCounter counts = new RandomGeneratorCounter();
		var random = new SplittableRandom(11);
		for (int i = 0; i < 40_000; i++) {
			counts.add(Inheritance.mendel(GeneValue.Alleles.CARRIER, GeneValue.Alleles.CARRIER, random));
		}
		// Aa × Aa : 1/4 AA, 1/2 Aa, 1/4 aa.
		assertEquals(0.25, counts.ratio("AA"), 0.01);
		assertEquals(0.50, counts.ratio("Aa"), 0.01);
		assertEquals(0.25, counts.ratio("aa"), 0.01);
		for (int i = 0; i < 100; i++) {
			assertFalse(Inheritance.mendel(GeneValue.Alleles.DOMINANT, GeneValue.Alleles.CARRIER, random)
					.expressesRecessive());
			assertTrue(Inheritance.mendel(GeneValue.Alleles.RECESSIVE, GeneValue.Alleles.RECESSIVE, random)
					.expressesRecessive());
		}
	}

	@Test
	void disabledGenesAreNeutralForNewcomersAndNewborns() {
		GeneRegistry registry = new GeneRegistry();
		BaseGenes.register(registry, id -> 1.0);
		registry.setDisabled(java.util.Set.of(BaseGenes.FERTILITY, BaseGenes.HEIGHT));
		java.util.SplittableRandom random = new java.util.SplittableRandom(3);
		Genome newcomer = registry.randomGenome(random);
		assertFalse(newcomer.expressesRecessive(BaseGenes.FERTILITY));
		assertTrue(newcomer.expressesRecessive(BaseGenes.LEFT_HANDED));
		assertEquals(0.5, newcomer.continuous(BaseGenes.HEIGHT, 0));
		// Deux parents porteurs (d'avant la désactivation) : l'enfant ne l'est plus.
		Genome carrier = newcomer.with(BaseGenes.FERTILITY, new GeneValue.Alleles(false, false));
		Genome child = Inheritance.cross(carrier, carrier, registry, new Inheritance.Context(random, 0.05));
		assertEquals(new GeneValue.Alleles(true, true), child.get(BaseGenes.FERTILITY).orElseThrow());
		assertTrue(child.expressesRecessive(BaseGenes.LEFT_HANDED));
	}

	@Test
	void inbreedingBringsOutRecessives() {
		RandomGeneratorCounter counts = new RandomGeneratorCounter();
		var context = new Inheritance.Context(new SplittableRandom(13), 0.05, 0.25);
		for (int i = 0; i < 40_000; i++) {
			counts.add(Inheritance.mendel(GeneValue.Alleles.CARRIER, GeneValue.Alleles.CARRIER, context));
		}
		// F = 1/4 : aa = (1 − F)/4 + F/2 = 0,3125 (au lieu de 0,25) ; les porteurs Aa se raréfient d'autant.
		assertEquals(0.3125, counts.ratio("aa"), 0.01);
		assertEquals(0.375, counts.ratio("Aa"), 0.01);
	}

	@Test
	void startingAlleleFrequencyIsHonoured() {
		Gene gene = new Gene.MendelianGene("test:trait", 0.3);
		var random = new SplittableRandom(5);
		int recessive = 0, n = 40_000;
		for (int i = 0; i < n; i++) {
			if (((GeneValue.Alleles) gene.random(random)).expressesRecessive()) {
				recessive++;
			}
		}
		assertEquals(0.09, recessive / (double) n, 0.01);
	}

	@Test
	void unknownGenesAreKeptAndInherited() {
		GeneRegistry registry = registry(0.3);
		Genome a = registry.randomGenome(new SplittableRandom(1)).with("othermod:race", GeneValue.Alleles.CARRIER)
				.with("othermod:mana", new GeneValue.Continuous(0.9));
		Genome b = registry.randomGenome(new SplittableRandom(2)).with("othermod:mana", new GeneValue.Continuous(0.9));
		Genome child = Inheritance.cross(a, b, registry, context(1, 0));
		assertEquals(GeneValue.Alleles.CARRIER, child.get("othermod:race").orElseThrow());
		assertEquals(0.9, child.continuous("othermod:mana", -1), 1e-9);
	}

	@Test
	void categoryComesFromOneParent() {
		GeneRegistry registry = new GeneRegistry();
		Genome a = new Genome(Map.of("othermod:race", new GeneValue.Category("elf")));
		Genome b = new Genome(Map.of("othermod:race", new GeneValue.Category("dwarf")));
		java.util.Set<GeneValue> seen = new java.util.HashSet<>();
		for (long seed = 0; seed < 50; seed++) {
			seen.add(Inheritance.cross(a, b, registry, context(seed, 0.05)).get("othermod:race").orElseThrow());
		}
		assertEquals(java.util.Set.of(new GeneValue.Category("elf"), new GeneValue.Category("dwarf")), seen);
	}

	@Test
	void completeAddsOnlyMissingGenes() {
		GeneRegistry registry = registry(0.3);
		Genome partial = new Genome(Map.of(BaseGenes.HEIGHT, new GeneValue.Continuous(0.42),
				"othermod:x", new GeneValue.Continuous(0.1)));
		Genome full = registry.complete(partial, new SplittableRandom(1));
		assertEquals(0.42, full.continuous(BaseGenes.HEIGHT, -1));
		assertEquals(0.1, full.continuous("othermod:x", -1));
		assertEquals(registry.all().size() + 1, full.values().size());
		assertSame(full, registry.complete(full, new SplittableRandom(1)));
	}

	@Test
	void allelesNotationRoundTrips() {
		for (var a : new GeneValue.Alleles[] {GeneValue.Alleles.DOMINANT, GeneValue.Alleles.CARRIER,
				GeneValue.Alleles.RECESSIVE}) {
			assertEquals(a, GeneValue.Alleles.parse(a.notation()));
		}
		assertEquals(GeneValue.Alleles.CARRIER, new GeneValue.Alleles(false, true));
	}

	private static final class RandomGeneratorCounter {
		private final Map<String, Integer> counts = new java.util.HashMap<>();
		private int total;

		void add(GeneValue.Alleles a) {
			counts.merge(a.notation(), 1, Integer::sum);
			total++;
		}

		double ratio(String notation) {
			return counts.getOrDefault(notation, 0) / (double) total;
		}
	}
}
