package com.ajustor.hearthborn.race;

import com.ajustor.hearthborn.api.HearthbornApi;
import com.ajustor.hearthborn.api.race.Race;
import com.ajustor.hearthborn.genetics.Gene;
import com.ajustor.hearthborn.genetics.GeneValue;
import com.ajustor.hearthborn.genetics.Inheritance;

import java.util.random.RandomGenerator;

/**
 * Le gène de race. Un enfant de deux races différentes : l'hybride déclaré s'il y en a un, sinon la race la plus
 * dominante, et à égalité celle d'un parent au hasard.
 */
public record RaceGene(RaceStore store) implements Gene {
	@Override
	public String id() {
		return HearthbornApi.RACE_GENE;
	}

	@Override
	public GeneValue random(RandomGenerator random) {
		return new GeneValue.Category(HearthbornApi.HUMAN);
	}

	@Override
	public GeneValue inherit(GeneValue a, GeneValue b, Inheritance.Context context) {
		if (!(a instanceof GeneValue.Category ca) || !(b instanceof GeneValue.Category cb)) {
			return Inheritance.byKind(a, b, context);
		}
		if (ca.equals(cb)) {
			return ca;
		}
		var hybrid = store.hybrid(ca.value(), cb.value());
		if (hybrid.isPresent()) {
			return new GeneValue.Category(hybrid.get());
		}
		int da = store.get(ca.value()).map(Race::dominance).orElse(0);
		int db = store.get(cb.value()).map(Race::dominance).orElse(0);
		if (da != db) {
			return da > db ? ca : cb;
		}
		return context.random().nextBoolean() ? ca : cb;
	}
}
