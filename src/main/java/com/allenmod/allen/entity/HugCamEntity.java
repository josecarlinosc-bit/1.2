package com.allenmod.allen.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;

/** Câmera invisível usada durante o abraço: o jogador "vê" do meio do peitoral do Allen. */
public class HugCamEntity extends Entity {
	public HugCamEntity(EntityType<?> type, World world) {
		super(type, world);
		this.noClip = true;
		this.setNoGravity(true);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {}

	@Override
	protected void readCustomDataFromNbt(NbtCompound nbt) {}

	@Override
	protected void writeCustomDataToNbt(NbtCompound nbt) {}

	@Override
	public void tick() {
		super.tick();
		if (!getWorld().isClient && age > 400) discard(); // segurança: nunca fica órfã
	}

	@Override
	public boolean shouldSave() {
		return false;
	}
}
