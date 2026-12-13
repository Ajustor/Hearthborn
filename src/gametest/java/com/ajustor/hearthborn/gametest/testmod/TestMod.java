package com.ajustor.hearthborn.gametest.testmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Le mod compagnon de test : son humain PNJ. */
public class TestMod implements ModInitializer {
	private static final ResourceKey<EntityType<?>> SUITOR_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
			Identifier.fromNamespaceAndPath("hearthborn_testmod", "suitor"));
	public static final EntityType<Suitor> SUITOR = Registry.register(BuiltInRegistries.ENTITY_TYPE, SUITOR_KEY,
			EntityType.Builder.of(Suitor::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f).build(SUITOR_KEY));

	private static final ResourceKey<EntityType<?>> TOWNSFOLK_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
			Identifier.fromNamespaceAndPath("hearthborn_testmod", "townsfolk"));
	/** Un PNJ qui devient humain par un adaptateur, sans implémenter l'interface. */
	public static final EntityType<Townsfolk> TOWNSFOLK = Registry.register(BuiltInRegistries.ENTITY_TYPE, TOWNSFOLK_KEY,
			EntityType.Builder.of(Townsfolk::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f).build(TOWNSFOLK_KEY));

	@Override
	public void onInitialize() {
		FabricDefaultAttributeRegistry.register(SUITOR, Suitor.createAttributes());
		FabricDefaultAttributeRegistry.register(TOWNSFOLK, Townsfolk.createAttributes());
	}
}
