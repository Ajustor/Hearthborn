package com.ajustor.hearthborn.genetics;

import com.ajustor.hearthborn.appearance.Phenotype;
import com.ajustor.hearthborn.appearance.SkinCompositor;
import com.ajustor.hearthborn.appearance.SkinCompositor.Layer;
import com.ajustor.hearthborn.appearance.SkinCompositor.Tint;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SkinCompositorTest {
	private static final int S = SkinCompositor.SIZE;
	private static final Phenotype P = new Phenotype(0x804020, 0x202080, 0x0000FF, 0x00FF00, 0, 1, 1, false);

	private static int[] blank() {
		return new int[S * S];
	}

	@Test
	void whiteSkinLayerTakesSkinColour() {
		int[] skin = blank();
		skin[8 * S + 8] = 0xFFFFFFFF;
		int[] out = SkinCompositor.compose(List.of(new Layer(skin, Tint.SKIN)), P, false);
		assertEquals(0xFF804020, out[8 * S + 8]);
		assertEquals(0, out[0]);
	}

	@Test
	void faceMarkersBecomeEyeColours() {
		int[] face = blank();
		face[12 * S + 10] = 0xFF000000 | SkinCompositor.MARK_RIGHT_IRIS;
		face[12 * S + 13] = 0xFF000000 | SkinCompositor.MARK_LEFT_IRIS;
		int[] out = SkinCompositor.compose(List.of(new Layer(face, Tint.FACE)), P, false);
		assertEquals(0xFF0000FF, out[12 * S + 10]);
		assertEquals(0xFF00FF00, out[12 * S + 13]);
	}

	@Test
	void laterLayersCoverEarlierOnes() {
		int[] skin = blank(), outfit = blank();
		skin[20 * S + 20] = 0xFFFFFFFF;
		outfit[20 * S + 20] = 0xFF123456;
		int[] out = SkinCompositor.compose(List.of(new Layer(skin, Tint.SKIN), new Layer(outfit, Tint.NONE)), P, false);
		assertEquals(0xFF123456, out[20 * S + 20]);
	}

	@Test
	void slimArmsDropOneColumnAndShiftFaces() {
		int[] wide = blank();
		// Bras droit, face arrière large en (52..55, 20..31) : colonnes marquées 0, 1, 2, 3.
		for (int x = 0; x < 4; x++) {
			wide[20 * S + 52 + x] = 0xFF000000 | x;
		}
		// Face gauche large en (48..51) : doit glisser d'une colonne vers (47..50).
		wide[20 * S + 48] = 0xFFAA0000;
		int[] out = SkinCompositor.compose(List.of(new Layer(wide, Tint.NONE)), P, true);
		assertEquals(0xFF000000, out[20 * S + 51]);
		assertEquals(0xFF000001, out[20 * S + 52]);
		assertEquals(0xFF000003, out[20 * S + 53]);
		assertEquals(0, out[20 * S + 54]);
		assertEquals(0xFFAA0000, out[20 * S + 47]);
	}

	@org.junit.jupiter.api.Test
	void recolorDyesTheMainClothEverywhereButKeepsOthers() {
		int[] outfit = blank();
		int shirt = 0xFF46703C; // vert
		int belt = 0xFF323232; // gris
		int gold = 0xFFE6C896; // ceinture dorée
		int trousers = 0xFF6E5032;
		outfit[20 * S + 20] = shirt;
		outfit[20 * S + 21] = shirt;
		outfit[24 * S + 20] = belt;
		outfit[25 * S + 20] = gold;
		outfit[20 * S + 4] = trousers; // jambe droite
		outfit[21 * S + 4] = 0xFF3C6034; // une jupe du même vert, plus sombre
		int[] out = SkinCompositor.recolor(outfit, 0x3060C0);
		float[] hsv = com.ajustor.hearthborn.appearance.SkinCompositorAccess.hsv(out[20 * S + 20]);
		assertEquals(0.611f, hsv[0], 0.02f); // bleu
		assertEquals(0.611f, com.ajustor.hearthborn.appearance.SkinCompositorAccess.hsv(out[21 * S + 4])[0], 0.02f);
		assertEquals(belt, out[24 * S + 20]);
		assertEquals(gold, out[25 * S + 20]);
		assertEquals(trousers, out[20 * S + 4]);
		assertEquals(0xFF000000, out[20 * S + 20] & 0xFF000000);
	}
}
