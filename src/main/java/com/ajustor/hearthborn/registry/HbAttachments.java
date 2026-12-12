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
	public static final AttachmentType<com.ajustor.hearthborn.appearance.Appearance> APPEARANCE =
			AttachmentRegistry.<com.ajustor.hearthborn.appearance.Appearance>builder()
					.persistent(com.ajustor.hearthborn.data.AppearanceCodecs.APPEARANCE)
					.copyOnDeath()
					.syncWith(ByteBufCodecs.fromCodec(com.ajustor.hearthborn.data.AppearanceCodecs.APPEARANCE),
							AttachmentSyncPredicate.all())
					.buildAndRegister(Hearthborn.id("appearance"));

	private HbAttachments() {
	}

	public static void register() {
	}
}
