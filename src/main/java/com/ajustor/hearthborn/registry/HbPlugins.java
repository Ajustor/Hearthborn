package com.ajustor.hearthborn.registry;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.api.EditorConstraint;
import com.ajustor.hearthborn.api.HearthbornApi;
import com.ajustor.hearthborn.api.HearthbornPlugin;
import com.ajustor.hearthborn.api.HearthbornRegistrar;
import com.ajustor.hearthborn.api.race.Race;
import com.ajustor.hearthborn.genetics.Gene;
import com.ajustor.hearthborn.race.RaceStore;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;

/** Appelle l'entrypoint {@code hearthborn} de chaque mod compagnon. Un plugin qui plante n'empêche pas les autres. */
public final class HbPlugins {
	private HbPlugins() {
	}

	public static void load() {
		HearthbornRegistrar registrar = new HearthbornRegistrar() {
			@Override
			public void gene(Gene gene) {
				HbGenes.REGISTRY.register(gene);
			}

			@Override
			public void race(Race race) {
				RaceStore.CODE.put(race.id(), race);
			}

			@Override
			public void hybrid(String raceA, String raceB, String child) {
				RaceStore.HYBRIDS.put(RaceStore.pair(raceA, raceB), child);
			}

			@Override
			public void constraint(EditorConstraint constraint) {
				RaceStore.CONSTRAINTS.add(constraint);
			}

			@Override
			public void human(net.minecraft.world.entity.EntityType<?> type,
					java.util.function.Function<net.minecraft.world.entity.Entity, com.ajustor.hearthborn.api.HearthbornHuman> adapter) {
				com.ajustor.hearthborn.api.Humans.adapt(type, adapter);
			}

			@Override
			public void childSpawner(com.ajustor.hearthborn.api.family.ChildSpawner spawner) {
				com.ajustor.hearthborn.child.Children.SPAWNERS.add(spawner);
			}
		};
		registrar.race(RaceStore.HUMAN);
		for (EntrypointContainer<HearthbornPlugin> container : FabricLoader.getInstance()
				.getEntrypointContainers(HearthbornApi.ENTRYPOINT, HearthbornPlugin.class)) {
			String mod = container.getProvider().getMetadata().getId();
			try {
				container.getEntrypoint().register(registrar);
				Hearthborn.LOG.info("Plugin Hearthborn chargé : {}", mod);
			} catch (RuntimeException | LinkageError e) {
				Hearthborn.LOG.error("Le plugin Hearthborn de {} a échoué", mod, e);
			}
		}
		RaceStore.SERVER.replace(RaceStore.CODE.values());
	}
}
