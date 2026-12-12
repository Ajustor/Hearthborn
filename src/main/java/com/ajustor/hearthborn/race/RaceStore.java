package com.ajustor.hearthborn.race;

import com.ajustor.hearthborn.api.EditorConstraint;
import com.ajustor.hearthborn.api.HearthbornApi;
import com.ajustor.hearthborn.api.race.Race;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Les races connues d'un côté. Deux magasins distincts, même quand client et serveur partagent la JVM : le serveur
 * ({@link #SERVER}) a celles du code et des data packs ; le client ({@link #CLIENT}) seulement celles que le serveur
 * lui a envoyées. Le code client ne lit jamais le magasin du serveur.
 */
public final class RaceStore {
	/** L'humain : la race par défaut, de 0,85 à 1,10 de taille. */
	public static final Race HUMAN = Race.of(HearthbornApi.HUMAN).withHeight(0.85, 1.10);

	/** Les races, hybrides et contraintes déclarés en code par les plugins (les deux côtés les déclarent). */
	public static final Map<String, Race> CODE = new LinkedHashMap<>();
	public static final Map<String, String> HYBRIDS = new LinkedHashMap<>();
	public static final List<EditorConstraint> CONSTRAINTS = new CopyOnWriteArrayList<>();

	public static final RaceStore SERVER = new RaceStore();
	public static final RaceStore CLIENT = new RaceStore();

	private volatile Map<String, Race> races = Map.of(HearthbornApi.HUMAN, HUMAN);

	public static String pair(String a, String b) {
		return a.compareTo(b) <= 0 ? a + "|" + b : b + "|" + a;
	}

	public void replace(Collection<Race> all) {
		Map<String, Race> map = new LinkedHashMap<>();
		map.put(HearthbornApi.HUMAN, HUMAN);
		for (Race race : all) {
			map.put(race.id(), race);
		}
		races = Map.copyOf(map);
	}

	public Optional<Race> get(String id) {
		return Optional.ofNullable(races.get(id));
	}

	public Collection<Race> all() {
		return races.values().stream().sorted(java.util.Comparator.comparing(Race::id)).toList();
	}

	public Optional<String> hybrid(String a, String b) {
		return Optional.ofNullable(HYBRIDS.get(pair(a, b)));
	}
}
