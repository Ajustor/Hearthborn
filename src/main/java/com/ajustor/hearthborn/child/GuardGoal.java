package com.ajustor.hearthborn.child;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Garder la maison, pour un enfant trop jeune pour se battre : il prévient sa famille quand un monstre rôde (au plus
 * une fois par jour et demi... environ deux minutes). Les adolescents et adultes se battent ({@link HearthbornChild}).
 */
public class GuardGoal extends Goal {
	private static final int ALERT_COOLDOWN = 20 * 120;
	private static final double RANGE = 12;

	private final HearthbornChild child;
	private int check;
	private long nextAlert;

	public GuardGoal(HearthbornChild child) {
		this.child = child;
	}

	@Override
	public boolean canUse() {
		if (child.task() != Task.GUARD || child.following() || child.stage() == Stage.BABY || --check > 0) {
			return false;
		}
		check = 40;
		if (!(child.level() instanceof ServerLevel level) || level.getGameTime() < nextAlert) {
			return false;
		}
		List<LivingEntity> monsters = level.getEntitiesOfClass(LivingEntity.class, new AABB(child.home()).inflate(RANGE),
				e -> e instanceof Enemy && e.isAlive());
		if (monsters.isEmpty()) {
			return false;
		}
		nextAlert = level.getGameTime() + ALERT_COOLDOWN;
		child.tellParents(level, Component.translatable("hearthborn.child.monster", child.familyName(),
				monsters.getFirst().getName()).withStyle(ChatFormatting.RED));
		return false;
	}
}
