package com.ajustor.hearthborn.social;

import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.Humans;
import com.ajustor.hearthborn.api.family.Consent;
import com.ajustor.hearthborn.api.family.Request;
import com.ajustor.hearthborn.data.FamilyData;
import com.ajustor.hearthborn.family.FamilyTree;
import com.ajustor.hearthborn.family.Person;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Les demandes entre humains (se fréquenter, se fiancer, se marier, un enfant), côté serveur. Les règles de l'arbre
 * d'abord ; puis l'autre répond : un PNJ tout de suite ({@link HearthbornHuman#consent}), un joueur par les boutons du
 * chat ({@code /hearthborn answer}). Une demande en attente expire au bout de {@link #EXPIRY} ticks.
 */
public final class Relations {
	public static final int EXPIRY = 20 * 120;

	private record Pending(UUID from, UUID to, Request request, long expires) {
	}

	private static final Map<Integer, Pending> PENDING = new LinkedHashMap<>();
	private static int nextId = 1;

	private Relations() {
	}

	/** L'étape du couple que cette demande ouvre (rien pour un enfant). */
	public static Optional<Person.Stage> stageOf(Request request) {
		return switch (request) {
			case COURT -> Optional.of(Person.Stage.COURTING);
			case ENGAGE -> Optional.of(Person.Stage.ENGAGED);
			case MARRY -> Optional.of(Person.Stage.MARRIED);
			case CHILD -> Optional.empty();
		};
	}

	public static Optional<Request> requestOf(Person.Stage stage) {
		return switch (stage) {
			case NONE -> Optional.empty();
			case COURTING -> Optional.of(Request.COURT);
			case ENGAGED -> Optional.of(Request.ENGAGE);
			case MARRIED -> Optional.of(Request.MARRY);
		};
	}

	public static FamilyTree tree(MinecraftServer server) {
		return FamilyData.get(server).tree();
	}

	/** Inscrit l'humain dans l'arbre (ou met son nom à jour). */
	public static void enroll(MinecraftServer server, HearthbornHuman human) {
		FamilyData data = FamilyData.get(server);
		Person before = data.tree().get(human.asEntity().getUUID()).orElse(null);
		Person after = data.tree().ensure(human.asEntity().getUUID(), human.familyName());
		if (!after.equals(before)) {
			data.setDirty();
		}
	}

	/** L'humain de cet UUID, s'il est chargé dans un des mondes. */
	public static Optional<HearthbornHuman> find(MinecraftServer server, UUID id) {
		var player = server.getPlayerList().getPlayer(id);
		if (player != null) {
			return Humans.of(player);
		}
		for (ServerLevel level : server.getAllLevels()) {
			Entity entity = level.getEntity(id);
			if (entity != null) {
				return Humans.of(entity);
			}
		}
		return Optional.empty();
	}

	private static Component name(HearthbornHuman human) {
		return Component.literal(human.familyName());
	}

	/** Pourquoi c'est refusé, ou rien. Vérifie aussi un enfant (couple marié, corps, fertilité, grossesse). */
	public static Optional<Component> refusal(MinecraftServer server, HearthbornHuman from, HearthbornHuman to,
			Request request) {
		enroll(server, from);
		enroll(server, to);
		UUID a = from.asEntity().getUUID();
		UUID b = to.asEntity().getUUID();
		FamilyTree tree = tree(server);
		if (request == Request.CHILD) {
			if (!tree.married(a, b)) {
				return Optional.of(Component.translatable("hearthborn.family.refusal.not_married", name(to)));
			}
			return Pregnancies.refusal(from, to);
		}
		FamilyTree.Refusal refusal = tree.check(a, b, stageOf(request).orElseThrow());
		if (refusal == FamilyTree.Refusal.OK) {
			return Optional.empty();
		}
		return Optional.of(Component.translatable("hearthborn.family.refusal." + refusal.name().toLowerCase(java.util.Locale.ROOT),
				name(to)));
	}

	/** {@code from} demande {@code request} à {@code to}. */
	public static void propose(MinecraftServer server, HearthbornHuman from, HearthbornHuman to, Request request) {
		Optional<Component> refusal = refusal(server, from, to, request);
		if (refusal.isPresent()) {
			from.tell(refusal.get().copy().withStyle(ChatFormatting.RED));
			return;
		}
		Consent consent = to.consent(request, from);
		switch (consent) {
			case ACCEPT -> accept(server, from, to, request);
			case REFUSE -> from.tell(Component.translatable("hearthborn.family.refused." + request.id(), name(to))
					.withStyle(ChatFormatting.RED));
			case ASK -> ask(server, from, to, request);
		}
	}

	private static void ask(MinecraftServer server, HearthbornHuman from, HearthbornHuman to, Request request) {
		int id = nextId++;
		PENDING.put(id, new Pending(from.asEntity().getUUID(), to.asEntity().getUUID(), request,
				server.overworld().getGameTime() + EXPIRY));
		MutableComponent yes = Component.translatable("hearthborn.family.accept").withStyle(style -> style
				.withColor(ChatFormatting.GREEN).withBold(true)
				.withClickEvent(new ClickEvent.RunCommand("/hearthborn answer " + id + " accept"))
				.withHoverEvent(new HoverEvent.ShowText(Component.translatable("hearthborn.family.accept"))));
		MutableComponent no = Component.translatable("hearthborn.family.refuse").withStyle(style -> style
				.withColor(ChatFormatting.RED).withBold(true)
				.withClickEvent(new ClickEvent.RunCommand("/hearthborn answer " + id + " refuse"))
				.withHoverEvent(new HoverEvent.ShowText(Component.translatable("hearthborn.family.refuse"))));
		to.tell(Component.translatable("hearthborn.family.ask." + request.id(), name(from)).append(" ").append(yes)
				.append(" ").append(no));
		from.tell(Component.translatable("hearthborn.family.sent", name(to)).withStyle(ChatFormatting.GRAY));
	}

	/** Réponse d'un joueur à une demande (commande des boutons du chat). */
	public static boolean answer(MinecraftServer server, HearthbornHuman answering, int id, boolean accept) {
		long now = server.overworld().getGameTime();
		PENDING.values().removeIf(p -> p.expires() < now);
		Pending pending = PENDING.get(id);
		if (pending == null || !pending.to().equals(answering.asEntity().getUUID())) {
			answering.tell(Component.translatable("hearthborn.family.expired").withStyle(ChatFormatting.GRAY));
			return false;
		}
		PENDING.remove(id);
		Optional<HearthbornHuman> from = find(server, pending.from());
		if (from.isEmpty()) {
			answering.tell(Component.translatable("hearthborn.family.gone").withStyle(ChatFormatting.GRAY));
			return false;
		}
		if (!accept) {
			from.get().tell(Component.translatable("hearthborn.family.refused." + pending.request().id(), name(answering))
					.withStyle(ChatFormatting.RED));
			answering.tell(Component.translatable("hearthborn.family.you_refused", name(from.get())).withStyle(ChatFormatting.GRAY));
			return true;
		}
		// Les règles ont pu changer depuis la demande.
		Optional<Component> refusal = refusal(server, from.get(), answering, pending.request());
		if (refusal.isPresent()) {
			answering.tell(refusal.get().copy().withStyle(ChatFormatting.RED));
			return false;
		}
		accept(server, from.get(), answering, pending.request());
		return true;
	}

	private static void accept(MinecraftServer server, HearthbornHuman from, HearthbornHuman to, Request request) {
		if (request == Request.CHILD) {
			Pregnancies.conceive(server, from, to);
			return;
		}
		FamilyData data = FamilyData.get(server);
		data.tree().advance(from.asEntity().getUUID(), to.asEntity().getUUID(), stageOf(request).orElseThrow());
		data.setDirty();
		from.tell(Component.translatable("hearthborn.family.accepted." + request.id(), name(to)).withStyle(ChatFormatting.GOLD));
		to.tell(Component.translatable("hearthborn.family.accepted." + request.id(), name(from)).withStyle(ChatFormatting.GOLD));
		com.ajustor.hearthborn.api.event.HearthbornEvents.RELATION_ADVANCED.invoker().onAdvanced(from, to, request);
	}

	/** Divorce (ou fin d'une fréquentation), à l'initiative d'un seul. */
	public static boolean separate(MinecraftServer server, HearthbornHuman human) {
		FamilyData data = FamilyData.get(server);
		Optional<UUID> partner = data.tree().separate(human.asEntity().getUUID());
		if (partner.isEmpty()) {
			human.tell(Component.translatable("hearthborn.family.no_partner").withStyle(ChatFormatting.GRAY));
			return false;
		}
		data.setDirty();
		String partnerName = data.tree().get(partner.get()).map(Person::name).orElse("?");
		human.tell(Component.translatable("hearthborn.family.separated", partnerName).withStyle(ChatFormatting.GRAY));
		find(server, partner.get()).ifPresent(p -> p.tell(Component.translatable("hearthborn.family.separated",
				human.familyName()).withStyle(ChatFormatting.GRAY)));
		return true;
	}

	/** Oublie les demandes en attente (arrêt du serveur). */
	public static void clear() {
		PENDING.clear();
	}

	static Iterator<Pending> pending() {
		return PENDING.values().iterator();
	}
}
