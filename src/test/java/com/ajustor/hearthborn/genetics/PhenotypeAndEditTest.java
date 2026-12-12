package com.ajustor.hearthborn.genetics;

import com.ajustor.hearthborn.appearance.CharacterEdit;
import com.ajustor.hearthborn.appearance.Phenotype;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PhenotypeAndEditTest {
	private static Genome with(String gene, double v) {
		return Genome.EMPTY.with(gene, new GeneValue.Continuous(v));
	}

	private static int luminance(int rgb) {
		return ((rgb >> 16) & 0xFF) + ((rgb >> 8) & 0xFF) + (rgb & 0xFF);
	}

	@Test
	void moreMelaninMeansDarkerSkin() {
		int previous = Integer.MAX_VALUE;
		for (double m = 0; m <= 1.0001; m += 0.1) {
			int l = luminance(Phenotype.of(with(BaseGenes.MELANIN, Math.min(m, 1))).skin());
			assertTrue(l <= previous);
			previous = l;
		}
	}

	@Test
	void scaleSpansRaceRange() {
		assertEquals(0.75, Phenotype.of(with(BaseGenes.HEIGHT, 0)).scale(), 1e-9);
		assertEquals(1.15, Phenotype.of(with(BaseGenes.HEIGHT, 1)).scale(), 1e-9);
	}

	@Test
	void raceHeightBoundsGiveTheirScales() {
		var human = com.ajustor.hearthborn.race.RaceStore.HUMAN.bounds().get(BaseGenes.HEIGHT);
		assertEquals(0.85, Phenotype.of(with(BaseGenes.HEIGHT, human.min())).scale(), 1e-9);
		assertEquals(1.10, Phenotype.of(with(BaseGenes.HEIGHT, human.max())).scale(), 1e-9);
		assertEquals(0.0, BaseGenes.heightGene(0.5), 1e-9);
	}

	@Test
	void faceIndexCoversAllFaces() {
		assertEquals(0, Phenotype.of(with(BaseGenes.FACE, 0)).face());
		assertEquals(Phenotype.FACES - 1, Phenotype.of(with(BaseGenes.FACE, 1)).face());
	}

	@Test
	void heterochromiaGivesTwoEyeColours() {
		Genome g = with(BaseGenes.EYE_HUE, 0.1);
		assertEquals(Phenotype.of(g).eyes(), Phenotype.of(g).otherEye());
		Genome h = g.with(BaseGenes.HETEROCHROMIA, GeneValue.Alleles.RECESSIVE);
		assertNotEquals(Phenotype.of(h).eyes(), Phenotype.of(h).otherEye());
	}

	@Test
	void editTouchesOnlyEditableGenesWithinBounds() {
		Genome current = with(BaseGenes.MELANIN, 0.5)
				.with(BaseGenes.FERTILITY, GeneValue.Alleles.RECESSIVE)
				.with("othermod:race", new GeneValue.Category("elf"));
		Genome edited = CharacterEdit.apply(current, Map.of(
				BaseGenes.MELANIN, 0.9,
				BaseGenes.HEIGHT, 7.0,
				BaseGenes.FERTILITY, 1.0,
				"othermod:race", 0.2,
				"forged:gene", 0.3), gene -> BaseGenes.MELANIN.equals(gene) ? new double[] {0.1, 0.3} : new double[] {0, 1});
		assertEquals(0.3, edited.continuous(BaseGenes.MELANIN, -1), 1e-9);
		assertEquals(1.0, edited.continuous(BaseGenes.HEIGHT, -1), 1e-9);
		assertEquals(GeneValue.Alleles.RECESSIVE, edited.get(BaseGenes.FERTILITY).orElseThrow());
		assertEquals(new GeneValue.Category("elf"), edited.get("othermod:race").orElseThrow());
		assertTrue(edited.get("forged:gene").isEmpty());
	}
}
