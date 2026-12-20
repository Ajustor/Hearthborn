package com.ajustor.hearthborn.client.render;

import com.ajustor.hearthborn.Hearthborn;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/**
 * Le ventre d'une future mère : un cube devant le bas du torse, peint avec le devant du torse du skin composé (peau et
 * tenue suivent), qui s'arrondit de jour en jour.
 */
public class BellyLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Hearthborn.id("belly"), "main");
	private final ModelPart belly;

	public BellyLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityModelSet models) {
		super(parent);
		this.belly = models.bakeLayer(LAYER).getChild("belly");
	}

	public static LayerDefinition create() {
		return create(64, 64);
	}

	/** Le même ventre sur une texture de cette taille, dont le torse est placé comme sur un skin de joueur. */
	public static LayerDefinition create(int width, int height) {
		MeshDefinition mesh = new MeshDefinition();
		// Face avant en (19, 25) : le bas du devant du torse (lignes 5 à 10). Le cube part juste derrière le devant du
		// torse et s'étire vers l'avant.
		mesh.getRoot().addOrReplaceChild("belly", CubeListBuilder.create().texOffs(18, 24).addBox(-3.5f, -3, -1, 7, 6, 1),
				PartPose.offset(0, 8.5f, -1.5f));
		return LayerDefinition.create(mesh, width, height);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot,
			float xRot) {
		Float size = state.getData(HumanRenderData.BELLY);
		if (size == null || size <= 0 || state.isInvisible) {
			return;
		}
		poseStack.pushPose();
		getParentModel().body.translateAndRotate(poseStack);
		shape(belly, size);
		collector.submitModelPart(belly, poseStack, RenderTypes.entityTranslucent(state.skin.body().texturePath()), light,
				LivingEntityRenderer.getOverlayCoords(state, 0), null, -1, state.outlineColor);
		poseStack.popPose();
	}

	/** Arrondit le ventre selon sa taille (0 à 1) : jusqu'à 3 pixels devant le torse le dernier jour. */
	static void shape(ModelPart belly, float size) {
		belly.resetPose();
		belly.zScale = 0.5f + 3.0f * size;
		belly.yScale = 0.8f + 0.25f * size;
		belly.xScale = 0.9f + 0.12f * size;
	}
}
