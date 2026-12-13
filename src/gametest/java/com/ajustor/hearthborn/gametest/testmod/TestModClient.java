package com.ajustor.hearthborn.gametest.testmod;

import com.ajustor.hearthborn.client.api.HearthbornClientApi;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/** Son humain PNJ, dessiné comme un joueur par Hearthborn. */
public class TestModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(TestMod.SUITOR, HearthbornClientApi.humanRenderer());
		EntityRendererRegistry.register(TestMod.TOWNSFOLK, TownsfolkRenderer::new);
	}
}
