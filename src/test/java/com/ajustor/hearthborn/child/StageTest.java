package com.ajustor.hearthborn.child;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StageTest {
	@Test
	void growsOneStagePerPeriod() {
		assertEquals(Stage.BABY, Stage.after(0, 4));
		assertEquals(Stage.BABY, Stage.after(3.9, 4));
		assertEquals(Stage.CHILD, Stage.after(4, 4));
		assertEquals(Stage.TEEN, Stage.after(8, 4));
		assertEquals(Stage.ADULT, Stage.after(12, 4));
		assertEquals(Stage.ADULT, Stage.after(400, 4));
	}

	@Test
	void oddInputsStayInRange() {
		assertEquals(Stage.BABY, Stage.after(-3, 4));
		assertEquals(Stage.ADULT, Stage.after(1, 0));
	}
}
