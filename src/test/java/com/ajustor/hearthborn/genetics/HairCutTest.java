package com.ajustor.hearthborn.genetics;

import com.ajustor.hearthborn.appearance.HairCut;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HairCutTest {
	@Test
	void customCutsRoundTripThroughTheirId() {
		HairCut cut = new HairCut(3, HairCut.FRINGE_FULL, 2, HairCut.BACK_PONYTAIL, false);
		assertEquals("hearthborn:cut/32210", cut.id());
		assertEquals(Optional.of(cut), HairCut.of(cut.id()));
		assertEquals("hearthborn:ponytail", HairCut.flatLayer(cut.id()));
	}

	@Test
	void presetsAndOtherLayers() {
		assertTrue(HairCut.of("hearthborn:long").isPresent());
		assertTrue(HairCut.of("hearthborn:buzz").isEmpty());
		assertTrue(HairCut.of("othermod:dreads").isEmpty());
		assertEquals("othermod:dreads", HairCut.flatLayer("othermod:dreads"));
		// Un nom abîmé n'est pas une coupe ; sa couche plate reste une coupe courte.
		assertTrue(HairCut.of("hearthborn:cut/9x").isEmpty());
		assertEquals("hearthborn:short", HairCut.flatLayer("hearthborn:cut/9x"));
		// Des réglages hors bornes sont ramenés dedans.
		assertEquals(new HairCut(4, 2, 2, 3, true), HairCut.of("hearthborn:cut/99991").orElseThrow());
	}
}
