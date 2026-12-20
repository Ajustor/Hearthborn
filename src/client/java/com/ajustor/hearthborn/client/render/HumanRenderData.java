package com.ajustor.hearthborn.client.render;

import com.ajustor.hearthborn.client.look.HumanLook;
import com.ajustor.hearthborn.client.part.BodyPartsLayer;
import com.ajustor.hearthborn.registry.HbAttachments;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Ce que les couches de Hearthborn lisent dans l'état de rendu d'un humain (joueur, mannequin, enfant, PNJ d'un mod
 * compagnon) : la forme du corps, les parties du corps de sa race, le ventre d'une future mère.
 */
public final class HumanRenderData {
	/** Le ventre : 0 (rien) à 1 (dernier jour). */
	public static final RenderStateDataKey<Float> BELLY = RenderStateDataKey.create(() -> "hearthborn:belly");
	/** À partir de ce jour, le plastron ne se dessine plus : le ventre passe devant. */
	public static final int HIDE_CHESTPLATE_DAY = 5;

	private HumanRenderData() {
	}

	/** Le ventre au jour {@code day} : rien les deux premiers jours, puis il s'arrondit jusqu'au dernier. */
	public static float belly(int day, int total) {
		if (day <= 2 || total <= 2) {
			return 0;
		}
		return Math.min(1, (day - 2) / (float) (total - 2));
	}

	/**
	 * Ce que {@link BodyPartsLayer} dessine d'un humain : ses parties de race, sa coupe en 3D (sans son skin Mojang, ni
	 * avec l'option à plat) teinte par ses cheveux ou leur teinture, son accessoire de tête. {@code headCovered} : un
	 * couvre-chef cache les cheveux de la tête.
	 */
	public static BodyPartsLayer.Worn worn(HumanLook look, boolean headCovered) {
		var phenotype = look.phenotype();
		var appearance = look.appearance();
		int hair = appearance.hairDye() == com.ajustor.hearthborn.api.Appearance.NATURAL ? phenotype.hair() : appearance.hairDye();
		var cut = appearance.mojangSkin() || !com.ajustor.hearthborn.client.config.ClientConfig.get().hair3d ? null
				: com.ajustor.hearthborn.appearance.HairCut.of(appearance.hair()).orElse(null);
		return new BodyPartsLayer.Worn(look.race().map(com.ajustor.hearthborn.api.race.Race::bodyParts).orElse(List.of()),
				phenotype.skin(), hair, cut, appearance.accessory(), headCovered);
	}

	/** Le ventre de cette entité (0 à 1), ou rien si elle n'attend pas d'enfant ou qu'il ne se voit pas encore. */
	public static Float belly(Entity entity) {
		var status = entity.getAttached(HbAttachments.PREGNANCY_DAY);
		float belly = status == null ? 0 : belly(status.day(), status.total());
		return belly > 0 ? belly : null;
	}

	public static void fill(Entity entity, AvatarRenderState state) {
		HumanLook look = HumanLook.of(entity);
		state.setData(BodyShape.KEY, BodyShape.of(look));
		if (look == null) {
			state.setData(BodyPartsLayer.KEY, null);
			state.setData(BELLY, null);
			return;
		}
		state.setData(BodyPartsLayer.KEY, worn(look, false));
		var status = entity.getAttached(HbAttachments.PREGNANCY_DAY);
		int day = status == null ? 0 : status.day();
		state.setData(BELLY, belly(entity));
		if (day >= HIDE_CHESTPLATE_DAY && com.ajustor.hearthborn.client.config.ClientConfig.get().hidePregnantChestplate) {
			state.chestEquipment = ItemStack.EMPTY;
		}
	}
}
