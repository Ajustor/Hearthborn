package com.ajustor.hearthborn.child;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Les tâches qui travaillent des blocs : récolter, couper du bois, miner. */
public final class WorkGoals {
	private WorkGoals() {
	}

	/** Les cultures mûres : récoltées, puis replantées avec une des graines récoltées. */
	public static final class Harvest extends BlockWorkGoal {
		public Harvest(HearthbornChild child) {
			super(child, Task.HARVEST);
		}

		@Override
		protected boolean isTarget(ServerLevel level, BlockPos pos, BlockState state) {
			return state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state);
		}

		@Override
		protected int workTicks(ServerLevel level, BlockPos pos, BlockState state) {
			return 15;
		}

		@Override
		protected void finish(ServerLevel level, BlockPos pos, BlockState state) {
			CropBlock crop = (CropBlock) state.getBlock();
			List<ItemStack> drops = new ArrayList<>(drops(level, pos, state));
			level.destroyBlock(pos, false, child);
			// Une graine (l'objet qui plante cette culture) repart en terre.
			for (ItemStack drop : drops) {
				if (drop.getItem() instanceof BlockItem item && item.getBlock() == crop) {
					drop.shrink(1);
					level.setBlockAndUpdate(pos, crop.getStateForAge(0));
					break;
				}
			}
			drops.forEach(child::carry);
		}
	}

	/**
	 * Les arbres : un tronc posé sur de la terre et coiffé de feuilles naturelles (pas les rondins d'une maison). Tout
	 * le tronc tombe.
	 */
	public static final class Wood extends BlockWorkGoal {
		private static final int MAX_TRUNK = 12;

		public Wood(HearthbornChild child) {
			super(child, Task.WOOD);
		}

		@Override
		protected boolean isTarget(ServerLevel level, BlockPos pos, BlockState state) {
			if (!state.is(BlockTags.LOGS) || !level.getBlockState(pos.below()).is(BlockTags.DIRT)) {
				return false;
			}
			BlockPos.MutableBlockPos up = pos.mutable();
			for (int i = 0; i < MAX_TRUNK && level.getBlockState(up).is(BlockTags.LOGS); i++) {
				up.move(Direction.UP);
			}
			// Des feuilles naturelles autour du sommet du tronc.
			for (BlockPos near : BlockPos.betweenClosed(up.offset(-2, -2, -2), up.offset(2, 1, 2))) {
				BlockState leaves = level.getBlockState(near);
				if (leaves.is(BlockTags.LEAVES) && leaves.hasProperty(LeavesBlock.PERSISTENT)
						&& !leaves.getValue(LeavesBlock.PERSISTENT)) {
					return true;
				}
			}
			return false;
		}

		@Override
		protected void finish(ServerLevel level, BlockPos pos, BlockState state) {
			BlockPos.MutableBlockPos log = pos.mutable();
			for (int i = 0; i < MAX_TRUNK; i++) {
				BlockState here = level.getBlockState(log);
				if (!here.is(BlockTags.LOGS)) {
					break;
				}
				drops(level, log, here).forEach(child::carry);
				level.destroyBlock(log, false, child);
				log.move(Direction.UP);
			}
		}
	}

	/** Les minerais à découvert (une face à l'air libre). */
	public static final class Mine extends BlockWorkGoal {
		public Mine(HearthbornChild child) {
			super(child, Task.MINE);
		}

		@Override
		protected boolean isTarget(ServerLevel level, BlockPos pos, BlockState state) {
			if (!state.is(ConventionalBlockTags.ORES)) {
				return false;
			}
			for (Direction direction : Direction.values()) {
				if (level.getBlockState(pos.relative(direction)).isAir()) {
					return true;
				}
			}
			return false;
		}

		@Override
		protected void finish(ServerLevel level, BlockPos pos, BlockState state) {
			drops(level, pos, state).forEach(child::carry);
			level.destroyBlock(pos, false, child);
		}
	}
}
