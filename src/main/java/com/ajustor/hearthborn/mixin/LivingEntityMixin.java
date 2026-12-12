package com.ajustor.hearthborn.mixin;

import com.ajustor.hearthborn.social.Pregnancies;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ce qu'on finit de manger : une future mère peut avoir eu envie justement de ça. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@Inject(method = "completeUsingItem", at = @At("HEAD"))
	private void hearthborn$ate(CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (!self.level().isClientSide() && self.isUsingItem() && self.getUseItem().has(DataComponents.FOOD)
				&& self.getUseItem() == self.getItemInHand(self.getUsedItemHand())) {
			Pregnancies.ate(self, self.getUseItem());
		}
	}
}
