package com.ajustor.hearthborn.client.render;

import com.ajustor.hearthborn.appearance.Phenotype;
import com.ajustor.hearthborn.client.look.HumanLook;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import org.jspecify.annotations.Nullable;

/**
 * La forme du corps d'un humain au rendu : corpulence (du génome), épaules, hanches et
 * poitrine (de l'apparence ; la poitrine quel que soit le sexe). Appliquée aux pièces du modèle vanilla, après son animation.
 */
public record BodyShape(float width, float shoulders, float hips, float chest) {
	public static final RenderStateDataKey<BodyShape> KEY = RenderStateDataKey.create(() -> "hearthborn:body_shape");

	public static @Nullable BodyShape of(@Nullable HumanLook look) {
		if (look == null || look.appearance().mojangSkin()) {
			return null;
		}
		return new BodyShape((float) look.phenotype().width(), (float) look.appearance().shoulders(),
				(float) look.appearance().hips(), (float) look.appearance().chest());
	}

	public void apply(HumanoidModel<?> model) {
		// Le torse s'élargit avec la corpulence et les épaules (±0,4 px de chaque côté).
		float bodyScale = width + (shoulders - 0.5f) * 0.2f;
		model.body.xScale *= bodyScale;
		model.body.zScale *= width;
		// Les bras suivent le bord du torse : bord intérieur du bras (pivot 5, cube depuis -1, mis à l'échelle)
		// = bord du torse (4 × échelle du torse).
		float armShift = 4 * bodyScale + width - 5;
		model.rightArm.x -= armShift;
		model.leftArm.x += armShift;
		// Les jambes (pivot 1,9, cube de -2 à 2) s'écartent avec la corpulence et les hanches (±0,4 px).
		float hipShift = (width - 1) * 2 + (hips - 0.5f) * 0.8f;
		model.rightLeg.x -= hipShift;
		model.leftLeg.x += hipShift;
		for (var part : new net.minecraft.client.model.geom.ModelPart[] {model.rightArm, model.leftArm, model.rightLeg,
				model.leftLeg}) {
			part.xScale *= width;
			part.zScale *= width;
		}
	}
}
