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

	/**
	 * Les gènes désactivés (identifiants, ceux de Hearthborn comme ceux des mods compagnons) : les nouveaux venus et
	 * les nouveau-nés reçoivent leur valeur neutre (0,5 pour un gène continu, aucun trait récessif pour un gène
	 * mendélien). Les génomes existants ne changent pas. Exemple : {@code ["hearthborn:fertility"]} pour que plus
	 * personne ne naisse infertile.
	 */
	public java.util.List<String> disabledGenes = new java.util.ArrayList<>();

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
	/** Deux joueurs mariés partagent leur point de réapparition : l'un le fixe (lit, ancre), l'autre le reçoit. */
	public boolean sharedRespawn = true;
	/** Le délai entre une naissance et la grossesse suivante de la même mère, en jours du monde. */
	public int pregnancyCooldownDays = 2;

	/**
	 * La parenté (coefficient de Malécot) à partir de laquelle deux humains ne peuvent plus se fréquenter : 0,0625
	 * (1/16) exclut les cousins germains, 0,125 les autorise, 1 n'exclut plus que la famille proche (parents, enfants,
	 * frères et sœurs, demi-frères et demi-sœurs, toujours exclus).
	 */
	public double maxKinship = 0.0625;
	/** La consanguinité d'un enfant fait ressortir les traits récessifs et augmente la mutation. */
	public boolean inbreedingEffects = true;
	/** La mutation d'un enfant consanguin : écart-type × (1 + facteur × consanguinité). */
	public double inbreedingMutationFactor = 4;

	/** Les adultes PNJ célibataires qui se côtoient se fréquentent, se fiancent puis se marient d'eux-mêmes. */
	public boolean spontaneousCouples = true;
	/** La distance (en blocs) à laquelle deux PNJ se côtoient. */
	public int courtshipRadius = 12;
	/** Chaque jour où un couple marié de PNJ se côtoie, la chance qu'ils attendent un enfant. */
	public double npcChildChancePerDay = 0.35;
	/** Le nombre d'enfants au-delà duquel un couple de PNJ n'en a plus d'eux-mêmes. */
	public int maxNpcChildrenPerCouple = 3;
	/** Au-delà de ce nombre d'enfants de Hearthborn dans un monde, les couples de PNJ n'en ont plus d'eux-mêmes. */
	public int maxNpcPopulation = 48;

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
		if (instance.disabledGenes == null) {
			instance.disabledGenes = new java.util.ArrayList<>();
		}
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
