package com.ajustor.hearthborn.client.part;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import java.util.List;

/** Les parties du corps d'un humain (oreilles, queue...), chacune accrochée au membre du joueur qu'elle suit. */
public class BodyPartsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	/** Ce qu'il faut pour les dessiner : les parties, et les teintes de la peau et des cheveux (RGB). */
	public record Worn(List<String> parts, int skin, int hair) {
	}

	public static final RenderStateDataKey<Worn> KEY = RenderStateDataKey.create(() -> "hearthborn:body_parts");

	public BodyPartsLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	private ModelPart anchor(String name) {
		PlayerModel model = getParentModel();
		return switch (name) {
			case "head" -> model.head;
			case "body" -> model.body;
			case "right_arm" -> model.rightArm;
			case "left_arm" -> model.leftArm;
			case "right_leg" -> model.rightLeg;
			default -> model.leftLeg;
		};
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot,
			float xRot) {
		Worn worn = state.getData(KEY);
		if (worn == null || worn.parts().isEmpty() || state.isInvisible) {
			return;
		}
		int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
		for (String id : worn.parts()) {
			BodyPartLibrary.get(id).ifPresent(part -> {
				int color = switch (part.tint()) {
					case SKIN -> 0xFF000000 | worn.skin();
					case HAIR -> 0xFF000000 | worn.hair();
					case NONE -> 0xFFFFFFFF;
				};
				for (String anchor : BodyPartLibrary.ANCHORS) {
					if (!part.root().hasChild(anchor)) {
						continue;
					}
					ModelPart limb = anchor(anchor);
					if (!limb.visible) {
						continue;
					}
					poseStack.pushPose();
					limb.translateAndRotate(poseStack);
					collector.submitModelPart(part.root().getChild(anchor), poseStack,
							RenderTypes.entityCutout(part.image()), light, overlay, null, color, state.outlineColor);
					poseStack.popPose();
				}
			});
		}
	}
}
