package com.ajustor.hearthborn.network;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.Humans;
import com.ajustor.hearthborn.api.Appearance;
import com.ajustor.hearthborn.appearance.CharacterEdit;
import com.ajustor.hearthborn.body.BodyAttributes;
import com.ajustor.hearthborn.data.AppearanceCodecs;
import com.ajustor.hearthborn.genetics.Genome;
import com.ajustor.hearthborn.registry.HbGenes;
import com.ajustor.hearthborn.race.RaceRules;
import com.ajustor.hearthborn.race.RaceStore;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;

/** Les paquets du mod. Le client propose, le serveur décide. */
public final class HbNetwork {
	private HbNetwork() {
	}

	/**
	 * Le joueur valide l'éditeur : son apparence, et les valeurs des gènes qu'il a réglés. Le serveur n'en garde que
	 * les gènes éditables, bornés, fusionnés sur le génome existant.
	 */
	public record SaveCharacter(Appearance appearance, Map<String, Double> genes, String race) implements CustomPacketPayload {
		public static final Type<SaveCharacter> TYPE = new Type<>(Hearthborn.id("save_character"));
		public static final StreamCodec<FriendlyByteBuf, SaveCharacter> CODEC = StreamCodec.composite(
				ByteBufCodecs.fromCodec(AppearanceCodecs.APPEARANCE), SaveCharacter::appearance,
				ByteBufCodecs.map(HashMap::new, ByteBufCodecs.stringUtf8(128), ByteBufCodecs.DOUBLE, 64),
				SaveCharacter::genes, ByteBufCodecs.stringUtf8(128), SaveCharacter::race, SaveCharacter::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Les races connues du serveur, envoyées au client à sa venue et après chaque /reload. */
	public record SyncRaces(java.util.List<com.ajustor.hearthborn.api.race.Race> races) implements CustomPacketPayload {
		public static final Type<SyncRaces> TYPE = new Type<>(Hearthborn.id("sync_races"));
		public static final StreamCodec<FriendlyByteBuf, SyncRaces> CODEC = StreamCodec.composite(
				ByteBufCodecs.fromCodec(com.ajustor.hearthborn.data.RaceCodecs.RACE.listOf()), SyncRaces::races,
				SyncRaces::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/**
	 * Le serveur demande au client d'ouvrir l'éditeur (première venue, miroir), ou seulement ses cheveux (les ciseaux du
	 * barbier).
	 */
	public record OpenEditor(boolean barber) implements CustomPacketPayload {
		public static final Type<OpenEditor> TYPE = new Type<>(Hearthborn.id("open_editor"));
		public static final StreamCodec<FriendlyByteBuf, OpenEditor> CODEC = StreamCodec.composite(
				ByteBufCodecs.BOOL, OpenEditor::barber, OpenEditor::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(SaveCharacter.TYPE, SaveCharacter.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenEditor.TYPE, OpenEditor.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SyncRaces.TYPE, SyncRaces.CODEC);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.END_DATA_PACK_RELOAD.register(
				(server, resources, success) -> server.getPlayerList().getPlayers().forEach(HbNetwork::syncRaces));
		ServerPlayNetworking.registerGlobalReceiver(SaveCharacter.TYPE,
				(payload, context) -> Humans.of(context.player()).ifPresent(human -> save(human, payload)));
	}

	public static void syncRaces(ServerPlayer player) {
		ServerPlayNetworking.send(player, new SyncRaces(java.util.List.copyOf(RaceStore.SERVER.all())));
	}

	public static void openEditor(ServerPlayer player) {
		ServerPlayNetworking.send(player, new OpenEditor(false));
	}

	/** Chez le barbier : la coupe, ses réglages, la teinture et la pilosité seulement. */
	public static void openBarber(ServerPlayer player) {
		ServerPlayNetworking.send(player, new OpenEditor(true));
	}

	/** Une couche se nomme {@code namespace:nom}, ou reste vide ; tout le reste est effacé. */
	static String layerId(String id) {
		return id.length() <= 96 && net.minecraft.resources.Identifier.tryParse(id) != null && id.contains(":") ? id : "";
	}

	static Appearance sanitize(Appearance a) {
		return new Appearance(a.sex(), a.shoulders(), a.hips(), a.chest(), layerId(a.hair()), layerId(a.facialHair()),
				layerId(a.outfit()), a.mojangSkin(), a.customized(), layerId(a.accessory()), layerId(a.marks()), a.hairDye(),
				a.outfitColor());
	}

	static void save(HearthbornHuman human, SaveCharacter payload) {
		Genome current = HbGenes.ensureGenome(human);
		// Une autre race, si elle est proposée dans l'éditeur : les gènes sont ramenés dans ses bornes.
		String race = payload.race();
		// Une race qu'on ne choisit pas (donnée par un autre mod, ou héritée) ne se quitte pas par l'éditeur.
		boolean locked = RaceRules.race(current, RaceStore.SERVER).map(r -> !r.selectable()).orElse(false);
		if (!locked && !race.equals(RaceRules.raceId(current))
				&& RaceStore.SERVER.get(race).map(com.ajustor.hearthborn.api.race.Race::selectable).orElse(false)) {
			current = RaceRules.normalize(current.with(com.ajustor.hearthborn.api.HearthbornApi.RACE_GENE,
					new com.ajustor.hearthborn.genetics.GeneValue.Category(race)), RaceStore.SERVER, true);
		}
		Genome base = current;
		Map<String, Double> edits = new HashMap<>(payload.genes());
		edits.keySet().removeIf(gene -> !RaceRules.editable(base, gene, RaceStore.SERVER));
		Genome edited = CharacterEdit.apply(base, edits, gene -> {
			var range = RaceRules.bounds(base, gene, RaceStore.SERVER);
			return new double[] {range.min(), range.max()};
		});
		human.setGenome(RaceRules.normalize(edited, RaceStore.SERVER, false));
		human.setAppearance(sanitize(payload.appearance()).withCustomized(true));
		BodyAttributes.apply(human);
		com.ajustor.hearthborn.api.event.HearthbornEvents.LOOK_CHANGED.invoker().onLookChanged(human);
	}
}
