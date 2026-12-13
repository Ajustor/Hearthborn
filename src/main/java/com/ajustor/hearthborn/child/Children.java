package com.ajustor.hearthborn.child;

import com.ajustor.hearthborn.api.Appearance;
import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.Sex;
import com.ajustor.hearthborn.api.event.HearthbornEvents;
import com.ajustor.hearthborn.api.family.ChildSpawner;
import com.ajustor.hearthborn.body.BodyAttributes;
import com.ajustor.hearthborn.data.FamilyData;
import com.ajustor.hearthborn.genetics.Genome;
import com.ajustor.hearthborn.registry.HbEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** La venue au monde d'un enfant (naissance ou adoption) : l'entité, son génome, son nom, sa place dans l'arbre. */
public final class Children {
	/** Les spawners des mods compagnons, essayés dans l'ordre avant l'enfant Hearthborn. */
	public static final List<ChildSpawner> SPAWNERS = new ArrayList<>();

	private Children() {
	}

	/** L'apparence d'un nouveau-né : son sexe, la carrure moyenne de ses parents présents, une coupe par défaut. */
	public static Appearance appearance(Sex sex, List<HearthbornHuman> parents) {
		double shoulders = parents.stream().mapToDouble(p -> p.appearance().shoulders()).average().orElse(0.5);
		double hips = parents.stream().mapToDouble(p -> p.appearance().hips()).average().orElse(0.5);
		boolean female = sex == Sex.FEMALE;
		return new Appearance(sex, shoulders, hips, female ? 0.5 : 0.1, female ? "hearthborn:long" : "hearthborn:short",
				"", "hearthborn:tunic", false, true);
	}

	public static Optional<HearthbornHuman> spawn(ServerLevel level, Vec3 pos, List<UUID> parentIds,
			List<HearthbornHuman> present, Genome genome, Sex sex, String name, boolean adopted) {
		HearthbornHuman child = null;
		for (ChildSpawner spawner : SPAWNERS) {
			Optional<HearthbornHuman> made = spawner.spawn(level, pos, present, genome, sex, name);
			if (made.isPresent()) {
				child = made.get();
				break;
			}
		}
		if (child == null) {
			HearthbornChild entity = HbEntities.CHILD.create(level, EntitySpawnReason.BREEDING);
			if (entity == null) {
				return Optional.empty();
			}
			entity.snapTo(pos.x, pos.y, pos.z, level.getRandom().nextFloat() * 360, 0);
			entity.setCustomName(Component.literal(name));
			entity.setGenome(genome);
			entity.setAppearance(appearance(sex, present));
			entity.born(parentIds, level.getOverworldClockTime());
			level.addFreshEntity(entity);
			child = entity;
		} else {
			child.setGenome(genome);
			if (!child.appearance().customized()) {
				child.setAppearance(appearance(sex, present));
			}
			if (child.asEntity().getCustomName() == null) {
				child.asEntity().setCustomName(Component.literal(name));
			}
			BodyAttributes.apply(child);
		}
		FamilyData data = FamilyData.get(level.getServer());
		data.tree().addChild(child.asEntity().getUUID(), name, parentIds, adopted);
		data.setDirty();
		HearthbornEvents.CHILD_BORN.invoker().onChildBorn(child, present, adopted);
		return Optional.of(child);
	}
}
