package com.ajustor.hearthborn.item;

import com.ajustor.hearthborn.api.Humans;
import com.ajustor.hearthborn.api.Sex;
import com.ajustor.hearthborn.race.RaceRules;
import com.ajustor.hearthborn.race.RaceStore;
import com.ajustor.hearthborn.registry.HbGenes;
import com.ajustor.hearthborn.social.BabyData;
import com.ajustor.hearthborn.social.Births;
import com.ajustor.hearthborn.social.Relations;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Les papiers d'adoption : un bébé à accueillir, sans lien de sang (un génome à lui). Le joueur en est le parent, et
 * son ou sa conjointe aussi s'il est marié. Seul, en couple de même corps ou non, c'est ainsi qu'on fonde une famille
 * sans grossesse.
 */
public class AdoptionPapersItem extends Item {
	public AdoptionPapersItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel server) {
			var tree = Relations.tree(server.getServer());
			Relations.enroll(server.getServer(), Humans.of(player).orElseThrow());
			List<UUID> parents = new ArrayList<>(List.of(player.getUUID()));
			List<String> names = new ArrayList<>(List.of(player.getName().getString()));
			tree.partner(player.getUUID()).filter(p -> tree.together(player.getUUID(), p)).ifPresent(p -> {
				parents.add(p);
				names.add(tree.get(p).map(com.ajustor.hearthborn.family.Person::name).orElse("?"));
			});
			var genome = RaceRules.normalize(HbGenes.REGISTRY.randomGenome(ThreadLocalRandom.current()), RaceStore.SERVER, true);
			Sex sex = player.getRandom().nextBoolean() ? Sex.FEMALE : Sex.MALE;
			Births.give(player, new BabyData(genome, sex, parents, names, true));
			player.sendSystemMessage(Component.translatable("hearthborn.adoption.done",
					Component.translatable("hearthborn.baby." + sex.id())).withStyle(ChatFormatting.GOLD));
			if (!player.getAbilities().instabuild) {
				player.getItemInHand(hand).shrink(1);
			}
		}
		return InteractionResult.SUCCESS;
	}
}
