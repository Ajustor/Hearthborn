package com.ajustor.hearthborn.client.screen;

import com.ajustor.hearthborn.network.FamilyNetwork;
import com.ajustor.hearthborn.social.Births;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Le prénom du bébé : une fois validé, le bébé devient un enfant à côté de soi. */
public class NameBabyScreen extends Screen {
	private static final int W = 200;
	private final boolean offhand;
	private EditBox name;
	private Button done;

	public NameBabyScreen(boolean offhand) {
		super(Component.translatable("screen.hearthborn.name_baby"));
		this.offhand = offhand;
	}

	@Override
	protected void init() {
		int x = width / 2 - W / 2;
		int y = height / 2 - 20;
		String previous = name == null ? "" : name.getValue();
		name = new EditBox(font, x, y, W, 20, Component.translatable("screen.hearthborn.name_baby"));
		name.setMaxLength(Births.MAX_NAME);
		name.setValue(previous);
		name.setResponder(v -> updateDone());
		addRenderableWidget(name);
		setInitialFocus(name);
		done = addRenderableWidget(Button.builder(Component.translatable("hearthborn.name_baby.done"), b -> confirm())
				.bounds(width / 2 + 2, y + 30, W / 2 - 2, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
				.bounds(x, y + 30, W / 2 - 2, 20).build());
		updateDone();
	}

	private void updateDone() {
		done.active = !Births.sanitize(name.getValue()).isEmpty();
	}

	private void confirm() {
		if (done.active) {
			ClientPlayNetworking.send(new FamilyNetwork.NameBaby(offhand, name.getValue()));
			onClose();
		}
	}

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		if (event.isConfirmation() && name.isFocused()) {
			confirm();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		graphics.centeredText(font, title, width / 2, height / 2 - 40, 0xFFFFE0A0);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
