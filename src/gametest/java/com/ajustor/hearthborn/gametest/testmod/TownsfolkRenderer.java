package com.ajustor.hearthborn.gametest.testmod;

import com.ajustor.hearthborn.client.api.HearthbornClientApi;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;

/**
 * Le rendu propre du mod (son modèle à lui), avec le skin génétique de Hearthborn posé dessus : comme MineCities garde
 * ses chapeaux et ses gestes.
 */
public class TownsfolkRenderer extends HumanoidMobRenderer<Townsfolk, TownsfolkRenderer.State, HumanoidModel<TownsfolkRenderer.State>> {
	public TownsfolkRenderer(EntityRendererProvider.Context context) {
		super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
	}

	public static class State extends HumanoidRenderState {
		Identifier texture;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(Townsfolk entity, State state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.texture = HearthbornClientApi.skin(entity)
				.orElseGet(() -> DefaultPlayerSkin.get(entity.getUUID()).body().texturePath());
	}

	@Override
	public Identifier getTextureLocation(State state) {
		return state.texture;
	}
}
