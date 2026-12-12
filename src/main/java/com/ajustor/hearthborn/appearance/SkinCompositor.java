package com.ajustor.hearthborn.appearance;

import java.util.List;

/**
 * Compose un skin 64×64 à partir de couches (pixels ARGB, ligne par ligne), dans l'ordre donné. Java pur : le
 * client charge les PNG et envoie le résultat à la carte graphique.
 *
 * <p>Couches teintées (peau, cheveux) : leurs gris sont multipliés par la teinte. Visage : gris = ombre de la
 * peau, et des marqueurs exacts pour les yeux et les sourcils. Tenue : couleurs telles quelles.
 */
public final class SkinCompositor {
	public static final int SIZE = 64;

	public static final int MARK_WHITE = 0x00FF00;
	public static final int MARK_RIGHT_IRIS = 0xFF00FF;
	public static final int MARK_LEFT_IRIS = 0x00FFFF;
	public static final int MARK_BROW = 0xFFFF00;
	private static final int EYE_WHITE = 0xF0F0F0;

	public enum Tint {
		SKIN, HAIR, FACE, NONE
	}

	public record Layer(int[] argb, Tint tint) {
		public Layer {
			if (argb.length != SIZE * SIZE) {
				throw new IllegalArgumentException("Une couche fait 64×64 : " + argb.length + " pixels");
			}
		}
	}

	private SkinCompositor() {
	}

	public static int[] compose(List<Layer> layers, Phenotype phenotype, boolean slim) {
		int[] out = new int[SIZE * SIZE];
		for (Layer layer : layers) {
			for (int i = 0; i < out.length; i++) {
				int src = layer.argb()[i];
				if ((src >>> 24) == 0) {
					continue;
				}
				out[i] = over(out[i], color(src, layer.tint(), phenotype));
			}
		}
		return slim ? toSlim(out) : out;
	}

	private static int color(int src, Tint tint, Phenotype p) {
		int alpha = src & 0xFF000000;
		int rgb = src & 0xFFFFFF;
		return switch (tint) {
			case NONE -> src;
			case SKIN -> alpha | multiply(rgb, p.skin());
			case HAIR -> alpha | multiply(rgb, p.hair());
			case FACE -> alpha | switch (rgb) {
				case MARK_WHITE -> EYE_WHITE;
				case MARK_RIGHT_IRIS -> p.eyes();
				case MARK_LEFT_IRIS -> p.otherEye();
				case MARK_BROW -> multiply(0xB0B0B0, p.hair());
				default -> multiply(rgb, p.skin());
			};
		};
	}

	/** Chaque canal multiplié : le gris de la couche porte l'ombre, la teinte la couleur. */
	static int multiply(int a, int b) {
		int r = ((a >> 16) & 0xFF) * ((b >> 16) & 0xFF) / 255;
		int g = ((a >> 8) & 0xFF) * ((b >> 8) & 0xFF) / 255;
		int bl = (a & 0xFF) * (b & 0xFF) / 255;
		return (r << 16) | (g << 8) | bl;
	}

	/** Pose src par-dessus dst (alpha classique). */
	static int over(int dst, int src) {
		int sa = src >>> 24;
		if (sa == 255) {
			return src;
		}
		int da = dst >>> 24;
		int oa = sa + da * (255 - sa) / 255;
		if (oa == 0) {
			return 0;
		}
		int r = channel(src >> 16, dst >> 16, sa, da, oa);
		int g = channel(src >> 8, dst >> 8, sa, da, oa);
		int b = channel(src, dst, sa, da, oa);
		return (oa << 24) | (r << 16) | (g << 8) | b;
	}

	private static int channel(int s, int d, int sa, int da, int oa) {
		s &= 0xFF;
		d &= 0xFF;
		return (s * sa + d * da * (255 - sa) / 255) / oa;
	}

	/** Les quatre cubes de bras (bras et manches, gauche et droit), au coin (u, v) de leur zone. */
	private static final int[][] ARMS = {{40, 16}, {40, 32}, {32, 48}, {48, 48}};

	/**
	 * Passe les bras de 4 à 3 pixels de large, comme les attend le modèle aux bras fins : chaque face de 4 colonnes
	 * perd sa troisième colonne, et les faces sont recalées.
	 */
	static int[] toSlim(int[] wide) {
		int[] out = wide.clone();
		for (int[] arm : ARMS) {
			int u = arm[0], v = arm[1];
			// Efface toute la zone du bras (16×16), puis recopie chaque face à sa place fine.
			for (int y = v; y < v + 16; y++) {
				for (int x = u; x < u + 16; x++) {
					out[y * SIZE + x] = 0;
				}
			}
			// Faces larges : dessus (u+4,v), dessous (u+8,v), droite (u,v+4), avant (u+4,v+4), gauche (u+8,v+4),
			// arrière (u+12,v+4). Faces fines : dessus (u+4,v), dessous (u+7,v), droite (u,v+4), avant (u+4,v+4),
			// gauche (u+7,v+4), arrière (u+11,v+4).
			copy(wide, out, u + 4, v, u + 4, v, 4, true);
			copy(wide, out, u + 8, v, u + 7, v, 4, true);
			copy(wide, out, u, v + 4, u, v + 4, 12, false);
			copy(wide, out, u + 4, v + 4, u + 4, v + 4, 12, true);
			copy(wide, out, u + 8, v + 4, u + 7, v + 4, 12, false);
			copy(wide, out, u + 12, v + 4, u + 11, v + 4, 12, true);
		}
		return out;
	}

	/** Copie une face de 4 colonnes ; {@code narrow} : ne garde que 3 colonnes (sans la troisième). */
	private static void copy(int[] src, int[] dst, int sx, int sy, int dx, int dy, int height, boolean narrow) {
		for (int y = 0; y < height; y++) {
			int written = 0;
			for (int x = 0; x < 4; x++) {
				if (narrow && x == 2) {
					continue;
				}
				dst[(dy + y) * SIZE + dx + written] = src[(sy + y) * SIZE + sx + x];
				written++;
			}
		}
	}
}
