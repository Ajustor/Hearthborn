package com.ajustor.hearthborn.social;

import com.ajustor.hearthborn.config.HearthbornConfig;
import com.ajustor.hearthborn.data.FamilyData;
import com.ajustor.hearthborn.family.Person;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;
import java.util.UUID;

/**
 * Deux joueurs mariés partagent leur point de réapparition : quand l'un le fixe (un lit, une ancre de réapparition),
 * l'autre reçoit le même et en est prévenu ; absent, il le reçoit à sa prochaine venue (s'ils sont toujours mariés).
 * Réglage {@code sharedRespawn}.
 */
public final class SharedRespawn {
	private SharedRespawn() {
	}

	public static void register() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> join(server, handler.player));
	}

	/** {@code player} vient de fixer un nouveau point de réapparition (avec le message du jeu). */
	public static void set(ServerPlayer player, ServerPlayer.RespawnConfig config) {
		if (!HearthbornConfig.get().sharedRespawn) {
			return;
		}
		MinecraftServer server = player.level().getServer();
		var tree = Relations.tree(server);
		if (tree.stage(player.getUUID()) != Person.Stage.MARRIED) {
			return;
		}
		tree.partner(player.getUUID()).ifPresent(id -> {
			Optional<ServerPlayer> partner = online(server, id);
			if (partner.isPresent()) {
				FamilyData.get(server).setPendingRespawn(id, null);
				give(partner.get(), config, player.getDisplayName());
			} else {
				// Absent (ou PNJ : il ne se connectera jamais, et ce point, un par couple, n'est jamais réclamé).
				FamilyData.get(server).setPendingRespawn(id, new FamilyData.SharedPoint(player.getUUID(), config));
			}
		});
	}

	/** À sa venue : le point que son époux ou épouse a fixé pendant son absence, s'ils sont toujours mariés. */
	public static void join(MinecraftServer server, ServerPlayer player) {
		FamilyData.get(server).takePendingRespawn(player.getUUID()).ifPresent(point -> {
			var tree = Relations.tree(server);
			if (HearthbornConfig.get().sharedRespawn && tree.stage(player.getUUID()) == Person.Stage.MARRIED
					&& tree.partner(player.getUUID()).filter(point.from()::equals).isPresent()) {
				Component name = Component.literal(tree.get(point.from()).map(Person::name).orElse("?"));
				give(player, point.config(), name);
			}
		});
	}

	private static void give(ServerPlayer partner, ServerPlayer.RespawnConfig config, Component from) {
		if (!config.isSamePosition(partner.getRespawnConfig())) {
			// Sans le message du jeu : le partenaire reçoit le sien, qui dit d'où il vient.
			partner.setRespawnPosition(config, false);
			partner.sendSystemMessage(Component.translatable("hearthborn.respawn.shared", from));
		}
	}

	private static Optional<ServerPlayer> online(MinecraftServer server, UUID id) {
		return server.getPlayerList().getPlayers().stream().filter(p -> p.getUUID().equals(id)).findFirst();
	}
}
