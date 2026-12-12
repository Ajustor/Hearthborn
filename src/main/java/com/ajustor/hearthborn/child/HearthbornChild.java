package com.ajustor.hearthborn.child;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.body.BodyAttributes;
import com.ajustor.hearthborn.config.HearthbornConfig;
import com.ajustor.hearthborn.social.Relations;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Un enfant né d'un couple (ou adopté) : un humain PNJ du foyer, sur le modèle des joueurs (ce n'est pas un
 * villageois). Il grandit par stades selon les jours du monde passés depuis sa naissance, même hors de vue ; il suit
 * l'un de ses parents ou garde la maison (clic d'un parent pour passer de l'un à l'autre). Adulte, il reste au foyer.
 */
public class HearthbornChild extends PathfinderMob implements HearthbornHuman {
	private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(HearthbornChild.class,
			EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> DATA_FOLLOWING = SynchedEntityData.defineId(HearthbornChild.class,
			EntityDataSerializers.BOOLEAN);
	private static final Identifier AGE_MODIFIER = Hearthborn.id("age");
	public static final int HOME_RADIUS = 16;

	/** L'horloge du monde à la naissance. */
	private long birthTime;
	private List<UUID> parents = new ArrayList<>();
	/** Sa maison : où il reste quand il ne suit personne, et où il revient s'il est sauvé. */
	private net.minecraft.core.BlockPos home = net.minecraft.core.BlockPos.ZERO;
	private boolean scaled;

	public HearthbornChild(EntityType<? extends HearthbornChild> type, Level level) {
		super(type, level);
		setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.3);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_STAGE, Stage.BABY.ordinal());
		builder.define(DATA_FOLLOWING, false);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new PanicGoal(this, 1.3));
		goalSelector.addGoal(2, new FollowParentGoal(this, 1.1, 4, 14));
		goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.8));
		goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.7));
		goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(6, new RandomLookAroundGoal(this));
	}

	@Override
	public LivingEntity asEntity() {
		return this;
	}

	@Override
	public String familyName() {
		return getCustomName() != null ? getCustomName().getString() : getName().getString();
	}

	/** Un nouveau-né (ou un enfant adopté, à l'âge donné) : ses parents, sa naissance, sa maison. */
	public void born(List<UUID> parents, long birthTime) {
		this.parents = new ArrayList<>(parents);
		this.birthTime = birthTime;
		setFollowing(false, blockPosition());
		updateStage();
	}

	public List<UUID> parents() {
		return List.copyOf(parents);
	}

	public Stage stage() {
		return Stage.values()[Math.clamp(entityData.get(DATA_STAGE), 0, Stage.ADULT.ordinal())];
	}

	public boolean following() {
		return entityData.get(DATA_FOLLOWING);
	}

	/** Son âge en jours du monde. */
	public double ageDays() {
		return (level().getOverworldClockTime() - birthTime) / 24000.0;
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && (tickCount % 20 == 0 || !scaled)) {
			updateStage();
		}
	}

	private void updateStage() {
		Stage before = stage();
		Stage now = Stage.after(ageDays(), HearthbornConfig.get().daysPerStage);
		if (now != before) {
			entityData.set(DATA_STAGE, now.ordinal());
			if (now == Stage.ADULT && level() instanceof ServerLevel level) {
				tellParents(level, Component.translatable("hearthborn.child.adult", familyName()).withStyle(ChatFormatting.GOLD));
			}
		}
		if (now != before || !scaled) {
			scaled = true;
			BodyAttributes.apply(this);
			AttributeInstance scale = getAttribute(Attributes.SCALE);
			if (scale != null) {
				scale.addOrUpdateTransientModifier(new AttributeModifier(AGE_MODIFIER, now.scale() - 1,
						AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			}
		}
	}

	public void tellParents(ServerLevel level, Component message) {
		for (UUID parent : parents) {
			Relations.find(level.getServer(), parent).ifPresent(p -> p.tell(message));
		}
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty() && parents.contains(player.getUUID())) {
			if (!level().isClientSide()) {
				boolean follow = !following();
				// Il garde la maison : là où il est.
				setFollowing(follow, follow ? home : blockPosition());
				player.sendSystemMessage(Component.translatable(follow ? "hearthborn.child.follow" : "hearthborn.child.stay",
						familyName()));
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	/** Suit ses parents, ou garde la maison {@code home}. */
	public void setFollowing(boolean follow, net.minecraft.core.BlockPos home) {
		entityData.set(DATA_FOLLOWING, follow);
		this.home = home;
		if (follow) {
			clearHome();
		} else {
			setHomeTo(home, HOME_RADIUS);
		}
	}

	public net.minecraft.core.BlockPos home() {
		return home;
	}

	/** Revient à la maison, soigné (quand la mort définitive est désactivée). */
	public void comeHome(ServerLevel level) {
		setHealth(getMaxHealth());
		removeAllEffects();
		clearFire();
		teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
		getNavigation().stop();
		tellParents(level, Component.translatable("hearthborn.child.saved", familyName()).withStyle(ChatFormatting.YELLOW));
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("birth_time", birthTime);
		output.store("parents", UUIDUtil.CODEC.listOf(), parents);
		output.putBoolean("following", following());
		output.store("home", net.minecraft.core.BlockPos.CODEC, home);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		birthTime = input.getLongOr("birth_time", 0);
		parents = new ArrayList<>(input.read("parents", UUIDUtil.CODEC.listOf()).orElse(List.of()));
		home = input.read("home", net.minecraft.core.BlockPos.CODEC).orElse(blockPosition());
		entityData.set(DATA_FOLLOWING, input.getBooleanOr("following", false));
		scaled = false;
	}
}
