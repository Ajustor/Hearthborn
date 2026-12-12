package com.ajustor.hearthborn;

import com.ajustor.hearthborn.command.HearthbornCommand;
import com.ajustor.hearthborn.config.HearthbornConfig;
import com.ajustor.hearthborn.registry.HbAttachments;
import com.ajustor.hearthborn.registry.HbGenes;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Hearthborn : des joueurs personnalisables, le mariage entre joueurs et des enfants qui héritent d'un génome
 * issu de leurs deux parents.
 */
public final class Hearthborn implements ModInitializer {
	public static final String MOD_ID = "hearthborn";
	public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		HearthbornConfig.load();
		HbAttachments.register();
		com.ajustor.hearthborn.api.HearthbornApi.install(new com.ajustor.hearthborn.registry.HbServices());
		HbGenes.register();
		com.ajustor.hearthborn.registry.HbPlugins.load();
		net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.SERVER_DATA)
				.registerReloadListener(id("races"), new com.ajustor.hearthborn.race.RaceDataLoader());
		com.ajustor.hearthborn.registry.HbItems.register();
		com.ajustor.hearthborn.network.HbNetwork.register();
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) ->
				HearthbornCommand.register(dispatcher));
	}
}
