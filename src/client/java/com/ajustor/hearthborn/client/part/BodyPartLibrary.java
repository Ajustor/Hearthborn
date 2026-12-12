package com.ajustor.hearthborn.client.part;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.client.skin.HumanSkins;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;

import java.io.Reader;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Les parties du corps des packs de ressources : {@code assets/<namespace>/hearthborn/body_parts/<nom>.json}, au même
 * format que les modèles de race de Mushoku (os, pivots, cubes) plus l'image et la teinte :
 * <pre>{@code
 * { "texture": [32, 32], "image": "monmod:textures/entity/cat_ears.png", "tint": "hair",
 *   "bones": [ { "name": "head", "parent": null, "pivot": [0, 0, 0] },
 *              { "name": "ear_left", "parent": "head", "pivot": [2.5, -8, 0], "rotation": [0, 0, 0.2],
 *                "cubes": [ { "uv": [0, 0], "origin": [-1.5, -3, -0.5], "size": [3, 3, 1] } ] } ] }
 * }</pre>
 * Les os sans parent nommés comme un membre du joueur ({@link #ANCHORS}) suivent ce membre. Une partie invalide est
 * ignorée avec un avertissement.
 */
public final class BodyPartLibrary extends SimpleReloadListener<Map<String, JsonObject>> {
	public static final String FOLDER = "hearthborn/body_parts";
	public static final String[] ANCHORS = {"head", "body", "right_arm", "left_arm", "right_leg", "left_leg"};

	public enum Tint {
		SKIN, HAIR, NONE
	}

	public record Part(ModelPart root, Identifier image, Tint tint) {
	}

	private static Map<String, Part> parts = Map.of();

	public static Optional<Part> get(String id) {
		return Optional.ofNullable(parts.get(id));
	}

	@Override
	protected Map<String, JsonObject> prepare(PreparableReloadListener.SharedState state) {
		Map<String, JsonObject> found = new LinkedHashMap<>();
		for (Map.Entry<Identifier, Resource> e : state.resourceManager()
				.listResources(FOLDER, id -> id.getPath().endsWith(".json")).entrySet()) {
			Identifier file = e.getKey();
			String id = file.getNamespace() + ":" + file.getPath().substring(FOLDER.length() + 1, file.getPath().length() - 5);
			try (Reader reader = e.getValue().openAsReader()) {
				found.put(id, JsonParser.parseReader(reader).getAsJsonObject());
			} catch (Exception ex) {
				Hearthborn.LOG.warn("Partie du corps {} illisible, ignorée", file, ex);
			}
		}
		return found;
	}

	@Override
	protected void apply(Map<String, JsonObject> data, PreparableReloadListener.SharedState state) {
		Map<String, Part> baked = new HashMap<>();
		data.forEach((id, json) -> {
			try {
				Identifier image = Identifier.parse(json.get("image").getAsString());
				Tint tint = json.has("tint") ? Tint.valueOf(json.get("tint").getAsString().toUpperCase(java.util.Locale.ROOT)) : Tint.NONE;
				baked.put(id, new Part(create(json).bakeRoot(), image, tint));
			} catch (RuntimeException ex) {
				Hearthborn.LOG.warn("Partie du corps {} invalide, ignorée", id, ex);
			}
		});
		parts = Map.copyOf(baked);
		// Les packs ont changé : les couches de skin aussi, peut-être.
		HumanSkins.clear();
	}

	static LayerDefinition create(JsonObject json) {
		MeshDefinition mesh = new MeshDefinition();
		Map<String, PartDefinition> defs = new HashMap<>();
		for (JsonElement e : json.getAsJsonArray("bones")) {
			JsonObject bone = e.getAsJsonObject();
			String name = bone.get("name").getAsString();
			JsonElement parentName = bone.get("parent");
			PartDefinition parent = parentName == null || parentName.isJsonNull() ? mesh.getRoot()
					: defs.getOrDefault(parentName.getAsString(), mesh.getRoot());
			CubeListBuilder cubes = CubeListBuilder.create();
			if (bone.has("cubes")) {
				for (JsonElement ce : bone.getAsJsonArray("cubes")) {
					JsonObject cube = ce.getAsJsonObject();
					float[] uv = floats(cube, "uv");
					float[] origin = floats(cube, "origin");
					float[] size = floats(cube, "size");
					float inflate = cube.has("inflate") ? cube.get("inflate").getAsFloat() : 0;
					boolean mirror = cube.has("mirror") && cube.get("mirror").getAsBoolean();
					cubes.texOffs((int) uv[0], (int) uv[1]).mirror(mirror)
							.addBox(origin[0], origin[1], origin[2], size[0], size[1], size[2], new CubeDeformation(inflate));
				}
			}
			float[] pivot = bone.has("pivot") ? floats(bone, "pivot") : new float[3];
			float[] rot = bone.has("rotation") ? floats(bone, "rotation") : new float[3];
			defs.put(name, parent.addOrReplaceChild(name, cubes,
					PartPose.offsetAndRotation(pivot[0], pivot[1], pivot[2], rot[0], rot[1], rot[2])));
		}
		JsonArray texture = json.getAsJsonArray("texture");
		return LayerDefinition.create(mesh, texture.get(0).getAsInt(), texture.get(1).getAsInt());
	}

	private static float[] floats(JsonObject json, String key) {
		JsonArray array = json.getAsJsonArray(key);
		float[] out = new float[array.size()];
		for (int i = 0; i < out.length; i++) {
			out[i] = array.get(i).getAsFloat();
		}
		return out;
	}
}
