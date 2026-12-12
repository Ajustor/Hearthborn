package com.ajustor.hearthborn.item;

import com.ajustor.hearthborn.api.Humans;
import com.ajustor.hearthborn.social.Relations;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Les papiers de divorce : un seul des deux les signe, et le couple est défait. */
public class DivorcePapersItem extends Item {
	public DivorcePapersItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel server && Relations.separate(server.getServer(), Humans.of(player).orElseThrow())
				&& !player.getAbilities().instabuild) {
			player.getItemInHand(hand).shrink(1);
		}
		return InteractionResult.SUCCESS;
	}
}
