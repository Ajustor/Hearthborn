package com.ajustor.hearthborn.network;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.Humans;
import com.ajustor.hearthborn.appearance.Appearance;
import com.ajustor.hearthborn.appearance.CharacterEdit;
import com.ajustor.hearthborn.body.BodyAttributes;
import com.ajustor.hearthborn.data.AppearanceCodecs;
import com.ajustor.hearthborn.genetics.Genome;
import com.ajustor.hearthborn.registry.HbGenes;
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
	public record SaveCharacter(Appearance appearance, Map<String, Double> genes) implements CustomPacketPayload {
		public static final Type<SaveCharacter> TYPE = new Type<>(Hearthborn.id("save_character"));
		public static final StreamCodec<FriendlyByteBuf, SaveCharacter> CODEC = StreamCodec.composite(
				ByteBufCodecs.fromCodec(AppearanceCodecs.APPEARANCE), SaveCharacter::appearance,
				ByteBufCodecs.map(HashMap::new, ByteBufCodecs.stringUtf8(128), ByteBufCodecs.DOUBLE, 64),
				SaveCharacter::genes, SaveCharacter::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Le serveur demande au client d'ouvrir l'éditeur (première venue, miroir). */
	public record OpenEditor() implements CustomPacketPayload {
		public static final Type<OpenEditor> TYPE = new Type<>(Hearthborn.id("open_editor"));
		public static final StreamCodec<FriendlyByteBuf, OpenEditor> CODEC = StreamCodec.unit(new OpenEditor());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(SaveCharacter.TYPE, SaveCharacter.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenEditor.TYPE, OpenEditor.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(SaveCharacter.TYPE,
				(payload, context) -> Humans.of(context.player()).ifPresent(human -> save(human, payload)));
	}

	public static void openEditor(ServerPlayer player) {
		ServerPlayNetworking.send(player, new OpenEditor());
	}

	/** Une couche se nomme {@code namespace:nom}, ou reste vide ; tout le reste est effacé. */
	static String layerId(String id) {
		return id.length() <= 96 && net.minecraft.resources.Identifier.tryParse(id) != null && id.contains(":") ? id : "";
	}

	static Appearance sanitize(Appearance a) {
		return new Appearance(a.sex(), a.shoulders(), a.hips(), a.chest(), layerId(a.hair()), layerId(a.facialHair()),
				layerId(a.outfit()), a.mojangSkin(), a.customized());
	}

	static void save(HearthbornHuman human, SaveCharacter payload) {
		Genome current = HbGenes.ensureGenome(human);
		human.setGenome(CharacterEdit.apply(current, payload.genes(), CharacterEdit.Bounds.NONE));
		human.setAppearance(sanitize(payload.appearance()).withCustomized(true));
		BodyAttributes.apply(human);
	}
}
