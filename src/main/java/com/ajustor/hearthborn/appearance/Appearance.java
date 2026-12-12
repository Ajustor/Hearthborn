package com.ajustor.hearthborn.appearance;

/**
 * Ce que le joueur choisit et qui ne s'hérite pas : le sexe, la carrure (épaules, hanches, poitrine) et les couches
 * (coupe, pilosité, tenue). Les teintes et la taille viennent du génome, pas d'ici.
 *
 * @param shoulders  largeur d'épaules, 0 à 1 (0,5 = vanilla)
 * @param hips       largeur de hanches, 0 à 1 (0,5 = vanilla)
 * @param chest      taille de la poitrine, 0 (aucune) à 1, quel que soit le sexe
 * @param hair       la coupe (identifiant d'une couche, « » pour aucune) ; de même pour la pilosité et la tenue
 * @param mojangSkin le joueur garde son skin Mojang au lieu du corps composé
 * @param customized le joueur est passé par l'éditeur (sinon il s'ouvre à sa venue)
 */
public record Appearance(Sex sex, double shoulders, double hips, double chest, String hair, String facialHair, String outfit,
		boolean mojangSkin, boolean customized) {
	public static final Appearance DEFAULT =
			new Appearance(Sex.FEMALE, 0.5, 0.5, 0.5, "hearthborn:short", "", "hearthborn:tunic", false, false);

	public Appearance {
		shoulders = clamp01(shoulders);
		hips = clamp01(hips);
		chest = clamp01(chest);
		hair = hair == null ? "" : hair;
		facialHair = facialHair == null ? "" : facialHair;
		outfit = outfit == null ? "" : outfit;
	}

	private static double clamp01(double v) {
		return Double.isNaN(v) ? 0.5 : Math.clamp(v, 0.0, 1.0);
	}

	public Appearance withCustomized(boolean value) {
		return new Appearance(sex, shoulders, hips, chest, hair, facialHair, outfit, mojangSkin, value);
	}
}
