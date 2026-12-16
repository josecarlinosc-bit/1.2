package com.allenmod.allen.goal;

import com.allenmod.allen.entity.AllenEntity;
import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.math.BlockPos;

/** Vai até a casa definida pelo jogador e fica lá (modo "ficar"). */
public class GoHomeGoal extends Goal {
	private final AllenEntity allen;
	private int timer;
	private int stuck;

	public GoHomeGoal(AllenEntity allen) {
		this.allen = allen;
		setControls(EnumSet.of(Control.MOVE, Control.LOOK));
	}

	@Override
	public boolean canStart() {
		return allen.isGoingHome() && allen.hasHomeHere() && !allen.isSleeping();
	}

	@Override
	public boolean shouldContinue() {
		return canStart();
	}

	@Override
	public void start() {
		timer = 0;
		stuck = 0;
	}

	@Override
	public void tick() {
		BlockPos h = allen.getHome();
		if (h == null) {
			allen.setGoingHome(false);
			return;
		}
		double d = allen.squaredDistanceTo(h.getX() + 0.5, h.getY(), h.getZ() + 0.5);
		if (d < 2.5 * 2.5) {
			allen.setGoingHome(false);
			allen.setStaying(true);
			allen.getNavigation().stop();
			allen.say("home_arrived", 600);
			return;
		}
		if (--timer <= 0) {
			timer = 10;
			allen.getNavigation().startMovingTo(h.getX() + 0.5, h.getY(), h.getZ() + 0.5, 1.2);
		}
		if (++stuck > 1200) {
			allen.setGoingHome(false);
			allen.say("home_stuck", 600, true);
		}
	}
}
