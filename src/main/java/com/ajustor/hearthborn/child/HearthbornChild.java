package com.ajustor.hearthborn.child;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.event.HearthbornEvents;
import com.ajustor.hearthborn.api.family.Consent;
import com.ajustor.hearthborn.api.family.Request;
import com.ajustor.hearthborn.body.BodyAttributes;
import com.ajustor.hearthborn.config.HearthbornConfig;
import com.ajustor.hearthborn.social.Relations;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Un enfant né d'un couple (ou adopté) : un humain PNJ du foyer, sur le modèle des joueurs (ce n'est pas un
 * villageois). Il grandit par stades selon les jours du monde passés depuis sa naissance, même hors de vue. Sa famille
 * (les joueurs parmi ses parents et grands-parents) le dirige par un menu : suivre, garder la maison, ou une tâche autour
 * d'elle, dont les récoltes vont au coffre du foyer. Adulte, il reste au foyer, et peut se marier : arrangé par sa
 * famille, ou de lui-même avec un autre adulte qu'il côtoie ({@link Household}).
 */
public class HearthbornChild extends PathfinderMob implements HearthbornHuman {
	private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(HearthbornChild.class,
			EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> DATA_FOLLOWING = SynchedEntityData.defineId(HearthbornChild.class,
			EntityDataSerializers.BOOLEAN);
	private static final Identifier AGE_MODIFIER = Hearthborn.id("age");
	public static final int HOME_RADIUS = 16;
	public static final int POCKETS = 9;
	private static final int GUARDIANS_REFRESH = 100;

	/** L'horloge du monde à la naissance. */
	private long birthTime;
	private List<UUID> parents = new ArrayList<>();
	/** Sa maison : où il reste quand il ne suit personne, et où il revient s'il est sauvé. */
	private BlockPos home = BlockPos.ZERO;
	private boolean scaled;
	private Task task = Task.NONE;
	private final SimpleContainer pockets = new SimpleContainer(POCKETS);
	/** Celui de sa famille qu'il suit (le dernier à le lui avoir demandé). */
	private @Nullable UUID leader;
	/** Le dernier jour du monde où sa vie de couple a avancé d'elle-même. */
	private long lastStepDay = Long.MIN_VALUE;
	private int idle;
	private boolean warnedNoChest;
	/** Les joueurs de sa famille (ascendants), recalculés de temps en temps. */
	private Set<UUID> guardians = Set.of();

	public HearthbornChild(EntityType<? extends HearthbornChild> type, Level level) {
		super(type, level);
		setPersistenceRequired();
		setDropChance(EquipmentSlot.MAINHAND, 0);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.3)
				.add(Attributes.ATTACK_DAMAGE, 2);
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
		goalSelector.addGoal(1, new PanicGoal(this, 1.3) {
			@Override
			public boolean canUse() {
				return !fights() && super.canUse();
			}
		});
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true) {
			@Override
			public boolean canUse() {
				return fights() && super.canUse();
			}
		});
		goalSelector.addGoal(2, new FollowParentGoal(this, 1.1, 4, 14));
		goalSelector.addGoal(3, new DepositGoal(this));
		goalSelector.addGoal(4, new WorkGoals.Harvest(this));
		goalSelector.addGoal(4, new WorkGoals.Wood(this));
		goalSelector.addGoal(4, new WorkGoals.Mine(this));
		goalSelector.addGoal(4, new FishGoal(this));
		goalSelector.addGoal(4, new GuardGoal(this));
		goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.8));
		goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
		goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(8, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Mob.class, true,
				(target, level) -> fights() && target instanceof Enemy && target.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(home)) < 16 * 16));
	}

	/** Garde la maison en se battant : adolescent ou adulte, à la tâche de garde, à la maison. */
	boolean fights() {
		return task == Task.GUARD && !following() && stage().ordinal() >= Stage.TEEN.ordinal();
	}

	@Override
	public LivingEntity asEntity() {
		return this;
	}

	@Override
	public String familyName() {
		return getCustomName() != null ? getCustomName().getString() : getName().getString();
	}

	@Override
	public boolean adult() {
		return stage() == Stage.ADULT;
	}

	/** Adulte, il laisse sa famille répondre (ou accepte si personne n'est là) ; mineur, c'est non. */
	@Override
	public Consent consent(Request request, HearthbornHuman from) {
		return adult() ? Consent.ASK : Consent.REFUSE;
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

	public Optional<UUID> leader() {
		return Optional.ofNullable(leader);
	}

	/** Son âge en jours du monde. */
	public double ageDays() {
		return (level().getOverworldClockTime() - birthTime) / 24000.0;
	}

	// ---- La famille ----

	/** Un joueur de sa famille (un de ses ascendants) : il peut le diriger. */
	public boolean isGuardian(Player player) {
		return guardians.contains(player.getUUID()) || parents.contains(player.getUUID());
	}

	public Set<UUID> guardians() {
		return guardians;
	}

	private void refreshGuardians(ServerLevel level) {
		Set<UUID> found = new HashSet<>(Relations.tree(level.getServer()).ancestors(getUUID(), Relations.FAMILY_GENERATIONS));
		found.addAll(parents);
		guardians = Set.copyOf(found);
	}

	/** Un message pour les joueurs connectés de sa famille. */
	public void tellParents(ServerLevel level, Component message) {
		Set<UUID> told = new HashSet<>();
		for (ServerPlayer player : Relations.familyPlayers(level.getServer(), getUUID())) {
			if (told.add(player.getUUID())) {
				player.sendSystemMessage(message);
			}
		}
		for (UUID parent : parents) {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(parent);
			if (player != null && told.add(parent)) {
				player.sendSystemMessage(message);
			}
		}
	}

	// ---- La croissance ----

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			if (tickCount % 20 == 0 || !scaled) {
				updateStage();
			}
			if ((tickCount + getId()) % GUARDIANS_REFRESH == 0 || guardians.isEmpty() && tickCount % 20 == 0) {
				refreshGuardians(level);
			}
			if ((tickCount + getId()) % Household.CHECK_TICKS == 0) {
				Household.tick(level, this);
			}
			idle++;
		}
	}

	private void updateStage() {
		Stage before = stage();
		Stage now = Stage.after(ageDays(), HearthbornConfig.get().daysPerStage);
		if (now != before) {
			entityData.set(DATA_STAGE, now.ordinal());
			if (now == Stage.ADULT && level() instanceof ServerLevel level) {
				tellParents(level, Component.translatable("hearthborn.child.adult", familyName()).withStyle(ChatFormatting.GOLD));
				HearthbornEvents.CAME_OF_AGE.invoker().onCameOfAge(this);
			}
			updateTool();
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

	// ---- Le menu ----

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty() && isGuardian(player)) {
			if (player instanceof ServerPlayer serverPlayer) {
				com.ajustor.hearthborn.network.ChildNetwork.openMenu(serverPlayer, this);
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	/** Suit {@code leader} (ou le plus proche de sa famille), ou garde la maison {@code home}. */
	public void setFollowing(boolean follow, BlockPos home) {
		entityData.set(DATA_FOLLOWING, follow);
		this.home = home;
		if (follow) {
			clearHome();
		} else {
			setHomeTo(home, HOME_RADIUS);
		}
		updateTool();
	}

	public void follow(Player leader) {
		this.leader = leader.getUUID();
		setFollowing(true, home);
	}

	/** Garde la maison là où il est. */
	public void stay() {
		leader = null;
		setFollowing(false, blockPosition());
	}

	public BlockPos home() {
		return home;
	}

	// ---- Les tâches ----

	public Task task() {
		return task;
	}

	/** Une nouvelle tâche : il reste à la maison (là où il est s'il suivait quelqu'un) pour la faire. */
	public void setTask(Task task) {
		this.task = task;
		idle = 0;
		warnedNoChest = false;
		if (following()) {
			stay();
		}
		setTarget(null);
		updateTool();
	}

	private void updateTool() {
		boolean working = task != Task.NONE && !following() && stage() != Stage.BABY;
		setItemSlot(EquipmentSlot.MAINHAND, working ? task.tool() : ItemStack.EMPTY);
	}

	/** Peut-il faire cette tâche maintenant ? (pas un bébé, à la maison, de la place en poche, règles du monde) */
	public boolean canWork(Task task) {
		if (stage() == Stage.BABY || following() || pocketsFull()) {
			return false;
		}
		return !task.breaksBlocks() || level() instanceof ServerLevel level && level.getGameRules().get(GameRules.MOB_GRIEFING);
	}

	public SimpleContainer inventory() {
		return pockets;
	}

	/** Ce qu'il porte (récoltes pas encore rapportées). */
	public List<ItemStack> carried() {
		List<ItemStack> out = new ArrayList<>();
		for (int i = 0; i < pockets.getContainerSize(); i++) {
			if (!pockets.getItem(i).isEmpty()) {
				out.add(pockets.getItem(i));
			}
		}
		return out;
	}

	public int carriedCount() {
		return carried().stream().mapToInt(ItemStack::getCount).sum();
	}

	public boolean pocketsFull() {
		for (int i = 0; i < pockets.getContainerSize(); i++) {
			ItemStack stack = pockets.getItem(i);
			if (stack.isEmpty() || stack.getCount() < stack.getMaxStackSize()) {
				return false;
			}
		}
		return true;
	}

	/** Une récolte dans ses poches ; ce qui ne rentre pas tombe à ses pieds. */
	public void carry(ItemStack stack) {
		if (stack.isEmpty()) {
			return;
		}
		ItemStack rest = pockets.addItem(stack.copy());
		if (!rest.isEmpty() && level() instanceof ServerLevel level) {
			spawnAtLocation(level, rest);
		}
	}

	/** Il vient de travailler : il ne rapporte pas tout de suite ses récoltes. */
	void worked() {
		idle = 0;
		warnedNoChest = false;
	}

	/** Depuis combien de ticks il n'a rien trouvé à faire. */
	int idleTicks() {
		return idle;
	}

	void warnNoChest(ServerLevel level) {
		if (!warnedNoChest) {
			warnedNoChest = true;
			tellParents(level, Component.translatable("hearthborn.child.no_chest", familyName()).withStyle(ChatFormatting.YELLOW));
		}
	}

	/** Donne ce qu'il porte à ce joueur. */
	public void handOver(Player player) {
		for (int i = 0; i < pockets.getContainerSize(); i++) {
			ItemStack stack = pockets.removeItemNoUpdate(i);
			if (!stack.isEmpty() && !player.getInventory().add(stack)) {
				player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
		}
	}

	// ---- La vie de couple (Household) ----

	long lastStepDay() {
		return lastStepDay;
	}

	void setLastStepDay(long day) {
		lastStepDay = day;
	}

	// ---- Le reste ----

	/** Revient à la maison, soigné (quand la mort définitive est désactivée). */
	public void comeHome(ServerLevel level) {
		setHealth(getMaxHealth());
		removeAllEffects();
		clearFire();
		setTarget(null);
		teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
		getNavigation().stop();
		tellParents(level, Component.translatable("hearthborn.child.saved", familyName()).withStyle(ChatFormatting.YELLOW));
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, boolean killedByPlayer) {
		super.dropCustomDeathLoot(level, source, killedByPlayer);
		for (ItemStack stack : carried()) {
			spawnAtLocation(level, stack.copy());
		}
		pockets.clearContent();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("birth_time", birthTime);
		output.store("parents", UUIDUtil.CODEC.listOf(), parents);
		output.putBoolean("following", following());
		output.store("home", BlockPos.CODEC, home);
		output.putString("task", task.id());
		if (leader != null) {
			output.store("leader", UUIDUtil.CODEC, leader);
		}
		if (lastStepDay != Long.MIN_VALUE) {
			output.putLong("last_step_day", lastStepDay);
		}
		pockets.storeAsItemList(output.list("pockets", ItemStack.CODEC));
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		birthTime = input.getLongOr("birth_time", 0);
		parents = new ArrayList<>(input.read("parents", UUIDUtil.CODEC.listOf()).orElse(List.of()));
		home = input.read("home", BlockPos.CODEC).orElse(blockPosition());
		entityData.set(DATA_FOLLOWING, input.getBooleanOr("following", false));
		task = Task.byId(input.getStringOr("task", "none"));
		leader = input.read("leader", UUIDUtil.CODEC).orElse(null);
		lastStepDay = input.getLongOr("last_step_day", Long.MIN_VALUE);
		input.list("pockets", ItemStack.CODEC).ifPresent(pockets::fromItemList);
		scaled = false;
	}
}
