package com.ajustor.hearthborn.child;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

/**
 * Une tâche qui travaille un bloc : chercher le plus proche autour de la maison (pas trop souvent, sans charger de
 * chunk), y aller, le travailler quelques instants, puis {@link #finish}. Les récoltes vont dans les poches de l'enfant.
 */
public abstract class BlockWorkGoal extends Goal {
	/** Le rayon de recherche autour de la maison, et la hauteur au-dessus et au-dessous. */
	public static final int RADIUS = HearthbornChild.HOME_RADIUS - 2;
	public static final int HEIGHT = 4;
	private static final int SEARCH_TICKS = 60;
	private static final double REACH = 2.6;

	protected final HearthbornChild child;
	private final Task task;
	private BlockPos target;
	private int searchCooldown;
	private int progress;
	private int needed;
	private int stuck;

	protected BlockWorkGoal(HearthbornChild child, Task task) {
		this.child = child;
		this.task = task;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	/** Ce bloc est-il à travailler ? */
	protected abstract boolean isTarget(ServerLevel level, BlockPos pos, BlockState state);

	/** Le temps de travail, en ticks. */
	protected int workTicks(ServerLevel level, BlockPos pos, BlockState state) {
		return 20 + (int) (Math.max(0, state.getDestroySpeed(level, pos)) * 25);
	}

	/** Le travail est fait : casser, récolter, replanter... */
	protected abstract void finish(ServerLevel level, BlockPos pos, BlockState state);

	/** Les objets que donne ce bloc, comme si l'enfant le cassait avec l'outil de sa tâche. */
	protected List<ItemStack> drops(ServerLevel level, BlockPos pos, BlockState state) {
		return Block.getDrops(state, level, pos, level.getBlockEntity(pos), child, task.tool());
	}

	@Override
	public boolean canUse() {
		if (child.task() != task || !child.canWork(task) || !(child.level() instanceof ServerLevel level)) {
			return false;
		}
		if (--searchCooldown > 0) {
			return false;
		}
		searchCooldown = SEARCH_TICKS + child.getRandom().nextInt(20);
		target = search(level);
		return target != null;
	}

	private BlockPos search(ServerLevel level) {
		BlockPos home = child.home();
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dz = -RADIUS; dz <= RADIUS; dz++) {
				if (!level.hasChunkAt(pos.set(home.getX() + dx, home.getY(), home.getZ() + dz))) {
					continue;
				}
				for (int dy = -HEIGHT; dy <= HEIGHT; dy++) {
					pos.set(home.getX() + dx, home.getY() + dy, home.getZ() + dz);
					BlockState state = level.getBlockState(pos);
					if (!state.isAir() && isTarget(level, pos, state)) {
						double d = child.distanceToSqr(Vec3.atCenterOf(pos));
						if (d < bestDistance) {
							bestDistance = d;
							best = pos.immutable();
						}
					}
				}
			}
		}
		return best;
	}

	@Override
	public boolean canContinueToUse() {
		return target != null && child.task() == task && child.canWork(task) && stuck < 200
				&& child.level() instanceof ServerLevel level && isTarget(level, target, level.getBlockState(target));
	}

	@Override
	public void start() {
		progress = 0;
		needed = 0;
		stuck = 0;
		child.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 0.8);
	}

	@Override
	public void stop() {
		if (target != null) {
			child.level().destroyBlockProgress(child.getId(), target, -1);
		}
		target = null;
		child.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (!(child.level() instanceof ServerLevel level) || target == null) {
			return;
		}
		child.getLookControl().setLookAt(Vec3.atCenterOf(target));
		double reach = REACH + 0.5;
		if (child.distanceToSqr(Vec3.atCenterOf(target)) > reach * reach) {
			stuck++;
			if (child.getNavigation().isDone()) {
				child.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 0.8);
			}
			return;
		}
		child.getNavigation().stop();
		BlockState state = level.getBlockState(target);
		if (needed == 0) {
			needed = workTicks(level, target, state);
		}
		progress++;
		if (progress % 8 == 0) {
			child.swingForAttack(InteractionHand.MAIN_HAND);
		}
		level.destroyBlockProgress(child.getId(), target, Math.min(9, progress * 10 / Math.max(1, needed)));
		if (progress >= needed) {
			level.destroyBlockProgress(child.getId(), target, -1);
			finish(level, target, state);
			child.worked();
			target = null;
			searchCooldown = 10;
		}
	}
}
