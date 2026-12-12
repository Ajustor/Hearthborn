package com.ajustor.hearthborn.race;

import com.ajustor.hearthborn.api.EditorConstraint;
import com.ajustor.hearthborn.api.HearthbornApi;
import com.ajustor.hearthborn.api.race.Race;
import com.ajustor.hearthborn.appearance.CharacterEdit;
import com.ajustor.hearthborn.genetics.GeneValue;
import com.ajustor.hearthborn.genetics.Genome;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Le seul endroit où un génome est ramené dans les règles de sa race et des contraintes : après le tirage de départ,
 * l'ajout de gènes, l'éditeur, un changement de race et une naissance. Une race inconnue (mod retiré) n'impose
 * rien, et le gène de race est gardé tel quel.
 */
public final class RaceRules {
	private RaceRules() {
	}

	public static String raceId(Genome genome) {
		return genome.get(HearthbornApi.RACE_GENE) instanceof Optional<GeneValue> v && v.isPresent()
				&& v.get() instanceof GeneValue.Category c ? c.value() : HearthbornApi.HUMAN;
	}

	public static Optional<Race> race(Genome genome, RaceStore store) {
		return store.get(raceId(genome));
	}

	/** Les bornes d'un gène continu pour ce génome : celles de la race, croisées avec les contraintes. */
	public static Race.Range bounds(Genome genome, String gene, RaceStore store, List<EditorConstraint> constraints) {
		Race.Range range = Race.Range.FULL;
		Optional<Race> race = race(genome, store);
		if (race.isPresent()) {
			Race.Range r = race.get().bounds().get(gene);
			if (r != null) {
				range = range.intersect(r);
			}
		}
		for (EditorConstraint constraint : constraints) {
			Optional<Race.Range> r = constraint.bounds(genome, gene);
			if (r.isPresent()) {
				range = range.intersect(r.get());
			}
		}
		return range;
	}

	public static Race.Range bounds(Genome genome, String gene, RaceStore store) {
		return bounds(genome, gene, store, RaceStore.CONSTRAINTS);
	}

	/** Le joueur peut-il régler ce gène dans l'éditeur ? Pas s'il est fixé par sa race. */
	public static boolean editable(Genome genome, String gene, RaceStore store) {
		return CharacterEdit.EDITABLE.contains(gene)
				&& race(genome, store).map(r -> !r.fixed().containsKey(gene)).orElse(true);
	}

	/**
	 * Applique les gènes fixés par la race, puis ramène chaque gène continu dans ses bornes : par simple serrage, ou
	 * ({@code rescale}) en gardant sa position relative, pour un génome qui n'a jamais connu ces bornes (tirage de
	 * départ, changement de race).
	 */
	public static Genome normalize(Genome genome, RaceStore store, List<EditorConstraint> constraints, boolean rescale) {
		Genome result = genome;
		Optional<Race> race = race(genome, store);
		if (race.isPresent()) {
			for (Map.Entry<String, GeneValue> fixed : race.get().fixed().entrySet()) {
				result = result.with(fixed.getKey(), fixed.getValue());
			}
		}
		for (Map.Entry<String, GeneValue> e : result.values().entrySet()) {
			if (e.getValue() instanceof GeneValue.Continuous c && !(race.isPresent() && race.get().fixed().containsKey(e.getKey()))) {
				Race.Range range = bounds(result, e.getKey(), store, constraints);
				if (!range.equals(Race.Range.FULL)) {
					double v = rescale ? range.rescale(c.value()) : range.clamp(c.value());
					if (v != c.value()) {
						result = result.with(e.getKey(), GeneValue.Continuous.clamped(v));
					}
				}
			}
		}
		return result;
	}

	public static Genome normalize(Genome genome, RaceStore store, boolean rescale) {
		return normalize(genome, store, RaceStore.CONSTRAINTS, rescale);
	}
}
