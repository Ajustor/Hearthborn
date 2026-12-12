package com.ajustor.hearthborn.client.hud;

import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.Humans;
import com.ajustor.hearthborn.genetics.GeneValue;
import com.ajustor.hearthborn.genetics.Genome;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import java.util.Locale;
import java.util.Map;

/**
 * Debug : le génome tel que le client l'a reçu, celui de l'humain visé ou à défaut le sien. Affiché en haut à
 * droite, bascule avec la touche de debug (J).
 */
public final class GenomeDebugHud {
	private static boolean visible;

	private GenomeDebugHud() {
	}

	public static void toggle() {
		visible = !visible;
	}

	public static void setVisible(boolean value) {
		visible = value;
	}

	/** L'humain dont on montre le génome : celui que vise le joueur, sinon le joueur. */
	public static Entity subject(Minecraft mc) {
		Entity target = mc.crosshairPickEntity;
		return target != null && Humans.of(target).isPresent() ? target : mc.player;
	}

	public static void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (!visible || mc.player == null) {
			return;
		}
		Entity subject = subject(mc);
		Genome genome = Humans.of(subject).map(HearthbornHuman::genome).orElse(null);
		Font font = mc.font;
		int x = graphics.guiWidth() - 4;
		int y = 4;
		y = line(graphics, font, Component.translatable("hud.hearthborn.genome", subject.getDisplayName()), x, y, 0xFFFFD27F);
		if (genome == null) {
			line(graphics, font, Component.translatable("hud.hearthborn.genome.none"), x, y, 0xFFFF7F7F);
			return;
		}
		for (Map.Entry<String, GeneValue> e : genome.values().entrySet()) {
			String value = switch (e.getValue()) {
				case GeneValue.Continuous c -> String.format(Locale.ROOT, "%.3f", c.value());
				case GeneValue.Alleles a -> a.notation();
				case GeneValue.Category c -> c.value();
			};
			y = line(graphics, font, Component.literal(e.getKey() + " = " + value), x, y, 0xFFE0E0E0);
		}
	}

	private static int line(GuiGraphicsExtractor graphics, Font font, Component text, int right, int y, int color) {
		int width = font.width(text);
		graphics.fill(right - width - 2, y - 1, right + 1, y + font.lineHeight, 0x90000000);
		graphics.text(font, text, right - width, y, color, false);
		return y + font.lineHeight + 1;
	}
}
