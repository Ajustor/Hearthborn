package com.ajustor.hearthborn.genetics;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.random.RandomGenerator;

/** Les gènes déclarés, ceux de Hearthborn et ceux des mods compagnons. */
public final class GeneRegistry {
	private final Map<String, Gene> genes = new LinkedHashMap<>();

	public GeneRegistry register(Gene gene) {
		if (genes.putIfAbsent(gene.id(), gene) != null) {
			throw new IllegalStateException("Gène déjà déclaré : " + gene.id());
		}
		return this;
	}

	public Optional<Gene> get(String id) {
		return Optional.ofNullable(genes.get(id));
	}

	public Collection<Gene> all() {
		return Collections.unmodifiableCollection(genes.values());
	}

	/** Un génome de départ : chaque gène déclaré tiré au hasard. */
	public Genome randomGenome(RandomGenerator random) {
		Map<String, GeneValue> values = new TreeMap<>();
		for (Gene gene : genes.values()) {
			values.put(gene.id(), gene.random(random));
		}
		return new Genome(values);
	}

	/**
	 * Complète un génome avec les gènes déclarés qui lui manquent (un mod compagnon ajouté après coup), sans
	 * toucher aux autres. Renvoie le même objet si rien ne manque.
	 */
	public Genome complete(Genome genome, RandomGenerator random) {
		Genome result = genome;
		for (Gene gene : genes.values()) {
			if (genome.get(gene.id()).isEmpty()) {
				result = result.with(gene.id(), gene.random(random));
			}
		}
		return result;
	}
}
