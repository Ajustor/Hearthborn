package com.ajustor.hearthborn.race;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.api.race.Race;
import com.ajustor.hearthborn.data.RaceCodecs;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;

import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Les races des data packs : {@code data/<namespace>/hearthborn/races/<nom>.json}. Un fichier invalide est ignoré
 * (avec un avertissement) : il ne bloque pas le monde. Une race de data pack remplace celle du code de même nom.
 */
public final class RaceDataLoader extends SimpleReloadListener<List<Race>> {
	public static final String FOLDER = "hearthborn/races";

	@Override
	protected List<Race> prepare(PreparableReloadListener.SharedState state) {
		List<Race> races = new ArrayList<>();
		for (Map.Entry<Identifier, Resource> e : state.resourceManager()
				.listResources(FOLDER, id -> id.getPath().endsWith(".json")).entrySet()) {
			Identifier file = e.getKey();
			String name = file.getPath().substring(FOLDER.length() + 1, file.getPath().length() - 5);
			String id = file.getNamespace() + ":" + name;
			try (Reader reader = e.getValue().openAsReader()) {
				JsonElement json = JsonParser.parseReader(reader);
				RaceCodecs.RACE.parse(JsonOps.INSTANCE, json)
						.ifSuccess(race -> races.add(race.withId(id)))
						.ifError(error -> Hearthborn.LOG.warn("Race {} ignorée : {}", file, error.message()));
			} catch (Exception ex) {
				Hearthborn.LOG.warn("Race {} illisible, ignorée", file, ex);
			}
		}
		return races;
	}

	@Override
	protected void apply(List<Race> data, PreparableReloadListener.SharedState state) {
		Map<String, Race> merged = new LinkedHashMap<>(RaceStore.CODE);
		for (Race race : data) {
			merged.put(race.id(), race);
		}
		RaceStore.SERVER.replace(merged.values());
		Hearthborn.LOG.info("{} races chargées ({} depuis les data packs)", merged.size(), data.size());
	}
}
