package com.ajustor.hearthborn.genetics;

import java.util.random.RandomGenerator;

/**
 * Un gène déclaré : son identifiant ({@code namespace:nom}), comment le tirer au hasard pour un nouveau venu,
 * et comment un enfant l'hérite de ses deux parents. Les mods compagnons déclarent les leurs (race, mana...).
 */
public interface Gene {
	String id();

	/** La valeur d'un génome de départ (nouveau joueur, nouveau villageois). */
	GeneValue random(RandomGenerator random);

	/** La valeur de l'enfant. Par défaut, la règle qui va avec la sorte de valeur. */
	default GeneValue inherit(GeneValue a, GeneValue b, Inheritance.Context context) {
		return Inheritance.byKind(a, b, context);
	}

	/** Un gène continu, tiré uniformément entre 0 et 1, hérité par mélange + mutation. */
	record ContinuousGene(String id) implements Gene {
		@Override
		public GeneValue random(RandomGenerator random) {
			return new GeneValue.Continuous(random.nextDouble());
		}
	}

	/**
	 * Un gène mendélien. Chaque allèle d'un génome de départ est récessif avec la probabilité
	 * {@code recessiveFrequency} : le trait apparaît donc chez environ {@code recessiveFrequency²} des nouveaux venus.
	 */
	record MendelianGene(String id, double recessiveFrequency) implements Gene {
		public MendelianGene {
			if (!(recessiveFrequency >= 0 && recessiveFrequency <= 1)) {
				throw new IllegalArgumentException("Fréquence hors de [0, 1] : " + recessiveFrequency);
			}
		}

		@Override
		public GeneValue random(RandomGenerator random) {
			return new GeneValue.Alleles(random.nextDouble() >= recessiveFrequency,
					random.nextDouble() >= recessiveFrequency);
		}
	}
}
