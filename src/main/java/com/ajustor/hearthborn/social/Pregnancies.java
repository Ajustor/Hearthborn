package com.ajustor.hearthborn.social;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.Humans;
import com.ajustor.hearthborn.api.Sex;
import com.ajustor.hearthborn.config.HearthbornConfig;
import com.ajustor.hearthborn.genetics.BaseGenes;
import com.ajustor.hearthborn.genetics.Genome;
import com.ajustor.hearthborn.genetics.Inheritance;
import com.ajustor.hearthborn.race.RaceRules;
import com.ajustor.hearthborn.race.RaceStore;
import com.ajustor.hearthborn.registry.HbAttachments;
import com.ajustor.hearthborn.registry.HbGenes;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Les grossesses, côté serveur. Seul un couple marié d'un corps féminin et d'un corps masculin, tous deux fertiles,
 * peut avoir un enfant ; c'est le corps féminin qui le porte (décidé à la conception : changer de corps ensuite n'y
 * change rien). Le génome de l'enfant est tiré à la conception. Le jour avance avec l'horloge du monde, au lever du
 * soleil, que la future mère soit là ou non ; les effets du jour viennent des data packs ({@link PregnancyDays}).
 */
public final class Pregnancies {
	private static final int CHECK_TICKS = 20;
	/** Qui dormait au dernier passage : à son réveil, les effets « wake » du jour. */
	private static final Set<UUID> SLEEPING = new HashSet<>();
	/** Les futures mères chargées : on ne parcourt pas toutes les entités du monde à chaque passage. */
	private static final Set<LivingEntity> CARRIERS = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

	private Pregnancies() {
	}

