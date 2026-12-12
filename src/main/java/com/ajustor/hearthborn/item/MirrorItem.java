package com.ajustor.hearthborn.item;

import com.ajustor.hearthborn.network.HbNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Le miroir : on s'y regarde, et l'éditeur de personnage s'ouvre. */
public class MirrorItem extends Item {
	public MirrorItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer serverPlayer) {
			HbNetwork.openEditor(serverPlayer);
		}
		return InteractionResult.SUCCESS;
	}
}
