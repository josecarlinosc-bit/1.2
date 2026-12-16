package com.allenmod.allen.goal;

import com.allenmod.allen.Emotion;
import com.allenmod.allen.entity.AllenEntity;
import java.util.EnumSet;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;

/**
 * Manias do Allen: coisas que elu faz "por fazer", sem menu — dança, se espreguiça, se abana no calor,
 * acena pro dono, arruma as antenas, cheira flores.
 */
public class QuirkGoal extends net.minecraft.entity.ai.goal.Goal {
	private enum Quirk { DANCE, STRETCH, FAN, WAVE, ANTENNA, SNIFF }

	private final AllenEntity allen;
	private Quirk quirk;
	private int t, duration, cooldown = 400;
	private BlockPos flower;

	public QuirkGoal(AllenEntity allen) {
		this.allen = allen;
		setControls(EnumSet.of(Control.MOVE, Control.LOOK));
	}

	@Override
	public boolean canStart() {
		if (cooldown > 0) { cooldown--; return false; }
		if (allen.getTarget() != null || allen.isSleeping() || allen.isHugging() || allen.isLounging()
				|| allen.isStaying() && false || allen.getHobby() != AllenEntity.Hobby.NONE) return false;
		if (allen.getAnim() != AllenEntity.ANIM_NONE) return false;
		if (allen.getRandom().nextInt(60) != 0) return false;
		PlayerEntity owner = allen.getOwner();
		if (owner == null || owner.squaredDistanceTo(allen) > 24 * 24) return false;

		Emotion em = allen.getEmotion();
		boolean hot = em == Emotion.HOT || (allen.getWorld().isDay() && !allen.getWorld().isRaining()
				&& allen.getWorld().isSkyVisible(allen.getBlockPos()));
		boolean happy = em == Emotion.HAPPY || em == Emotion.EXCITED || em == Emotion.LOVE;
		flower = findFlower();
		var r = allen.getRandom();
		int roll = r.nextInt(10);
		if (happy && roll < 3) quirk = Quirk.DANCE;
		else if (hot && roll < 5) quirk = Quirk.FAN;
		else if (flower != null && roll < 7) quirk = Quirk.SNIFF;
		else if (owner.squaredDistanceTo(allen) > 25 && allen.canSee(owner) && roll < 8) quirk = Quirk.WAVE;
		else quirk = roll % 2 == 0 ? Quirk.STRETCH : Quirk.ANTENNA;
		return true;
	}

	@Override
	public boolean shouldContinue() {
		return t < duration && allen.getTarget() == null && !allen.isSleeping() && !allen.isHugging();
	}

	@Override
	public void start() {
		t = 0;
		allen.getNavigation().stop();
		switch (quirk) {
			case DANCE -> { duration = 80; allen.setAnim(AllenEntity.ANIM_DANCE, duration); allen.say("quirk_dance", 0, true); }
			case STRETCH -> { duration = 55; allen.setAnim(AllenEntity.ANIM_STRETCH, duration); allen.say("quirk_stretch", 0, true); }
			case FAN -> { duration = 90; allen.setAnim(AllenEntity.ANIM_FAN, duration); allen.say("quirk_fan", 0, true); }
			case WAVE -> { duration = 45; allen.setAnim(AllenEntity.ANIM_WAVE, duration); allen.say("quirk_wave", 0, true); }
			case ANTENNA -> { duration = 60; allen.setAnim(AllenEntity.ANIM_ANTENNA, duration); allen.say("quirk_antenna", 0, true); }
			case SNIFF -> { duration = 160; allen.say("quirk_flower", 0, true); }
		}
	}

	@Override
	public void stop() {
		int a = allen.getAnim();
		if (a != AllenEntity.ANIM_STUCK && a != AllenEntity.ANIM_SLAM) allen.setAnim(AllenEntity.ANIM_NONE, 0);
		cooldown = 900 + allen.getRandom().nextInt(1800);
		flower = null;
	}

	@Override
	public void tick() {
		t++;
		PlayerEntity owner = allen.getOwner();
		switch (quirk) {
			case DANCE -> {
				if (t % 20 == 5) allen.hop();
				if (t == 1) allen.emote(Emotion.EXCITED, 90);
			}
			case WAVE, STRETCH -> {
				if (owner != null && quirk == Quirk.WAVE) allen.getLookControl().lookAt(owner, 30f, 30f);
				if (quirk == Quirk.STRETCH && t == 20) allen.emote(Emotion.SLEEPY, 40);
			}
			case ANTENNA -> { if (t == 5) allen.emote(Emotion.EXCITED, 50); }
			case FAN -> { if (t == 1) allen.emote(Emotion.HOT, 100); }
			case SNIFF -> {
				if (flower == null) { t = duration; return; }
				double d = allen.squaredDistanceTo(flower.getX() + 0.5, flower.getY(), flower.getZ() + 0.5);
				if (d > 1.8 * 1.8) {
					if (t % 10 == 1) allen.getNavigation().startMovingTo(flower.getX() + 0.5, flower.getY(), flower.getZ() + 0.5, 0.9);
					if (t > 100) t = duration;
				} else {
					allen.getNavigation().stop();
					allen.getLookControl().lookAt(flower.getX() + 0.5, flower.getY() + 0.3, flower.getZ() + 0.5);
					if (allen.getAnim() != AllenEntity.ANIM_SNIFF) { allen.setAnim(AllenEntity.ANIM_SNIFF, 70); allen.emote(Emotion.LOVE, 90); t = Math.max(t, duration - 70); }
				}
			}
		}
	}

	private BlockPos findFlower() {
		BlockPos b = allen.getBlockPos();
		for (int i = 0; i < 24; i++) {
			BlockPos p = b.add(allen.getRandom().nextInt(11) - 5, allen.getRandom().nextInt(3) - 1, allen.getRandom().nextInt(11) - 5);
			if (allen.getWorld().getBlockState(p).isIn(BlockTags.FLOWERS)) return p;
		}
		return null;
	}
}
