package com.allenmod.allen.goal;

import com.allenmod.allen.entity.AllenEntity;
import java.util.EnumSet;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Golpe especial: vira de costas, toma impulso e dá uma "bundada" que arremessa o mob longe. */
public class ButtSlamGoal extends Goal {
	private final AllenEntity allen;
	private int t;
	private boolean hit;

	public ButtSlamGoal(AllenEntity allen) {
		this.allen = allen;
		setControls(EnumSet.of(Control.MOVE, Control.LOOK, Control.JUMP));
	}

	@Override
	public boolean canStart() {
		LivingEntity target = allen.getTarget();
		return target != null && target.isAlive() && allen.getSlamCooldown() <= 0
				&& allen.squaredDistanceTo(target) < 4.5 * 4.5 && allen.canSee(target)
				&& !allen.isSleeping() && !allen.isHugging() && !allen.isLounging();
	}

	@Override
	public boolean shouldContinue() {
		LivingEntity target = allen.getTarget();
		return target != null && target.isAlive() && t < 30 && !hit;
	}

	@Override
	public void start() {
		t = 0;
		hit = false;
		allen.setAnim(AllenEntity.ANIM_SLAM, 40);
		allen.getNavigation().stop();
		allen.say("slam_start", 600);
	}

	@Override
	public void stop() {
		allen.setAnim(AllenEntity.ANIM_NONE, 0);
		if (!hit) allen.setSlamCooldown(60);
	}

	@Override
	public void tick() {
		LivingEntity target = allen.getTarget();
		if (target == null) return;
		t++;
		double dx = target.getX() - allen.getX();
		double dz = target.getZ() - allen.getZ();
		float away = (float) (MathHelper.atan2(dz, dx) * 57.2957795) - 90f + 180f;
		allen.setYaw(away);
		allen.setBodyYaw(away);
		allen.setHeadYaw(away + 180f); // a cabeça continua olhando o alvo por cima do ombro
		if (t == 10) {
			Vec3d v = new Vec3d(dx, 0, dz).normalize().multiply(0.95);
			allen.setVelocity(v.x, 0.35, v.z);
			allen.velocityModified = true;
		}
		if (t >= 10 && !hit && allen.squaredDistanceTo(target) < 2.2 * 2.2) {
			allen.slamImpact();
			hit = true;
		}
	}
}
