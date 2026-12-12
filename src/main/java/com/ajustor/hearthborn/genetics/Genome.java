package com.ajustor.hearthborn.genetics;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Le génome d'un humain : une valeur par identifiant de gène. Immuable. Les gènes que plus aucun mod ne déclare
 * sont gardés tels quels, pour ne rien perdre si leur mod revient.
 */
public final class Genome {
	public static final Genome EMPTY = new Genome(Map.of());

	private final Map<String, GeneValue> values;

	public Genome(Map<String, ? extends GeneValue> values) {
		this.values = Collections.unmodifiableMap(new TreeMap<>(values));
	}

	public Map<String, GeneValue> values() {
		return values;
	}

	public Optional<GeneValue> get(String gene) {
		return Optional.ofNullable(values.get(gene));
	}

	/** La valeur d'un gène continu, ou {@code fallback} s'il manque ou n'est pas continu. */
	public double continuous(String gene, double fallback) {
		return values.get(gene) instanceof GeneValue.Continuous c ? c.value() : fallback;
	}

	/** Le trait récessif de ce gène mendélien est-il visible ? Faux s'il manque. */
	public boolean expressesRecessive(String gene) {
		return values.get(gene) instanceof GeneValue.Alleles a && a.expressesRecessive();
	}

	public Genome with(String gene, GeneValue value) {
		TreeMap<String, GeneValue> copy = new TreeMap<>(values);
		copy.put(gene, value);
		return new Genome(copy);
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Genome other && values.equals(other.values);
	}

	@Override
	public int hashCode() {
		return values.hashCode();
	}

	@Override
	public String toString() {
		return "Genome" + values;
	}
}
