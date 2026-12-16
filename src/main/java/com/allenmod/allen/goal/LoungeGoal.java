package com.allenmod.allen.goal;

import com.allenmod.allen.entity.AllenEntity;
import com.allenmod.allen.util.BedFinder;
import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.math.BlockPos;

/** Vai até uma cama e fica deitade só pra passar o tempo, trocando de pose de vez em quando. */
public class LoungeGoal extends Goal {
	private final AllenEntity allen;
	private BlockPos bed;
	private int walk;

	public LoungeGoal(AllenEntity allen) {
		this.allen = allen;
		setControls(EnumSet.of(Control.MOVE, Control.LOOK, Control.JUMP));
	}

	@Override
	public boolean canStart() {
		if (allen.getHobby() != AllenEntity.Hobby.LOUNGE || allen.isLounging() || allen.getTarget() != null
				|| allen.isHugging() || allen.isSleeping() || allen.getWorld().isNight()) return false;
		bed = BedFinder.find(allen, allen.getBlockPos(), 18);
		if (bed == null) {
			allen.say("lounge_no_bed", 3000);
			allen.setHobby(AllenEntity.Hobby.NONE);
			return false;
		}
		return true;
	}

	@Override
	public boolean shouldContinue() {
		if (allen.isLounging()) return true;
		return bed != null && allen.getHobby() == AllenEntity.Hobby.LOUNGE && walk < 700 && allen.getTarget() == null
				&& !allen.getWorld().isNight();
	}

	@Override
	public void start() {
		walk = 0;
	}

	@Override
	public void stop() {
		if (!allen.isLounging() && allen.getHobby() == AllenEntity.Hobby.LOUNGE) allen.setHobby(AllenEntity.Hobby.NONE);
		bed = null;
	}

	@Override
	public void tick() {
		if (allen.isLounging() || bed == null) return;
		walk++;
		double d = allen.squaredDistanceTo(bed.getX() + 0.5, bed.getY(), bed.getZ() + 0.5);
		if (d < 2.2 * 2.2) {
			allen.beginLounge(bed, 1 + allen.getRandom().nextInt(4));
			return;
		}
		if (walk % 10 == 1) allen.getNavigation().startMovingTo(bed.getX() + 0.5, bed.getY(), bed.getZ() + 0.5, 1.0);
	}
}
