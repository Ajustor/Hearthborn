package com.ajustor.hearthborn.social;

import com.ajustor.hearthborn.data.GenomeCodecs;
import com.ajustor.hearthborn.genetics.Genome;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;

import java.util.UUID;

/**
 * Une grossesse : l'autre parent, le jour du monde de la conception, le génome de l'enfant (tiré à la conception :
 * il ne change plus d'ici la naissance) et le dernier jour dont les effets du matin ont été appliqués.
 */
public record Pregnancy(UUID otherParent, String otherName, long conceivedDay, Genome child, int lastDay) {
	public static final Codec<Pregnancy> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.fieldOf("other_parent").forGetter(Pregnancy::otherParent),
			Codec.STRING.optionalFieldOf("other_name", "").forGetter(Pregnancy::otherName),
			Codec.LONG.fieldOf("conceived_day").forGetter(Pregnancy::conceivedDay),
			GenomeCodecs.GENOME.fieldOf("child").forGetter(Pregnancy::child),
			Codec.INT.optionalFieldOf("last_day", 0).forGetter(Pregnancy::lastDay)
	).apply(i, Pregnancy::new));

	/** Le jour de grossesse (1 le jour de la conception) au jour du monde {@code worldDay}. */
	public int day(long worldDay) {
		return (int) Math.max(1, worldDay - conceivedDay + 1);
	}

	public Pregnancy withLastDay(int day) {
		return new Pregnancy(otherParent, otherName, conceivedDay, child, day);
	}
}
