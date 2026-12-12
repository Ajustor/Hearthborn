package com.ajustor.hearthborn.registry;

import com.ajustor.hearthborn.Hearthborn;
import com.ajustor.hearthborn.social.BabyData;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class HbComponents {
	public static final DataComponentType<BabyData> BABY = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			Hearthborn.id("baby"), DataComponentType.<BabyData>builder().persistent(BabyData.CODEC)
					.networkSynchronized(BabyData.STREAM_CODEC).build());

	private HbComponents() {
	}

	public static void register() {
	}
}
