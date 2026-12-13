package com.ajustor.hearthborn.registry;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.data.GenomeCodecs;
import com.ajustor.hearthborn.genetics.Genome;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;

public final class HbAttachments {
	/**
	 * Le génome : sauvegardé, gardé à la mort, envoyé à tous les clients (ils en tirent l'apparence). Pas de
	 * valeur initiale : le génome de départ est tiré au hasard par le serveur, à la première venue.
	 */
	public static final AttachmentType<Genome> GENOME = AttachmentRegistry.<Genome>builder()
			.persistent(GenomeCodecs.GENOME)
			.copyOnDeath()
			.syncWith(ByteBufCodecs.fromCodec(GenomeCodecs.GENOME), AttachmentSyncPredicate.all())
			.buildAndRegister(Hearthborn.id("genome"));

	/** L'apparence choisie (sexe, carrure, coupe, tenue) : sauvegardée, gardée à la mort, envoyée à tous. */
	public static final AttachmentType<com.ajustor.hearthborn.api.Appearance> APPEARANCE =
			AttachmentRegistry.<com.ajustor.hearthborn.api.Appearance>builder()
					.persistent(com.ajustor.hearthborn.data.AppearanceCodecs.APPEARANCE)
					.copyOnDeath()
					.syncWith(ByteBufCodecs.fromCodec(com.ajustor.hearthborn.data.AppearanceCodecs.APPEARANCE),
							AttachmentSyncPredicate.all())
					.buildAndRegister(Hearthborn.id("appearance"));

	/** La grossesse en cours (serveur seulement : le génome de l'enfant n'est pas envoyé aux clients). */
	public static final AttachmentType<com.ajustor.hearthborn.social.Pregnancy> PREGNANCY =
			AttachmentRegistry.<com.ajustor.hearthborn.social.Pregnancy>builder()
					.persistent(com.ajustor.hearthborn.social.Pregnancy.CODEC)
					.copyOnDeath()
					.buildAndRegister(Hearthborn.id("pregnancy"));

	/** Le jour de grossesse et la durée, envoyés à tous les clients (le ventre s'arrondit) ; recalculés par le serveur. */
	public static final AttachmentType<com.ajustor.hearthborn.social.PregnancyStatus> PREGNANCY_DAY =
			AttachmentRegistry.<com.ajustor.hearthborn.social.PregnancyStatus>builder()
			.syncWith(com.ajustor.hearthborn.social.PregnancyStatus.STREAM_CODEC, AttachmentSyncPredicate.all())
			.buildAndRegister(Hearthborn.id("pregnancy_day"));

	/** Le jour du monde de la dernière naissance qu'elle a portée (le délai avant une autre grossesse en part). */
	public static final AttachmentType<Long> LAST_BIRTH_DAY = AttachmentRegistry.<Long>builder()
			.persistent(com.mojang.serialization.Codec.LONG)
			.copyOnDeath()
			.buildAndRegister(Hearthborn.id("last_birth_day"));

	/** Un enfant conçu sous un autre mod (MineCities) : son génome, gardé par la mère jusqu'à la naissance. */
	public static final AttachmentType<com.ajustor.hearthborn.social.Mirror.Conceived> CONCEIVED =
			AttachmentRegistry.<com.ajustor.hearthborn.social.Mirror.Conceived>builder()
					.persistent(com.ajustor.hearthborn.social.Mirror.Conceived.CODEC)
					.copyOnDeath()
					.buildAndRegister(Hearthborn.id("conceived"));

	private HbAttachments() {
	}

	public static void register() {
	}
}
