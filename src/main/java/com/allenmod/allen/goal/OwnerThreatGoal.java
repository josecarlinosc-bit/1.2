package com.allenmod.allen.goal;

import com.allenmod.allen.entity.AllenEntity;
import java.util.EnumSet;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.TrackTargetGoal;
import net.minecraft.entity.player.PlayerEntity;

/** Defende o dono: ataca quem bateu nele ou quem ele está batendo. */
public class OwnerThreatGoal extends TrackTargetGoal {
	private final AllenEntity allen;
	private LivingEntity candidate;

	public OwnerThreatGoal(AllenEntity allen) {
		super(allen, false);
		this.allen = allen;
		setControls(EnumSet.of(Control.TARGET));
	}

	@Override
	public boolean canStart() {
		PlayerEntity owner = allen.getOwner();
		if (owner == null) return false;
		LivingEntity t = null;
		if (owner.hurtTime > 0) t = owner.getAttacker();
		if (t == null) t = owner.getAttacking();
		if (t == null || !t.isAlive() || t == allen || t == owner || t instanceof PlayerEntity || t instanceof AllenEntity) return false;
		if (allen.squaredDistanceTo(t) > 24 * 24) return false;
		candidate = t;
		return true;
	}

	@Override
	public void start() {
		allen.setTarget(candidate);
		super.start();
	}
}
