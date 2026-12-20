package com.ajustor.hearthborn.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import java.util.function.Function;

/**
 * Le ventre de {@link BellyLayer} sur le modèle humanoïde d'un PNJ d'un autre mod, peint avec sa propre texture (le
 * devant de son torse, placé comme sur un skin de joueur).
 */
public class HumanoidBellyLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
	private final ModelPart belly;
	private final Function<S, Identifier> texture;

	public HumanoidBellyLayer(RenderLayerParent<S, M> parent, Function<S, Identifier> texture, int width, int height) {
		super(parent);
		this.texture = texture;
		this.belly = BellyLayer.create(width, height).bakeRoot().getChild("belly");
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
		Float size = state.getData(HumanRenderData.BELLY);
		if (size == null || size <= 0 || state.isInvisible) {
			return;
		}
		poseStack.pushPose();
		getParentModel().body.translateAndRotate(poseStack);
		BellyLayer.shape(belly, size);
		collector.submitModelPart(belly, poseStack, RenderTypes.entityTranslucent(texture.apply(state)), light,
				LivingEntityRenderer.getOverlayCoords(state, 0), null, -1, state.outlineColor);
		poseStack.popPose();
	}
}
