package com.ajustor.hearthborn.client.part;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.appearance.HairCut;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * Les coupes en 3D : des plaques et des mèches posées autour de la tête (et, pour les cheveux longs, sur le dos),
 * construites à partir des réglages d'une {@link HairCut}. Texture de mèches grises, teintes par la couleur des
 * cheveux (ou leur teinture). La couche plate de la coupe reste dessous : elle couvre le crâne.
 */
public final class HairModels {
	public static final Identifier TEXTURE = Hearthborn.id("textures/entity/hair_strands.png");
	/** L'écart entre la tête et les cheveux (le calque du chapeau, lui, est à 0,5 : les cheveux le couvrent). */
	private static final float GAP = 0.25f;

	private static final Map<HairCut, BodyPartLibrary.Part> CACHE = new HashMap<>();
	private static final Map<Float, net.minecraft.client.model.geom.ModelPart> LIFTED = new HashMap<>();

	private HairModels() {
	}

	/** La coupe 3D toute faite (mise en cache), à dessiner comme une partie du corps teinte par les cheveux. */
	public static BodyPartLibrary.Part part(HairCut cut) {
		return CACHE.computeIfAbsent(cut, c -> new BodyPartLibrary.Part(build(c).bakeRoot(), TEXTURE, BodyPartLibrary.Tint.HAIR));
	}

	private static float thickness(HairCut cut) {
		return switch (cut.volume()) {
			case 0 -> 0.4f;
			case 1 -> 0.75f;
			default -> 1.25f;
		};
	}

	/**
	 * Le calque du chapeau d'un accessoire (bandeau, fleur, lunettes), posé par-dessus les cheveux : une tête gonflée
	 * jusqu'à leur face extérieure. Rien sans coupe qui couvre la tête.
	 */
	public static java.util.Optional<net.minecraft.client.model.geom.ModelPart> liftedHat(HairCut cut) {
		if (cut.length() == 0 && !cut.crest()) {
			return java.util.Optional.empty();
		}
		float inflate = GAP + thickness(cut) + 0.05f;
		return java.util.Optional.of(LIFTED.computeIfAbsent(inflate, i -> {
			MeshDefinition mesh = new MeshDefinition();
			mesh.getRoot().addOrReplaceChild("head",
					CubeListBuilder.create().texOffs(32, 0).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(i)), PartPose.ZERO);
			return LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("head");
		}));
	}

	static LayerDefinition build(HairCut cut) {
		float t = thickness(cut);
		float in = 4 + GAP; // la face intérieure des plaques
		float out = in + t; // leur face extérieure
		float top = -8 - GAP; // le haut du crâne
		CubeListBuilder head = CubeListBuilder.create();
		CubeListBuilder body = CubeListBuilder.create();
		CubeDeformation none = CubeDeformation.NONE;

		if (cut.crest()) {
			// La crête : une bande dressée du front à la nuque ; les côtés rasés restent ceux de la couche plate.
			head.texOffs(0, 0).addBox(-1.25f, top - 3, -in, 2.5f, 3, 2 * in + 0.5f, none);
		} else if (cut.length() > 0) {
			int length = cut.length();
			// Le dessus.
			head.texOffs(0, 0).addBox(-out, top - t, -out, 2 * out, t, 2 * out, none);
			// Les côtés jusqu'aux oreilles (court), au menton, ou toute la tête ; l'arrière couvre la nuque dès la
			// coupe courte (le skin n'a pas de cheveux dessous : rien ne doit laisser voir le crâne).
			float back = switch (length) {
				case 1 -> 7;
				case 2 -> 7.5f;
				default -> 8 + GAP;
			};
			float sides = length == 1 ? 5 : back;
			float sideFront = length == 1 ? -in : -3;
			head.texOffs(0, 20).addBox(-out, top, in, 2 * out, back + GAP, t, none);
			head.texOffs(20, 20).addBox(-out, top, sideFront, t, sides + GAP, in - sideFront, none);
			head.texOffs(20, 20).mirror().addBox(in, top, sideFront, t, sides + GAP, in - sideFront, none).mirror(false);
			// La frange.
			switch (cut.fringe()) {
				case HairCut.FRINGE_FULL -> head.texOffs(0, 40).addBox(-out, top, -out, 2 * out, 2.5f, t, none);
				case HairCut.FRINGE_SIDE -> {
					head.texOffs(0, 40).addBox(-out, top, -out, 6.5f, 2, t, none);
					head.texOffs(0, 44).addBox(-out, top + 2, -out, 3, 1.5f, t, none);
				}
				default -> head.texOffs(0, 40).addBox(-out, top, -out, 2 * out, 1, t, none);
			}
			// Des mèches qui encadrent le visage, dès le menton.
			if (length >= 2) {
				float lock = length == 2 ? 6.5f : 8 + GAP;
				head.texOffs(40, 40).addBox(-out, top, -out, 1 + GAP + t, lock, t, none);
				head.texOffs(40, 40).mirror().addBox(in - 1, top, -out, 1 + GAP + t, lock, t, none).mirror(false);
			}
			// Sous la tête, sur le dos : aux épaules, ou jusqu'au milieu du dos.
			if (length >= 3 && cut.back() == HairCut.BACK_LOOSE) {
				float fall = length == 3 ? 3 : 9;
				body.texOffs(0, 48).addBox(-out, 0, 2, 2 * out, fall, in + t - 2, none);
			}
		}

		// Une tête rasée n'a rien derrière (sauf sous une crête).
		switch (cut.length() == 0 && !cut.crest() ? HairCut.BACK_LOOSE : cut.back()) {
			case HairCut.BACK_PONYTAIL -> {
				head.texOffs(48, 0).addBox(-1, -6.5f, out, 2, 2, 1.5f, none);
				head.texOffs(48, 4).addBox(-1, -5, out + 0.5f, 2, 8, 1.5f, none);
			}
			case HairCut.BACK_BUN -> head.texOffs(48, 0).addBox(-2, -8, out, 4, 3.5f, 2.5f, none);
			case HairCut.BACK_BRAIDS -> {
				// Deux tresses devant les épaules.
				body.texOffs(56, 0).addBox(-3.75f, -0.5f, -3.5f, 1.5f, 7, 1.5f, none);
				body.texOffs(56, 0).mirror().addBox(2.25f, -0.5f, -3.5f, 1.5f, 7, 1.5f, none).mirror(false);
			}
			default -> {
			}
		}

		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("head", head, PartPose.ZERO);
		mesh.getRoot().addOrReplaceChild("body", body, PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, 64);
	}

	/** Les packs ont changé : on reconstruit. */
	public static void clear() {
		CACHE.clear();
		LIFTED.clear();
	}
}
