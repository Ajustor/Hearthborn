package com.ajustor.hearthborn.social;

import com.ajustor.hearthborn.api.Sex;
import com.ajustor.hearthborn.data.AppearanceCodecs;
import com.ajustor.hearthborn.data.GenomeCodecs;
import com.ajustor.hearthborn.genetics.Genome;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;

/**
 * Le bébé que l'on porte (objet) : son génome, son sexe, ses parents et leurs noms, adopté ou non. Il devient un enfant
 * une fois nommé.
 */
public record BabyData(Genome genome, Sex sex, List<java.util.UUID> parents, List<String> parentNames, boolean adopted) {
	public static final Codec<BabyData> CODEC = RecordCodecBuilder.create(i -> i.group(
			GenomeCodecs.GENOME.fieldOf("genome").forGetter(BabyData::genome),
			AppearanceCodecs.SEX.fieldOf("sex").forGetter(BabyData::sex),
			UUIDUtil.CODEC.listOf().optionalFieldOf("parents", List.of()).forGetter(BabyData::parents),
			Codec.STRING.listOf().optionalFieldOf("parent_names", List.of()).forGetter(BabyData::parentNames),
			Codec.BOOL.optionalFieldOf("adopted", false).forGetter(BabyData::adopted)
	).apply(i, BabyData::new));
	public static final StreamCodec<io.netty.buffer.ByteBuf, BabyData> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);
}
