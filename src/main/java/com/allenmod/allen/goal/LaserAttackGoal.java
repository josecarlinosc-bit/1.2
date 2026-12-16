package com.allenmod.allen.goal;

import com.allenmod.allen.ModItems;
import com.allenmod.allen.entity.AllenEntity;
import java.util.EnumSet;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;

/** Atira com a pistola de raios. Mantém distância e abre fogo quando enxerga o alvo. */
public class LaserAttackGoal extends Goal {
	private final AllenEntity allen;
	private int cooldown;
	private int strafeTimer;
	private boolean strafeRight;

	public LaserAttackGoal(AllenEntity allen) {
		this.allen = allen;
		setControls(EnumSet.of(Control.MOVE, Control.LOOK));
	}

	private boolean armed() {
		return allen.getEquippedStack(EquipmentSlot.OFFHAND).isOf(ModItems.RAY_GUN);
	}

	@Override
	public boolean canStart() {
		LivingEntity t = allen.getTarget();
		return t != null && t.isAlive() && armed() && !allen.isSleeping() && !allen.isHugging();
	}

	@Override
	public boolean shouldContinue() {
		return canStart();
	}

	@Override
	public void start() {
		allen.setAiming(true);
		cooldown = 10;
	}

	@Override
	public void stop() {
		allen.setAiming(false);
		allen.getNavigation().stop();
	}

	@Override
	public void tick() {
		LivingEntity target = allen.getTarget();
		if (target == null) return;
		allen.getLookControl().lookAt(target, 40.0f, 40.0f);
		double d = allen.squaredDistanceTo(target);
		boolean canSee = allen.getVisibilityCache().canSee(target);

		if (!canSee || d > 18 * 18) {
			allen.getNavigation().startMovingTo(target, 1.15);
		} else if (d < 6 * 6) {
			// fica longe do bicho
			allen.getNavigation().stop();
			allen.getMoveControl().strafeTo(-0.5f, strafeRight ? 0.5f : -0.5f);
		} else {
			allen.getNavigation().stop();
		}
		if (--strafeTimer <= 0) {
			strafeTimer = 30 + allen.getRandom().nextInt(30);
			strafeRight = !strafeRight;
		}

		if (--cooldown <= 0 && canSee && d < 26 * 26) {
			allen.fireLaser(target);
			cooldown = 18 + allen.getRandom().nextInt(6);
		}
	}
}
