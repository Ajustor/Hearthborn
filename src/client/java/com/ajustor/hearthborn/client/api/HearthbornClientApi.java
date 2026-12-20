package com.ajustor.hearthborn.client.api;

import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.client.render.HumanRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Mob;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;

/** Ce que Hearthborn offre aux mods compagnons côté client. */
public final class HearthbornClientApi {
	private static final List<BooleanSupplier> EDITOR_HOLDS = new CopyOnWriteArrayList<>();

	private HearthbornClientApi() {
	}

	/**
	 * Retient l'éditeur de personnage qui s'ouvre à la première connexion tant que {@code hold} répond vrai : un mod
	 * compagnon fait passer son propre écran d'abord (le choix d'une race, par exemple), et l'éditeur s'ouvre ensuite,
	 * avec ce choix déjà fait.
	 */
	public static void holdEditor(BooleanSupplier hold) {
		EDITOR_HOLDS.add(hold);
	}

	/** Un mod compagnon retient-il l'éditeur d'arrivée ? */
	public static boolean editorHeld() {
		for (BooleanSupplier hold : EDITOR_HOLDS) {
			if (hold.getAsBoolean()) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Le skin composé d'un humain (64×64, format des skins de joueur : peau du génome, visage, coupe, pilosité, tenue,
	 * couches de race), pour le poser sur son propre modèle ; rien si l'entité n'est pas un humain ou garde son skin
	 * Mojang. Les bras fins vont aux corps féminins ({@code appearance().sex()}). Un modèle qui dessine un ventre peut
	 * le prendre en {@code texOffs(18, 24)}, sur le devant du torse, comme Hearthborn.
	 */
	public static java.util.Optional<net.minecraft.resources.Identifier> skin(net.minecraft.world.entity.LivingEntity entity) {
		if (com.ajustor.hearthborn.client.look.HumanLook.of(entity) == null) {
			return java.util.Optional.empty();
		}
		net.minecraft.world.entity.player.PlayerSkin fallback =
				net.minecraft.client.resources.DefaultPlayerSkin.get(entity.getUUID());
		net.minecraft.world.entity.player.PlayerSkin skin = com.ajustor.hearthborn.client.skin.HumanSkins.skin(entity, fallback);
		return skin == fallback ? java.util.Optional.empty() : java.util.Optional.of(skin.body().texturePath());
	}

	/**
	 * Le rendu d'un humain PNJ comme un joueur (skin composé de son génome, couches de Hearthborn), à enregistrer pour
	 * son type d'entité : {@code EntityRendererRegistry.register(TYPE, HearthbornClientApi.humanRenderer())}.
	 */
	public static <T extends Mob & HearthbornHuman> EntityRendererProvider<T> humanRenderer() {
		return HumanRenderer::new;
	}

	/**
	 * Pour le modèle humanoïde d'un PNJ d'un autre mod, posé sur {@link #skin} : la couche de Hearthborn qui dessine sa
	 * coupe en 3D, son accessoire de tête par-dessus et ses parties de race (oreilles, queue...). À ajouter au rendu
	 * ({@code addLayer(HearthbornClientApi.humanLayer(this))}), et à nourrir à chaque image par {@link #extractHuman}.
	 */
	public static <S extends net.minecraft.client.renderer.entity.state.HumanoidRenderState, M extends net.minecraft.client.model.HumanoidModel<S>>
			net.minecraft.client.renderer.entity.layers.RenderLayer<S, M> humanLayer(
					net.minecraft.client.renderer.entity.RenderLayerParent<S, M> parent) {
		return new com.ajustor.hearthborn.client.part.BodyPartsLayer<>(parent);
	}

	/**
	 * Ce que {@link #humanLayer} dessinera de cet humain, depuis {@code extractRenderState}. {@code headCovered} : son
	 * couvre-chef cache les cheveux de la tête (un casque les cache déjà) ; ceux du dos restent. Rien pour une entité
	 * qui n'est pas un humain.
	 */
	public static void extractHuman(net.minecraft.world.entity.LivingEntity entity,
			net.minecraft.client.renderer.entity.state.EntityRenderState state, boolean headCovered) {
		var look = com.ajustor.hearthborn.client.look.HumanLook.of(entity);
		state.setData(com.ajustor.hearthborn.client.part.BodyPartsLayer.KEY,
				look == null ? null : com.ajustor.hearthborn.client.render.HumanRenderData.worn(look, headCovered));
	}

	/**
	 * Le ventre d'une future mère sur le modèle humanoïde d'un PNJ d'un autre mod, qui garde sa propre texture :
	 * {@code addLayer(HearthbornClientApi.bellyLayer(this, this::getTextureLocation, 64, 64))}, nourri à chaque image
	 * par {@link #extractBelly}. Il prend le devant du torse en {@code texOffs(18, 24)}, comme sur un skin de joueur ;
	 * {@code width} et {@code height} : la taille de la texture.
	 */
	public static <S extends net.minecraft.client.renderer.entity.state.HumanoidRenderState, M extends net.minecraft.client.model.HumanoidModel<S>>
			net.minecraft.client.renderer.entity.layers.RenderLayer<S, M> bellyLayer(
					net.minecraft.client.renderer.entity.RenderLayerParent<S, M> parent,
					java.util.function.Function<S, net.minecraft.resources.Identifier> texture, int width, int height) {
		return new com.ajustor.hearthborn.client.render.HumanoidBellyLayer<>(parent, texture, width, height);
	}

	/** Ce que {@link #bellyLayer} dessinera de cette entité, depuis {@code extractRenderState} : rien si elle n'attend pas d'enfant. */
	public static void extractBelly(net.minecraft.world.entity.LivingEntity entity,
			net.minecraft.client.renderer.entity.state.EntityRenderState state) {
		state.setData(com.ajustor.hearthborn.client.render.HumanRenderData.BELLY,
				com.ajustor.hearthborn.client.render.HumanRenderData.belly(entity));
	}
}
