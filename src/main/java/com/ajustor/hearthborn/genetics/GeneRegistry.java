package com.ajustor.hearthborn.genetics;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.random.RandomGenerator;

/** Les gènes déclarés, ceux de Hearthborn et ceux des mods compagnons. */
public final class GeneRegistry {
	private final Map<String, Gene> genes = new LinkedHashMap<>();
	private Set<String> disabled = Set.of();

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

	/**
	 * Les gènes désactivés par le serveur : les nouveaux venus et les nouveau-nés reçoivent leur valeur neutre (voir
	 * {@link #neutral}). Les génomes déjà là ne changent pas.
	 */
	public void setDisabled(Set<String> ids) {
		disabled = Set.copyOf(ids);
	}

	public boolean disabled(String id) {
		return disabled.contains(id);
	}

	/**
	 * La valeur neutre d'un gène désactivé : 0,5 pour un gène continu, deux allèles dominants pour un gène mendélien
	 * (le trait ne se voit plus et ne se transmet plus). Une catégorie (la race) ne se désactive pas : tirée au hasard.
	 */
	public static GeneValue neutral(Gene gene, RandomGenerator random) {
		return switch (gene.random(random)) {
			case GeneValue.Continuous c -> new GeneValue.Continuous(0.5);
			case GeneValue.Alleles a -> new GeneValue.Alleles(true, true);
			case GeneValue.Category c -> c;
		};
	}

	/** La valeur d'un nouveau venu : au hasard, ou neutre si le gène est désactivé. */
	public GeneValue start(Gene gene, RandomGenerator random) {
		return disabled(gene.id()) ? neutral(gene, random) : gene.random(random);
	}

	/** Un génome de départ : chaque gène déclaré tiré au hasard. */
	public Genome randomGenome(RandomGenerator random) {
		Map<String, GeneValue> values = new TreeMap<>();
		for (Gene gene : genes.values()) {
			values.put(gene.id(), start(gene, random));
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
				result = result.with(gene.id(), start(gene, random));
			}
		}
		return result;
	}
}
