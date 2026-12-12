package com.ajustor.hearthborn.item;

import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.Humans;
import com.ajustor.hearthborn.api.family.Request;
import com.ajustor.hearthborn.social.Relations;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Ce qu'on offre pour demander une étape : le bouquet (se fréquenter, il est donné), la bague (se fiancer),
 * l'alliance (se marier). On l'utilise sur l'autre humain ; il ou elle accepte ou refuse.
 */
public class ProposalItem extends Item {
	private final Request request;
	private final boolean consumed;

	public ProposalItem(Properties properties, Request request, boolean consumed) {
		super(properties);
		this.request = request;
		this.consumed = consumed;
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		var to = Humans.of(target);
		if (to.isEmpty()) {
			return InteractionResult.PASS;
		}
		if (player.level() instanceof ServerLevel level) {
			HearthbornHuman self = Humans.of(player).orElseThrow();
			// Un mariage arrangé : au nom de son enfant adulte, choisi dans son menu.
			var child = com.ajustor.hearthborn.social.Matchmaking.onBehalfOf(level.getServer(), player)
					.filter(c -> c.asEntity() != target);
			if (child.isPresent()) {
				Relations.propose(level.getServer(), child.get(), self, to.get(), request);
			} else {
				Relations.propose(level.getServer(), self, to.get(), request);
			}
			if (consumed && !player.getAbilities().instabuild) {
				stack.shrink(1);
			}
		}
		return InteractionResult.SUCCESS;
	}
}
