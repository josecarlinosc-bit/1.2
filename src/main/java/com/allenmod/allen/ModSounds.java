package com.allenmod.allen;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class ModSounds {
	public static final SoundEvent BUTT_CLAP = register("butt_clap");
	public static final SoundEvent BUTT_SLAM = register("butt_slam");
	public static final SoundEvent BUTT_YIPE = register("butt_yipe");

	private ModSounds() {}

	private static SoundEvent register(String name) {
		Identifier id = Identifier.of(AllenMod.MOD_ID, name);
		return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
	}

	public static void register() {}
}
