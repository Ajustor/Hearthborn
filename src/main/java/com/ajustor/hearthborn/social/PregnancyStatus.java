package com.ajustor.hearthborn.social;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Ce que les clients savent d'une grossesse : le jour et la durée totale (le ventre, l'indicateur). */
public record PregnancyStatus(int day, int total) {
	public static final StreamCodec<io.netty.buffer.ByteBuf, PregnancyStatus> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, PregnancyStatus::day, ByteBufCodecs.VAR_INT, PregnancyStatus::total, PregnancyStatus::new);
}
