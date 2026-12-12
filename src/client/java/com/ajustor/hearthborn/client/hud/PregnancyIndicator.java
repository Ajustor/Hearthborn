package com.ajustor.hearthborn.client.hud;

import com.ajustor.hearthborn.registry.HbAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Au-dessus de l'inventaire, discret : le jour de grossesse en cours. */
public final class PregnancyIndicator {
	private PregnancyIndicator() {
	}

	public static Component text(int day, int total) {
		return Component.translatable("hearthborn.pregnancy.indicator", day, total);
	}

	public static void extract(Screen screen, GuiGraphicsExtractor graphics) {
		var player = Minecraft.getInstance().player;
		var status = player == null ? null : player.getAttached(HbAttachments.PREGNANCY_DAY);
		if (status == null || status.day() <= 0) {
			return;
		}
		var font = Minecraft.getInstance().font;
		graphics.text(font, text(status.day(), status.total()), screen.width / 2 - 88, screen.height / 2 - 83 - 11,
				0xFFF0A0E0, true);
	}
}
