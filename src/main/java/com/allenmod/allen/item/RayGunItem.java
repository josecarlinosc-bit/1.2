package com.allenmod.allen.item;

import com.allenmod.allen.util.LaserUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** A pistola de raios clássica de alien. O Allen carrega uma; o jogador também pode usar. */
public class RayGunItem extends Item {
	public static final float PLAYER_DAMAGE = 6.0f;
	public static final double RANGE = 28.0;

	public RayGunItem(Settings settings) {
		super(settings);
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if (user.getItemCooldownManager().isCoolingDown(this)) {
			return TypedActionResult.fail(stack);
		}
		if (world instanceof ServerWorld serverWorld) {
			LaserUtil.fire(serverWorld, user, user.getEyePos(), user.getRotationVec(1.0f), RANGE, PLAYER_DAMAGE, e -> false);
			stack.damage(1, user, hand == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
		}
		user.getItemCooldownManager().set(this, 10);
		return TypedActionResult.success(stack, world.isClient());
	}
}
