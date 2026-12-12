package com.ajustor.hearthborn.client.look;

import com.ajustor.hearthborn.api.Appearance;
import com.ajustor.hearthborn.genetics.Genome;
import com.ajustor.hearthborn.registry.HbAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/**
 * Ce qu'il faut pour dessiner un humain : son génome et son apparence. Lu sur les données synchronisées de
 * l'entité, sauf pour le joueur local pendant l'éditeur : c'est alors le brouillon qui s'affiche.
 */
public record HumanLook(Genome genome, Appearance appearance) {
	/** La race, telle que le serveur l'a envoyée (vide si inconnue : mod retiré). */
	public java.util.Optional<com.ajustor.hearthborn.api.race.Race> race() {
		return com.ajustor.hearthborn.race.RaceRules.race(genome, com.ajustor.hearthborn.race.RaceStore.CLIENT);
	}

	/** Ce qui se voit, avec la palette de peau de la race. */
	public com.ajustor.hearthborn.appearance.Phenotype phenotype() {
		return com.ajustor.hearthborn.appearance.Phenotype.of(genome,
				race().map(com.ajustor.hearthborn.api.race.Race::skinPalette).orElse(java.util.List.of()));
	}

	private static @Nullable HumanLook draft;

	/** L'apparence d'une entité, ou {@code null} si elle n'a pas de génome (elle garde son rendu vanilla). */
	public static @Nullable HumanLook of(Entity entity) {
		Minecraft mc = Minecraft.getInstance();
		if (draft != null && mc.player != null && entity.getId() == mc.player.getId()) {
			return draft;
		}
		Genome genome = entity.getAttached(HbAttachments.GENOME);
		if (genome == null) {
			return null;
		}
		Appearance appearance = entity.getAttachedOrElse(HbAttachments.APPEARANCE, Appearance.DEFAULT);
		// Un enfant n'a pas encore de poitrine.
		if (entity instanceof com.ajustor.hearthborn.child.HearthbornChild child
				&& child.stage() != com.ajustor.hearthborn.child.Stage.ADULT) {
			appearance = new Appearance(appearance.sex(), appearance.shoulders(), appearance.hips(), 0, appearance.hair(),
					appearance.facialHair(), appearance.outfit(), appearance.mojangSkin(), appearance.customized());
		}
		return new HumanLook(genome, appearance);
	}

	/** Le brouillon de l'éditeur, montré à la place du joueur local ; {@code null} pour l'enlever. */
	public static void setDraft(@Nullable HumanLook look) {
		draft = look;
	}
}
