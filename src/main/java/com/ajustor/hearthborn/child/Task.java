package com.ajustor.hearthborn.child;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;

/** Ce qu'un enfant fait autour de la maison quand il ne suit personne. */
public enum Task {
	/** Rien de particulier : il joue autour de la maison. */
	NONE(Items.AIR, false),
	/** Les cultures mûres : récoltées puis replantées. */
	HARVEST(Items.WOODEN_HOE, true),
	/** Les arbres (pas les rondins d'une maison) : abattus. */
	WOOD(Items.STONE_AXE, true),
	/** Au bord de l'eau : des poissons (la table de pêche du jeu). */
	FISH(Items.FISHING_ROD, false),
	/** Les minerais à découvert : extraits. */
	MINE(Items.STONE_PICKAXE, true),
	/** La maison : un enfant prévient sa famille d'un monstre, un adolescent ou un adulte le combat. */
	GUARD(Items.WOODEN_SWORD, false);

	private final Item tool;
	private final boolean breaksBlocks;

	Task(Item tool, boolean breaksBlocks) {
		this.tool = tool;
		this.breaksBlocks = breaksBlocks;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** L'outil qu'il tient pendant cette tâche (purement visuel : il ne s'use pas). */
	public ItemStack tool() {
		return tool == Items.AIR ? ItemStack.EMPTY : new ItemStack(tool);
	}

	/** Casse des blocs : soumis à la règle de jeu {@code mob_griefing}. */
	public boolean breaksBlocks() {
		return breaksBlocks;
	}

	public static Task byId(String id) {
		for (Task task : values()) {
			if (task.id().equals(id)) {
				return task;
			}
		}
		return NONE;
	}
}
