package com.ajustor.hearthborn.api.race;

import com.ajustor.hearthborn.genetics.GeneValue;

import java.util.List;
import java.util.Map;

/**
 * Une race : la valeur du gène {@code hearthborn:race}. Elle peut borner ou fixer d'autres gènes, imposer la palette
 * de la peau, ajouter des parties du corps (oreilles, queue) et des couches de texture (taches, écailles).
 * Déclarée en code ({@link com.ajustor.hearthborn.api.HearthbornRegistrar#race}) ou en JSON dans un data pack
 * ({@code data/<namespace>/hearthborn/races/<nom>.json}).
 *
 * @param bounds      bornes de gènes continus, par identifiant de gène
 * @param fixed       gènes imposés (toujours cette valeur)
 * @param skinPalette couleurs RGB de la peau, de la plus claire à la plus foncée ; la mélanine choisit dedans. Vide :
 *                    la palette humaine
 * @param bodyParts   les parties du corps ajoutées, par identifiant ({@code namespace:nom})
 * @param layers      les couches de texture ajoutées par-dessus la peau
 * @param dominance   entre deux parents de races différentes, la plus dominante l'emporte (à égalité, au hasard)
 * @param selectable  proposée dans l'éditeur de personnage
 */
public record Race(String id, Map<String, Range> bounds, Map<String, GeneValue> fixed, List<Integer> skinPalette,
		List<String> bodyParts, List<Layer> layers, int dominance, boolean selectable) {
	public Race {
		bounds = Map.copyOf(bounds);
		fixed = Map.copyOf(fixed);
		skinPalette = List.copyOf(skinPalette);
		bodyParts = List.copyOf(bodyParts);
		layers = List.copyOf(layers);
	}

	public static Race of(String id) {
		return new Race(id, Map.of(), Map.of(), List.of(), List.of(), List.of(), 0, true);
	}

	public Race withId(String newId) {
		return new Race(newId, bounds, fixed, skinPalette, bodyParts, layers, dominance, selectable);
	}

	/**
	 * La taille de la race, en échelle du corps (1 : la taille vanilla ; possible de 0,75 à 1,15) : borne le gène de
	 * taille. Un nain : {@code withHeight(0.75, 0.87)}.
	 */
	public Race withHeight(double minScale, double maxScale) {
		return withBounds(com.ajustor.hearthborn.genetics.BaseGenes.HEIGHT,
				com.ajustor.hearthborn.genetics.BaseGenes.heightGene(minScale),
				com.ajustor.hearthborn.genetics.BaseGenes.heightGene(maxScale));
	}

	public Race withBounds(String gene, double min, double max) {
		var map = new java.util.HashMap<>(bounds);
		map.put(gene, new Range(min, max));
		return new Race(id, map, fixed, skinPalette, bodyParts, layers, dominance, selectable);
	}

	public Race withFixed(String gene, GeneValue value) {
		var map = new java.util.HashMap<>(fixed);
		map.put(gene, value);
		return new Race(id, bounds, map, skinPalette, bodyParts, layers, dominance, selectable);
	}

	public Race withSkinPalette(Integer... colors) {
		return new Race(id, bounds, fixed, List.of(colors), bodyParts, layers, dominance, selectable);
	}

	public Race withBodyParts(String... parts) {
		return new Race(id, bounds, fixed, skinPalette, List.of(parts), layers, dominance, selectable);
	}

	public Race withLayers(Layer... newLayers) {
		return new Race(id, bounds, fixed, skinPalette, bodyParts, List.of(newLayers), dominance, selectable);
	}

	public Race withDominance(int value) {
		return new Race(id, bounds, fixed, skinPalette, bodyParts, layers, value, selectable);
	}

	public Race withSelectable(boolean value) {
		return new Race(id, bounds, fixed, skinPalette, bodyParts, layers, dominance, value);
	}

	/** Un intervalle dans [0, 1]. */
	public record Range(double min, double max) {
		public static final Range FULL = new Range(0, 1);

		public Range {
			min = Math.clamp(min, 0.0, 1.0);
			max = Math.clamp(max, min, 1.0);
		}

		public Range intersect(Range other) {
			double lo = Math.max(min, other.min);
			double hi = Math.min(max, other.max);
			return lo <= hi ? new Range(lo, hi) : new Range(lo, lo);
		}

		public double clamp(double v) {
			return Math.clamp(v, min, max);
		}

		/** Ramène une valeur de [0, 1] dans l'intervalle, en gardant sa position relative. */
		public double rescale(double v) {
			return min + Math.clamp(v, 0.0, 1.0) * (max - min);
		}
	}

	/**
	 * Une couche de texture ajoutée par la race : {@code textures/hearthborn/<kind>/<nom>.png} du namespace de
	 * {@code id}, teinte {@code skin}, {@code hair} ou {@code none}.
	 */
	public record Layer(String kind, String id, String tint) {
	}
}
