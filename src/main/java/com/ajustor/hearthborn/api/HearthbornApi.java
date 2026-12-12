package com.ajustor.hearthborn.api;

import com.ajustor.hearthborn.api.race.Race;
import com.ajustor.hearthborn.genetics.Genome;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Optional;

/**
 * L'accès aux données de Hearthborn depuis un autre mod. Les implémentations sont fournies par Hearthborn au
 * démarrage : un mod compagnon n'utilise que ces interfaces.
 */
public final class HearthbornApi {
	/** Le nom de l'entrypoint des mods compagnons, voir {@link HearthbornPlugin}. */
	public static final String ENTRYPOINT = "hearthborn";
	/** Le gène de race : une catégorie dont la valeur est l'identifiant d'une {@link Race}. */
	public static final String RACE_GENE = "hearthborn:race";
	/** La race par défaut. */
	public static final String HUMAN = "hearthborn:human";

	private static @Nullable Services services;

	private HearthbornApi() {
	}

	public static Services get() {
		if (services == null) {
			throw new IllegalStateException("Hearthborn n'est pas encore initialisé");
		}
		return services;
	}

	/** Réservé à Hearthborn. */
	public static void install(Services impl) {
		services = impl;
	}

	public interface Services {
		@Nullable Genome genome(LivingEntity entity);

		void setGenome(LivingEntity entity, Genome genome);

		Appearance appearance(LivingEntity entity);

		void setAppearance(LivingEntity entity, Appearance appearance);

		/** Les races connues de ce côté (serveur : code + data packs ; client : celles envoyées par le serveur). */
		Collection<Race> races(boolean clientSide);

		Optional<Race> race(String id, boolean clientSide);

		/** La race d'un humain, si elle est connue. */
		Optional<Race> raceOf(LivingEntity entity);

		/** Change la race d'un humain (serveur) : ses gènes sont ramenés dans les bornes de la nouvelle race. */
		void setRace(LivingEntity entity, String raceId);
	}
}
