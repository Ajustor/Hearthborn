package com.ajustor.hearthborn.gametest.testmod;

import com.ajustor.hearthborn.api.HearthbornApi;
import com.ajustor.hearthborn.api.HearthbornPlugin;
import com.ajustor.hearthborn.api.HearthbornRegistrar;
import com.ajustor.hearthborn.api.race.Race;
import com.ajustor.hearthborn.genetics.BaseGenes;
import com.ajustor.hearthborn.genetics.Gene;
import com.ajustor.hearthborn.genetics.GeneValue;

import java.util.Optional;

/**
 * Un mod compagnon de test, qui n'utilise que l'API : un gène à lui, et une race féline à la peau imposée (sa propre
 * palette, mélanine bornée), avec oreilles et queue de chat (modèles en JSON dans ses ressources). Une seconde race,
 * le lézard, est déclarée sans code : data/hearthborn_testmod/hearthborn/races/lizard.json. Les félins ont les yeux
 * fixés (pas de curseur), leurs cheveux ne dépassent pas mi-sombres (contrainte), et un félin et un humain ont un
 * enfant demi-félin (hybride, race qu'on ne choisit pas).
 */
public class FelinePlugin implements HearthbornPlugin {
	public static final String FELINE = "hearthborn_testmod:feline";
	public static final String LIZARD = "hearthborn_testmod:lizard";
	public static final String HALF_FELINE = "hearthborn_testmod:half_feline";
	public static final double FELINE_EYES = 0.3;
	public static final double MAX_FELINE_HAIR_DARK = 0.5;
	public static final String TAIL_LENGTH = "hearthborn_testmod:tail_length";

	@Override
	public void register(HearthbornRegistrar registrar) {
		registrar.gene(new Gene.ContinuousGene(TAIL_LENGTH));
		// Un PNJ dont la classe ne connaît pas Hearthborn : humain par adaptateur.
		registrar.human(TestMod.TOWNSFOLK, entity -> new TownsfolkHuman((Townsfolk) entity));
		registrar.race(Race.of(FELINE)
				.withSkinPalette(0xF6E4CC, 0xE2B98C, 0xB98256, 0x7A5236)
				.withBounds(BaseGenes.MELANIN, 0.0, 0.6)
				.withBodyParts("hearthborn_testmod:cat_ears", "hearthborn_testmod:cat_tail")
				.withFixed(BaseGenes.EYE_HUE, new GeneValue.Continuous(FELINE_EYES))
				.withDominance(1));
		registrar.race(Race.of(HALF_FELINE).withBodyParts("hearthborn_testmod:cat_ears").withSelectable(false));
		registrar.hybrid(FELINE, HearthbornApi.HUMAN, HALF_FELINE);
		registrar.constraint((genome, gene) -> gene.equals(BaseGenes.HAIR_DARK)
				&& genome.get(HearthbornApi.RACE_GENE).equals(Optional.of(new GeneValue.Category(FELINE)))
						? Optional.of(new Race.Range(0, MAX_FELINE_HAIR_DARK))
						: Optional.empty());
	}
}
