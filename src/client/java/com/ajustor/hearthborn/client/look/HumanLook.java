package com.ajustor.hearthborn.client.look;

import com.ajustor.hearthborn.appearance.Appearance;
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
		return new HumanLook(genome, entity.getAttachedOrElse(HbAttachments.APPEARANCE, Appearance.DEFAULT));
	}

	/** Le brouillon de l'éditeur, montré à la place du joueur local ; {@code null} pour l'enlever. */
	public static void setDraft(@Nullable HumanLook look) {
		draft = look;
	}
}
