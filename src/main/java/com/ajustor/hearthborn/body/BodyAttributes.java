package com.ajustor.hearthborn.body;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.appearance.Phenotype;
import com.ajustor.hearthborn.genetics.Genome;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * La taille du corps, tirée du gène de taille : un modificateur de l'attribut d'échelle vanilla. La boîte de
 * collision suit, comme pour toute entité mise à l'échelle.
 */
public final class BodyAttributes {
	private static final Identifier MODIFIER = Hearthborn.id("height");

	private BodyAttributes() {
	}

	public static void apply(HearthbornHuman human) {
		Genome genome = human.genome();
		AttributeInstance scale = human.asEntity().getAttribute(Attributes.SCALE);
		if (scale == null) {
			return;
		}
		double amount = genome == null ? 0 : Phenotype.of(genome).scale() - 1;
		if (amount == 0) {
			scale.removeModifier(MODIFIER);
		} else {
			scale.addOrUpdateTransientModifier(
					new AttributeModifier(MODIFIER, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		}
	}
}
