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

		/** Le jour de grossesse d'un humain (1 au premier jour), ou 0 s'il n'attend pas d'enfant. */
		int pregnancyDay(LivingEntity entity);

		/** Le ou la partenaire d'un humain (serveur), et où en est leur relation. */
		Optional<java.util.UUID> partner(LivingEntity entity);

		Optional<com.ajustor.hearthborn.api.family.Request> stage(LivingEntity entity);

		/**
		 * Demande quelque chose à un autre humain, comme les objets de Hearthborn le font (serveur) : les règles sont
		 * vérifiées, puis {@link HearthbornHuman#consent} de {@code to} décide.
		 */
		void propose(HearthbornHuman from, HearthbornHuman to, com.ajustor.hearthborn.api.family.Request request);

		/**
		 * Pourquoi Hearthborn refuserait cette demande (serveur) : âge, parenté trop proche, étape, et pour un enfant
		 * le couple, les corps, la fertilité, une grossesse en cours. Vide : rien ne s'y oppose. Pour un mod qui
		 * décide lui-même de ses couples, avant de les {@link #record inscrire}.
		 */
		Optional<net.minecraft.network.chat.Component> refusal(HearthbornHuman from, HearthbornHuman to,
				com.ajustor.hearthborn.api.family.Request request);

		/**
		 * Inscrit un couple décidé par un autre mod (serveur), sans demander leur avis : jusqu'à l'étape
		 * {@code request} (MARRY passe aussi par la fréquentation et les fiançailles). Les règles de Hearthborn
		 * s'appliquent toujours ({@link #refusal}).
		 *
		 * @return le couple en est à cette étape (rien n'est changé s'il y était déjà)
		 */
		boolean record(HearthbornHuman a, HearthbornHuman b, com.ajustor.hearthborn.api.family.Request request);

		/** Défait le couple de cet humain (divorce, mort), sans message. Rien s'il n'est pas en couple. */
		void separate(HearthbornHuman human);

		/**
		 * Une grossesse menée par un autre mod (serveur) : le génome de l'enfant est tiré maintenant, de ces deux
		 * parents présents, et gardé par la mère jusqu'à {@link #born}. Pas d'effets ni de ventre de Hearthborn.
		 */
		void conceive(HearthbornHuman mother, HearthbornHuman father);

		/**
		 * Une naissance menée par un autre mod (serveur) : l'enfant reçoit le génome tiré à la conception (sinon un
		 * mélange de sa mère et d'un inconnu), entre dans l'arbre et déclenche
		 * {@link com.ajustor.hearthborn.api.event.HearthbornEvents#CHILD_BORN}. Son sexe est celui de son apparence :
		 * donnez-la-lui avant.
		 *
		 * @return le génome de l'enfant
		 */
		Genome born(HearthbornHuman child, HearthbornHuman mother);
	}
}
