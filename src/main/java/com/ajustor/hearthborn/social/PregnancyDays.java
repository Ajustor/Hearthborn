package com.ajustor.hearthborn.social;

import com.ajustor.hearthborn.Hearthborn;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Les effets de chaque jour de grossesse, en data pack : {@code data/<namespace>/hearthborn/pregnancy/<nom>.json}.
 * <pre>{@code
 * { "day": 3, "message": "hearthborn.pregnancy.day.3",
 *   "effects": [ { "effect": "minecraft:mining_fatigue", "duration": 2400, "amplifier": 0, "when": "morning" } ] }
 * }</pre>
 * {@code when} : {@code morning} (au lever du jour), {@code always} (tout le jour), {@code sprinting} (en courant),
 * {@code wake} (au réveil). Une envie : {@code "craving": { "foods": ["minecraft:apple", ...], "reward": {effet} }}
 * — au matin, un de ces aliments au hasard ; le manger ce jour-là donne l'effet. Plusieurs fichiers pour un même jour s'ajoutent (un mod compagnon peut en ajouter) ; un
 * data pack remplace ou vide celui de Hearthborn en reprenant son chemin. Un fichier invalide est ignoré.
 */
public final class PregnancyDays extends SimpleReloadListener<List<PregnancyDays.Day>> {
	public static final String FOLDER = "hearthborn/pregnancy";

	public enum When {
		MORNING, ALWAYS, SPRINTING, WAKE;

		static final Codec<When> CODEC = Codec.STRING.xmap(s -> valueOf(s.toUpperCase(Locale.ROOT)),
				w -> w.name().toLowerCase(Locale.ROOT));
	}

	public record Effect(Identifier effect, int duration, int amplifier, When when) {
		static final Codec<Effect> CODEC = RecordCodecBuilder.create(i -> i.group(
				Identifier.CODEC.fieldOf("effect").forGetter(Effect::effect),
				Codec.INT.optionalFieldOf("duration", 200).forGetter(Effect::duration),
				Codec.INT.optionalFieldOf("amplifier", 0).forGetter(Effect::amplifier),
				When.CODEC.optionalFieldOf("when", When.MORNING).forGetter(Effect::when)
		).apply(i, Effect::new));
	}

	/** Une envie : un de ces aliments, et ce que donne le manger. */
	public record Craving(List<Identifier> foods, Effect reward) {
		static final Codec<Craving> CODEC = RecordCodecBuilder.create(i -> i.group(
				Identifier.CODEC.listOf().fieldOf("foods").forGetter(Craving::foods),
				Effect.CODEC.fieldOf("reward").forGetter(Craving::reward)
		).apply(i, Craving::new));
	}

	public record Day(int day, Optional<String> message, Optional<Identifier> particle, List<Effect> effects,
			Optional<Craving> craving) {
		static final Codec<Day> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("day").forGetter(Day::day),
				Codec.STRING.optionalFieldOf("message").forGetter(Day::message),
				Identifier.CODEC.optionalFieldOf("particle").forGetter(Day::particle),
				Effect.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(Day::effects),
				Craving.CODEC.optionalFieldOf("craving").forGetter(Day::craving)
		).apply(i, Day::new));
	}

	private static List<Day> days = List.of();

	/** Ce qui arrive ce jour-là (plusieurs fichiers possibles). */
	public static List<Day> of(int day) {
		return days.stream().filter(d -> d.day() == day).toList();
	}

	@Override
	protected List<Day> prepare(PreparableReloadListener.SharedState state) {
		List<Day> found = new ArrayList<>();
		for (Map.Entry<Identifier, Resource> e : state.resourceManager()
				.listResources(FOLDER, id -> id.getPath().endsWith(".json")).entrySet()) {
			try (Reader reader = e.getValue().openAsReader()) {
				Day.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
						.ifSuccess(found::add)
						.ifError(error -> Hearthborn.LOG.warn("Jour de grossesse {} ignoré : {}", e.getKey(), error.message()));
			} catch (Exception ex) {
				Hearthborn.LOG.warn("Jour de grossesse {} illisible, ignoré", e.getKey(), ex);
			}
		}
		return found;
	}

	@Override
	protected void apply(List<Day> data, PreparableReloadListener.SharedState state) {
		days = List.copyOf(data);
	}
}
