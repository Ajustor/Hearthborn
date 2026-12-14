package com.ajustor.hearthborn.client.config;

import com.ajustor.hearthborn.Hearthborn;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Les réglages du client (config/hearthborn-client.json) : la langue du mod. */
public final class ClientConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("hearthborn-client.json");
	private static ClientConfig instance = new ClientConfig();

	/**
	 * La langue du mod : « auto » suit la langue du jeu, « fr » ou « en » l'imposent sans toucher au reste du
	 * jeu.
	 */
	public String language = "auto";

	/** Le plastron d'une future mère s'efface à partir du jour 5 (sinon il reste, par-dessus le ventre). */
	public boolean hidePregnantChestplate = true;

	/** Les coupes de cheveux en 3D (sinon, la seule couche plate, comme un skin). */
	public boolean hair3d = true;

	public static ClientConfig get() {
		return instance;
	}

	public static void load() {
		try {
			if (Files.exists(FILE)) {
				ClientConfig read = GSON.fromJson(Files.readString(FILE), ClientConfig.class);
				if (read != null) {
					instance = read;
				}
			}
		} catch (IOException | RuntimeException e) {
			Hearthborn.LOG.warn("Réglages illisibles ({}), valeurs par défaut", FILE, e);
		}
		save();
	}

	public static void save() {
		try {
			Files.writeString(FILE, GSON.toJson(instance));
		} catch (IOException e) {
			Hearthborn.LOG.warn("Impossible d'écrire {}", FILE, e);
		}
	}
}
