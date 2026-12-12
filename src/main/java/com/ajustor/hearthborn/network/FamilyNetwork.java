package com.ajustor.hearthborn.network;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.Humans;
import com.ajustor.hearthborn.api.family.Request;
import com.ajustor.hearthborn.family.FamilyTree;
import com.ajustor.hearthborn.family.Person;
import com.ajustor.hearthborn.registry.HbAttachments;
import com.ajustor.hearthborn.social.Births;
import com.ajustor.hearthborn.social.Pregnancies;
import com.ajustor.hearthborn.social.Relations;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Les paquets de la famille : la vue de l'arbre (livre de famille), la demande d'enfant, le prénom du bébé. */
public final class FamilyNetwork {
	private FamilyNetwork() {
	}

	/** Une personne de la vue : son nom, sa génération par rapport au joueur (-1 parents, 1 enfants...), adoptée ou non. */
	public record Member(String name, int generation, boolean adopted) {
		static final Codec<Member> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.fieldOf("name").forGetter(Member::name),
				Codec.INT.fieldOf("generation").forGetter(Member::generation),
				Codec.BOOL.fieldOf("adopted").forGetter(Member::adopted)
		).apply(i, Member::new));
	}

	/** Ce que le livre de famille montre au joueur. */
	public record FamilyView(String self, String partner, String stage, List<Member> members, int pregnancyDay,
			int partnerPregnancyDay, net.minecraft.network.chat.Component childRefusal, String chest) {
		static final Codec<FamilyView> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.fieldOf("self").forGetter(FamilyView::self),
				Codec.STRING.fieldOf("partner").forGetter(FamilyView::partner),
				Codec.STRING.fieldOf("stage").forGetter(FamilyView::stage),
				Member.CODEC.listOf().fieldOf("members").forGetter(FamilyView::members),
				Codec.INT.fieldOf("pregnancy_day").forGetter(FamilyView::pregnancyDay),
				Codec.INT.fieldOf("partner_pregnancy_day").forGetter(FamilyView::partnerPregnancyDay),
				net.minecraft.network.chat.ComponentSerialization.CODEC.fieldOf("child_refusal").forGetter(FamilyView::childRefusal),
				Codec.STRING.fieldOf("chest").forGetter(FamilyView::chest)
		).apply(i, FamilyView::new));

		/** Le couple peut demander un enfant (le serveur vérifie de nouveau). */
		public boolean canAskChild() {
			return childRefusal.getString().isEmpty();
		}
	}

	public record ShowFamily(FamilyView view) implements CustomPacketPayload {
		public static final Type<ShowFamily> TYPE = new Type<>(Hearthborn.id("show_family"));
		public static final StreamCodec<FriendlyByteBuf, ShowFamily> CODEC = ByteBufCodecs.fromCodec(FamilyView.CODEC)
				.map(ShowFamily::new, ShowFamily::view).cast();

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record AskChild() implements CustomPacketPayload {
		public static final Type<AskChild> TYPE = new Type<>(Hearthborn.id("ask_child"));
		public static final StreamCodec<FriendlyByteBuf, AskChild> CODEC = StreamCodec.unit(new AskChild());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Le serveur demande un prénom pour le bébé tenu dans cette main. */
	public record OpenNaming(boolean offhand) implements CustomPacketPayload {
		public static final Type<OpenNaming> TYPE = new Type<>(Hearthborn.id("open_naming"));
		public static final StreamCodec<FriendlyByteBuf, OpenNaming> CODEC = ByteBufCodecs.BOOL
				.map(OpenNaming::new, OpenNaming::offhand).cast();

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record NameBaby(boolean offhand, String name) implements CustomPacketPayload {
		public static final Type<NameBaby> TYPE = new Type<>(Hearthborn.id("name_baby"));
		public static final StreamCodec<FriendlyByteBuf, NameBaby> CODEC = StreamCodec.composite(
				ByteBufCodecs.BOOL, NameBaby::offhand, ByteBufCodecs.stringUtf8(64), NameBaby::name, NameBaby::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(ShowFamily.TYPE, ShowFamily.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenNaming.TYPE, OpenNaming.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(AskChild.TYPE, AskChild.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(NameBaby.TYPE, NameBaby.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AskChild.TYPE, (payload, context) -> askChild(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(NameBaby.TYPE, (payload, context) ->
				Births.name(context.player(), payload.offhand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND,
						payload.name()));
	}

	private static Optional<HearthbornHuman> partner(ServerPlayer player) {
		return Relations.tree(player.level().getServer()).partner(player.getUUID())
				.flatMap(id -> Relations.find(player.level().getServer(), id));
	}

	public static void askChild(ServerPlayer player) {
		HearthbornHuman self = Humans.of(player).orElseThrow();
		Optional<HearthbornHuman> partner = partner(player);
		if (partner.isEmpty()) {
			self.tell(net.minecraft.network.chat.Component.translatable("hearthborn.family.partner_away")
					.withStyle(net.minecraft.ChatFormatting.RED));
			return;
		}
		Relations.propose(player.level().getServer(), self, partner.get(), Request.CHILD);
	}

	public static FamilyView view(ServerPlayer player) {
		var server = player.level().getServer();
		HearthbornHuman self = Humans.of(player).orElseThrow();
		Relations.enroll(server, self);
		FamilyTree tree = Relations.tree(server);
		UUID id = player.getUUID();
		Optional<UUID> partnerId = tree.partner(id);
		String partnerName = partnerId.flatMap(tree::get).map(Person::name).orElse("");
		List<Member> members = new ArrayList<>();
		for (UUID parent : tree.parents(id)) {
			tree.get(parent).ifPresent(p -> members.add(new Member(p.name(), -1, tree.get(id).map(Person::adopted).orElse(false))));
		}
		List<List<Person>> descendants = tree.descendants(id, 3);
		for (int g = 0; g < descendants.size(); g++) {
			for (Person p : descendants.get(g)) {
				members.add(new Member(p.name(), g + 1, p.adopted()));
			}
		}
		Optional<HearthbornHuman> partner = partner(player);
		net.minecraft.network.chat.Component refusal;
		if (partnerId.isEmpty() || !tree.together(id, partnerId.get())) {
			refusal = net.minecraft.network.chat.Component.translatable("hearthborn.family.refusal.no_couple");
		} else if (partner.isEmpty()) {
			refusal = net.minecraft.network.chat.Component.translatable("hearthborn.family.partner_away");
		} else {
			refusal = Pregnancies.refusal(server, self, partner.get()).orElse(net.minecraft.network.chat.Component.empty());
		}
		String chest = com.ajustor.hearthborn.data.FamilyData.get(server).chest(id)
				.map(pos -> pos.pos().toShortString()).orElse("");
		return new FamilyView(self.familyName(), partnerName, tree.stage(id).id(), members,
				self.pregnancyDay(), partner.map(HearthbornHuman::pregnancyDay).orElse(0), refusal, chest);
	}

	public static void showFamily(ServerPlayer player) {
		ServerPlayNetworking.send(player, new ShowFamily(view(player)));
	}
}
