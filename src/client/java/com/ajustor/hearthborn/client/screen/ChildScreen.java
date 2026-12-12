package com.ajustor.hearthborn.client.screen;

import com.ajustor.hearthborn.child.Task;
import com.ajustor.hearthborn.network.ChildNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Le menu d'un enfant, pour sa famille : suivre ou garder la maison, une tâche autour d'elle, rendre ce qu'il porte,
 * et pour un adulte, arranger son mariage.
 */
public class ChildScreen extends Screen {
	private static final int W = 150;
	private ChildNetwork.ChildView view;

	public ChildScreen(ChildNetwork.ChildView view) {
		super(Component.literal(view.name()));
		this.view = view;
	}

	public int entityId() {
		return view.entityId();
	}

	/** Le serveur renvoie l'état après une demande. */
	public void update(ChildNetwork.ChildView view) {
		this.view = view;
		rebuildWidgets();
	}

	private void send(String action) {
		ClientPlayNetworking.send(new ChildNetwork.ChildCommand(view.entityId(), action));
	}

	@Override
	protected void init() {
		int left = width / 2 - W - 2;
		int right = width / 2 + 2;
		int y = 62;
		Button follow = addRenderableWidget(Button.builder(Component.translatable("hearthborn.child.menu.follow"),
				b -> send("follow")).bounds(left, y, W, 20).build());
		follow.active = !view.following();
		Button stay = addRenderableWidget(Button.builder(Component.translatable("hearthborn.child.menu.stay"),
				b -> send("stay")).bounds(right, y, W, 20).build());
		stay.active = view.following();
		y += 30;
		boolean baby = view.stage().equals("baby");
		Task[] tasks = Task.values();
		for (int i = 0; i < tasks.length; i++) {
			Task task = tasks[i];
			Button button = addRenderableWidget(Button.builder(Component.translatable("hearthborn.task." + task.id()),
					b -> send("task:" + task.id())).bounds(i % 2 == 0 ? left : right, y + (i / 2) * 22, W, 20).build());
			button.active = !baby && !(task.id().equals(view.task()) && !view.following());
			if (baby) {
				button.setTooltip(Tooltip.create(Component.translatable("hearthborn.child.menu.too_young")));
			} else if (task.breaksBlocks() && !view.griefing()) {
				button.setTooltip(Tooltip.create(Component.translatable("hearthborn.child.menu.no_griefing")));
			}
		}
		y += (tasks.length + 1) / 2 * 22 + 8;
		Button give = addRenderableWidget(Button.builder(Component.translatable("hearthborn.child.menu.give", view.carried()),
				b -> send("give")).bounds(left, y, W, 20).build());
		give.active = view.carried() > 0;
		Button arrange = addRenderableWidget(Button.builder(Component.translatable("hearthborn.child.menu.arrange"), b -> {
			send("arrange");
			onClose();
		}).bounds(right, y, W, 20).build());
		arrange.active = view.adult() && !view.stage().isEmpty() && !"married".equals(view.partnerStage());
		arrange.setTooltip(Tooltip.create(Component.translatable(view.adult()
				? "hearthborn.child.menu.arrange.tip" : "hearthborn.child.menu.arrange.minor")));
		addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
				.bounds(width / 2 - 75, height - 28, 150, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		graphics.centeredText(font, title, width / 2, 15, 0xFFFFE0A0);
		Component line = Component.translatable("hearthborn.stage." + view.stage()).append(" · ")
				.append(Component.translatable(view.following() ? "hearthborn.child.menu.following"
						: "hearthborn.task.doing." + view.task()));
		graphics.centeredText(font, line.copy().withStyle(ChatFormatting.GRAY), width / 2, 28, 0xFFFFFFFF);
		Component second = view.partner().isEmpty()
				? (view.hasChest() ? Component.translatable("hearthborn.child.menu.chest_ok")
						: Component.translatable("hearthborn.child.menu.no_chest"))
				: Component.translatable("hearthborn.child.menu.partner", view.partner(),
						Component.translatable("hearthborn.family.stage." + view.partnerStage()));
		graphics.centeredText(font, second.copy().withStyle(ChatFormatting.DARK_GRAY), width / 2, 42, 0xFFFFFFFF);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
