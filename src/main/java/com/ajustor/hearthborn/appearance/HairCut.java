package com.ajustor.hearthborn.appearance;

import java.util.Map;
import java.util.Optional;

/**
 * Une coupe de cheveux en 3D, par ses réglages : la longueur (0 rasé, 1 court, 2 au menton, 3 aux épaules, 4 au milieu
 * du dos), la frange, le volume (0 plat, 1 normal, 2 gonflé), l'arrière (lâché, queue de cheval, chignon, tresses) et
 * une crête. Les coupes de Hearthborn en sont des préréglages ; une couche d'un autre mod n'en a pas (elle reste plate).
 * Une coupe faite chez le barbier se range comme une couche, sous le nom {@code hearthborn:cut/<réglages>} (voir
 * {@link #id()}) : elle passe partout où passe une coupe, et la couche plate dessous est la plus proche
 * ({@link #flatLayer}).
 */
public record HairCut(int length, int fringe, int volume, int back, boolean crest) {
	public static final int FRINGE_NONE = 0;
	public static final int FRINGE_SIDE = 1;
	public static final int FRINGE_FULL = 2;

	public static final int BACK_LOOSE = 0;
	public static final int BACK_PONYTAIL = 1;
	public static final int BACK_BUN = 2;
	public static final int BACK_BRAIDS = 3;

	public HairCut {
		length = Math.clamp(length, 0, 4);
		fringe = Math.clamp(fringe, 0, 2);
		volume = Math.clamp(volume, 0, 2);
		back = Math.clamp(back, 0, 3);
	}

	private static final Map<String, HairCut> PRESETS = Map.of(
			"hearthborn:short", new HairCut(1, FRINGE_SIDE, 1, BACK_LOOSE, false),
			"hearthborn:long", new HairCut(4, FRINGE_NONE, 1, BACK_LOOSE, false),
			"hearthborn:ponytail", new HairCut(1, FRINGE_NONE, 1, BACK_PONYTAIL, false),
			"hearthborn:braids", new HairCut(1, FRINGE_NONE, 1, BACK_BRAIDS, false),
			"hearthborn:bun", new HairCut(1, FRINGE_NONE, 0, BACK_BUN, false),
			"hearthborn:bob", new HairCut(2, FRINGE_FULL, 1, BACK_LOOSE, false),
			"hearthborn:curly", new HairCut(2, FRINGE_SIDE, 2, BACK_LOOSE, false),
			"hearthborn:mohawk", new HairCut(0, FRINGE_NONE, 1, BACK_LOOSE, true));

	public static final String CUSTOM = "hearthborn:cut/";
	/** Les réglages d'une coupe qui n'en a pas encore (rasée, ou d'un autre mod) : courte, sans frange. */
	public static final HairCut DEFAULT = new HairCut(1, FRINGE_NONE, 1, BACK_LOOSE, false);

	/** La coupe 3D d'une couche de cheveux, si elle en a une (la coupe rasée n'en a pas : elle est plate). */
	public static Optional<HairCut> of(String hairLayer) {
		if (hairLayer.startsWith(CUSTOM)) {
			String s = hairLayer.substring(CUSTOM.length());
			if (s.length() != 5 || !s.chars().allMatch(Character::isDigit)) {
				return Optional.empty();
			}
			return Optional.of(new HairCut(s.charAt(0) - '0', s.charAt(1) - '0', s.charAt(2) - '0', s.charAt(3) - '0',
					s.charAt(4) != '0'));
		}
		return Optional.ofNullable(PRESETS.get(hairLayer));
	}

	/** Le nom de cette coupe, rangé comme une couche : {@code hearthborn:cut/} et ses cinq réglages, chiffre à chiffre. */
	public String id() {
		return CUSTOM + length + fringe + volume + back + (crest ? 1 : 0);
	}

	/** Est-ce une coupe faite chez le barbier ? */
	public static boolean custom(String hairLayer) {
		return hairLayer.startsWith(CUSTOM);
	}

	/**
	 * La couche plate à poser sous une coupe : elle-même, ou pour une coupe du barbier la plus proche de Hearthborn
	 * (elle couvre le crâne, et c'est elle qu'on voit sans les coupes en 3D).
	 */
	public static String flatLayer(String hairLayer) {
		if (!custom(hairLayer)) {
			return hairLayer;
		}
		return of(hairLayer).map(c -> {
			if (c.crest()) {
				return "hearthborn:mohawk";
			}
			if (c.length() == 0) {
				return "hearthborn:buzz";
			}
			return switch (c.back()) {
				case BACK_PONYTAIL -> "hearthborn:ponytail";
				case BACK_BUN -> "hearthborn:bun";
				case BACK_BRAIDS -> "hearthborn:braids";
				default -> switch (c.length()) {
					case 1 -> "hearthborn:short";
					case 2 -> c.volume() == 2 ? "hearthborn:curly" : "hearthborn:bob";
					default -> "hearthborn:long";
				};
			};
		}).orElse("hearthborn:short");
	}
}
