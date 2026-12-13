package com.ajustor.hearthborn.gametest.testmod;

import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.family.Consent;
import com.ajustor.hearthborn.api.family.Request;
import net.minecraft.world.entity.LivingEntity;

/** L'adaptateur : il enveloppe un {@link Townsfolk}, et n'est chargé que si Hearthborn est là. */
public record TownsfolkHuman(Townsfolk townsfolk) implements HearthbornHuman {
	@Override
	public LivingEntity asEntity() {
		return townsfolk;
	}

	@Override
	public Consent consent(Request request, HearthbornHuman from) {
		return townsfolk.willing ? Consent.ACCEPT : Consent.REFUSE;
	}
}
