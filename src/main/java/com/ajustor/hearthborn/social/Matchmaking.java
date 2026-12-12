package com.ajustor.hearthborn.social;

import com.ajustor.hearthborn.api.HearthbornHuman;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Les mariages arrangés : un joueur choisit (dans le menu de son enfant adulte) de parler en son nom ; le prochain
 * bouquet, la prochaine bague ou alliance qu'il offre dans la minute l'est au nom de cet enfant.
 */
public final class Matchmaking {
	public static final int DURATION = 20 * 60;

	private record Errand(UUID child, long expires) {
	}

	private static final Map<UUID, Errand> ERRANDS = new HashMap<>();

	private Matchmaking() {
	}

	public static void start(MinecraftServer server, Player player, HearthbornHuman child) {
		ERRANDS.put(player.getUUID(), new Errand(child.asEntity().getUUID(), server.overworld().getGameTime() + DURATION));
	}

	/** L'enfant au nom duquel ce joueur parle en ce moment, s'il est chargé. */
	public static Optional<HearthbornHuman> onBehalfOf(MinecraftServer server, Player player) {
		Errand errand = ERRANDS.get(player.getUUID());
		if (errand == null) {
			return Optional.empty();
		}
		if (errand.expires() < server.overworld().getGameTime()) {
			ERRANDS.remove(player.getUUID());
			return Optional.empty();
		}
		return Relations.find(server, errand.child());
	}

	public static void clear() {
		ERRANDS.clear();
	}
}
