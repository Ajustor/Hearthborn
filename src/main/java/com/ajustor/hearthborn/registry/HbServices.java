package com.ajustor.hearthborn.registry;

import com.ajustor.hearthborn.api.Appearance;
import com.ajustor.hearthborn.api.HearthbornApi;
import com.ajustor.hearthborn.api.Humans;
import com.ajustor.hearthborn.api.event.HearthbornEvents;
import com.ajustor.hearthborn.api.race.Race;
import com.ajustor.hearthborn.body.BodyAttributes;
import com.ajustor.hearthborn.genetics.GeneValue;
import com.ajustor.hearthborn.genetics.Genome;
import com.ajustor.hearthborn.race.RaceRules;
import com.ajustor.hearthborn.race.RaceStore;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Optional;

/** L'implémentation de l'API : les données vivent dans les attachments de l'entité. */
public final class HbServices implements HearthbornApi.Services {
	@Override
	public @Nullable Genome genome(LivingEntity entity) {
		return entity.getAttached(HbAttachments.GENOME);
	}

	@Override
	public void setGenome(LivingEntity entity, Genome genome) {
		entity.setAttached(HbAttachments.GENOME, genome);
	}

	@Override
	public Appearance appearance(LivingEntity entity) {
		return entity.getAttachedOrElse(HbAttachments.APPEARANCE, Appearance.DEFAULT);
	}

	@Override
	public void setAppearance(LivingEntity entity, Appearance appearance) {
		entity.setAttached(HbAttachments.APPEARANCE, appearance);
	}

	private static RaceStore store(boolean clientSide) {
		return clientSide ? RaceStore.CLIENT : RaceStore.SERVER;
	}

	@Override
	public Collection<Race> races(boolean clientSide) {
		return store(clientSide).all();
	}

	@Override
	public Optional<Race> race(String id, boolean clientSide) {
		return store(clientSide).get(id);
	}

	@Override
	public Optional<Race> raceOf(LivingEntity entity) {
		Genome genome = genome(entity);
		return genome == null ? Optional.empty() : RaceRules.race(genome, store(entity.level().isClientSide()));
	}

	@Override
	public void setRace(LivingEntity entity, String raceId) {
		if (entity.level().isClientSide()) {
			return;
		}
		Humans.of(entity).ifPresent(human -> {
			Genome current = HbGenes.ensureGenome(human);
			// Même race : rien à faire (sinon chaque appel resserrerait encore les gènes dans ses bornes).
			if (raceId.equals(RaceRules.raceId(current))) {
				return;
			}
			Genome genome = current.with(HearthbornApi.RACE_GENE, new GeneValue.Category(raceId));
			human.setGenome(RaceRules.normalize(genome, RaceStore.SERVER, true));
			BodyAttributes.apply(human);
			HearthbornEvents.LOOK_CHANGED.invoker().onLookChanged(human);
		});
	}
}
