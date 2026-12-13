package com.ajustor.hearthborn.api;

import com.ajustor.hearthborn.api.race.Race;
import com.ajustor.hearthborn.genetics.Gene;

/** Ce qu'un mod compagnon peut déclarer au démarrage, depuis son {@link HearthbornPlugin}. */
public interface HearthbornRegistrar {
	/** Un gène de plus dans chaque génome (identifiant {@code namespace:nom}, jamais celui d'un autre mod). */
	void gene(Gene gene);

	/** Une race déclarée en code (les data packs peuvent aussi en déclarer, ou remplacer celle-ci). */
	void race(Race race);

	/** L'enfant de ces deux races est de la race {@code child} (au lieu de la plus dominante). */
	void hybrid(String raceA, String raceB, String child);

	void constraint(EditorConstraint constraint);

	/**
	 * Fait de ce type d'entité un humain, sans que sa classe dépende de Hearthborn (qui peut ne pas être installé) :
	 * {@code adapter} rend l'humain d'une entité de ce type, ou {@code null} si celle-ci n'en est pas un (un monstre,
	 * un personnage qu'on ne peut pas épouser). L'adaptateur est appelé souvent : il doit être léger (un petit objet
	 * qui enveloppe l'entité). Préférez-le à {@code implements HearthbornHuman} pour une dépendance facultative.
	 */
	void human(net.minecraft.world.entity.EntityType<?> type,
			java.util.function.Function<net.minecraft.world.entity.Entity, HearthbornHuman> adapter);

	/** Fait naître ses propres entités à la place de l'enfant Hearthborn, voir {@link com.ajustor.hearthborn.api.family.ChildSpawner}. */
	void childSpawner(com.ajustor.hearthborn.api.family.ChildSpawner spawner);
}
