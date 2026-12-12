package com.ajustor.hearthborn.child;

/** Les âges d'un enfant, et sa taille à chacun (fois sa taille génétique). */
public enum Stage {
	BABY(0.35),
	CHILD(0.55),
	TEEN(0.8),
	ADULT(1.0);

	private final double scale;

	Stage(double scale) {
		this.scale = scale;
	}

	public double scale() {
		return scale;
	}

	public String id() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	/** Le stade après {@code days} jours, à {@code daysPerStage} jours par stade. */
	public static Stage after(double days, double daysPerStage) {
		if (daysPerStage <= 0) {
			return ADULT;
		}
		int index = (int) Math.floor(days / daysPerStage);
		return values()[Math.clamp(index, 0, ADULT.ordinal())];
	}
}
