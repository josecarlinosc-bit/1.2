package com.allenmod.allen.goal;

import com.allenmod.allen.entity.AllenEntity;
import java.util.EnumSet;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** À noite, procura uma cama livre por perto e dorme até amanhecer. */
public class SleepGoal extends Goal {
	private final AllenEntity allen;
	private BlockPos bed;
	private int timer;
	private int giveUp;

	public SleepGoal(AllenEntity allen) {
		this.allen = allen;
		setControls(EnumSet.of(Control.MOVE, Control.LOOK, Control.JUMP));
	}

	@Override
	public boolean canStart() {
		World w = allen.getWorld();
		if (!w.isNight() || allen.getSleepCooldown() > 0 || allen.getTarget() != null || allen.isHugging()) return false;
		if (allen.isSleeping()) return true;
		if (allen.age % 20 != 0) return false;
		PlayerEntity owner = allen.getOwner();
		if (owner != null && allen.squaredDistanceTo(owner) > 24 * 24) return false;
		bed = findBed();
		return bed != null;
	}

	@Override
	public boolean shouldContinue() {
		if (allen.isSleeping()) return allen.getWorld().isNight() && allen.getTarget() == null;
		return allen.getWorld().isNight() && bed != null && allen.getTarget() == null && giveUp < 600;
	}

	@Override
	public void start() {
		timer = 0;
		giveUp = 0;
		if (bed != null && !allen.isSleeping()) allen.say("sleep_go", 3000);
	}

	@Override
	public void stop() {
		if (allen.isSleeping()) allen.wakeUp();
		bed = null;
		allen.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (allen.isSleeping() || bed == null) return;
		giveUp++;
		double d = allen.squaredDistanceTo(bed.getX() + 0.5, bed.getY(), bed.getZ() + 0.5);
		if (d < 1.8 * 1.8) {
			allen.getNavigation().stop();
			BlockState st = allen.getWorld().getBlockState(bed);
			if (st.getBlock() instanceof BedBlock && !st.get(BedBlock.OCCUPIED)) {
				allen.sleep(bed);
			} else {
				bed = null; // alguém ocupou
			}
			return;
		}
		if (--timer <= 0) {
			timer = 10;
			allen.getNavigation().startMovingTo(bed.getX() + 0.5, bed.getY(), bed.getZ() + 0.5, 1.0);
		}
	}

	private BlockPos findBed() {
		World w = allen.getWorld();
		BlockPos center = allen.hasHomeHere() ? allen.getHome() : allen.getBlockPos();
		BlockPos best = null;
		double bd = Double.MAX_VALUE;
		int r = allen.hasHomeHere() ? 16 : 14;
		for (BlockPos p : BlockPos.iterate(center.add(-r, -4, -r), center.add(r, 4, r))) {
			BlockState st = w.getBlockState(p);
			if (st.getBlock() instanceof BedBlock && st.get(BedBlock.PART) == BedPart.HEAD && !st.get(BedBlock.OCCUPIED)) {
				double d = allen.squaredDistanceTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
				if (d < bd) {
					bd = d;
					best = p.toImmutable();
				}
			}
		}
		return best;
	}
}
