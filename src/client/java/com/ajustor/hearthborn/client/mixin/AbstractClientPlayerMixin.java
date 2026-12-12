package com.ajustor.hearthborn.client.mixin;

import com.ajustor.hearthborn.client.skin.HumanSkins;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Le skin d'un joueur : tout le rendu (corps, bras en première personne, modèle fin ou large) passe par ici. */
@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void hearthborn$composedSkin(CallbackInfoReturnable<PlayerSkin> cir) {
		cir.setReturnValue(HumanSkins.skin((AbstractClientPlayer) (Object) this, cir.getReturnValue()));
	}
}
