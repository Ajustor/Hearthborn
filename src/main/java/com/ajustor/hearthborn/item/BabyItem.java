package com.ajustor.hearthborn.item;

import com.ajustor.hearthborn.network.FamilyNetwork;
import com.ajustor.hearthborn.registry.HbComponents;
import com.ajustor.hearthborn.social.BabyData;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** Un bébé dans les bras : on l'utilise pour lui donner un prénom, et il devient un enfant à côté de soi. */
public class BabyItem extends Item {
	public BabyItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player.getItemInHand(hand).get(HbComponents.BABY) == null) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer serverPlayer) {
			ServerPlayNetworking.send(serverPlayer, new FamilyNetwork.OpenNaming(hand == InteractionHand.OFF_HAND));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
			Consumer<Component> tooltip, TooltipFlag flag) {
		BabyData baby = stack.get(HbComponents.BABY);
		if (baby != null) {
			tooltip.accept(Component.translatable("hearthborn.baby." + baby.sex().id()).withStyle(ChatFormatting.GRAY));
			if (!baby.parentNames().isEmpty()) {
				tooltip.accept(Component.translatable("hearthborn.baby.parents", String.join(" & ", baby.parentNames()))
						.withStyle(ChatFormatting.GRAY));
			}
		}
	}
}
