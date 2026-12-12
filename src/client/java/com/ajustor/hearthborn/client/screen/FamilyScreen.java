package com.ajustor.hearthborn.client.screen;

import com.ajustor.hearthborn.network.FamilyNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;

/**
 * Le livre de famille : parents, couple et où il en est, enfants et petits-enfants, grossesse en cours ; et la
 * demande d'enfant du couple (l'autre la confirme).
 */
public class FamilyScreen extends Screen {
	private FamilyNetwork.FamilyView view;

	public FamilyScreen(FamilyNetwork.FamilyView view) {
		super(Component.translatable("screen.hearthborn.family"));
		this.view = view;
	}

	/** Le serveur a renvoyé la vue (après une demande, par exemple). */
	public void update(FamilyNetwork.FamilyView view) {
		this.view = view;
		rebuildWidgets();
	}

	@Override
	protected void init() {
		Button ask = addRenderableWidget(Button.builder(Component.translatable("hearthborn.family.ask_child"), b -> {
			ClientPlayNetworking.send(new FamilyNetwork.AskChild());
			onClose();
		}).bounds(width / 2 - 154, height - 28, 150, 20).build());
		ask.active = view.canAskChild();
		if (!view.canAskChild()) {
			ask.setTooltip(Tooltip.create(view.childRefusal()));
		}
		addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
				.bounds(width / 2 + 4, height - 28, 150, 20).build());
	}

	private List<Component> lines() {
		List<Component> lines = new ArrayList<>();
		List<String> parents = view.members().stream().filter(m -> m.generation() == -1).map(FamilyNetwork.Member::name).toList();
		lines.add(Component.translatable("hearthborn.family.parents").withStyle(ChatFormatting.GRAY));
		lines.add(parents.isEmpty() ? Component.translatable("hearthborn.family.unknown").withStyle(ChatFormatting.DARK_GRAY)
				: Component.literal(String.join(" & ", parents)));
		lines.add(Component.empty());
		MutableComponent couple = Component.literal(view.self()).withStyle(ChatFormatting.GOLD);
		if (!view.partner().isEmpty()) {
			couple.append(Component.literal(" — ").withStyle(ChatFormatting.GRAY))
					.append(Component.literal(view.partner()).withStyle(ChatFormatting.GOLD))
					.append(Component.literal(" (").withStyle(ChatFormatting.GRAY))
					.append(Component.translatable("hearthborn.family.stage." + view.stage()).withStyle(ChatFormatting.GRAY))
					.append(Component.literal(")").withStyle(ChatFormatting.GRAY));
		}
		lines.add(couple);
		lines.add(view.chest().isEmpty()
				? Component.translatable("hearthborn.family.no_chest").withStyle(ChatFormatting.DARK_GRAY)
				: Component.translatable("hearthborn.family.chest", view.chest()).withStyle(ChatFormatting.GRAY));
		int day = Math.max(view.pregnancyDay(), view.partnerPregnancyDay());
		if (day > 0) {
			lines.add(Component.translatable("hearthborn.family.expecting", day).withStyle(ChatFormatting.LIGHT_PURPLE));
		}
		for (int g = 1; g <= 3; g++) {
			int generation = g;
			List<FamilyNetwork.Member> members = view.members().stream().filter(m -> m.generation() == generation).toList();
			if (members.isEmpty()) {
				break;
			}
			lines.add(Component.empty());
			lines.add(Component.translatable("hearthborn.family.generation." + g).withStyle(ChatFormatting.GRAY));
			MutableComponent names = Component.empty();
			for (int i = 0; i < members.size(); i++) {
				if (i > 0) {
					names.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
				}
				FamilyNetwork.Member m = members.get(i);
				names.append(Component.literal(m.name()));
				if (m.adopted()) {
					names.append(Component.literal(" ").append(Component.translatable("hearthborn.family.adopted"))
							.withStyle(ChatFormatting.DARK_GRAY));
				}
			}
			lines.add(names);
		}
		return lines;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		graphics.centeredText(font, title, width / 2, 15, 0xFFFFE0A0);
		int y = 40;
		for (Component line : lines()) {
			graphics.centeredText(font, line, width / 2, y, 0xFFFFFFFF);
			y += 12;
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
