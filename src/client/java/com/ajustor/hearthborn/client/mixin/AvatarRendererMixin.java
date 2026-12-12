package com.ajustor.hearthborn.client.mixin;

import com.ajustor.hearthborn.client.look.HumanLook;
import com.ajustor.hearthborn.client.render.BodyShape;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Note la forme du corps dans l'état de rendu, pour le modèle et la couche de poitrine. */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("TAIL"))
	private void hearthborn$bodyShape(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
		HumanLook look = HumanLook.of(entity);
		state.setData(BodyShape.KEY, BodyShape.of(look));
		if (look == null) {
			state.setData(com.ajustor.hearthborn.client.part.BodyPartsLayer.KEY, null);
		} else {
			var phenotype = look.phenotype();
			state.setData(com.ajustor.hearthborn.client.part.BodyPartsLayer.KEY,
					new com.ajustor.hearthborn.client.part.BodyPartsLayer.Worn(
							look.race().map(com.ajustor.hearthborn.api.race.Race::bodyParts).orElse(java.util.List.of()),
							phenotype.skin(), phenotype.hair()));
		}
	}
}
