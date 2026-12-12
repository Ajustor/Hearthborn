package com.ajustor.hearthborn.data;

import com.ajustor.hearthborn.genetics.GeneValue;
import com.ajustor.hearthborn.genetics.Genome;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

/**
 * Le génome en sauvegarde : un objet {@code {"hearthborn:melanin": 0.42, "hearthborn:left_handed": "Aa",
 * "othermod:race": "elf"}}. Une chaîne AA, Aa ou aa est une paire d'allèles, toute autre une catégorie. Le
 * codec ne dépend pas des gènes déclarés : ceux d'un mod retiré sont relus et réécrits tels quels.
 */
public final class GenomeCodecs {
	private static final Codec<GeneValue> TEXT = Codec.STRING.comapFlatMap(s -> {
		if (s.isEmpty()) {
			return DataResult.error(() -> "Valeur de gène vide");
		}
		return DataResult.success(GeneValue.Alleles.isNotation(s) ? GeneValue.Alleles.parse(s) : new GeneValue.Category(s));
	}, v -> switch (v) {
		case GeneValue.Alleles a -> a.notation();
		case GeneValue.Category c -> c.value();
		case GeneValue.Continuous c -> throw new IllegalStateException("Pas une valeur texte : " + c);
	});

	private static final Codec<GeneValue.Continuous> CONTINUOUS =
			Codec.DOUBLE.xmap(GeneValue.Continuous::clamped, GeneValue.Continuous::value);

	public static final Codec<GeneValue> VALUE = Codec.either(CONTINUOUS, TEXT).xmap(
			either -> either.map(c -> (GeneValue) c, t -> t),
			value -> value instanceof GeneValue.Continuous c ? Either.left(c) : Either.right(value));

	public static final Codec<Genome> GENOME =
			Codec.unboundedMap(Codec.STRING, VALUE).xmap(Genome::new, Genome::values);

	private GenomeCodecs() {
	}
}
