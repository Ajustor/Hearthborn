package com.ajustor.hearthborn.family;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Les coefficients de parenté connus, calculés sur l'arbre. */
class KinshipTest {
	private final FamilyTree tree = new FamilyTree();

	private UUID person(String name, UUID... parents) {
		UUID id = UUID.randomUUID();
		tree.ensure(id, name);
		if (parents.length > 0) {
			tree.addChild(id, name, List.of(parents), false);
		}
		return id;
	}

	@Test
	void classicDegrees() {
		UUID gpa = person("Grand-père");
		UUID gma = person("Grand-mère");
		UUID mom = person("Mère", gpa, gma);
		UUID aunt = person("Tante", gpa, gma);
		UUID dad = person("Père");
		UUID uncle = person("Oncle");
		UUID me = person("Moi", mom, dad);
		UUID sister = person("Sœur", mom, dad);
		UUID cousin = person("Cousin", aunt, uncle);
		UUID other = person("Autre");
		UUID half = person("Demi-frère", mom, other);

		assertEquals(0.5, tree.kinship(me, me), 1e-12);
		assertEquals(0.25, tree.kinship(me, mom), 1e-12);
		assertEquals(0.25, tree.kinship(mom, me), 1e-12);
		assertEquals(0.25, tree.kinship(me, sister), 1e-12);
		assertEquals(0.125, tree.kinship(me, half), 1e-12);
		assertEquals(0.125, tree.kinship(me, gpa), 1e-12);
		assertEquals(0.125, tree.kinship(me, aunt), 1e-12, "oncle ou tante et neveu");
		assertEquals(0.0625, tree.kinship(me, cousin), 1e-12, "cousins germains");
		assertEquals(0, tree.kinship(me, other), 1e-12);
		assertEquals(0, tree.kinship(mom, dad), 1e-12, "les conjoints ne sont pas parents");
	}

	@Test
	void inbredAncestorRaisesKinship() {
		UUID a = person("A");
		UUID b = person("B");
		UUID s1 = person("S1", a, b);
		UUID s2 = person("S2", a, b);
		// L'enfant de deux frère et sœur : consanguinité 1/4.
		UUID inbred = person("Consanguin", s1, s2);
		assertEquals(0.25, tree.inbreeding(inbred), 1e-12);
		assertEquals(0.625, tree.kinship(inbred, inbred), 1e-12);
		// Ses enfants avec deux inconnus sont demi-frères : 1/8 de base, plus l'ascendant consanguin.
		UUID x = person("X");
		UUID y = person("Y");
		UUID k1 = person("K1", inbred, x);
		UUID k2 = person("K2", inbred, y);
		assertEquals(0.625 / 4, tree.kinship(k1, k2), 1e-12);
	}

	@Test
	void adoptionCarriesNoBlood() {
		UUID mom = person("Mère");
		UUID dad = person("Père");
		UUID born = person("Né", mom, dad);
		UUID adopted = UUID.randomUUID();
		tree.addChild(adopted, "Adopté", List.of(mom, dad), true);
		assertEquals(0, tree.kinship(born, adopted), 1e-12);
		assertEquals(0, tree.kinship(adopted, mom), 1e-12);
		// Mais la famille proche reste interdite.
		assertEquals(FamilyTree.Refusal.CLOSE_KIN, tree.check(born, adopted, Person.Stage.COURTING, 1.0 / 16));
	}

	@Test
	void cousinsRefusedAtThreshold() {
		UUID gpa = person("GP");
		UUID gma = person("GM");
		UUID m1 = person("M1", gpa, gma);
		UUID m2 = person("M2", gpa, gma);
		UUID c1 = person("C1", m1, person("P1"));
		UUID c2 = person("C2", m2, person("P2"));
		assertEquals(FamilyTree.Refusal.KIN, tree.check(c1, c2, Person.Stage.COURTING, 1.0 / 16));
		assertEquals(FamilyTree.Refusal.OK, tree.check(c1, c2, Person.Stage.COURTING, 1.0 / 8));
		assertEquals(FamilyTree.Refusal.OK, tree.check(c1, c2, Person.Stage.COURTING));
	}

	@Test
	void corruptLoopDoesNotHang() {
		UUID a = UUID.randomUUID();
		UUID b = UUID.randomUUID();
		tree.addChild(a, "A", List.of(b), false);
		tree.addChild(b, "B", List.of(a), false);
		tree.kinship(a, b);
		tree.kinship(a, a);
	}
}
