package com.allenmod.allen;

import com.allenmod.allen.entity.AllenEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModEntities {
	public static final EntityType<AllenEntity> ALLEN = Registry.register(
			Registries.ENTITY_TYPE,
			Identifier.of(AllenMod.MOD_ID, "allen"),
			EntityType.Builder.create(AllenEntity::new, SpawnGroup.CREATURE)
					.dimensions(0.6f, 1.8f)
					.eyeHeight(1.62f)
					.maxTrackingRange(10)
					.build("allen"));

	public static final EntityType<com.allenmod.allen.entity.HugCamEntity> HUG_CAM = Registry.register(
			Registries.ENTITY_TYPE,
			Identifier.of(AllenMod.MOD_ID, "hug_cam"),
			EntityType.Builder.<com.allenmod.allen.entity.HugCamEntity>create(com.allenmod.allen.entity.HugCamEntity::new, SpawnGroup.MISC)
					.dimensions(0.1f, 0.1f)
					.eyeHeight(0.05f)
					.maxTrackingRange(8)
					.trackingTickInterval(1)
					.build("hug_cam"));

	private ModEntities() {}

	public static void register() {
		// força o carregamento da classe (e o registro acima)
	}
}
