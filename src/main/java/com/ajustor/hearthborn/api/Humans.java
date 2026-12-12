package com.ajustor.hearthborn.api;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

public final class Humans {
	private Humans() {
	}

	/** L'humain que représente cette entité : un joueur, ou une entité qui implémente {@link HearthbornHuman}. */
	public static Optional<HearthbornHuman> of(Entity entity) {
		if (entity instanceof HearthbornHuman human) {
			return Optional.of(human);
		}
		if (entity instanceof Player player) {
			return Optional.of(() -> player);
		}
		return Optional.empty();
	}
}
