package com.ajustor.hearthborn.client.api;

import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.client.render.HumanRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Mob;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;

/** Ce que Hearthborn offre aux mods compagnons côté client. */
public final class HearthbornClientApi {
	private static final List<BooleanSupplier> EDITOR_HOLDS = new CopyOnWriteArrayList<>();

	private HearthbornClientApi() {
	}

	/**
	 * Retient l'éditeur de personnage qui s'ouvre à la première connexion tant que {@code hold} répond vrai : un mod
	 * compagnon fait passer son propre écran d'abord (le choix d'une race, par exemple), et l'éditeur s'ouvre ensuite,
	 * avec ce choix déjà fait.
	 */
	public static void holdEditor(BooleanSupplier hold) {
		EDITOR_HOLDS.add(hold);
	}

	/** Un mod compagnon retient-il l'éditeur d'arrivée ? */
	public static boolean editorHeld() {
		for (BooleanSupplier hold : EDITOR_HOLDS) {
			if (hold.getAsBoolean()) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Le rendu d'un humain PNJ comme un joueur (skin composé de son génome, couches de Hearthborn), à enregistrer pour
	 * son type d'entité : {@code EntityRendererRegistry.register(TYPE, HearthbornClientApi.humanRenderer())}.
	 */
	public static <T extends Mob & HearthbornHuman> EntityRendererProvider<T> humanRenderer() {
		return HumanRenderer::new;
	}
}
