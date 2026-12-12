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
 * La poitrine, réglable quel que soit le sexe : un petit cube devant le torse, peint avec le devant du torse du
 * skin composé (la tenue suit donc). Son volume suit le réglage ; à zéro, rien n'est dessiné. Masquée sous un
 * plastron.
 */
public class ChestLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Hearthborn.id("chest"), "main");
	private final ModelPart chest;

	public ChestLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityModelSet models) {
		super(parent);
		this.chest = models.bakeLayer(LAYER).getChild("chest");
	}

	public static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		// Face avant en (20, 22) : les lignes 2 à 5 du devant du torse.
		mesh.getRoot().addOrReplaceChild("chest", CubeListBuilder.create().texOffs(18, 20).addBox(-4, 0, -2, 8, 4, 2),
				PartPose.offsetAndRotation(0, 1.6f, -0.4f, -0.3f, 0, 0));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot,
			float xRot) {
		BodyShape shape = state.getData(BodyShape.KEY);
		if (shape == null || shape.chest() < 0.05f || state.isInvisible || !state.chestEquipment.isEmpty()) {
			return;
		}
		poseStack.pushPose();
		getParentModel().body.translateAndRotate(poseStack);
		chest.resetPose();
		// Plus de volume : plus profonde, un peu plus haute et plus inclinée.
		chest.zScale = 0.3f + 1.3f * shape.chest();
		chest.yScale = 0.8f + 0.3f * shape.chest();
		chest.xRot = -0.15f - 0.25f * shape.chest();
		collector.submitModelPart(chest, poseStack, RenderTypes.entityTranslucent(state.skin.body().texturePath()), light,
				LivingEntityRenderer.getOverlayCoords(state, 0), null, -1, state.outlineColor);
		poseStack.popPose();
	}
}
