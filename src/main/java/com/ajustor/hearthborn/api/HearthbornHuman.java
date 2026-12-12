package com.ajustor.hearthborn.api;

import com.ajustor.hearthborn.api.race.Race;
import com.ajustor.hearthborn.genetics.Genome;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Un humain au sens de Hearthborn : il a un génome et une apparence, peut se marier et avoir des enfants. Les
 * joueurs le sont d'office ; une entité d'un autre mod (villageois MineCities, compagnon Mushoku) le devient en
 * implémentant cette interface. Le code du mod passe toujours par elle, jamais par la classe du joueur.
 *
 * <p>Pour obtenir l'humain d'une entité quelconque : {@link Humans#of}.
 */
public interface HearthbornHuman {
	LivingEntity asEntity();

	/** Le génome, ou {@code null} tant que le serveur ne l'a pas tiré. */
	default @Nullable Genome genome() {
		return HearthbornApi.get().genome(asEntity());
	}

	/** Remplace le génome (côté serveur seulement : il est ensuite envoyé aux clients). */
	default void setGenome(Genome genome) {
		HearthbornApi.get().setGenome(asEntity(), genome);
	}

	/** L'apparence choisie, ou celle par défaut tant qu'aucune n'a été choisie. */
	default Appearance appearance() {
		return HearthbornApi.get().appearance(asEntity());
	}

	default void setAppearance(Appearance appearance) {
		HearthbornApi.get().setAppearance(asEntity(), appearance);
	}

	default Sex sex() {
		return appearance().sex();
	}

	default Optional<Race> race() {
		return HearthbornApi.get().raceOf(asEntity());
	}

	/**
	 * Sa réponse quand {@code from} lui demande quelque chose (se fréquenter, se marier, un enfant...). Un joueur
	 * répond lui-même ({@link Consent#ASK}) ; un PNJ décide ici selon sa propre logique (affinité, relation...).
	 * Les règles de Hearthborn (parents proches, étapes) sont vérifiées avant.
	 */
	default com.ajustor.hearthborn.api.family.Consent consent(com.ajustor.hearthborn.api.family.Request request,
			HearthbornHuman from) {
		return asEntity() instanceof net.minecraft.world.entity.player.Player
				? com.ajustor.hearthborn.api.family.Consent.ASK
				: com.ajustor.hearthborn.api.family.Consent.REFUSE;
	}

	/** Un message pour cet humain (un joueur le lit dans le chat ; un PNJ l'ignore, sauf s'il en fait quelque chose). */
	default void tell(net.minecraft.network.chat.Component message) {
		if (asEntity() instanceof net.minecraft.world.entity.player.Player player) {
			player.sendSystemMessage(message);
		}
	}

	/** Son nom, pour l'arbre et les messages. */
	default String familyName() {
		return asEntity().getName().getString();
	}

	/** Le jour de grossesse (1 à 9 par défaut), ou 0. */
	default int pregnancyDay() {
		return HearthbornApi.get().pregnancyDay(asEntity());
	}
}
