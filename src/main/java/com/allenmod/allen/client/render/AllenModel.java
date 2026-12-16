package com.allenmod.allen.client.render;

import com.allenmod.allen.entity.AllenEntity;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.math.MathHelper;

/** Corpo slim de jogador + poses próprias: mirar, abraçar, carinho, deitar/empinar na cama e ações. */
public class AllenModel extends PlayerEntityModel<AllenEntity> {
	public AllenModel(ModelPart root) {
		super(root, true);
	}

	/**
	 * Dobra o tronco (cabeça, corpo e braços) para frente em torno do quadril (y=12), ângulo phi.
	 * y' = (py-12)cos(phi) - pz sin(phi) + 12 ; z' = (py-12) sin(phi) + pz cos(phi)
	 */
	private void bend(float phi) {
		float c = MathHelper.cos(phi), s = MathHelper.sin(phi);
		float yTop = -12f * c + 12f, zTop = -12f * s;
		this.body.setPivot(0f, yTop, zTop);
		this.head.setPivot(0f, yTop, zTop);
		this.body.pitch = phi;
		float ya = -10f * c + 12f, za = -10f * s;
		this.rightArm.setPivot(this.rightArm.pivotX, ya, za);
		this.leftArm.setPivot(this.leftArm.pivotX, ya, za);
		this.head.pitch = -phi + 0.35f;
	}

