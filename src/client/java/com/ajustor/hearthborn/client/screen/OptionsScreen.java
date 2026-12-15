package com.ajustor.hearthborn.client.screen;

import com.ajustor.hearthborn.client.config.ClientConfig;
import com.ajustor.hearthborn.client.config.ModLanguage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Les réglages du mod : sa langue, sans toucher au reste du jeu. Ouvert depuis l'éditeur, ou depuis Mod Menu. */
public class OptionsScreen extends Screen {
	private static final int W = 200;
	private final @Nullable Screen parent;

	public OptionsScreen(@Nullable Screen parent) {
		super(Component.translatable("options.hearthborn.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		ClientConfig config = ClientConfig.get();
		int x = width / 2 - W / 2;
		int y = Math.max(32, height / 2 - 30);
		addRenderableWidget(CycleButton.<String>builder(OptionsScreen::languageName, config.language)
				.withValues("auto", "fr", "en")
				.create(x, y, W, 20, Component.translatable("options.hearthborn.language"), (b, value) -> {
					config.language = value;
					ClientConfig.save();
					ModLanguage.apply();
					rebuildWidgets();
				}));
		addRenderableWidget(CycleButton.onOffBuilder(config.hidePregnantChestplate)
				.create(x, y + 24, W, 20, Component.translatable("options.hearthborn.hide_chestplate"), (b, value) -> {
					config.hidePregnantChestplate = value;
					ClientConfig.save();
				}));
		addRenderableWidget(CycleButton.onOffBuilder(config.hair3d)
				.create(x, y + 48, W, 20, Component.translatable("options.hearthborn.hair3d"), (b, value) -> {
					config.hair3d = value;
					ClientConfig.save();
					com.ajustor.hearthborn.client.skin.HumanSkins.clear(); // les cheveux plats vont et viennent
				}));
		addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
				.bounds(width / 2 - 75, Math.min(y + 88, height - 26), 150, 20).build());
	}

	private static Component languageName(String code) {
		return switch (code) {
			case "fr" -> Component.literal("Français");
			case "en" -> Component.literal("English");
			default -> Component.translatable("options.hearthborn.language.auto");
		};
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		graphics.centeredText(font, title, width / 2, 15, 0xFFFFE0A0);
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}
}
