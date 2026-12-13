package com.ajustor.hearthborn.api;

import com.ajustor.hearthborn.api.race.Race;
import com.ajustor.hearthborn.genetics.Genome;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Un humain au sens de Hearthborn : il a un génome et une apparence, peut se marier et avoir des enfants. Les
 * joueurs le sont d'office ; une entité d'un autre mod (villageois MineCities, compagnon Mushoku) le devient par un
 * adaptateur ({@link HearthbornRegistrar#human}), ou en implémentant cette interface si le mod dépend de Hearthborn. Le code du mod passe toujours par elle, jamais par la classe du joueur.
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
	 * Adulte ? Seuls les adultes se fréquentent, se marient et ont des enfants (Hearthborn refuse toute demande qui
	 * concerne un mineur, avant même de demander son avis). Vrai par défaut ; un enfant de Hearthborn l'est à son
	 * dernier stade, un enfant d'un mod compagnon doit le dire ici.
	 */
	default boolean adult() {
		return true;
	}

	/**
	 * Sa réponse quand {@code from} lui demande quelque chose (se fréquenter, se marier, un enfant...). Un PNJ décide
	 * ici selon sa propre logique (affinité, relation...). {@link Consent#ASK} : on demande à un joueur, lui-même s'il
	 * en est un, sinon un joueur de sa famille connecté (un parent, puis un grand-parent) ; s'il n'y en a aucun,
	 * l'humain accepte. Les règles de Hearthborn (âge, parenté, étapes) sont vérifiées avant.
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

	/**
	 * Le génome de départ de ce PNJ, ou {@code null} pour un génome tiré au hasard. Demandé une seule fois, à sa
	 * première apparition (côté serveur) : un personnage au physique connu y fixe sa race et ses couleurs, pour que ses
	 * enfants lui ressemblent. Les gènes qui y manquent sont tirés au hasard.
	 */
	default @Nullable Genome startGenome() {
		return null;
	}

	/**
	 * L'apparence de départ de ce PNJ (son sexe surtout), ou {@code null} pour l'apparence par défaut. Demandée une
	 * seule fois, à sa première apparition (côté serveur).
	 */
	default @Nullable Appearance startAppearance() {
		return null;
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