	public static void register() {
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof LivingEntity living && entity.hasAttached(HbAttachments.PREGNANCY)) {
				CARRIERS.add(living);
			}
			// Un PNJ humain reçoit son génome et son apparence dès sa première apparition (un joueur, à sa venue).
			if (!(entity instanceof net.minecraft.world.entity.player.Player) && !entity.hasAttached(HbAttachments.GENOME)) {
				com.ajustor.hearthborn.api.Humans.of(entity).ifPresent(human -> {
					if (!entity.hasAttached(HbAttachments.APPEARANCE)) {
						com.ajustor.hearthborn.api.Appearance start = human.startAppearance();
						if (start != null) {
							human.setAppearance(start);
						}
					}
					com.ajustor.hearthborn.registry.HbGenes.ensureGenome(human);
					com.ajustor.hearthborn.body.BodyAttributes.apply(human);
				});
			}
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof LivingEntity living) {
				CARRIERS.remove(living);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % CHECK_TICKS == 0) {
				tick(server);
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			if (!alive && !HearthbornConfig.get().keepPregnancyOnDeath) {
				newPlayer.removeAttached(HbAttachments.PREGNANCY);
				newPlayer.removeAttached(HbAttachments.PREGNANCY_DAY);
			}
			CARRIERS.remove(oldPlayer);
			if (newPlayer.hasAttached(HbAttachments.PREGNANCY)) {
				CARRIERS.add(newPlayer);
			}
		});
	}

	/** Le jour du monde (un jour : 24000 ticks de l'horloge, depuis le lever du soleil). */
	public static long worldDay(MinecraftServer server) {
		return Math.floorDiv(server.overworld().getOverworldClockTime(), 24000L);
	}

	private static long timeOfDay(MinecraftServer server) {
		return Math.floorMod(server.overworld().getOverworldClockTime(), 24000L);
	}

	public static boolean fertile(HearthbornHuman human) {
		Genome genome = human.genome();
		return genome == null || !genome.expressesRecessive(BaseGenes.FERTILITY);
	}

	/** Pourquoi ce couple (déjà marié) ne peut pas avoir d'enfant maintenant, ou rien. */
	public static Optional<Component> refusal(MinecraftServer server, HearthbornHuman a, HearthbornHuman b) {
		Optional<HearthbornHuman> carrier = carrier(a, b);
		if (carrier.isEmpty()) {
			return Optional.of(Component.translatable("hearthborn.family.refusal.bodies"));
		}
		if (carrier.get().asEntity().hasAttached(HbAttachments.PREGNANCY)) {
			return Optional.of(Component.translatable("hearthborn.family.refusal.already_pregnant", carrier.get().familyName()));
		}
		Long lastBirth = carrier.get().asEntity().getAttached(HbAttachments.LAST_BIRTH_DAY);
		if (lastBirth != null && worldDay(server) - lastBirth < HearthbornConfig.get().pregnancyCooldownDays) {
			return Optional.of(Component.translatable("hearthborn.family.refusal.cooldown", carrier.get().familyName(),
					lastBirth + HearthbornConfig.get().pregnancyCooldownDays - worldDay(server)));
		}
		if (!fertile(a) || !fertile(b)) {
			return Optional.of(Component.translatable("hearthborn.family.refusal.infertile"));
		}
		return Optional.empty();
	}

	/** Celui des deux qui porte l'enfant : le corps féminin d'un couple féminin-masculin. */
	public static Optional<HearthbornHuman> carrier(HearthbornHuman a, HearthbornHuman b) {
		if (a.sex() == Sex.FEMALE && b.sex() == Sex.MALE) {
			return Optional.of(a);
		}
		if (b.sex() == Sex.FEMALE && a.sex() == Sex.MALE) {
			return Optional.of(b);
		}
		return Optional.empty();
	}

	/** Le génome d'un enfant de ces deux parents : croisement, puis ramené dans les bornes de sa race. */
	public static Genome childGenome(Genome a, Genome b, SplittableRandom random) {
		return childGenome(a, b, random, 0);
	}

	/**
	 * Le génome d'un enfant de ces deux parents, de consanguinité {@code inbreeding} : les récessifs ressortent plus
	 * souvent et la mutation est plus forte (si la config le veut).
	 */
	public static Genome childGenome(Genome a, Genome b, SplittableRandom random, double inbreeding) {
		HearthbornConfig config = HearthbornConfig.get();
		double f = config.inbreedingEffects ? Math.clamp(inbreeding, 0.0, 1.0) : 0;
		double sigma = config.mutationSigma * (1 + Math.max(0, config.inbreedingMutationFactor) * f);
		Genome child = Inheritance.cross(a, b, HbGenes.REGISTRY, new Inheritance.Context(random, sigma, f));
		return RaceRules.normalize(child, RaceStore.SERVER, false);
	}

	public static void conceive(MinecraftServer server, HearthbornHuman a, HearthbornHuman b) {
		HearthbornHuman carrier = carrier(a, b).orElseThrow();
		HearthbornHuman other = carrier == a ? b : a;
		double inbreeding = Relations.tree(server).kinship(carrier.asEntity().getUUID(), other.asEntity().getUUID());
		Genome child = childGenome(HbGenes.ensureGenome(carrier), HbGenes.ensureGenome(other),
				new SplittableRandom(ThreadLocalRandom.current().nextLong()), inbreeding);
		Pregnancy pregnancy = new Pregnancy(other.asEntity().getUUID(), other.familyName(), worldDay(server), child, 0);
		carrier.asEntity().setAttached(HbAttachments.PREGNANCY, pregnancy);
		CARRIERS.add(carrier.asEntity());
		Component news = Component.translatable("hearthborn.pregnancy.news", carrier.familyName(), other.familyName())
				.withStyle(ChatFormatting.LIGHT_PURPLE);
		Relations.notify(server, carrier, Component.translatable("hearthborn.pregnancy.start", other.familyName())
				.withStyle(ChatFormatting.LIGHT_PURPLE), news);
		Relations.notify(server, other, Component.translatable("hearthborn.pregnancy.start_partner", carrier.familyName())
				.withStyle(ChatFormatting.LIGHT_PURPLE), news);
		update(server, carrier.asEntity());
	}

	/** Les futures mères chargées et vivantes. */
	private static List<LivingEntity> pregnant(MinecraftServer server) {
		CARRIERS.removeIf(e -> e.isRemoved() || !e.hasAttached(HbAttachments.PREGNANCY));
		return CARRIERS.stream().filter(LivingEntity::isAlive).toList();
	}

	private static void tick(MinecraftServer server) {
		for (LivingEntity entity : pregnant(server)) {
			update(server, entity);
		}
	}

	/** Avance la grossesse de cette entité : nouveaux jours, effets, naissance. */
	public static void update(MinecraftServer server, LivingEntity entity) {
		Pregnancy pregnancy = entity.getAttached(HbAttachments.PREGNANCY);
		if (pregnancy == null) {
			return;
		}
		Optional<HearthbornHuman> human = Humans.of(entity);
		if (human.isEmpty()) {
			return;
		}
		int total = Math.max(1, HearthbornConfig.get().pregnancyDays);
		int day = Math.min(total, pregnancy.day(worldDay(server)));
		PregnancyStatus status = new PregnancyStatus(day, total);
		if (!status.equals(entity.getAttached(HbAttachments.PREGNANCY_DAY))) {
			entity.setAttached(HbAttachments.PREGNANCY_DAY, status);
		}
		// Les matins passés : leurs effets et messages (le dernier seulement s'il y en a eu plusieurs d'un coup).
		if (day > pregnancy.lastDay()) {
			pregnancy = morning(human.get(), day, total, pregnancy.withLastDay(day));
			entity.setAttached(HbAttachments.PREGNANCY, pregnancy);
		}
		boolean sleeping = entity.isSleeping();
		boolean woke = !sleeping && SLEEPING.remove(entity.getUUID());
		if (sleeping) {
			SLEEPING.add(entity.getUUID());
		}
		for (PregnancyDays.Day effects : PregnancyDays.of(day)) {
			for (PregnancyDays.Effect effect : effects.effects()) {
				boolean now = switch (effect.when()) {
					case ALWAYS -> true;
					case SPRINTING -> entity.isSprinting();
					case WAKE -> woke;
					case MORNING -> false;
				};
				if (now) {
					apply(entity, effect);
				}
			}
			effects.particle().ifPresent(particle -> {
				if (entity.getRandom().nextInt(10) == 0 && entity.level() instanceof ServerLevel level
						&& BuiltInRegistries.PARTICLE_TYPE.getValue(particle) instanceof SimpleParticleType type) {
					level.sendParticles(type, entity.getX(), entity.getEyeY() + 0.4, entity.getZ(), 4, 0.3, 0.2, 0.3, 0);
				}
			});
		}
		// Le dernier jour, à l'heure dite : la naissance.
		boolean due = pregnancy.day(worldDay(server)) > total
				|| (day == total && timeOfDay(server) >= HearthbornConfig.get().laborTicks);
		if (due) {
			Births.deliver(server, human.get(), pregnancy);
		}
	}

	private static Pregnancy morning(HearthbornHuman human, int day, int total, Pregnancy pregnancy) {
		LivingEntity entity = human.asEntity();
		for (PregnancyDays.Day effects : PregnancyDays.of(day)) {
			effects.message().ifPresent(key -> human.tell(Component.translatable(key).withStyle(ChatFormatting.LIGHT_PURPLE)));
			for (PregnancyDays.Effect effect : effects.effects()) {
				if (effect.when() == PregnancyDays.When.MORNING) {
					apply(entity, effect);
				}
			}
			// Une envie : un des aliments au hasard (seulement ceux qui existent).
			if (effects.craving().isPresent()) {
				List<net.minecraft.world.item.Item> foods = effects.craving().get().foods().stream()
						.flatMap(id -> BuiltInRegistries.ITEM.getOptional(id).stream()).toList();
				if (!foods.isEmpty()) {
					net.minecraft.world.item.Item food = foods.get(entity.getRandom().nextInt(foods.size()));
					pregnancy = pregnancy.withCraving(Optional.of(BuiltInRegistries.ITEM.getKey(food)));
					human.tell(Component.translatable("hearthborn.pregnancy.craving", new net.minecraft.world.item.ItemStack(food).getHoverName())
							.withStyle(ChatFormatting.LIGHT_PURPLE));
				}
			}
		}
		if (day == total) {
			human.tell(Component.translatable("hearthborn.pregnancy.labor").withStyle(ChatFormatting.LIGHT_PURPLE));
		}
		return pregnancy;
	}

	/** Elle vient de manger {@code stack} : si c'est son envie du jour, la récompense. */
	public static void ate(LivingEntity entity, net.minecraft.world.item.ItemStack stack) {
		Pregnancy pregnancy = entity.getAttached(HbAttachments.PREGNANCY);
		if (pregnancy == null || pregnancy.craving().isEmpty()
				|| !BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(pregnancy.craving().get())) {
			return;
		}
		entity.setAttached(HbAttachments.PREGNANCY, pregnancy.withCraving(Optional.empty()));
		for (PregnancyDays.Day day : PregnancyDays.of(pregnancy.lastDay())) {
			day.craving().ifPresent(craving -> apply(entity, craving.reward()));
		}
		Humans.of(entity).ifPresent(human -> human.tell(Component.translatable("hearthborn.pregnancy.craving_done")
				.withStyle(ChatFormatting.LIGHT_PURPLE)));
	}

	private static void apply(LivingEntity entity, PregnancyDays.Effect effect) {
		BuiltInRegistries.MOB_EFFECT.get(effect.effect()).ifPresentOrElse(
				holder -> entity.addEffect(new MobEffectInstance(holder, effect.duration(), Math.max(0, effect.amplifier()),
						true, false, true)),
				() -> Hearthborn.LOG.warn("Effet de grossesse inconnu : {}", effect.effect()));
	}

	public static void clear() {
		SLEEPING.clear();
		CARRIERS.clear();
	}
}
