package com.ajustor.hearthborn.registry;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.item.MirrorItem;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

import java.util.function.Function;

public final class HbItems {
	public static final Item MIRROR = register("mirror", MirrorItem::new, new Item.Properties().stacksTo(1));
	public static final Item BARBER_SCISSORS = register("barber_scissors",
			com.ajustor.hearthborn.item.BarberScissorsItem::new, new Item.Properties().stacksTo(1));
	public static final Item BOUQUET = register("bouquet",
			p -> new com.ajustor.hearthborn.item.ProposalItem(p, com.ajustor.hearthborn.api.family.Request.COURT, true),
			new Item.Properties().stacksTo(16));
	public static final Item ENGAGEMENT_RING = register("engagement_ring",
			p -> new com.ajustor.hearthborn.item.ProposalItem(p, com.ajustor.hearthborn.api.family.Request.ENGAGE, false),
			new Item.Properties().stacksTo(1));
	public static final Item WEDDING_RING = register("wedding_ring",
			p -> new com.ajustor.hearthborn.item.ProposalItem(p, com.ajustor.hearthborn.api.family.Request.MARRY, false),
			new Item.Properties().stacksTo(1));
	public static final Item DIVORCE_PAPERS = register("divorce_papers",
			com.ajustor.hearthborn.item.DivorcePapersItem::new, new Item.Properties().stacksTo(16));
	public static final Item FAMILY_BOOK = register("family_book",
			com.ajustor.hearthborn.item.FamilyBookItem::new, new Item.Properties().stacksTo(1));
	public static final Item ADOPTION_PAPERS = register("adoption_papers",
			com.ajustor.hearthborn.item.AdoptionPapersItem::new, new Item.Properties().stacksTo(16));
	public static final Item BABY = register("baby", com.ajustor.hearthborn.item.BabyItem::new,
			new Item.Properties().stacksTo(1));

	private HbItems() {
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Hearthborn.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
			output.accept(MIRROR);
			output.accept(BARBER_SCISSORS);
			output.accept(BOUQUET);
			output.accept(ENGAGEMENT_RING);
			output.accept(WEDDING_RING);
			output.accept(DIVORCE_PAPERS);
			output.accept(FAMILY_BOOK);
			output.accept(ADOPTION_PAPERS);
		});
	}
}
