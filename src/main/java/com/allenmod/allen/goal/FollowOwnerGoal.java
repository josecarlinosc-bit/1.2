package com.allenmod.allen.goal;

import com.allenmod.allen.entity.AllenEntity;
import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;

/** Segue o dono; se ficar muito longe, se teletransporta para perto (num lugar seguro). */
public class FollowOwnerGoal extends Goal {
	private static final double START_DIST = 5.5;
	private static final double STOP_DIST = 2.8;
	private static final double TELEPORT_DIST = 40.0;

	private final AllenEntity allen;
	private int timer;

	public FollowOwnerGoal(AllenEntity allen) {
		this.allen = allen;
		setControls(EnumSet.of(Control.MOVE, Control.LOOK));
	}

	@Override
	public boolean canStart() {
		PlayerEntity owner = allen.getOwner();
		if (owner == null || owner.isSpectator() || allen.isStaying() || allen.isSleeping()) return false;
		return allen.squaredDistanceTo(owner) > START_DIST * START_DIST;
	}

	@Override
	public boolean shouldContinue() {
		PlayerEntity owner = allen.getOwner();
		if (owner == null || allen.isStaying() || allen.isSleeping()) return false;
		return allen.squaredDistanceTo(owner) > STOP_DIST * STOP_DIST;
	}

	@Override
	public void start() {
		timer = 0;
	}

	@Override
	public void stop() {
		allen.getNavigation().stop();
	}

	@Override
	public void tick() {
		PlayerEntity owner = allen.getOwner();
		if (owner == null) return;
		allen.getLookControl().lookAt(owner, 10.0f, allen.getMaxLookPitchChange());
		if (--timer > 0) return;
		timer = 8;
		double d = allen.squaredDistanceTo(owner);
		double speed = d > 144 ? 1.5 : 1.15;
		allen.getNavigation().startMovingTo(owner, speed);
		if (d > TELEPORT_DIST * TELEPORT_DIST) {
			tryTeleport(owner);
		}
	}

	private void tryTeleport(PlayerEntity owner) {
		BlockPos base = owner.getBlockPos();
		for (int i = 0; i < 12; i++) {
			int dx = allen.getRandom().nextInt(7) - 3;
			int dz = allen.getRandom().nextInt(7) - 3;
			if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
			for (int dy = 2; dy >= -2; dy--) {
				BlockPos p = base.add(dx, dy, dz);
				var w = allen.getWorld();
				if (w.getBlockState(p.down()).isSolid() && w.getBlockState(p).isAir() && w.getBlockState(p.up()).isAir()
						&& w.getFluidState(p).isEmpty()) {
					allen.refreshPositionAndAngles(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, allen.getYaw(), allen.getPitch());
					allen.getNavigation().stop();
					return;
				}
			}
		}
	}
}
