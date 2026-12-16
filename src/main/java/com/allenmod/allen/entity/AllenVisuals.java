package com.allenmod.allen.entity;

import com.allenmod.allen.Emotion;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/**
 * Estado visual do Allen (só existe/atualiza no cliente): antenas, busto, olhos.
 * É matemática pura (molas e interpolações); o desenho fica em client/render.
 * Toda grandeza tem um valor "p*" (anterior) para interpolar com tickDelta.
 */
public class AllenVisuals {
	private final Random rng = Random.create();

	// --- pose das antenas (mistura suave entre emoções) ---
	public float curl, lean, splay, swayAmp = 4f, swaySpeed = 0.1f, jitter;
	public float pCurl, pLean, pSplay;
	public float tipR = 189, tipG = 255, tipB = 78;
	public float blush, pBlush;

	// --- inércia das antenas (frente/trás e lados) ---
	public float lagPitch, lagRoll, lagPitchV, lagRollV;
	public float pLagPitch, pLagRoll;

	// --- física do busto ---
	public float bounce, bounceV, pBounce;
	public float sway, swayV, pSway;
	public float squish, pSquish;
	private double lastVy;

	// --- física do bumbum (mola própria, defasada do busto) ---
	public float buttB, buttV, pButtB;
	public float buttS, buttSV, pButtS;
	private int lastButtHit;
	private int lastAnim;

	// --- olhos ---
	public float blink, pBlink;
	private int blinkTimer = 40;
	private int blinkCounter = 0;
	public float gazeX, gazeY, pGazeX, pGazeY;
	private int gazeTimer = 20;
	private float gazeTX, gazeTY;

	/** relógio contínuo (ticks) usado para ondas das antenas. */
	public float time;
	public float pTime;

