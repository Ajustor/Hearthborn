package com.ajustor.hearthborn.item;

import com.ajustor.hearthborn.network.HbNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Les ciseaux du barbier : on se coupe les cheveux (coupe, réglages, teinture, pilosité). */
public class BarberScissorsItem extends Item {
	public BarberScissorsItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer serverPlayer) {
			level.playSound(null, player.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.6F, 1.4F);
			HbNetwork.openBarber(serverPlayer);
		}
		return InteractionResult.SUCCESS;
	}
}
