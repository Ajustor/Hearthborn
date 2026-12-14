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

	/** Le haut du corps dans le skin : buste, veste, bras et manches (u, v, largeur, hauteur). */
	private static final int[][] UPPER_BODY = {{16, 16, 24, 16}, {16, 32, 24, 16}, {40, 16, 16, 16}, {40, 32, 16, 16},
			{32, 48, 16, 16}, {48, 48, 16, 16}};

	/**
	 * Une tenue reteinte : son tissu principal (le plus présent sur le buste et les bras) prend la teinte et la saturation
	 * de {@code rgb} partout où il paraît (une jupe aussi), garde son ombre, et sa luminosité moyenne devient celle de
	 * {@code rgb}. Les autres tissus (pantalon, ceinture), les gris et les noirs restent tels quels. Rend une copie.
	 */
	public static int[] recolor(int[] argb, int rgb) {
		int[] out = argb.clone();
		// Le tissu principal : la teinte la plus fréquente sur le haut du corps.
		java.util.Map<Integer, Integer> hues = new java.util.HashMap<>();
		for (int[] r : UPPER_BODY) {
			for (int y = r[1]; y < r[1] + r[3]; y++) {
				for (int x = r[0]; x < r[0] + r[2]; x++) {
					int p = argb[y * SIZE + x];
					if (dyeable(p)) {
						hues.merge(Math.round(hsv(p)[0] * 100) % 100, 1, Integer::sum);
					}
				}
			}
		}
		if (hues.isEmpty()) {
			return out;
		}
		int mainBin = java.util.Collections.max(hues.entrySet(), java.util.Map.Entry.comparingByValue()).getKey();
		float mainHue = mainBin / 100f;
		double sat = 0, value = 0;
		int count = 0;
		for (int p : argb) {
			if (main(p, mainHue)) {
				float[] c = hsv(p);
				sat += c[1];
				value += c[2];
				count++;
			}
		}
		float mainSat = (float) (sat / count);
		float[] target = hsv(rgb);
		double gain = Math.max(0.15, target[2]) / (value / count);
		for (int i = 0; i < argb.length; i++) {
			int p = argb[i];
			if (main(p, mainHue) && Math.abs(hsv(p)[1] - mainSat) <= 0.12f) {
				float v = (float) Math.min(1.0, hsv(p)[2] * gain);
				out[i] = (p & 0xFF000000) | rgb(target[0], target[1], v);
			}
		}
		return out;
	}

	/** Un pixel du tissu principal : coloré, et de la même teinte (à un centième près, en tour de cercle). */
	private static boolean main(int argb, float hue) {
		if (!dyeable(argb)) {
			return false;
		}
		float d = Math.abs(hsv(argb)[0] - hue);
		return Math.min(d, 1 - d) <= 0.015f;
	}

	/** Un pixel de tissu coloré (ni transparent, ni gris, ni presque noir). */
	private static boolean dyeable(int argb) {
		if ((argb >>> 24) == 0) {
			return false;
		}
		float[] c = hsv(argb);
		return c[1] >= 0.15f && c[2] >= 0.12f;
	}

	/** Teinte (0 à 1), saturation, valeur. */
	static float[] hsv(int rgb) {
		float r = ((rgb >> 16) & 0xFF) / 255f, g = ((rgb >> 8) & 0xFF) / 255f, b = (rgb & 0xFF) / 255f;
		float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
		float h;
		if (d == 0) {
			h = 0;
		} else if (max == r) {
			h = ((g - b) / d) / 6f;
		} else if (max == g) {
			h = ((b - r) / d + 2) / 6f;
		} else {
			h = ((r - g) / d + 4) / 6f;
		}
		return new float[] {h < 0 ? h + 1 : h, max == 0 ? 0 : d / max, max};
	}

	static int rgb(float h, float s, float v) {
		float c = v * s, hp = (h * 6f) % 6f, x = c * (1 - Math.abs(hp % 2 - 1)), m = v - c;
		float r, g, b;
		switch ((int) hp) {
			case 0 -> { r = c; g = x; b = 0; }
			case 1 -> { r = x; g = c; b = 0; }
			case 2 -> { r = 0; g = c; b = x; }
			case 3 -> { r = 0; g = x; b = c; }
			case 4 -> { r = x; g = 0; b = c; }
			default -> { r = c; g = 0; b = x; }
		}
		return (Math.round((r + m) * 255) << 16) | (Math.round((g + m) * 255) << 8) | Math.round((b + m) * 255);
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