	public void tick(AllenEntity e) {
		Emotion em = e.getEmotion();
		pCurl = curl; pLean = lean; pSplay = splay; pBlush = blush;
		pLagPitch = lagPitch; pLagRoll = lagRoll;
		pBounce = bounce; pSway = sway; pSquish = squish; pButtB = buttB; pButtS = buttS;
		pBlink = blink; pGazeX = gazeX; pGazeY = gazeY; pTime = time;
		time += 1f;

		// 1) pose das antenas acompanha a emoção
		float k = 0.16f;
		curl += (em.curl - curl) * k;
		lean += (em.lean - lean) * k;
		splay += (em.splay - splay) * k;
		swayAmp += (em.swayAmp - swayAmp) * k;
		swaySpeed += (em.swaySpeed - swaySpeed) * k;
		jitter += (em.jitter - jitter) * k;
		tipR += (em.tipR - tipR) * 0.12f;
		tipG += (em.tipG - tipG) * 0.12f;
		tipB += (em.tipB - tipB) * 0.12f;
		float blushTarget = em.blush + (e.getPatTicks() > 0 ? 0.35f : 0f);
		blush += (MathHelper.clamp(blushTarget, 0f, 1f) - blush) * 0.1f;

		// 2) inércia: as antenas "ficam pra trás" quando elu anda/gira
		Vec3d v = e.getVelocity();
		float yawRad = e.bodyYaw * MathHelper.RADIANS_PER_DEGREE;
		double fwd = -v.x * MathHelper.sin(yawRad) + v.z * MathHelper.cos(yawRad);
		double side = -v.x * MathHelper.cos(yawRad) - v.z * MathHelper.sin(yawRad);
		float turn = MathHelper.wrapDegrees(e.headYaw - e.prevHeadYaw);
		float targetPitch = (float) (-fwd * 95.0) + MathHelper.clamp((float) (v.y * 40.0), -18f, 18f);
		float targetRoll = (float) (-side * 80.0) + MathHelper.clamp(-turn * 0.6f, -20f, 20f);
		lagPitchV += (targetPitch - lagPitch) * 0.22f;
		lagPitchV *= 0.62f;
		lagPitch += lagPitchV;
		lagRollV += (targetRoll - lagRoll) * 0.22f;
		lagRollV *= 0.62f;
		lagRoll += lagRollV;

		// 3) busto: mola vertical (pulos, passos) e lateral (giros/passos laterais)
		float perk = MathHelper.clamp(e.getBustPerk(), 0f, 1f);
		float stiffness = 0.22f + perk * 0.22f;       // mais "firme" = mola mais dura
		float amp = 1.15f - perk * 0.45f;              // mais firme = balança menos
		double dy = v.y - lastVy;
		lastVy = v.y;
		float speed = e.limbAnimator.getSpeed();
		float pos = e.limbAnimator.getPos();
		float stepImpulse = speed * 0.55f * MathHelper.cos(pos * 1.3324f);
		bounceV += -bounce * stiffness - (float) dy * 7.5f * amp + stepImpulse * amp;
		bounceV *= 0.80f;
		bounce = MathHelper.clamp(bounce + bounceV, -1.6f, 1.6f);
		swayV += -sway * stiffness + (-turn * 0.035f + (float) side * 1.4f) * amp;
		swayV *= 0.80f;
		sway = MathHelper.clamp(sway + swayV, -1.2f, 1.2f);
		// bumbum: passos defasados (meia fase), impulso forte no pulo, tapa e rebolado
		float bStiff = 0.20f;
		float jump = 0f;
		if (dy > 0.2) jump = (float) dy * 11f;      // decolou
		else if (dy < -0.3) jump = (float) dy * 8f; // aterrissou
		float stepB = speed * 0.5f * MathHelper.cos(pos * 1.3324f + 1.6f);
		buttV += -buttB * bStiff - jump + stepB;
		int bh = e.getButtHit();
		if (bh > lastButtHit) buttV += 1.1f;
		lastButtHit = bh;
		int an = e.getAnim();
		if (an == com.allenmod.allen.entity.AllenEntity.ANIM_WIGGLE) {
			buttSV += MathHelper.sin(time * 0.9f) * 0.55f;
			buttV += MathHelper.sin(time * 1.8f) * 0.12f;
		}
		lastAnim = an;
		buttV *= 0.80f;
		buttB = MathHelper.clamp(buttB + buttV, -1.8f, 1.8f);
		buttSV += -buttS * bStiff + (-turn * 0.03f + (float) side * 1.2f);
		buttSV *= 0.80f;
		buttS = MathHelper.clamp(buttS + buttSV, -1.5f, 1.5f);

		float squishTarget = e.isHugging() ? 1f : 0f;
		squish += (squishTarget - squish) * 0.2f;

		// 4) piscadas e olhar "solto"
		if (--blinkTimer <= 0) {
			blinkCounter = 6;
			blinkTimer = 45 + rng.nextInt(100);
		}
		if (blinkCounter > 0) {
			blinkCounter--;
			blink = (blinkCounter == 5 || blinkCounter == 0) ? 0.5f : 1f;
		} else {
			blink = 0f;
		}
		if (--gazeTimer <= 0) {
			gazeTimer = 20 + rng.nextInt(50);
			gazeTX = (rng.nextFloat() - 0.5f) * 1.6f;
			gazeTY = (rng.nextFloat() - 0.5f) * 0.8f;
		}
		gazeX += (gazeTX - gazeX) * 0.3f;
		gazeY += (gazeTY - gazeY) * 0.3f;

		// 5) partículas de clima emocional (só cliente)
		spawnMoodParticles(e, em);
	}

	private void spawnMoodParticles(AllenEntity e, Emotion em) {
		var w = e.getWorld();
		double x = e.getX() + (rng.nextDouble() - 0.5) * 0.5;
		double z = e.getZ() + (rng.nextDouble() - 0.5) * 0.5;
		switch (em) {
			case HOT -> {
				if (e.age % 14 == 0) w.addParticle(ParticleTypes.FALLING_WATER, x, e.getY() + 1.75, z, 0, 0, 0);
			}
			case ANGRY -> {
				if (e.age % 25 == 0) w.addParticle(ParticleTypes.ANGRY_VILLAGER, e.getX(), e.getY() + 2.1, e.getZ(), 0, 0, 0);
			}
			case LOVE -> {
				if (e.age % 12 == 0) w.addParticle(ParticleTypes.HEART, x, e.getY() + 2.0, z, 0, 0.02, 0);
			}
			case EXCITED -> {
				if (e.age % 10 == 0) w.addParticle(ParticleTypes.HAPPY_VILLAGER, x, e.getY() + 1.9, z, 0, 0, 0);
			}
			case EMBARRASSED -> {
				if (e.age % 16 == 0) w.addParticle(ParticleTypes.CLOUD, x, e.getY() + 1.9, z, 0, 0.01, 0);
			}
			case SCARED -> {
				if (e.age % 12 == 0) w.addParticle(ParticleTypes.FALLING_WATER, x, e.getY() + 1.8, z, 0, 0, 0);
			}
			default -> { }
		}
	}

	public static float lerp(float prev, float cur, float t) {
		return prev + (cur - prev) * t;
	}
}
