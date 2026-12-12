package com.ajustor.hearthborn.genetics;

import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.random.RandomGenerator;

/** Le génome d'un enfant à partir de ceux de ses deux parents. */
public final class Inheritance {
	/**
	 * @param mutationSigma l'écart-type de la mutation des gènes continus (0,05 par défaut ; la consanguinité
	 *                      l'augmente, voir l'appelant).
	 * @param inbreeding    la consanguinité de l'enfant (0 à 1) : la probabilité que ses deux allèles d'un gène
	 *                      mendélien soient la copie d'un même allèle ancestral, ce qui fait ressortir les récessifs.
	 */
	public record Context(RandomGenerator random, double mutationSigma, double inbreeding) {
		public Context {
			if (!(mutationSigma >= 0)) {
				throw new IllegalArgumentException("Écart-type négatif : " + mutationSigma);
			}
			if (!(inbreeding >= 0 && inbreeding <= 1)) {
				throw new IllegalArgumentException("Consanguinité hors de [0, 1] : " + inbreeding);
			}
		}

		public Context(RandomGenerator random, double mutationSigma) {
			this(random, mutationSigma, 0);
		}
	}

	private Inheritance() {
	}

	/**
	 * Croise deux génomes. Chaque gène présent chez au moins un parent passe à l'enfant : par la règle du gène
	 * s'il est déclaré, sinon par celle de sa sorte de valeur. Un gène déclaré qui manque chez un parent est
	 * tiré au hasard pour lui ; un gène inconnu qui manque chez un parent est copié de l'autre.
	 */
	public static Genome cross(Genome a, Genome b, GeneRegistry registry, Context context) {
		TreeSet<String> ids = new TreeSet<>(a.values().keySet());
		ids.addAll(b.values().keySet());
		for (Gene gene : registry.all()) {
			ids.add(gene.id());
		}
		Map<String, GeneValue> child = new TreeMap<>();
		for (String id : ids) {
			Optional<Gene> gene = registry.get(id);
			Optional<GeneValue> va = a.get(id);
			Optional<GeneValue> vb = b.get(id);
			GeneValue value;
			if (gene.isPresent() && registry.disabled(id)) {
				value = GeneRegistry.neutral(gene.get(), context.random());
			} else if (gene.isPresent()) {
				GeneValue pa = va.orElseGet(() -> gene.get().random(context.random()));
				GeneValue pb = vb.orElseGet(() -> gene.get().random(context.random()));
				value = gene.get().inherit(pa, pb, context);
			} else if (va.isPresent() && vb.isPresent()) {
				value = byKind(va.get(), vb.get(), context);
			} else {
				value = va.or(() -> vb).orElseThrow();
			}
			child.put(id, value);
		}
		return new Genome(child);
	}

	/**
	 * La règle par défaut : mélange pour deux valeurs continues, Mendel pour deux paires d'allèles, la catégorie
	 * d'un parent au hasard (un gène déclaré peut faire mieux, un hybride par exemple).
	 */
	public static GeneValue byKind(GeneValue a, GeneValue b, Context context) {
		if (a instanceof GeneValue.Continuous ca && b instanceof GeneValue.Continuous cb) {
			return blend(ca, cb, context);
		}
		if (a instanceof GeneValue.Alleles aa && b instanceof GeneValue.Alleles ab) {
			return mendel(aa, ab, context);
		}
		// Deux catégories, ou deux sortes différentes sous le même identifiant (données abîmées) : un parent au hasard.
		return context.random().nextBoolean() ? a : b;
	}

	/** g = clamp(gA + t (gB − gA) + ε, 0, 1), t ~ U(0, 1), ε ~ N(0, σ). */
	public static GeneValue.Continuous blend(GeneValue.Continuous a, GeneValue.Continuous b, Context context) {
		RandomGenerator random = context.random();
		double t = random.nextDouble();
		double epsilon = random.nextGaussian() * context.mutationSigma();
		return GeneValue.Continuous.clamped(a.value() + t * (b.value() - a.value()) + epsilon);
	}

	/**
	 * Mendel, avec la consanguinité : avec la probabilité {@code inbreeding}, les deux allèles de l'enfant sont la
	 * copie d'un seul (identiques par descendance) ; sinon chaque parent transmet un des siens.
	 */
	public static GeneValue.Alleles mendel(GeneValue.Alleles a, GeneValue.Alleles b, Context context) {
		RandomGenerator random = context.random();
		if (context.inbreeding() > 0 && random.nextDouble() < context.inbreeding()) {
			GeneValue.Alleles parent = random.nextBoolean() ? a : b;
			boolean allele = random.nextBoolean() ? parent.first() : parent.second();
			return new GeneValue.Alleles(allele, allele);
		}
		return mendel(a, b, random);
	}

	/** Chaque parent transmet un de ses deux allèles, au hasard. */
	public static GeneValue.Alleles mendel(GeneValue.Alleles a, GeneValue.Alleles b, RandomGenerator random) {
		boolean fromA = random.nextBoolean() ? a.first() : a.second();
		boolean fromB = random.nextBoolean() ? b.first() : b.second();
		return new GeneValue.Alleles(fromA, fromB);
	}
}
