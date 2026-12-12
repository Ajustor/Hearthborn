package com.ajustor.hearthborn.family;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.ajustor.hearthborn.family.FamilyTree.Refusal.*;
import static com.ajustor.hearthborn.family.Person.Stage.*;
import static org.junit.jupiter.api.Assertions.*;

class FamilyTreeTest {
	private final UUID ana = UUID.randomUUID();
	private final UUID ben = UUID.randomUUID();
	private final UUID cleo = UUID.randomUUID();

	private FamilyTree tree() {
		FamilyTree tree = new FamilyTree();
		tree.ensure(ana, "Ana");
		tree.ensure(ben, "Ben");
		tree.ensure(cleo, "Cléo");
		return tree;
	}

	@Test
	void stagesFollowEachOther() {
		FamilyTree tree = tree();
		assertEquals(NOT_PARTNERS, tree.check(ana, ben, MARRIED));
		assertEquals(OK, tree.advance(ana, ben, COURTING));
		assertEquals(WRONG_STAGE, tree.check(ana, ben, MARRIED), "on ne saute pas les fiançailles");
		assertEquals(OK, tree.advance(ben, ana, ENGAGED));
		assertEquals(OK, tree.advance(ana, ben, MARRIED));
		assertTrue(tree.married(ana, ben));
		assertTrue(tree.married(ben, ana));
		assertEquals(WRONG_STAGE, tree.check(ana, ben, COURTING));
	}

	@Test
	void oneRelationAtATime() {
		FamilyTree tree = tree();
		tree.advance(ana, ben, COURTING);
		assertEquals(TAKEN, tree.check(cleo, ana, COURTING));
		assertEquals(NOT_PARTNERS, tree.check(cleo, ana, ENGAGED));
		assertEquals(Optional.of(ben), tree.separate(ana));
		assertEquals(NONE, tree.stage(ben));
		assertEquals(OK, tree.check(cleo, ana, COURTING));
	}

	@Test
	void closeKinCannotCourt() {
		FamilyTree tree = tree();
		tree.advance(ana, ben, COURTING);
		tree.advance(ana, ben, ENGAGED);
		tree.advance(ana, ben, MARRIED);
		UUID kid = UUID.randomUUID();
		UUID kid2 = UUID.randomUUID();
		UUID half = UUID.randomUUID();
		tree.addChild(kid, "Kid", List.of(ana, ben), false);
		tree.addChild(kid2, "Kid2", List.of(ana, ben), false);
		tree.addChild(half, "Half", List.of(ana, cleo), false);
		assertEquals(SELF, tree.check(ana, ana, COURTING));
		assertEquals(CLOSE_KIN, tree.check(kid, ana, COURTING), "parent et enfant");
		assertEquals(CLOSE_KIN, tree.check(kid, kid2, COURTING), "frère et sœur");
		assertEquals(CLOSE_KIN, tree.check(kid, half, COURTING), "demi");
		UUID stranger = UUID.randomUUID();
		tree.ensure(stranger, "Dan");
		assertEquals(OK, tree.check(kid, stranger, COURTING));
		assertFalse(tree.closeKin(ana, ben), "les conjoints ne sont pas parents");
		assertEquals(List.of(List.of(tree.get(kid).orElseThrow(), tree.get(kid2).orElseThrow(), tree.get(half).orElseThrow())),
				tree.descendants(ana, 3));
	}

	@Test
	void namesFollowPlayers() {
		FamilyTree tree = tree();
		tree.ensure(ana, "Anaïs");
		assertEquals("Anaïs", tree.get(ana).orElseThrow().name());
		tree.ensure(ana, "");
		assertEquals("Anaïs", tree.get(ana).orElseThrow().name());
	}
}
