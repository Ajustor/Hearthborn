package com.ajustor.hearthborn.gametest.testmod;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * Un PNJ d'un mod qui ne dépend pas de Hearthborn (comme un citoyen MineCities) : sa classe ne connaît pas l'API.
 * C'est l'adaptateur {@link TownsfolkHuman}, déclaré par le plugin, qui en fait un humain.
 */
public class Townsfolk extends PathfinderMob {
	/** Ce PNJ accepte les demandes (l'affinité d'un vrai mod). */
	public boolean willing = true;

	public Townsfolk(EntityType<? extends Townsfolk> type, Level level) {
		super(type, level);
		setNoAi(true);
		setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes();
	}
}
