package com.ajustor.hearthborn.appearance;

/** Accès de test aux conversions de couleur de {@link SkinCompositor}. */
public final class SkinCompositorAccess {
	private SkinCompositorAccess() {
	}

	public static float[] hsv(int rgb) {
		return SkinCompositor.hsv(rgb);
	}
}
