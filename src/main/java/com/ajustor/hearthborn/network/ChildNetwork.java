package com.ajustor.hearthborn.network;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.child.HearthbornChild;
import com.ajustor.hearthborn.child.Task;
import com.ajustor.hearthborn.data.FamilyData;
import com.ajustor.hearthborn.family.FamilyTree;
import com.ajustor.hearthborn.family.Person;
import com.ajustor.hearthborn.social.Matchmaking;
import com.ajustor.hearthborn.social.Relations;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.UUID;

/** Le menu d'un enfant : ce que le serveur en montre, et ce que sa famille lui demande. */
public final class ChildNetwork {
	/** La distance jusqu'à laquelle on peut parler à un enfant. */
	public static final double REACH = 10;

	private ChildNetwork() {
	}

	/** Ce que le menu montre d'un enfant. */
	public record ChildView(int entityId, String name, String stage, String task, boolean following, boolean adult,
			String partner, String partnerStage, boolean hasChest, int carried, boolean griefing) {
		static final Codec<ChildView> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("entity").forGetter(ChildView::entityId),
				Codec.STRING.fieldOf("name").forGetter(ChildView::name),
				Codec.STRING.fieldOf("stage").forGetter(ChildView::stage),
				Codec.STRING.fieldOf("task").forGetter(ChildView::task),
				Codec.BOOL.fieldOf("following").forGetter(ChildView::following),
				Codec.BOOL.fieldOf("adult").forGetter(ChildView::adult),
				Codec.STRING.fieldOf("partner").forGetter(ChildView::partner),
				Codec.STRING.fieldOf("partner_stage").forGetter(ChildView::partnerStage),
				Codec.BOOL.fieldOf("has_chest").forGetter(ChildView::hasChest),
				Codec.INT.fieldOf("carried").forGetter(ChildView::carried),
				Codec.BOOL.fieldOf("griefing").forGetter(ChildView::griefing)
		).apply(i, ChildView::new));
	}

	public record OpenChildMenu(ChildView view) implements CustomPacketPayload {
		public static final Type<OpenChildMenu> TYPE = new Type<>(Hearthborn.id("open_child_menu"));
		public static final StreamCodec<FriendlyByteBuf, OpenChildMenu> CODEC = ByteBufCodecs.fromCodec(ChildView.CODEC)
				.map(OpenChildMenu::new, OpenChildMenu::view).cast();

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/**
	 * Une demande à un enfant : {@code follow}, {@code stay}, {@code task:<tâche>}, {@code arrange} (parler en son nom
	 * pour un mariage), {@code give} (rendre ce qu'il porte).
	 */
	public record ChildCommand(int entityId, String action) implements CustomPacketPayload {
		public static final Type<ChildCommand> TYPE = new Type<>(Hearthborn.id("child_command"));
		public static final StreamCodec<FriendlyByteBuf, ChildCommand> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, ChildCommand::entityId, ByteBufCodecs.stringUtf8(32), ChildCommand::action,
				ChildCommand::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(OpenChildMenu.TYPE, OpenChildMenu.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ChildCommand.TYPE, ChildCommand.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ChildCommand.TYPE, (payload, context) ->
				command(context.player(), payload.entityId(), payload.action()));
	}

	public static ChildView view(ServerPlayer player, HearthbornChild child) {
		var server = player.level().getServer();
		FamilyTree tree = Relations.tree(server);
		UUID id = child.getUUID();
		String partner = tree.partner(id).flatMap(tree::get).map(Person::name).orElse("");
		return new ChildView(child.getId(), child.familyName(), child.stage().id(), child.task().id(), child.following(),
				child.adult(), partner, tree.stage(id).id(), FamilyData.get(server).householdChest(id).isPresent(),
				child.carriedCount(), player.level().getGameRules().get(GameRules.MOB_GRIEFING));
	}

	public static void openMenu(ServerPlayer player, HearthbornChild child) {
		ServerPlayNetworking.send(player, new OpenChildMenu(view(player, child)));
	}

	public static void command(ServerPlayer player, int entityId, String action) {
		if (!(player.level().getEntity(entityId) instanceof HearthbornChild child) || !child.isAlive()
				|| child.distanceToSqr(player) > REACH * REACH || !child.isGuardian(player)) {
			return;
		}
		switch (action) {
			case "follow" -> {
				child.follow(player);
				player.sendSystemMessage(Component.translatable("hearthborn.child.follow", child.familyName()));
			}
			case "stay" -> {
				child.stay();
				player.sendSystemMessage(Component.translatable("hearthborn.child.stay", child.familyName()));
			}
			case "arrange" -> {
				if (!child.adult()) {
					return;
				}
				Matchmaking.start(player.level().getServer(), player, child);
				player.sendSystemMessage(Component.translatable("hearthborn.child.arrange", child.familyName())
						.withStyle(ChatFormatting.GOLD));
				// Le menu s'est fermé : le joueur va offrir son bouquet.
				return;
			}
			case "give" -> child.handOver(player);
			default -> {
				if (action.startsWith("task:")) {
					Task task = Task.byId(action.substring(5));
					child.setTask(task);
					player.sendSystemMessage(Component.translatable("hearthborn.child.task." + task.id(), child.familyName()));
				}
			}
		}
		// Le menu montre le nouvel état.
		openMenu(player, child);
	}
}
