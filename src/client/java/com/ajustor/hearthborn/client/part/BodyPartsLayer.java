package com.ajustor.hearthborn.client.part;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import java.util.List;

/**
 * Les parties du corps d'un humain (oreilles, queue...), chacune accrochée au membre qu'elle suit, et sa coupe en 3D :
 * sur un joueur, ou sur le modèle humanoïde d'un PNJ d'un autre mod.
 */
public class BodyPartsLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
	/**
	 * Ce qu'il faut pour les dessiner : les parties, les teintes de la peau et des cheveux (RGB, la teinture comprise),
	 * et la coupe en 3D ({@code null} sans).
	 */
	public record Worn(List<String> parts, int skin, int hair, com.ajustor.hearthborn.appearance.@org.jspecify.annotations.Nullable HairCut cut,
			String accessory, boolean headCovered) {
	}

	public static final RenderStateDataKey<Worn> KEY = RenderStateDataKey.create(() -> "hearthborn:body_parts");

	public BodyPartsLayer(RenderLayerParent<S, M> parent) {
		super(parent);
	}

	private ModelPart anchor(String name) {
		M model = getParentModel();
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
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot,
			float xRot) {
		Worn worn = state.getData(KEY);
		if (worn == null || state.isInvisible) {
			return;
		}
		int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
		for (String id : worn.parts()) {
			BodyPartLibrary.get(id).ifPresent(part -> draw(poseStack, collector, light, overlay, state, worn, part, false));
		}
		if (worn.cut() != null) {
			// Sous un casque (ou une citrouille, une tête), les cheveux de la tête ne se voient pas ; ceux du dos, si.
			boolean helmet = !state.headEquipment.isEmpty() || worn.headCovered();
			draw(poseStack, collector, light, overlay, state, worn, HairModels.part(worn.cut()), helmet);
			// L'accessoire de la tête passe par-dessus les cheveux.
			if (!helmet && !worn.accessory().isEmpty() && getParentModel().head.visible) {
				HairModels.liftedHat(worn.cut()).ifPresent(hat -> {
					int colon = worn.accessory().indexOf(':');
					var texture = net.minecraft.resources.Identifier.fromNamespaceAndPath(worn.accessory().substring(0, colon),
							"textures/hearthborn/accessory/" + worn.accessory().substring(colon + 1) + ".png");
					poseStack.pushPose();
					getParentModel().head.translateAndRotate(poseStack);
					collector.submitModelPart(hat, poseStack, RenderTypes.entityCutout(texture), light, overlay, null,
							0xFFFFFFFF, state.outlineColor);
					poseStack.popPose();
				});
			}
		}
	}

	private void draw(PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, S state,
			Worn worn, BodyPartLibrary.Part part, boolean skipHead) {
		int color = switch (part.tint()) {
			case SKIN -> 0xFF000000 | worn.skin();
			case HAIR -> 0xFF000000 | worn.hair();
			case NONE -> 0xFFFFFFFF;
		};
		for (String anchor : BodyPartLibrary.ANCHORS) {
			if (!part.root().hasChild(anchor) || (skipHead && anchor.equals("head"))) {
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
	}
}
