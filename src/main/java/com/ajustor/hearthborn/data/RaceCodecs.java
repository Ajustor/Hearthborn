package com.ajustor.hearthborn.data;

import com.ajustor.hearthborn.api.race.Race;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

/**
 * Une race en JSON (data pack) et sur le réseau. Exemple :
 * <pre>{@code
 * {
 *   "bounds": { "hearthborn:melanin": [0.1, 0.3] },
 *   "fixed": { "hearthborn:heterochromia": "aa" },
 *   "skin_palette": ["#E8D0B0", "#A07850"],
 *   "body_parts": ["monmod:cat_ears"],
 *   "layers": [{ "kind": "markings", "id": "monmod:stripes", "tint": "hair" }],
 *   "dominance": 1,
 *   "selectable": true
 * }
 * }</pre>
 * L'identifiant vient du nom du fichier ({@code data/<namespace>/hearthborn/races/<nom>.json}).
 */
public final class RaceCodecs {
	private static final Codec<Race.Range> RANGE = Codec.DOUBLE.listOf().comapFlatMap(list -> list.size() == 2
			? DataResult.success(new Race.Range(list.get(0), list.get(1)))
			: DataResult.error(() -> "Bornes attendues : [min, max]"), r -> List.of(r.min(), r.max()));

	private static final Codec<Integer> COLOR = Codec.STRING.comapFlatMap(s -> {
		try {
			return DataResult.success(Integer.parseInt(s.startsWith("#") ? s.substring(1) : s, 16) & 0xFFFFFF);
		} catch (NumberFormatException e) {
			return DataResult.error(() -> "Couleur invalide : " + s);
		}
	}, c -> String.format("#%06X", c));

	private static final Codec<Race.Layer> LAYER = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("kind").forGetter(Race.Layer::kind),
			Codec.STRING.fieldOf("id").forGetter(Race.Layer::id),
			Codec.STRING.optionalFieldOf("tint", "none").forGetter(Race.Layer::tint)
	).apply(i, Race.Layer::new));

	public static final Codec<Race> RACE = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.optionalFieldOf("id", "").forGetter(Race::id),
			Codec.unboundedMap(Codec.STRING, RANGE).optionalFieldOf("bounds", java.util.Map.of()).forGetter(Race::bounds),
			Codec.unboundedMap(Codec.STRING, GenomeCodecs.VALUE).optionalFieldOf("fixed", java.util.Map.of()).forGetter(Race::fixed),
			COLOR.listOf().optionalFieldOf("skin_palette", List.of()).forGetter(Race::skinPalette),
			Codec.STRING.listOf().optionalFieldOf("body_parts", List.of()).forGetter(Race::bodyParts),
			LAYER.listOf().optionalFieldOf("layers", List.of()).forGetter(Race::layers),
			Codec.INT.optionalFieldOf("dominance", 0).forGetter(Race::dominance),
			Codec.BOOL.optionalFieldOf("selectable", true).forGetter(Race::selectable)
	).apply(i, Race::new));

	private RaceCodecs() {
	}
}
