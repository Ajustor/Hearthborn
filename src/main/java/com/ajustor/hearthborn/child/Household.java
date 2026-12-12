package com.ajustor.hearthborn.child;

import com.ajustor.hearthborn.api.family.Request;
import com.ajustor.hearthborn.config.HearthbornConfig;
import com.ajustor.hearthborn.family.FamilyTree;
import com.ajustor.hearthborn.family.Person;
import com.ajustor.hearthborn.registry.HbEntities;
import com.ajustor.hearthborn.social.Pregnancies;
import com.ajustor.hearthborn.social.Relations;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;

/**
 * La vie de couple des enfants devenus adultes, d'eux-mêmes : deux adultes célibataires qui se côtoient se
 * fréquentent ; chaque jour où ils se côtoient encore, ils franchissent une étape (fiançailles, mariage) ; mariés, ils
 * ont parfois un enfant. Les règles sont celles des joueurs (parenté, corps, fertilité, délai entre deux grossesses),
 * plus des limites qui gardent le monde léger (enfants par couple, enfants dans le monde).
 */
public final class Household {
	/** Toutes les combien de ticks un adulte regarde autour de lui (décalé d'un enfant à l'autre). */
	public static final int CHECK_TICKS = 100;

	private Household() {
	}

	static void tick(ServerLevel level, HearthbornChild self) {
		HearthbornConfig config = HearthbornConfig.get();
		if (!config.spontaneousCouples || !self.adult() || !self.isAlive()) {
			return;
		}
		long today = Pregnancies.worldDay(level.getServer());
		if (self.lastStepDay() >= today) {
			return;
		}
		FamilyTree tree = Relations.tree(level.getServer());
		Optional<UUID> partnerId = tree.partner(self.getUUID());
		double radius = Math.max(2, config.courtshipRadius);
		if (partnerId.isEmpty()) {
			// Un ou une célibataire qu'il côtoie, le plus proche d'abord.
			Optional<HearthbornChild> match = level.getEntitiesOfClass(HearthbornChild.class, self.getBoundingBox().inflate(radius),
							other -> other != self && other.adult() && other.isAlive() && tree.partner(other.getUUID()).isEmpty()
									&& other.lastStepDay() < today)
					.stream().sorted(Comparator.comparingDouble(self::distanceToSqr))
					.filter(other -> Relations.refusal(level.getServer(), self, other, Request.COURT).isEmpty())
					.findFirst();
			match.ifPresent(other -> {
				if (Relations.advanceTogether(level.getServer(), self, other, Request.COURT)) {
					self.setLastStepDay(today);
					other.setLastStepDay(today);
				}
			});
			return;
		}
		Entity found = level.getEntity(partnerId.get());
		// Le couple avance quand les deux sont des enfants de Hearthborn (un joueur décide pour lui-même).
		if (!(found instanceof HearthbornChild partner) || self.distanceToSqr(partner) > radius * radius) {
			return;
		}
		// En couple, à n'importe quelle étape : peut-être un enfant aujourd'hui (le mariage n'est pas obligatoire).
		if (wantsChild(level, tree, self, partner, config)
				&& Relations.advanceTogether(level.getServer(), self, partner, Request.CHILD)) {
			self.setLastStepDay(today);
			partner.setLastStepDay(today);
			return;
		}
		// Sinon, le couple avance d'une étape (jusqu'au mariage).
		Optional<Request> next = Relations.next(tree.stage(self.getUUID()));
		if (next.isPresent() && Relations.advanceTogether(level.getServer(), self, partner, next.get())) {
			self.setLastStepDay(today);
			partner.setLastStepDay(today);
		}
	}

	private static boolean wantsChild(ServerLevel level, FamilyTree tree, HearthbornChild self, HearthbornChild partner,
			HearthbornConfig config) {
		long children = tree.children(self.getUUID()).stream().filter(p -> p.parents().contains(partner.getUUID())).count();
		if (children >= config.maxNpcChildrenPerCouple || self.getRandom().nextDouble() >= config.npcChildChancePerDay) {
			return false;
		}
		int population = level.getEntities(HbEntities.CHILD, new AABB(self.blockPosition()).inflate(256), Entity::isAlive).size();
		return population < config.maxNpcPopulation;
	}
}
