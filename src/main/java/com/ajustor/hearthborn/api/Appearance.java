package com.ajustor.hearthborn.api;

/**
 * Ce que le joueur choisit et qui ne s'hérite pas : le sexe, la carrure (épaules, hanches, poitrine) et les couches
 * (coupe, pilosité, tenue). Les teintes et la taille viennent du génome, pas d'ici.
 *
 * @param shoulders  largeur d'épaules, 0 à 1 (0,5 = vanilla)
 * @param hips       largeur de hanches, 0 à 1 (0,5 = vanilla)
 * @param chest      taille de la poitrine, 0 (aucune) à 1, quel que soit le sexe
 * @param hair        la coupe (identifiant d'une couche, « » pour aucune) ; de même pour la pilosité, la tenue,
 *                    l'accessoire et les marques du visage
 * @param mojangSkin  le joueur garde son skin Mojang au lieu du corps composé
 * @param customized  le joueur est passé par l'éditeur (sinon il s'ouvre à sa venue)
 * @param accessory   un accessoire (lunettes, boucles d'oreilles...), « » pour aucun
 * @param marks       des marques du visage (taches de rousseur, cicatrice...), « » pour aucune
 * @param hairDye     la teinture des cheveux (RGB), {@link #NATURAL} pour la couleur des gènes ; elle ne s'hérite pas
 * @param outfitColor la couleur de la tenue (RGB), {@link #NATURAL} pour celle d'origine
 */
public record Appearance(Sex sex, double shoulders, double hips, double chest, String hair, String facialHair, String outfit,
		boolean mojangSkin, boolean customized, String accessory, String marks, int hairDye, int outfitColor) {
	/** Pas de teinture : la couleur des gènes (cheveux), ou celle d'origine (tenue). */
	public static final int NATURAL = -1;

	public static final Appearance DEFAULT =
			new Appearance(Sex.FEMALE, 0.5, 0.5, 0.5, "hearthborn:short", "", "hearthborn:tunic", false, false);

	/** Sans accessoire, sans marques, sans teinture (la forme de l'API 0.1 à 0.3). */
	public Appearance(Sex sex, double shoulders, double hips, double chest, String hair, String facialHair, String outfit,
			boolean mojangSkin, boolean customized) {
		this(sex, shoulders, hips, chest, hair, facialHair, outfit, mojangSkin, customized, "", "", NATURAL, NATURAL);
	}

	public Appearance {
		shoulders = clamp01(shoulders);
		hips = clamp01(hips);
		chest = clamp01(chest);
		hair = hair == null ? "" : hair;
		facialHair = facialHair == null ? "" : facialHair;
		outfit = outfit == null ? "" : outfit;
		accessory = accessory == null ? "" : accessory;
		marks = marks == null ? "" : marks;
		hairDye = color(hairDye);
		outfitColor = color(outfitColor);
	}

	private static int color(int rgb) {
		return rgb < 0 || rgb > 0xFFFFFF ? NATURAL : rgb;
	}

	private static double clamp01(double v) {
		return Double.isNaN(v) ? 0.5 : Math.clamp(v, 0.0, 1.0);
	}

	public Appearance withCustomized(boolean value) {
		return new Appearance(sex, shoulders, hips, chest, hair, facialHair, outfit, mojangSkin, value, accessory, marks,
				hairDye, outfitColor);
	}

	/** La même, avec cette poitrine (un enfant n'en a pas encore). */
	public Appearance withChest(double value) {
		return new Appearance(sex, shoulders, hips, value, hair, facialHair, outfit, mojangSkin, customized, accessory, marks,
				hairDye, outfitColor);
	}
}
