package com.ajustor.hearthborn.gametest.testmod;

import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.family.Consent;
import com.ajustor.hearthborn.api.family.Request;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * Un humain PNJ d'un mod compagnon (comme un villageois MineCities) : il implémente {@link HearthbornHuman} et dit oui
 * à toute demande. Il ne bouge pas, pour les captures.
 */
public class Suitor extends PathfinderMob implements HearthbornHuman {
	public Suitor(EntityType<? extends Suitor> type, Level level) {
		super(type, level);
		setNoAi(true);
		setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes();
	}

	@Override
	public LivingEntity asEntity() {
		return this;
	}

	@Override
	public Consent consent(Request request, HearthbornHuman from) {
		return Consent.ACCEPT;
	}
}
