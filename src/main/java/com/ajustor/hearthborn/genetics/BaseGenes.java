package com.ajustor.hearthborn.genetics;

/** Les gènes de Hearthborn (v1). Les identifiants sont figés : ils sont écrits dans les sauvegardes. */
public final class BaseGenes {
	public static final String HEIGHT = "hearthborn:height";
	public static final String BUILD = "hearthborn:build";
	public static final String MELANIN = "hearthborn:melanin";
	public static final String HAIR_DARK = "hearthborn:hair_dark";
	public static final String HAIR_RED = "hearthborn:hair_red";
	/** La couleur des yeux se lit sur deux axes. */
	public static final String EYE_HUE = "hearthborn:eye_hue";
	public static final String EYE_SHADE = "hearthborn:eye_shade";
	public static final String FACE = "hearthborn:face";
	/** aa : gaucher. */
	public static final String LEFT_HANDED = "hearthborn:left_handed";
	/** aa : yeux de deux couleurs. */
	public static final String HETEROCHROMIA = "hearthborn:heterochromia";
	/** aa : infertile. */
	public static final String FERTILITY = "hearthborn:fertility";

	/**
	 * La taille (échelle du corps) aux deux bouts du gène {@link #HEIGHT}. Large, pour que les races puissent être plus
	 * petites ou plus grandes que l'humain : l'humain lui-même est borné à 0,85–1,10.
	 */
	public static final double MIN_SCALE = 0.75;
	public static final double MAX_SCALE = 1.15;

	/** La valeur du gène {@link #HEIGHT} qui donne cette échelle (ramenée dans 0–1). */
	public static double heightGene(double scale) {
		return Math.clamp((scale - MIN_SCALE) / (MAX_SCALE - MIN_SCALE), 0.0, 1.0);
	}

	private BaseGenes() {
	}

	/**
	 * Déclare les gènes de base.
	 *
	 * @param recessive la fréquence de l'allèle récessif de départ, par gène mendélien
	 */
	public static void register(GeneRegistry registry, java.util.function.ToDoubleFunction<String> recessive) {
		for (String id : new String[] {HEIGHT, BUILD, MELANIN, HAIR_DARK, HAIR_RED, EYE_HUE, EYE_SHADE, FACE}) {
			registry.register(new Gene.ContinuousGene(id));
		}
		for (String id : new String[] {LEFT_HANDED, HETEROCHROMIA, FERTILITY}) {
			registry.register(new Gene.MendelianGene(id, recessive.applyAsDouble(id)));
		}
	}
}
