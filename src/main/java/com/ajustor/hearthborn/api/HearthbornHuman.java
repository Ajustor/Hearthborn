package com.ajustor.hearthborn.api;

import com.ajustor.hearthborn.appearance.Appearance;
import com.ajustor.hearthborn.appearance.Sex;
import com.ajustor.hearthborn.genetics.Genome;
import com.ajustor.hearthborn.registry.HbAttachments;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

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
		return asEntity().getAttached(HbAttachments.GENOME);
	}

	/** Remplace le génome (côté serveur seulement : il est ensuite envoyé aux clients). */
	default void setGenome(Genome genome) {
		asEntity().setAttached(HbAttachments.GENOME, genome);
	}

	/** L'apparence choisie, ou celle par défaut tant qu'aucune n'a été choisie. */
	default Appearance appearance() {
		return asEntity().getAttachedOrElse(HbAttachments.APPEARANCE, Appearance.DEFAULT);
	}

	default void setAppearance(Appearance appearance) {
		asEntity().setAttached(HbAttachments.APPEARANCE, appearance);
	}

	default Sex sex() {
		return appearance().sex();
	}
}
