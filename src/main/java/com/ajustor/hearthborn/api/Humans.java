package com.ajustor.hearthborn.api;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public final class Humans {
	private static final Map<EntityType<?>, Function<Entity, HearthbornHuman>> ADAPTERS = new ConcurrentHashMap<>();

	private Humans() {
	}

	/**
	 * L'humain que représente cette entité : un joueur, une entité qui implémente {@link HearthbornHuman}, ou une
	 * entité dont le type a un adaptateur ({@link HearthbornRegistrar#human}).
	 */
	public static Optional<HearthbornHuman> of(Entity entity) {
		if (entity instanceof HearthbornHuman human) {
			return Optional.of(human);
		}
		if (entity instanceof Player player) {
			return Optional.of(() -> player);
		}
		Function<Entity, HearthbornHuman> adapter = ADAPTERS.get(entity.getType());
		return adapter == null ? Optional.empty() : Optional.ofNullable(adapter.apply(entity));
	}

	/**
	 * Comme {@link HearthbornRegistrar#human}, plus tard : pour un mod dont les types d'entités ne sont pas encore
	 * enregistrés quand Hearthborn appelle les plugins (l'ordre d'initialisation des mods n'est pas garanti).
	 */
	public static void adapt(EntityType<?> type, Function<Entity, HearthbornHuman> adapter) {
		ADAPTERS.put(type, adapter);
	}
}
