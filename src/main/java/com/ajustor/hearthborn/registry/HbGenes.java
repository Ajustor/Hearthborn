package com.ajustor.hearthborn.registry;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.Humans;
import com.ajustor.hearthborn.config.HearthbornConfig;
import com.ajustor.hearthborn.genetics.BaseGenes;
import com.ajustor.hearthborn.genetics.GeneRegistry;
import com.ajustor.hearthborn.genetics.Genome;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import java.util.concurrent.ThreadLocalRandom;

/** Les gènes déclarés, et le génome de départ de chaque humain. */
public final class HbGenes {
	public static final GeneRegistry REGISTRY = new GeneRegistry();

	private HbGenes() {
	}

	public static void register() {
		BaseGenes.register(REGISTRY, HearthbornConfig.get()::recessiveFrequency);
		REGISTRY.setDisabled(java.util.Set.copyOf(HearthbornConfig.get().disabledGenes));
		REGISTRY.register(new com.ajustor.hearthborn.race.RaceGene(com.ajustor.hearthborn.race.RaceStore.SERVER));
		// À la venue d'un joueur : un génome tiré au hasard s'il n'en a pas, complété si un mod a ajouté des gènes.
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
				Humans.of(handler.player).ifPresent(human -> {
					com.ajustor.hearthborn.network.HbNetwork.syncRaces(handler.player);
					ensureGenome(human);
					com.ajustor.hearthborn.body.BodyAttributes.apply(human);
					com.ajustor.hearthborn.social.Relations.enroll(server, human);
					// Première venue : l'éditeur s'ouvre.
					if (!human.appearance().customized()) {
						com.ajustor.hearthborn.network.HbNetwork.openEditor(handler.player);
					}
				}));
		// L'attribut d'échelle est remis à zéro à la réapparition.
		net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
				Humans.of(newPlayer).ifPresent(com.ajustor.hearthborn.body.BodyAttributes::apply));
	}

	/** Donne à cet humain son génome de départ, ou y ajoute les gènes déclarés qui lui manquent. */
	public static Genome ensureGenome(HearthbornHuman human) {
		Genome current = human.genome();
		Genome start = current == null ? human.startGenome() : null;
		Genome result = start != null
				? com.ajustor.hearthborn.race.RaceRules.normalize(REGISTRY.complete(start, ThreadLocalRandom.current()),
						com.ajustor.hearthborn.race.RaceStore.SERVER, false)
				: current == null
				? com.ajustor.hearthborn.race.RaceRules.normalize(REGISTRY.randomGenome(ThreadLocalRandom.current()),
						com.ajustor.hearthborn.race.RaceStore.SERVER, true)
				: com.ajustor.hearthborn.race.RaceRules.normalize(REGISTRY.complete(current, ThreadLocalRandom.current()),
						com.ajustor.hearthborn.race.RaceStore.SERVER, false);
		if (!result.equals(current)) {
			human.setGenome(result);
			if (current == null) {
				Hearthborn.LOG.debug("Génome de départ pour {}", human.asEntity().getName().getString());
			}
		}
		return result;
	}

	/** Tire un nouveau génome de départ (commande de debug). */
	public static Genome reroll(HearthbornHuman human) {
		Genome old = human.genome();
		Genome genome = REGISTRY.randomGenome(ThreadLocalRandom.current());
		// La race est gardée : seul le reste est tiré à nouveau.
		if (old != null && old.get(com.ajustor.hearthborn.api.HearthbornApi.RACE_GENE).isPresent()) {
			genome = genome.with(com.ajustor.hearthborn.api.HearthbornApi.RACE_GENE,
					old.get(com.ajustor.hearthborn.api.HearthbornApi.RACE_GENE).get());
		}
		genome = com.ajustor.hearthborn.race.RaceRules.normalize(genome, com.ajustor.hearthborn.race.RaceStore.SERVER, true);
		human.setGenome(genome);
		com.ajustor.hearthborn.body.BodyAttributes.apply(human);
		return genome;
	}
}
