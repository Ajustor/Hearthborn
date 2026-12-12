package com.ajustor.hearthborn.child;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/** Suit le parent le plus proche (un joueur), tant que l'enfant est en mode « suivre ». */
public class FollowParentGoal extends Goal {
	private final HearthbornChild child;
	private final double speed;
	private final double near;
	private final double far;
	private Player parent;
	private int recompute;

	public FollowParentGoal(HearthbornChild child, double speed, double near, double far) {
		this.child = child;
		this.speed = speed;
		this.near = near;
		this.far = far;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private Player nearestParent() {
		Player best = null;
		double bestDistance = Double.MAX_VALUE;
		for (Player player : child.level().players()) {
			if (child.parents().contains(player.getUUID()) && !player.isSpectator()) {
				double d = child.distanceToSqr(player);
				if (d < bestDistance) {
					best = player;
					bestDistance = d;
				}
			}
		}
		return best;
	}

	@Override
	public boolean canUse() {
		if (!child.following()) {
			return false;
		}
		Player p = nearestParent();
		if (p == null || child.distanceToSqr(p) < near * near || child.distanceToSqr(p) > far * far * 4) {
			return false;
		}
		parent = p;
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		return child.following() && parent != null && parent.isAlive() && child.distanceToSqr(parent) > near * near
				&& !child.getNavigation().isDone();
	}

	@Override
	public void start() {
		recompute = 0;
	}

	@Override
	public void stop() {
		parent = null;
		child.getNavigation().stop();
	}

	@Override
	public void tick() {
		child.getLookControl().setLookAt(parent, 10, child.getMaxHeadXRot());
		if (--recompute <= 0) {
			recompute = 10;
			child.getNavigation().moveTo(parent, speed);
		}
	}
}
