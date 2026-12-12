package com.ajustor.hearthborn.genetics;

/**
 * La valeur d'un gène dans un génome. Trois sortes : continue (entre 0 et 1), paire d'allèles (A dominant,
 * a récessif) ou catégorie (une race, par exemple). La règle d'héritage par défaut se déduit de la sorte de valeur, ce qui permet de transmettre
 * aussi les gènes d'un mod compagnon absent.
 */
public sealed interface GeneValue {
	/** Une valeur parmi une liste nommée par le mod qui déclare le gène (ex. « elf »). */
	record Category(String value) implements GeneValue {
		public Category {
			if (value == null || value.isEmpty()) {
				throw new IllegalArgumentException("Catégorie vide");
			}
		}
	}

	/** Un gène continu, toujours entre 0 et 1. */
	record Continuous(double value) implements GeneValue {
		public Continuous {
			if (!(value >= 0 && value <= 1)) {
				throw new IllegalArgumentException("Valeur hors de [0, 1] : " + value);
			}
		}

		public static Continuous clamped(double value) {
			return new Continuous(Double.isNaN(value) ? 0.5 : Math.clamp(value, 0.0, 1.0));
		}
	}

	/**
	 * Une paire d'allèles : {@code true} pour l'allèle dominant A, {@code false} pour le récessif a. Le trait
	 * récessif s'exprime seulement chez aa.
	 */
	record Alleles(boolean first, boolean second) implements GeneValue {
		/** L'ordre des allèles ne compte pas : aA est rangé en Aa, pour que les deux soient égaux. */
		public Alleles {
			if (!first && second) {
				first = true;
				second = false;
			}
		}

		public static final Alleles DOMINANT = new Alleles(true, true);
		public static final Alleles CARRIER = new Alleles(true, false);
		public static final Alleles RECESSIVE = new Alleles(false, false);

		/** Le trait récessif est-il visible (aa) ? */
		public boolean expressesRecessive() {
			return !first && !second;
		}

		/** Notation habituelle : « AA », « Aa » ou « aa ». */
		public String notation() {
			return (first || second ? "A" : "a") + (first && second ? "A" : "a");
		}

		public static boolean isNotation(String s) {
			return s.equals("AA") || s.equals("Aa") || s.equals("aA") || s.equals("aa");
		}

		public static Alleles parse(String notation) {
			return switch (notation) {
				case "AA" -> DOMINANT;
				case "Aa", "aA" -> CARRIER;
				case "aa" -> RECESSIVE;
				default -> throw new IllegalArgumentException("Allèles inconnus : " + notation);
			};
		}
	}
}
