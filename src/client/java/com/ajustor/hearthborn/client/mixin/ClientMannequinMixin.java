package com.ajustor.hearthborn.client.mixin;

import com.ajustor.hearthborn.client.skin.HumanSkins;
import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Le skin d'un mannequin, s'il porte un génome (pour exposer un personnage, et pour les tests). */
@Mixin(ClientMannequin.class)
abstract class ClientMannequinMixin {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void hearthborn$composedSkin(CallbackInfoReturnable<PlayerSkin> cir) {
		cir.setReturnValue(HumanSkins.skin((ClientMannequin) (Object) this, cir.getReturnValue()));
	}
}