	@Override
	public void setAngles(AllenEntity e, float limbAngle, float limbDistance, float age, float headYaw, float headPitch) {
		super.setAngles(e, limbAngle, limbDistance, age, headYaw, headPitch);
		this.body.setPivot(0f, 0f, 0f);
		this.head.setPivot(0f, 0f, 0f);
		this.body.pitch = 0f;
		this.body.yaw = 0f;
		this.rightArm.setPivot(this.rightArm.pivotX, 2f, 0f);
		this.leftArm.setPivot(this.leftArm.pivotX, 2f, 0f);
		this.rightLeg.setPivot(this.rightLeg.pivotX, 12f, 0f);
		this.leftLeg.setPivot(this.leftLeg.pivotX, 12f, 0f);

		if (e.isAiming()) {
			// pistola na mão esquerda (offhand)
			this.leftArm.pitch = -1.5708f + this.head.pitch;
			this.leftArm.yaw = 0.12f;
			this.leftArm.roll = 0f;
		}
		if (e.isHugging()) {
			float squeeze = MathHelper.sin(age * 0.35f) * 0.06f;
			this.rightArm.pitch = -1.35f + squeeze;
			this.leftArm.pitch = -1.35f + squeeze;
			this.rightArm.yaw = -0.62f;
			this.leftArm.yaw = 0.62f;
			this.rightArm.roll = 0f;
			this.leftArm.roll = 0f;
			this.head.pitch = Math.max(this.head.pitch, 0.25f);
		}
		if (e.getPatTicks() > 0) {
			this.head.pitch -= 0.22f;
			this.head.roll = MathHelper.sin(age * 0.5f) * 0.07f;
		}

		int an = e.getAnim();
		float sw = MathHelper.sin(age * 0.9f);
		if (an == AllenEntity.ANIM_WIGGLE) {
			this.body.yaw = sw * 0.32f;
			this.head.yaw = -sw * 0.2f;
			this.rightArm.roll = 0.5f;
			this.leftArm.roll = -0.5f;
			this.rightLeg.roll = 0.06f;
			this.leftLeg.roll = -0.06f;
		} else if (an == AllenEntity.ANIM_WINK) {
			this.rightArm.pitch = -2.3f;
			this.rightArm.yaw = -0.5f;
			this.head.roll = 0.14f;
		} else if (an == AllenEntity.ANIM_POUT) {
			this.rightArm.pitch = -0.95f;
			this.rightArm.yaw = -0.75f;
			this.leftArm.pitch = -0.95f;
			this.leftArm.yaw = 0.75f;
			this.head.yaw = 0.55f;
			this.head.pitch = 0.1f;
		} else if (an == AllenEntity.ANIM_POSE) {
			this.leftArm.pitch = -2.9f;
			this.leftArm.yaw = 0.4f;
			this.rightArm.roll = 0.9f;
			this.body.yaw = 0.25f;
			this.head.roll = -0.12f;
		} else if (an == AllenEntity.ANIM_SLAM) {
			bend(0.45f);
			this.rightArm.pitch = -2.7f;
			this.leftArm.pitch = -2.7f;
			this.rightLeg.roll = 0.18f;
			this.leftLeg.roll = -0.18f;
		} else if (an == AllenEntity.ANIM_STRETCH) {
			bend(-0.2f);
			this.rightArm.pitch = -3.1f;
			this.leftArm.pitch = -3.1f;
			this.rightArm.roll = 0.25f;
			this.leftArm.roll = -0.25f;
			this.head.pitch = -0.45f;
		} else if (an == AllenEntity.ANIM_DANCE) {
			float d = MathHelper.sin(age * 0.7f);
			this.body.yaw = d * 0.25f;
			this.head.roll = d * 0.12f;
			this.rightArm.pitch = -2.6f + d * 0.5f;
			this.leftArm.pitch = -2.6f - d * 0.5f;
			this.rightArm.roll = 0.3f;
			this.leftArm.roll = -0.3f;
		} else if (an == AllenEntity.ANIM_FAN) {
			this.rightArm.pitch = -1.7f;
			this.rightArm.yaw = -0.55f;
			this.rightArm.roll = MathHelper.sin(age * 0.9f) * 0.45f;
			this.leftArm.pitch = -0.2f;
			this.head.pitch = -0.25f;
		} else if (an == AllenEntity.ANIM_WAVE) {
			this.rightArm.pitch = -3.0f;
			this.rightArm.roll = 0.2f + MathHelper.sin(age * 0.8f) * 0.45f;
		} else if (an == AllenEntity.ANIM_ANTENNA) {
			float d = MathHelper.sin(age * 0.5f) * 0.12f;
			this.rightArm.pitch = -2.85f + d;
			this.leftArm.pitch = -2.85f - d;
			this.rightArm.yaw = 0.5f;
			this.leftArm.yaw = -0.5f;
			this.head.roll = d;
		} else if (an == AllenEntity.ANIM_SNIFF) {
			bend(0.55f);
			this.head.pitch = 0.15f + MathHelper.sin(age * 0.4f) * 0.08f;
			this.rightArm.pitch = 0.2f;
			this.leftArm.pitch = 0.2f;
		} else if (an == AllenEntity.ANIM_STUCK) {
			float d = MathHelper.sin(age * 1.25f);
			this.rightArm.pitch = -2.9f;
			this.leftArm.pitch = -2.9f;
			this.rightArm.roll = 0.4f + d * 0.35f;
			this.leftArm.roll = -0.4f + d * 0.35f;
			this.head.roll = d * 0.15f;
			this.head.pitch = -0.2f;
			this.body.yaw = -d * 0.08f;
		}

		int lp = e.getLoungePose();
		if (lp == 1) { // de barriga pra cima, mãos atrás da cabeça, pé balançando
			this.rightArm.pitch = -2.9f;
			this.leftArm.pitch = -2.9f;
			this.rightArm.yaw = 0.5f;
			this.leftArm.yaw = -0.5f;
			this.rightLeg.yaw = 0.15f;
			this.leftLeg.yaw = -0.15f;
			this.leftLeg.pitch = -0.1f + MathHelper.sin(age * 0.07f) * 0.15f;
			this.head.pitch = 0.1f;
			this.head.yaw = 0f;
		} else if (lp == 2) { // de bruços, balançando os pés pra cima
			float k = MathHelper.sin(age * 0.12f) * 0.28f;
			this.rightLeg.pitch = 1.15f + k;
			this.leftLeg.pitch = 1.15f - k;
			this.rightArm.pitch = -1.2f;
			this.leftArm.pitch = -1.2f;
			this.rightArm.yaw = 0.35f;
			this.leftArm.yaw = -0.35f;
			this.head.pitch = -1.15f;
			this.head.roll = MathHelper.sin(age * 0.05f) * 0.05f;
		} else if (lp == 3) { // empinade: tronco dobrado, bumbum pro alto
			bend(1.25f);
			this.rightArm.pitch = 0.15f;
			this.leftArm.pitch = 0.15f;
			this.head.yaw = 0.5f;
			this.rightLeg.pitch = 0.0f;
			this.leftLeg.pitch = 0.0f;
			float wob = MathHelper.sin(age * 0.2f) * 0.04f;
			this.body.pitch += wob;
		} else if (lp == 4) { // sentade, balançando as pernas
			this.rightLeg.pitch = -1.45f + MathHelper.sin(age * 0.1f) * 0.12f;
			this.leftLeg.pitch = -1.45f - MathHelper.sin(age * 0.1f) * 0.12f;
			this.rightLeg.yaw = 0.12f;
			this.leftLeg.yaw = -0.12f;
			this.rightArm.pitch = 0.35f;
			this.leftArm.pitch = 0.35f;
			this.rightArm.roll = 0.12f;
			this.leftArm.roll = -0.12f;
		}

		this.hat.copyTransform(this.head);
		this.jacket.copyTransform(this.body);
		this.leftSleeve.copyTransform(this.leftArm);
		this.rightSleeve.copyTransform(this.rightArm);
		this.leftPants.copyTransform(this.leftLeg);
		this.rightPants.copyTransform(this.rightLeg);
	}
}
