package com.ajustor.hearthborn.child;

import com.ajustor.hearthborn.data.FamilyData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Optional;

/**
 * Rapporter les récoltes au coffre du foyer : quand ses poches sont pleines, ou qu'il ne trouve plus rien à faire. Le
 * coffre doit être dans le même monde, chargé et pas trop loin.
 */
public class DepositGoal extends Goal {
	private static final double MAX_DISTANCE = 64;

	private final HearthbornChild child;
	private BlockPos chest;
	private int stuck;

	public DepositGoal(HearthbornChild child) {
		this.child = child;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private Optional<BlockPos> chest(ServerLevel level) {
		Optional<GlobalPos> pos = FamilyData.get(level.getServer()).householdChest(child.getUUID());
		if (pos.isEmpty() || pos.get().dimension() != level.dimension() || !level.hasChunkAt(pos.get().pos())
				|| child.distanceToSqr(Vec3.atCenterOf(pos.get().pos())) > MAX_DISTANCE * MAX_DISTANCE
				|| !(level.getBlockEntity(pos.get().pos()) instanceof Container)) {
			return Optional.empty();
		}
		return Optional.of(pos.get().pos());
	}

	@Override
	public boolean canUse() {
		if (child.following() || child.carried().isEmpty() || !(child.level() instanceof ServerLevel level)) {
			return false;
		}
		if (!child.pocketsFull() && child.idleTicks() < 200) {
			return false;
		}
		Optional<BlockPos> found = chest(level);
		if (found.isEmpty()) {
			if (child.pocketsFull()) {
				child.warnNoChest(level);
			}
			return false;
		}
		chest = found.get();
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		return chest != null && !child.carried().isEmpty() && stuck < 400;
	}

	@Override
	public void start() {
		stuck = 0;
		child.getNavigation().moveTo(chest.getX() + 0.5, chest.getY(), chest.getZ() + 0.5, 0.9);
	}

	@Override
	public void stop() {
		chest = null;
		child.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (!(child.level() instanceof ServerLevel level) || chest == null) {
			return;
		}
		child.getLookControl().setLookAt(Vec3.atCenterOf(chest));
		if (child.distanceToSqr(Vec3.atCenterOf(chest)) > 2.5 * 2.5) {
			stuck++;
			if (child.getNavigation().isDone()) {
				child.getNavigation().moveTo(chest.getX() + 0.5, chest.getY(), chest.getZ() + 0.5, 0.9);
			}
			return;
		}
		if (level.getBlockEntity(chest) instanceof Container container) {
			var inventory = child.inventory();
			for (int i = 0; i < inventory.getContainerSize(); i++) {
				ItemStack stack = inventory.getItem(i);
				if (!stack.isEmpty()) {
					inventory.setItem(i, HopperBlockEntity.addItem(null, container, stack, null));
				}
			}
			level.playSound(null, chest, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.4f, 1.1f);
		}
		child.worked();
		chest = null;
	}
}
