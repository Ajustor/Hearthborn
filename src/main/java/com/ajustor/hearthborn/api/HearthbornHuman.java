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
}
