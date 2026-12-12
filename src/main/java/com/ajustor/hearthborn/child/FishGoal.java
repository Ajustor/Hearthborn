package com.ajustor.hearthborn.child;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * La pêche : l'enfant s'installe au bord d'une eau proche de la maison et, de temps en temps, attrape ce que donne la
 * table de pêche du jeu (sans bouchon : c'est une petite pêche de rive).
 */
public class FishGoal extends Goal {
	private static final int SEARCH_TICKS = 100;

	private final HearthbornChild child;
	private BlockPos water;
	/** Où se tenir : un bloc de terre ferme au bord de cette eau. */
	private BlockPos bank;
	private int searchCooldown;
	private int bite;
	private int stuck;

	public FishGoal(HearthbornChild child) {
		this.child = child;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (child.task() != Task.FISH || !child.canWork(Task.FISH) || !(child.level() instanceof ServerLevel level)) {
			return false;
		}
		if (--searchCooldown > 0) {
			return false;
		}
		searchCooldown = SEARCH_TICKS;
		water = null;
		bank = null;
		search(level);
		return water != null;
	}

	/** Une eau à ciel ouvert près de la maison, avec une rive où se tenir, la plus proche de l'enfant. */
	private void search(ServerLevel level) {
		BlockPos home = child.home();
		double bestDistance = Double.MAX_VALUE;
		int r = BlockWorkGoal.RADIUS;
		for (BlockPos pos : BlockPos.betweenClosed(home.offset(-r, -BlockWorkGoal.HEIGHT, -r), home.offset(r, BlockWorkGoal.HEIGHT, r))) {
			if (!level.hasChunkAt(pos) || !level.getFluidState(pos).is(FluidTags.WATER) || !level.getBlockState(pos.above()).isAir()) {
				continue;
			}
			for (Direction d : Direction.Plane.HORIZONTAL) {
				// La rive : un sol solide à côté de l'eau, de l'air au-dessus pour s'y tenir.
				BlockPos ground = pos.relative(d);
				BlockPos stand = ground.above();
				if (level.getFluidState(ground).isEmpty() && level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
						&& level.getBlockState(stand).isAir() && level.getBlockState(stand.above()).isAir()) {
					double distance = child.distanceToSqr(Vec3.atBottomCenterOf(stand));
					if (distance < bestDistance) {
						bestDistance = distance;
						water = pos.immutable();
						bank = stand.immutable();
					}
				}
			}
		}
	}

	@Override
	public boolean canContinueToUse() {
		return water != null && child.task() == Task.FISH && child.canWork(Task.FISH) && stuck < 300;
	}

	@Override
	public void start() {
		bite = 200 + child.getRandom().nextInt(300);
		stuck = 0;
		child.getNavigation().moveTo(bank.getX() + 0.5, bank.getY(), bank.getZ() + 0.5, 0.8);
	}

	@Override
	public void stop() {
		water = null;
		bank = null;
		child.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (!(child.level() instanceof ServerLevel level) || water == null) {
			return;
		}
		child.getLookControl().setLookAt(Vec3.atCenterOf(water));
		if (child.distanceToSqr(Vec3.atBottomCenterOf(bank)) > 1.5 * 1.5) {
			stuck++;
			if (child.getNavigation().isDone()) {
				child.getNavigation().moveTo(bank.getX() + 0.5, bank.getY(), bank.getZ() + 0.5, 0.8);
			}
			return;
		}
		child.getNavigation().stop();
		if (--bite > 0) {
			return;
		}
		bite = 300 + child.getRandom().nextInt(400);
		child.swingForAttack(InteractionHand.MAIN_HAND);
		LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(water))
				.withParameter(LootContextParams.TOOL, Task.FISH.tool())
				.create(LootContextParamSets.FISHING);
		level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING).getRandomItems(params)
				.forEach(child::carry);
		level.playSound(null, child.getX(), child.getY(), child.getZ(), SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL,
				0.4f, 1.0f);
		child.worked();
	}
}
