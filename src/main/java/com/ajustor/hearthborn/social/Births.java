package com.ajustor.hearthborn.social;

import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.Sex;
import com.ajustor.hearthborn.child.Children;
import com.ajustor.hearthborn.registry.HbAttachments;
import com.ajustor.hearthborn.registry.HbComponents;
import com.ajustor.hearthborn.registry.HbItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * La naissance : le bébé vient au monde dans les bras de sa mère (un objet), avec son sexe tiré au sort. Nommé par celui
 * qui le porte, il devient un enfant à côté de lui. Une mère PNJ fait naître l'enfant directement.
 */
public final class Births {
	public static final int MAX_NAME = 32;

	private Births() {
	}

	public static void deliver(MinecraftServer server, HearthbornHuman mother, Pregnancy pregnancy) {
		LivingEntity entity = mother.asEntity();
		entity.removeAttached(HbAttachments.PREGNANCY);
		entity.removeAttached(HbAttachments.PREGNANCY_DAY);
		entity.setAttached(HbAttachments.LAST_BIRTH_DAY, Pregnancies.worldDay(server));
		Sex sex = entity.getRandom().nextBoolean() ? Sex.FEMALE : Sex.MALE;
		BabyData baby = new BabyData(pregnancy.child(), sex, List.of(entity.getUUID(), pregnancy.otherParent()),
				List.of(mother.familyName(), pregnancy.otherName()), false);
		Component sexName = Component.translatable("hearthborn.baby." + sex.id());
		if (entity instanceof Player player) {
			give(player, baby);
			mother.tell(Component.translatable("hearthborn.birth.mother", sexName).withStyle(ChatFormatting.GOLD));
		} else if (entity.level() instanceof ServerLevel level) {
			// Une mère PNJ : l'enfant naît à côté d'elle, avec un prénom de sa famille ; les joueurs des deux familles
			// l'apprennent.
			String name = Names.random(sex, entity.getRandom());
			place(level, entity.position().add(0.6, 0, 0.6), baby, name);
			Component news = Component.translatable("hearthborn.birth.news", mother.familyName(), pregnancy.otherName(),
					sexName, name).withStyle(ChatFormatting.GOLD);
			java.util.Set<UUID> told = new java.util.HashSet<>();
			for (UUID parent : baby.parents()) {
				for (var player : Relations.familyPlayers(server, parent)) {
					if (told.add(player.getUUID())) {
						player.sendSystemMessage(news);
					}
				}
			}
			mother.tell(news);
			return;
		}
		Relations.find(server, pregnancy.otherParent()).ifPresent(other -> other.tell(
				Component.translatable("hearthborn.birth.partner", mother.familyName(), sexName).withStyle(ChatFormatting.GOLD)));
	}

	/** Un bébé dans les bras (l'inventaire, ou à ses pieds s'il est plein). */
	public static void give(Player player, BabyData baby) {
		ItemStack stack = new ItemStack(HbItems.BABY);
		stack.set(HbComponents.BABY, baby);
		if (!player.getInventory().add(stack)) {
			player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}

	/** Le bébé tenu dans {@code hand} reçoit son nom et devient un enfant, devant le joueur. */
	public static boolean name(ServerPlayer player, InteractionHand hand, String rawName) {
		ItemStack stack = player.getItemInHand(hand);
		BabyData baby = stack.get(HbComponents.BABY);
		String name = sanitize(rawName);
		if (baby == null || name.isEmpty()) {
			return false;
		}
		Vec3 front = player.position().add(player.getLookAngle().multiply(1.5, 0, 1.5));
		if (place(player.level(), front, baby, name).isEmpty()) {
			return false;
		}
		stack.shrink(1);
		return true;
	}

	static Optional<HearthbornHuman> place(ServerLevel level, Vec3 pos, BabyData baby, String name) {
		List<HearthbornHuman> present = new ArrayList<>();
		for (UUID parent : baby.parents()) {
			Relations.find(level.getServer(), parent).ifPresent(present::add);
		}
		return Children.spawn(level, pos, baby.parents(), present, baby.genome(), baby.sex(), name, baby.adopted());
	}

	/** Un prénom : sans codes de mise en forme ni caractères de contrôle, 32 caractères au plus. */
	public static String sanitize(String name) {
		String clean = net.minecraft.util.StringUtil.filterText(name.replace('§', ' ')).strip();
		return clean.length() > MAX_NAME ? clean.substring(0, MAX_NAME).strip() : clean;
	}
}
