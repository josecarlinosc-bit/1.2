package com.allenmod.allen;

import com.allenmod.allen.item.RayGunItem;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModItems {
	public static final Item RAY_GUN = Registry.register(Registries.ITEM, Identifier.of(AllenMod.MOD_ID, "ray_gun"),
			new RayGunItem(new Item.Settings().maxDamage(900)));

	public static final Item ALLEN_SPAWN_EGG = Registry.register(Registries.ITEM, Identifier.of(AllenMod.MOD_ID, "allen_spawn_egg"),
			new SpawnEggItem(ModEntities.ALLEN, 0x93C68C, 0x1FDCB4, new Item.Settings()));

	private ModItems() {}

	public static void register() {
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> entries.add(RAY_GUN));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(entries -> entries.add(ALLEN_SPAWN_EGG));
	}
}
