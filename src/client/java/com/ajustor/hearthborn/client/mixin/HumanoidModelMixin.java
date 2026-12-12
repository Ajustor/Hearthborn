package com.ajustor.hearthborn.client.mixin;

import com.ajustor.hearthborn.client.render.BodyShape;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Épaules, hanches et corpulence, appliquées après l'animation (la pose est remise à zéro à chaque image). Sur
 * {@code HumanoidModel} et non {@code PlayerModel} : les couches d'armure reçoivent le même état et suivent le
 * corps. Les autres créatures n'ont pas de forme dans leur état : rien ne change pour elles.
 */
@Mixin(HumanoidModel.class)
abstract class HumanoidModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
	private void hearthborn$bodyShape(HumanoidRenderState state, CallbackInfo ci) {
		BodyShape shape = state.getData(BodyShape.KEY);
		if (shape != null) {
			shape.apply((HumanoidModel<?>) (Object) this);
		}
	}
}
