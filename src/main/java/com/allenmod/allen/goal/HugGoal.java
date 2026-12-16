package com.allenmod.allen.goal;

import com.allenmod.allen.entity.AllenEntity;
import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.player.PlayerEntity;

/** Corre até o dono e dá um abraço (muito) volumoso. */
public class HugGoal extends Goal {
	private final AllenEntity allen;
	private boolean hugging;
	private int timer;
	private int stuck;

	public HugGoal(AllenEntity allen) {
		this.allen = allen;
		setControls(EnumSet.of(Control.MOVE, Control.LOOK, Control.JUMP));
	}

	@Override
	public boolean canStart() {
		if (!allen.wantsHug() || allen.isSleeping() || allen.getTarget() != null) return false;
		PlayerEntity owner = allen.getOwner();
		return owner != null && owner.isAlive() && allen.squaredDistanceTo(owner) < 40 * 40;
	}

	@Override
	public boolean shouldContinue() {
		PlayerEntity owner = allen.getOwner();
		if (owner == null || !owner.isAlive() || allen.getTarget() != null) return false;
		return hugging || allen.wantsHug();
	}

	@Override
	public void start() {
		hugging = false;
		timer = 0;
		stuck = 0;
	}

	@Override
	public void stop() {
		if (hugging || allen.isHugging()) allen.setHugging(false);
		allen.cancelHug();
		allen.getNavigation().stop();
		hugging = false;
	}

	@Override
	public void tick() {
		PlayerEntity owner = allen.getOwner();
		if (owner == null) return;
		if (!hugging) {
			allen.getLookControl().lookAt(owner, 30f, 30f);
			allen.getNavigation().startMovingTo(owner, 1.35);
			if (allen.squaredDistanceTo(owner) < 1.9 * 1.9) {
				hugging = true;
				timer = 0;
				allen.beginHug(owner);
			} else if (++stuck > 500) {
				allen.cancelHug();
			}
		} else {
			timer++;
			allen.getNavigation().stop();
			allen.hugTick(owner, timer);
			if (timer >= AllenEntity.HUG_LENGTH) {
				allen.endHug(owner);
				hugging = false;
			}
		}
	}
}
