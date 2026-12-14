package com.ajustor.hearthborn.data;

import com.ajustor.hearthborn.api.Appearance;
import com.ajustor.hearthborn.api.Sex;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public final class AppearanceCodecs {
	public static final Codec<Sex> SEX = Codec.STRING.xmap(Sex::byId, Sex::id);

	public static final Codec<Appearance> APPEARANCE = RecordCodecBuilder.create(i -> i.group(
			SEX.optionalFieldOf("sex", Appearance.DEFAULT.sex()).forGetter(Appearance::sex),
			Codec.DOUBLE.optionalFieldOf("shoulders", 0.5).forGetter(Appearance::shoulders),
			Codec.DOUBLE.optionalFieldOf("hips", 0.5).forGetter(Appearance::hips),
			Codec.DOUBLE.optionalFieldOf("chest", 0.5).forGetter(Appearance::chest),
			Codec.STRING.optionalFieldOf("hair", "").forGetter(Appearance::hair),
			Codec.STRING.optionalFieldOf("facial_hair", "").forGetter(Appearance::facialHair),
			Codec.STRING.optionalFieldOf("outfit", "").forGetter(Appearance::outfit),
			Codec.BOOL.optionalFieldOf("mojang_skin", false).forGetter(Appearance::mojangSkin),
			Codec.BOOL.optionalFieldOf("customized", false).forGetter(Appearance::customized),
			Codec.STRING.optionalFieldOf("accessory", "").forGetter(Appearance::accessory),
			Codec.STRING.optionalFieldOf("marks", "").forGetter(Appearance::marks),
			Codec.INT.optionalFieldOf("hair_dye", Appearance.NATURAL).forGetter(Appearance::hairDye),
			Codec.INT.optionalFieldOf("outfit_color", Appearance.NATURAL).forGetter(Appearance::outfitColor)
	).apply(i, Appearance::new));

	private AppearanceCodecs() {
	}
}
