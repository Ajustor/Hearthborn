package com.ajustor.hearthborn.client.skin;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.appearance.SkinCompositor;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Les couches disponibles, par sorte : tout PNG 64×64 rangé dans {@code textures/hearthborn/<sorte>/} d'un mod ou
 * d'un pack de ressources. Une couche se nomme {@code namespace:nom} (ex. {@code hearthborn:long}).
 */
public final class LayerLibrary {
	public static final String BASE = "base";
	public static final String FACE = "face";
	public static final String HAIR = "hair";
	public static final String FACIAL_HAIR = "facial_hair";
	public static final String OUTFIT = "outfit";
	public static final String ACCESSORY = "accessory";
	public static final String MARKS = "marks";

	private static final Map<Identifier, Optional<int[]>> PIXELS = new HashMap<>();

	private LayerLibrary() {
	}

	/** Les couches d'une sorte, triées par nom. */
	public static List<String> ids(String kind) {
		String folder = "textures/hearthborn/" + kind;
		List<String> ids = new ArrayList<>();
		for (Identifier file : Minecraft.getInstance().getResourceManager()
				.listResources(folder, id -> id.getPath().endsWith(".png")).keySet()) {
			String name = file.getPath().substring(folder.length() + 1, file.getPath().length() - 4);
			if (!name.contains("/")) {
				ids.add(file.getNamespace() + ":" + name);
			}
		}
		ids.sort(null);
		return ids;
	}

	/** Les pixels ARGB d'une couche, ou rien si elle manque ou n'est pas en 64×64. */
	public static Optional<int[]> pixels(String kind, String id) {
		if (id.isEmpty()) {
			return Optional.empty();
		}
		Identifier layer = Identifier.tryParse(id);
		// Les races viennent du serveur : un type ou un nom invalide est ignoré, jamais une exception à chaque image.
		if (layer == null || !kind.matches("[a-z0-9_]{1,32}")) {
			return Optional.empty();
		}
		Identifier file = Identifier.fromNamespaceAndPath(layer.getNamespace(),
				"textures/hearthborn/" + kind + "/" + layer.getPath() + ".png");
		return PIXELS.computeIfAbsent(file, LayerLibrary::load);
	}

	private static Optional<int[]> load(Identifier file) {
		Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(file);
		if (resource.isEmpty()) {
			return Optional.empty();
		}
		try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
			int size = SkinCompositor.SIZE;
			if (image.getWidth() != size || image.getHeight() != size) {
				Hearthborn.LOG.warn("Couche {} ignorée : {}×{} au lieu de 64×64", file, image.getWidth(), image.getHeight());
				return Optional.empty();
			}
			int[] argb = new int[size * size];
			for (int y = 0; y < size; y++) {
				for (int x = 0; x < size; x++) {
					argb[y * size + x] = image.getPixel(x, y);
				}
			}
			return Optional.of(argb);
		} catch (IOException e) {
			Hearthborn.LOG.warn("Couche illisible : {}", file, e);
			return Optional.empty();
		}
	}

	/** Oublie les couches chargées (packs de ressources rechargés). */
	public static void clear() {
		PIXELS.clear();
	}
}
