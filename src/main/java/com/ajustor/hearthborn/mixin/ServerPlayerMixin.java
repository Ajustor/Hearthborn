package com.ajustor.hearthborn.mixin;

import com.ajustor.hearthborn.social.SharedRespawn;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Un joueur fixe son point de réapparition (lit, ancre) : son époux ou épouse le partage. */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
	@Inject(method = "setRespawnPosition", at = @At("HEAD"))
	private void hearthborn$respawnSet(ServerPlayer.RespawnConfig config, boolean showMessage, CallbackInfo ci) {
		ServerPlayer self = (ServerPlayer) (Object) this;
		// Le message du jeu accompagne un choix du joueur ; sans lui, c'est un transfert (mort, partage) : on ne relaie pas.
		if (showMessage && config != null && !config.isSamePosition(self.getRespawnConfig())) {
			SharedRespawn.set(self, config);
		}
	}
}
