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
		// À la venue d'un joueur : un génome tiré au hasard s'il n'en a pas, complété si un mod a ajouté des gènes.
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
				Humans.of(handler.player).ifPresent(human -> {
					ensureGenome(human);
					com.ajustor.hearthborn.body.BodyAttributes.apply(human);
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
		Genome result = current == null
				? REGISTRY.randomGenome(ThreadLocalRandom.current())
				: REGISTRY.complete(current, ThreadLocalRandom.current());
		if (result != current) {
			human.setGenome(result);
			if (current == null) {
				Hearthborn.LOG.debug("Génome de départ pour {}", human.asEntity().getName().getString());
			}
		}
		return result;
	}

	/** Tire un nouveau génome de départ (commande de debug). */
	public static Genome reroll(HearthbornHuman human) {
		Genome genome = REGISTRY.randomGenome(ThreadLocalRandom.current());
		human.setGenome(genome);
		com.ajustor.hearthborn.body.BodyAttributes.apply(human);
		return genome;
	}
}
