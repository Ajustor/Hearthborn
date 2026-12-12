package com.ajustor.hearthborn.appearance;

import com.ajustor.hearthborn.genetics.BaseGenes;
import com.ajustor.hearthborn.genetics.Genome;

/**
 * Ce qu'on voit d'un génome : les couleurs, le visage, la taille et la corpulence. Calculé, jamais stocké.
 * Les couleurs sont en RGB (0xRRGGBB).
 */
public record Phenotype(int skin, int hair, int eyes, int otherEye, int face, double scale, double width,
		boolean leftHanded) {
	/** Le nombre de visages proposés. */
	public static final int FACES = 4;
	public static final double MIN_SCALE = BaseGenes.MIN_SCALE;
	public static final double MAX_SCALE = BaseGenes.MAX_SCALE;

	private static final int[] SKIN = {0xF7DCC8, 0xEDC1A0, 0xD9A07A, 0xB57A52, 0x8C5A38, 0x623C24, 0x3E261A};
	private static final int[] HAIR = {0xEAD290, 0xC9A05A, 0x8A5E34, 0x5A3A22, 0x2E201A, 0x16110F};
	private static final int RED_HAIR = 0xB8502C;
	private static final int[] EYES = {0x4A86D0, 0x5E9AA8, 0x5C9A48, 0x8E7A3A, 0x6E4422, 0x3E2414};

	public static Phenotype of(Genome genome) {
		return of(genome, java.util.List.of());
	}

	/** Avec la palette de peau d'une race (vide : la palette humaine). */
	public static Phenotype of(Genome genome, java.util.List<Integer> skinPalette) {
		double melanin = genome.continuous(BaseGenes.MELANIN, 0.3);
		double dark = genome.continuous(BaseGenes.HAIR_DARK, 0.5);
		double red = genome.continuous(BaseGenes.HAIR_RED, 0);
		double eyeHue = genome.continuous(BaseGenes.EYE_HUE, 0.5);
		double eyeShade = genome.continuous(BaseGenes.EYE_SHADE, 0.5);
		int hair = gradient(HAIR, dark);
		// Le roux se voit surtout sur les cheveux clairs : le pigment foncé le masque.
		hair = mix(hair, RED_HAIR, red * red * (1 - 0.8 * dark));
		int eyes = shade(gradient(EYES, eyeHue), eyeShade);
		int otherEye = genome.expressesRecessive(BaseGenes.HETEROCHROMIA)
				? shade(gradient(EYES, (eyeHue + 0.5) % 1.0), eyeShade)
				: eyes;
		int face = Math.min(FACES - 1, (int) (genome.continuous(BaseGenes.FACE, 0) * FACES));
		double scale = MIN_SCALE + (MAX_SCALE - MIN_SCALE) * genome.continuous(BaseGenes.HEIGHT, 0.6);
		double width = 0.9 + 0.25 * genome.continuous(BaseGenes.BUILD, 0.4);
		int[] palette = skinPalette.isEmpty() ? SKIN : skinPalette.stream().mapToInt(Integer::intValue).toArray();
		int skin = palette.length == 1 ? palette[0] : gradient(palette, melanin);
		return new Phenotype(skin, hair, eyes, otherEye, face, scale, width,
				genome.expressesRecessive(BaseGenes.LEFT_HANDED));
	}

	/** Interpole linéairement entre des couleurs régulièrement espacées sur [0, 1]. */
	static int gradient(int[] stops, double t) {
		t = Math.clamp(t, 0.0, 1.0) * (stops.length - 1);
		int i = Math.min((int) t, stops.length - 2);
		return mix(stops[i], stops[i + 1], t - i);
	}

	static int mix(int a, int b, double t) {
		t = Math.clamp(t, 0.0, 1.0);
		int r = (int) Math.round(((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
		int g = (int) Math.round(((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
		int bl = (int) Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
		return (r << 16) | (g << 8) | bl;
	}

	/** 0 : plus sombre, 1 : plus clair. */
	static int shade(int color, double s) {
		return s < 0.5 ? mix(color, 0x000000, (0.5 - s) * 0.8) : mix(color, 0xFFFFFF, (s - 0.5) * 0.5);
	}
}
