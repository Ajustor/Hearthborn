package com.ajustor.hearthborn.config;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.genetics.BaseGenes;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Les réglages du serveur, dans config/hearthborn.json. Les clés absentes prennent leur valeur par défaut. */
public final class HearthbornConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static HearthbornConfig instance = new HearthbornConfig();

	/** L'écart-type de la mutation des gènes continus à chaque naissance. */
	public double mutationSigma = 0.05;

	/**
	 * Fréquence de l'allèle récessif dans les génomes de départ, par gène mendélien. Le trait se voit chez
	 * environ fréquence² des nouveaux venus : 0,32 → 10 % de gauchers.
	 */
	public Map<String, Double> recessiveFrequencies = defaults();

	/** La durée d'une grossesse, en jours du monde (le compteur avance même quand la future mère est absente). */
	public int pregnancyDays = 9;
	/** L'heure de la naissance, le dernier jour (en ticks après le lever du soleil : 6000 = midi). */
	public int laborTicks = 6000;
	/** La grossesse continue après la mort de la future mère. */
	public boolean keepPregnancyOnDeath = true;
	/** La durée de chaque stade de croissance d'un enfant (bébé, enfant, adolescent), en jours du monde. */
	public double daysPerStage = 4;
	/** Les enfants meurent pour de bon ; sinon ils reviennent chez eux, soignés. */
	public boolean childPermadeath = false;

	private static Map<String, Double> defaults() {
		Map<String, Double> map = new LinkedHashMap<>();
		map.put(BaseGenes.LEFT_HANDED, 0.32);
		map.put(BaseGenes.HETEROCHROMIA, 0.07);
		map.put(BaseGenes.FERTILITY, 0.1);
		return map;
	}

	public static HearthbornConfig get() {
		return instance;
	}

	public double recessiveFrequency(String gene) {
		Double value = recessiveFrequencies.get(gene);
		return value != null ? Math.clamp(value, 0.0, 1.0) : 0.1;
	}

	public static void load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve(Hearthborn.MOD_ID + ".json");
		HearthbornConfig loaded = null;
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				loaded = GSON.fromJson(reader, HearthbornConfig.class);
			} catch (IOException | RuntimeException e) {
				Hearthborn.LOG.error("Config illisible ({}), valeurs par défaut utilisées", path, e);
			}
		}
		instance = loaded != null ? loaded : new HearthbornConfig();
		if (instance.recessiveFrequencies == null) {
			instance.recessiveFrequencies = defaults();
		}
		defaults().forEach(instance.recessiveFrequencies::putIfAbsent);
		try (Writer writer = Files.newBufferedWriter(path)) {
			GSON.toJson(instance, writer);
		} catch (IOException e) {
			Hearthborn.LOG.warn("Impossible d'écrire {}", path, e);
		}
	}
}
