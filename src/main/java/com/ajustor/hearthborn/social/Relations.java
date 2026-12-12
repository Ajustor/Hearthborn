package com.ajustor.hearthborn.social;

import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.Humans;
import com.ajustor.hearthborn.api.family.Consent;
import com.ajustor.hearthborn.api.family.Request;
import com.ajustor.hearthborn.child.HearthbornChild;
import com.ajustor.hearthborn.config.HearthbornConfig;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Les demandes entre humains (se fréquenter, se fiancer, se marier, un enfant), côté serveur. Les règles d'abord (âge,
 * parenté, étapes) ; puis l'autre répond : un PNJ tout de suite ({@link HearthbornHuman#consent}), un joueur par les
 * boutons du chat ({@code /hearthborn answer}). Un PNJ qui « demande » ({@link Consent#ASK}) fait répondre un joueur de
 * sa famille connecté, ou accepte s'il n'y en a pas. Un joueur peut aussi demander au nom de son enfant adulte (un
 * mariage arrangé) : c'est lui qui lit les réponses. Une demande en attente expire au bout de {@link #EXPIRY} ticks.
 */
public final class Relations {
	public static final int EXPIRY = 20 * 120;
	/** Jusqu'où l'on cherche un joueur de la famille pour répondre ou être prévenu (parents, grands-parents...). */
	public static final int FAMILY_GENERATIONS = 3;

	/**
	 * @param by        le joueur qui demande au nom de {@code from} (mariage arrangé), ou rien
	 * @param responder le joueur qui répond pour {@code to}
	 */
	private record Pending(UUID from, @Nullable UUID by, UUID to, UUID responder, Request request, long expires) {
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

	/** La demande qui suit l'étape actuelle d'un couple (ou ouvre une relation). */
	public static Optional<Request> next(Person.Stage stage) {
		return switch (stage) {
			case NONE -> Optional.of(Request.COURT);
			case COURTING -> Optional.of(Request.ENGAGE);
			case ENGAGED -> Optional.of(Request.MARRY);
			case MARRIED -> Optional.empty();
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

	/** Les joueurs connectés de la famille de {@code id} (ascendants, les plus proches d'abord). */
	public static java.util.List<ServerPlayer> familyPlayers(MinecraftServer server, UUID id) {
		java.util.List<ServerPlayer> out = new java.util.ArrayList<>();
		for (UUID ancestor : tree(server).ancestors(id, FAMILY_GENERATIONS)) {
			ServerPlayer player = server.getPlayerList().getPlayer(ancestor);
			if (player != null) {
				out.add(player);
			}
		}
		return out;
	}

	/**
	 * Prévient un humain d'une nouvelle qui le concerne : un joueur lit {@code personal} (à la deuxième personne) ; la
	 * famille connectée d'un enfant de Hearthborn lit {@code news} (à la troisième) ; un autre PNJ en fait ce qu'il veut.
	 */
	public static void notify(MinecraftServer server, HearthbornHuman human, Component personal, Component news) {
		if (human.asEntity() instanceof Player) {
			human.tell(personal);
		} else if (human.asEntity() instanceof HearthbornChild) {
			for (ServerPlayer player : familyPlayers(server, human.asEntity().getUUID())) {
				player.sendSystemMessage(news);
			}
		} else {
			human.tell(personal);
		}
	}

	private static Component name(HearthbornHuman human) {
		return Component.literal(human.familyName());
	}

	/** Pourquoi c'est refusé, ou rien. Vérifie aussi un enfant (couple marié, corps, fertilité, grossesse). */
	public static Optional<Component> refusal(MinecraftServer server, HearthbornHuman from, HearthbornHuman to,
			Request request) {
		enroll(server, from);
		enroll(server, to);
		if (!from.adult() || !to.adult()) {
			return Optional.of(Component.translatable("hearthborn.family.refusal.minor", name(from.adult() ? to : from)));
		}
		UUID a = from.asEntity().getUUID();
		UUID b = to.asEntity().getUUID();
		FamilyTree tree = tree(server);
		if (request == Request.CHILD) {
			// Pas besoin d'être mariés : il suffit d'être en couple.
			if (!tree.together(a, b)) {
				return Optional.of(Component.translatable("hearthborn.family.refusal.not_together", name(to)));
			}
			return Pregnancies.refusal(server, from, to);
		}
		FamilyTree.Refusal refusal = tree.check(a, b, stageOf(request).orElseThrow(), HearthbornConfig.get().maxKinship);
		if (refusal == FamilyTree.Refusal.OK) {
			return Optional.empty();
		}
		return Optional.of(Component.translatable("hearthborn.family.refusal." + refusal.name().toLowerCase(java.util.Locale.ROOT),
				name(to)));
	}

	/** {@code from} demande {@code request} à {@code to}. */
	public static void propose(MinecraftServer server, HearthbornHuman from, HearthbornHuman to, Request request) {
		propose(server, from, null, to, request);
	}

	/**
	 * {@code from} demande {@code request} à {@code to} ; {@code by}, s'il est donné, est le joueur qui demande en son
	 * nom (mariage arrangé) et qui lit les réponses.
	 */
	public static void propose(MinecraftServer server, HearthbornHuman from, @Nullable HearthbornHuman by,
			HearthbornHuman to, Request request) {
		HearthbornHuman voice = by != null ? by : from;
		Optional<Component> refusal = refusal(server, from, to, request);
		if (refusal.isPresent()) {
			voice.tell(refusal.get().copy().withStyle(ChatFormatting.RED));
			return;
		}
		Consent consent = to.consent(request, from);
		switch (consent) {
			case ACCEPT -> accept(server, from, to, request);
			case REFUSE -> voice.tell(Component.translatable("hearthborn.family.refused." + request.id(), name(to))
					.withStyle(ChatFormatting.RED));
			case ASK -> ask(server, from, by, to, request);
		}
	}

	/** Le joueur qui répond pour {@code to} : lui-même, sinon le plus proche de sa famille qui est connecté. */
	private static Optional<ServerPlayer> responder(MinecraftServer server, HearthbornHuman to) {
		if (to.asEntity() instanceof ServerPlayer player) {
			return Optional.of(player);
		}
		return familyPlayers(server, to.asEntity().getUUID()).stream().findFirst();
	}

	private static void ask(MinecraftServer server, HearthbornHuman from, @Nullable HearthbornHuman by,
			HearthbornHuman to, Request request) {
		HearthbornHuman voice = by != null ? by : from;
		Optional<ServerPlayer> responder = responder(server, to);
		// Personne pour répondre, ou celui qui demande répondrait lui-même (il est de la famille des deux) : c'est oui.
		if (responder.isEmpty() || responder.get().getUUID().equals(voice.asEntity().getUUID())) {
			accept(server, from, to, request);
			return;
		}
		int id = nextId++;
		PENDING.put(id, new Pending(from.asEntity().getUUID(), by != null ? by.asEntity().getUUID() : null,
				to.asEntity().getUUID(), responder.get().getUUID(), request, server.overworld().getGameTime() + EXPIRY));
		MutableComponent yes = Component.translatable("hearthborn.family.accept").withStyle(style -> style
				.withColor(ChatFormatting.GREEN).withBold(true)
				.withClickEvent(new ClickEvent.RunCommand("/hearthborn answer " + id + " accept"))
				.withHoverEvent(new HoverEvent.ShowText(Component.translatable("hearthborn.family.accept"))));
		MutableComponent no = Component.translatable("hearthborn.family.refuse").withStyle(style -> style
				.withColor(ChatFormatting.RED).withBold(true)
				.withClickEvent(new ClickEvent.RunCommand("/hearthborn answer " + id + " refuse"))
				.withHoverEvent(new HoverEvent.ShowText(Component.translatable("hearthborn.family.refuse"))));
		Component question = responder.get() == to.asEntity()
				? Component.translatable("hearthborn.family.ask." + request.id(), name(from))
				: Component.translatable("hearthborn.family.ask_for." + request.id(), name(from), name(to));
		responder.get().sendSystemMessage(question.copy().append(" ").append(yes).append(" ").append(no));
		voice.tell(Component.translatable("hearthborn.family.sent", Component.literal(responder.get().getGameProfile().name()))
				.withStyle(ChatFormatting.GRAY));
	}

	/** Réponse d'un joueur à une demande (commande des boutons du chat). */
	public static boolean answer(MinecraftServer server, HearthbornHuman answering, int id, boolean accept) {
		long now = server.overworld().getGameTime();
		PENDING.values().removeIf(p -> p.expires() < now);
		Pending pending = PENDING.get(id);
		if (pending == null || !pending.responder().equals(answering.asEntity().getUUID())) {
			answering.tell(Component.translatable("hearthborn.family.expired").withStyle(ChatFormatting.GRAY));
			return false;
		}
		PENDING.remove(id);
		Optional<HearthbornHuman> from = find(server, pending.from());
		Optional<HearthbornHuman> to = find(server, pending.to());
		if (from.isEmpty() || to.isEmpty()) {
			answering.tell(Component.translatable("hearthborn.family.gone").withStyle(ChatFormatting.GRAY));
			return false;
		}
		HearthbornHuman voice = pending.by() != null ? find(server, pending.by()).orElse(from.get()) : from.get();
		if (!accept) {
			voice.tell(Component.translatable("hearthborn.family.refused." + pending.request().id(), name(to.get()))
					.withStyle(ChatFormatting.RED));
			answering.tell(Component.translatable("hearthborn.family.you_refused", name(from.get())).withStyle(ChatFormatting.GRAY));
			return true;
		}
		// Les règles ont pu changer depuis la demande.
		Optional<Component> refusal = refusal(server, from.get(), to.get(), pending.request());
		if (refusal.isPresent()) {
			answering.tell(refusal.get().copy().withStyle(ChatFormatting.RED));
			return false;
		}
		accept(server, from.get(), to.get(), pending.request());
		if (pending.by() != null && from.get().asEntity() instanceof HearthbornChild && voice != from.get()
				&& !familyPlayers(server, from.get().asEntity().getUUID()).contains(voice.asEntity())) {
			voice.tell(Component.translatable("hearthborn.family.news." + pending.request().id(), name(from.get()), name(to.get()))
					.withStyle(ChatFormatting.GOLD));
		}
		return true;
	}

	/**
	 * Fait avancer le couple d'une étape sans demander (deux PNJ qui se plaisent) : rien si les règles le refusent.
	 * @return l'étape est franchie
	 */
	public static boolean advanceTogether(MinecraftServer server, HearthbornHuman a, HearthbornHuman b, Request request) {
		if (refusal(server, a, b, request).isPresent()) {
			return false;
		}
		accept(server, a, b, request);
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
		Component news = Component.translatable("hearthborn.family.news." + request.id(), name(from), name(to))
				.withStyle(ChatFormatting.GOLD);
		Set<UUID> told = new java.util.HashSet<>();
		for (HearthbornHuman human : java.util.List.of(from, to)) {
			HearthbornHuman other = human == from ? to : from;
			Component personal = Component.translatable("hearthborn.family.accepted." + request.id(), name(other))
					.withStyle(ChatFormatting.GOLD);
			if (human.asEntity() instanceof HearthbornChild) {
				// Chaque joueur de l'une ou l'autre famille ne lit la nouvelle qu'une fois.
				for (ServerPlayer player : familyPlayers(server, human.asEntity().getUUID())) {
					if (told.add(player.getUUID())) {
						player.sendSystemMessage(news);
					}
				}
			} else {
				notify(server, human, personal, news);
			}
		}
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
		Matchmaking.clear();
	}
}
