package com.ajustor.hearthborn.client.skin;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.api.Appearance;
import com.ajustor.hearthborn.appearance.Phenotype;
import com.ajustor.hearthborn.api.Sex;
import com.ajustor.hearthborn.appearance.SkinCompositor;
import com.ajustor.hearthborn.appearance.SkinCompositor.Layer;
import com.ajustor.hearthborn.appearance.SkinCompositor.Tint;
import com.ajustor.hearthborn.client.look.HumanLook;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Le skin composé d'un humain, à la place de son skin Mojang. Les textures sont mises en cache par ce qui se voit
 * (phénotype et apparence) : deux humains identiques partagent la même.
 */
public final class HumanSkins {
	private static final int CACHE_SIZE = 128;

	/** Ce qui décide du skin. Le génome entier n'y est pas : seul ce qui se voit compte. */
	private record Key(Phenotype phenotype, Sex sex, String hair, String facialHair, String outfit, int outfitColor,
			String accessory, String marks, List<com.ajustor.hearthborn.api.race.Race.Layer> raceLayers) {
		Key {
			// Seules les couleurs et le visage changent la texture.
			phenotype = new Phenotype(phenotype.skin(), phenotype.hair(), phenotype.eyes(), phenotype.otherEye(),
					phenotype.face(), 1, 1, false);
		}
	}

	private static final Map<Key, Identifier> TEXTURES = new LinkedHashMap<>(16, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Key, Identifier> eldest) {
			if (size() > CACHE_SIZE) {
				Minecraft.getInstance().getTextureManager().release(eldest.getValue());
				return true;
			}
			return false;
		}
	};
	private static int next;

	private HumanSkins() {
	}

	/** Le skin à montrer pour cette entité : le skin composé, ou {@code original} si elle n'en a pas. */
	public static PlayerSkin skin(Entity entity, PlayerSkin original) {
		HumanLook look = HumanLook.of(entity);
		if (look == null || look.appearance().mojangSkin()) {
			return original;
		}
		Appearance a = look.appearance();
		Phenotype phenotype = look.phenotype();
		// Des cheveux teints : la teinture remplace la couleur des gènes (sourcils compris), sans s'hériter.
		if (a.hairDye() != Appearance.NATURAL) {
			phenotype = new Phenotype(phenotype.skin(), a.hairDye(), phenotype.eyes(), phenotype.otherEye(), phenotype.face(),
					phenotype.scale(), phenotype.width(), phenotype.leftHanded());
		}
		List<com.ajustor.hearthborn.api.race.Race.Layer> raceLayers =
				look.race().map(com.ajustor.hearthborn.api.race.Race::layers).orElse(List.of());
		Identifier texture = TEXTURES.computeIfAbsent(
				new Key(phenotype, a.sex(), flatHair(a.hair()), a.facialHair(), a.outfit(), a.outfitColor(), a.accessory(), a.marks(),
						raceLayers), HumanSkins::compose);
		ClientAsset.ResourceTexture asset = new ClientAsset.ResourceTexture(texture, texture);
		return new PlayerSkin(asset, original.cape(), original.elytra(),
				a.sex() == Sex.FEMALE ? PlayerModelType.SLIM : PlayerModelType.WIDE, original.secure());
	}

	/**
	 * Les cheveux peints sur le skin. Avec les coupes en 3D, ils sont dans le modèle et le skin n'en a pas : seul un
	 * crâne rasé (ou les côtés d'une crête) garde son ombre de cheveux. Sans elles, ou pour une couche d'un autre mod,
	 * la couche plate.
	 */
	private static String flatHair(String hair) {
		var cut = com.ajustor.hearthborn.appearance.HairCut.of(hair);
		if (cut.isEmpty() || !com.ajustor.hearthborn.client.config.ClientConfig.get().hair3d) {
			return com.ajustor.hearthborn.appearance.HairCut.flatLayer(hair);
		}
		return cut.get().length() == 0 || cut.get().crest() ? "hearthborn:buzz" : "";
	}

	private static Identifier compose(Key key) {
		List<Layer> layers = new ArrayList<>();
		add(layers, LayerLibrary.BASE, "hearthborn:skin", Tint.SKIN);
		for (var layer : key.raceLayers()) {
			add(layers, layer.kind(), layer.id(), switch (layer.tint()) {
				case "skin" -> Tint.SKIN;
				case "hair" -> Tint.HAIR;
				default -> Tint.NONE;
			});
		}
		add(layers, LayerLibrary.FACE, "hearthborn:face_" + key.phenotype().face(), Tint.FACE);
		add(layers, LayerLibrary.MARKS, key.marks(), Tint.NONE);
		LayerLibrary.pixels(LayerLibrary.OUTFIT, key.outfit()).ifPresent(p -> layers.add(new Layer(
				key.outfitColor() == Appearance.NATURAL ? p : SkinCompositor.recolor(p, key.outfitColor()), Tint.NONE)));
		add(layers, LayerLibrary.FACIAL_HAIR, key.facialHair(), Tint.HAIR);
		add(layers, LayerLibrary.HAIR, key.hair(), Tint.HAIR);
		add(layers, LayerLibrary.ACCESSORY, key.accessory(), Tint.NONE);
		int[] argb = SkinCompositor.compose(layers, key.phenotype(), key.sex() == Sex.FEMALE);

		int size = SkinCompositor.SIZE;
		NativeImage image = new NativeImage(size, size, true);
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				image.setPixel(x, y, argb[y * size + x]);
			}
		}
		Identifier id = Hearthborn.id("composed/skin_" + next++);
		Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
		return id;
	}

	private static void add(List<Layer> layers, String kind, String id, Tint tint) {
		Optional<int[]> pixels = LayerLibrary.pixels(kind, id);
		pixels.ifPresent(p -> layers.add(new Layer(p, tint)));
	}

	/** Libère toutes les textures composées (déconnexion, packs rechargés). */
	public static void clear() {
		for (Identifier id : TEXTURES.values()) {
			Minecraft.getInstance().getTextureManager().release(id);
		}
		TEXTURES.clear();
		LayerLibrary.clear();
	}
}
