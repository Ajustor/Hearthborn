package com.ajustor.hearthborn.client;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.client.hud.GenomeDebugHud;
import com.ajustor.hearthborn.client.render.ChestLayer;
import com.ajustor.hearthborn.client.screen.EditorScreen;
import com.ajustor.hearthborn.client.skin.HumanSkins;
import com.ajustor.hearthborn.network.HbNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;

/** Le client : rendu des humains, éditeur de personnage, affichage de debug du génome. */
public final class HearthbornClient implements ClientModInitializer {
	private static KeyMapping editor;
	private static KeyMapping genomeDebug;
	/** Le serveur a demandé l'éditeur : on l'ouvre dès que plus aucun écran n'est affiché. */
	private static boolean pendingEditor;

	@Override
	public void onInitializeClient() {
		com.ajustor.hearthborn.client.config.ClientConfig.load();
		com.ajustor.hearthborn.client.config.ModLanguage.load();
		KeyMapping.Category category = KeyMapping.Category.register(Hearthborn.id("main"));
		editor = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.hearthborn.editor", InputConstants.KEY_H, category));
		genomeDebug = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.hearthborn.genome_debug", InputConstants.KEY_J, category));
		HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, Hearthborn.id("genome_debug"),
				GenomeDebugHud::extract);

		ModelLayerRegistry.registerModelLayer(ChestLayer.LAYER, ChestLayer::create);
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatar) {
				helper.register(new ChestLayer(avatar, context.getModelSet()));
				helper.register(new com.ajustor.hearthborn.client.part.BodyPartsLayer(avatar));
			}
		});

		net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
				.registerReloadListener(Hearthborn.id("body_parts"), new com.ajustor.hearthborn.client.part.BodyPartLibrary());
		// Les races du serveur : le seul moyen pour le client de les connaître.
		ClientPlayNetworking.registerGlobalReceiver(HbNetwork.SyncRaces.TYPE, (payload, context) -> {
			com.ajustor.hearthborn.race.RaceStore.CLIENT.replace(payload.races());
			HumanSkins.clear();
		});
		ClientPlayNetworking.registerGlobalReceiver(HbNetwork.OpenEditor.TYPE, (payload, context) -> pendingEditor = true);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			pendingEditor = false;
			// L'événement arrive sur le thread réseau : les textures se libèrent sur celui du rendu.
			client.execute(() -> {
				HumanSkins.clear();
				com.ajustor.hearthborn.race.RaceStore.CLIENT.replace(java.util.List.of());
			});
		});
		ClientTickEvents.END_CLIENT_TICK.register(HearthbornClient::tick);
	}

	private static void tick(Minecraft mc) {
		while (genomeDebug.consumeClick()) {
			GenomeDebugHud.toggle();
		}
		while (editor.consumeClick()) {
			if (mc.player != null && mc.gui.screen() == null) {
				mc.gui.setScreen(new EditorScreen());
			}
		}
		if (pendingEditor && mc.player != null && mc.gui.screen() == null) {
			pendingEditor = false;
			mc.gui.setScreen(new EditorScreen());
		}
	}
}
