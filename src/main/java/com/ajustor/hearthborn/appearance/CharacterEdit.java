package com.ajustor.hearthborn.appearance;

import com.ajustor.hearthborn.genetics.BaseGenes;
import com.ajustor.hearthborn.genetics.GeneValue;
import com.ajustor.hearthborn.genetics.Genome;

import java.util.Map;
import java.util.Set;

/**
 * Ce que l'éditeur a le droit de changer dans un génome. Le serveur fusionne les valeurs reçues sur le génome
 * existant : seuls les gènes éditables bougent, bornés ; tout le reste (gènes mendéliens, gènes des autres mods)
 * reste tel quel, quoi que le client envoie.
 */
public final class CharacterEdit {
	/** Les gènes que l'éditeur propose en curseurs. */
	public static final Set<String> EDITABLE = Set.of(BaseGenes.HEIGHT, BaseGenes.BUILD, BaseGenes.MELANIN,
			BaseGenes.HAIR_DARK, BaseGenes.HAIR_RED, BaseGenes.EYE_HUE, BaseGenes.EYE_SHADE, BaseGenes.FACE);

	/** Les bornes d'un gène éditable pour un humain donné (race, contraintes des mods compagnons). */
	public interface Bounds {
		Bounds NONE = gene -> new double[] {0, 1};

		/** {min, max}, dans [0, 1]. */
		double[] of(String gene);
	}

	private CharacterEdit() {
	}

	public static Genome apply(Genome current, Map<String, Double> edits, Bounds bounds) {
		Genome result = current;
		for (Map.Entry<String, Double> e : edits.entrySet()) {
			String gene = e.getKey();
			Double value = e.getValue();
			if (!EDITABLE.contains(gene) || value == null || value.isNaN()) {
				continue;
			}
			double[] range = bounds.of(gene);
			result = result.with(gene, GeneValue.Continuous.clamped(Math.clamp(value, range[0], range[1])));
		}
		return result;
	}
}
