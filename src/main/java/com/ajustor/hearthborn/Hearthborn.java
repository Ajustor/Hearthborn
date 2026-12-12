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
		com.ajustor.hearthborn.registry.HbComponents.register();
		com.ajustor.hearthborn.registry.HbItems.register();
		com.ajustor.hearthborn.registry.HbEntities.register();
		com.ajustor.hearthborn.network.HbNetwork.register();
		com.ajustor.hearthborn.network.FamilyNetwork.register();
		net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.SERVER_DATA)
				.registerReloadListener(id("pregnancy"), new com.ajustor.hearthborn.social.PregnancyDays());
		com.ajustor.hearthborn.social.Pregnancies.register();
		// Les enfants ne meurent pas pour de bon, sauf si le serveur le veut : ils reviennent chez eux.
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (entity instanceof com.ajustor.hearthborn.child.HearthbornChild child && !HearthbornConfig.get().childPermadeath
					&& entity.level() instanceof net.minecraft.server.level.ServerLevel level
					&& !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
				child.comeHome(level);
				return false;
			}
			return true;
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			com.ajustor.hearthborn.social.Relations.clear();
			com.ajustor.hearthborn.social.Pregnancies.clear();
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) ->
				HearthbornCommand.register(dispatcher));
	}
}
