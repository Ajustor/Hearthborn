package com.ajustor.hearthborn.item;

import com.ajustor.hearthborn.network.FamilyNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Le livre de famille : l'arbre (parents, couple, enfants, petits-enfants) et la demande d'enfant du couple. */
public class FamilyBookItem extends Item {
	public FamilyBookItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer serverPlayer) {
			FamilyNetwork.showFamily(serverPlayer);
		}
		return InteractionResult.SUCCESS;
	}
}
