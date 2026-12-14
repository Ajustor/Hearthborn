package com.ajustor.hearthborn.client.render;

import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.client.part.BodyPartsLayer;
import com.ajustor.hearthborn.client.skin.HumanSkins;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.PlayerModelType;

/**
 * Un humain PNJ dessiné comme un joueur : le skin composé de son génome, le modèle aux bras fins ou larges selon son
 * corps, et les couches de Hearthborn (poitrine, parties du corps, ventre). Pour l'enfant de Hearthborn et pour les PNJ
 * des mods compagnons qui veulent ce rendu.
 */
public class HumanRenderer<T extends Mob & HearthbornHuman> extends MobRenderer<T, AvatarRenderState, PlayerModel> {
	private final PlayerModel wide;
	private final PlayerModel slim;

	public HumanRenderer(EntityRendererProvider.Context context) {
		super(context, new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
		wide = model;
		slim = new PlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
		addLayer(new HumanoidArmorLayer<>(this, ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.getModelSet(),
				part -> new PlayerModel(part, false)), context.getEquipmentRenderer()));
		addLayer(new PlayerItemInHandLayer<>(this));
		addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getPlayerSkinRenderCache()));
		addLayer(new ChestLayer(this, context.getModelSet()));
		addLayer(new BellyLayer(this, context.getModelSet()));
		addLayer(new BodyPartsLayer<>(this));
	}

	@Override
	public AvatarRenderState createRenderState() {
		return new AvatarRenderState();
	}

	@Override
	public void extractRenderState(T entity, AvatarRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		HumanoidMobRenderer.extractHumanoidRenderState(entity, state, partialTicks, itemModelResolver);
		state.skin = HumanSkins.skin(entity, DefaultPlayerSkin.get(entity.getUUID()));
		state.id = entity.getId();
		HumanRenderData.fill(entity, state);
	}

	@Override
	public void submit(AvatarRenderState state, com.mojang.blaze3d.vertex.PoseStack poseStack,
			SubmitNodeCollector collector, CameraRenderState camera) {
		model = state.skin.model() == PlayerModelType.SLIM ? slim : wide;
		super.submit(state, poseStack, collector, camera);
	}

	@Override
	public Identifier getTextureLocation(AvatarRenderState state) {
		return state.skin.body().texturePath();
	}
}
