package com.allenmod.allen.util;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

/** Itens que deixam o Allen animado. "joy" soma até 1.0: aí vem o abraço. */
public final class RareItems {
	public record Entry(float joy, String lineKey) {}

	private static final Map<Item, Entry> MAP = new LinkedHashMap<>();

	static {
		// nível 3: abraço garantido
		put(Items.NETHER_STAR, 1.0f, "rare_nether_star");
		put(Items.ELYTRA, 1.0f, "rare_elytra");
		put(Items.TOTEM_OF_UNDYING, 1.0f, "rare_totem");
		put(Items.ENCHANTED_GOLDEN_APPLE, 1.0f, "rare_apple");
		put(Items.NETHERITE_INGOT, 1.0f, "rare_netherite");
		put(Items.ANCIENT_DEBRIS, 1.0f, "rare_netherite");
		put(Items.BEACON, 1.0f, "rare_big");
		put(Items.DRAGON_EGG, 1.0f, "rare_big");
		put(Items.DRAGON_HEAD, 1.0f, "rare_big");
		put(Items.HEART_OF_THE_SEA, 1.0f, "rare_big");
		put(Items.TRIDENT, 1.0f, "rare_big");
		put(Items.SHULKER_SHELL, 0.7f, "rare_big");
		put(Items.MACE, 1.0f, "rare_big");
		put(Items.HEAVY_CORE, 1.0f, "rare_big");
		put(Items.SNIFFER_EGG, 0.8f, "rare_big");
		put(Items.ECHO_SHARD, 0.7f, "rare_big");
		put(Items.DIAMOND_BLOCK, 1.0f, "rare_diamond");
		// nível 2
		put(Items.DIAMOND, 0.55f, "rare_diamond");
		put(Items.NETHERITE_SCRAP, 0.6f, "rare_netherite");
		put(Items.GOLDEN_APPLE, 0.5f, "rare_apple");
		put(Items.NAUTILUS_SHELL, 0.4f, "rare_medium");
		put(Items.WITHER_SKELETON_SKULL, 0.5f, "rare_medium");
		// nível 1
		put(Items.EMERALD, 0.25f, "rare_emerald");
		put(Items.GOLD_INGOT, 0.1f, "rare_small");
		put(Items.LAPIS_LAZULI, 0.05f, "rare_small");
		put(Items.AMETHYST_SHARD, 0.05f, "rare_small");
	}

	private RareItems() {}

	private static void put(Item item, float joy, String key) {
		MAP.put(item, new Entry(joy, key));
	}

	public static Entry get(Item item) {
		return MAP.get(item);
	}

	public static Iterable<Item> tracked() {
		return MAP.keySet();
	}
}
