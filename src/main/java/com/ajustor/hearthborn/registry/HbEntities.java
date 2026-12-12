package com.ajustor.hearthborn.registry;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.child.HearthbornChild;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class HbEntities {
	private static final ResourceKey<EntityType<?>> CHILD_KEY = ResourceKey.create(Registries.ENTITY_TYPE, Hearthborn.id("child"));
	public static final EntityType<HearthbornChild> CHILD = Registry.register(BuiltInRegistries.ENTITY_TYPE, CHILD_KEY,
			EntityType.Builder.of(HearthbornChild::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f)
					.clientTrackingRange(10).build(CHILD_KEY));

	private HbEntities() {
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(CHILD, HearthbornChild.createAttributes());
	}
}
