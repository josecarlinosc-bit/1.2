package com.allenmod.allen.client.render;

import com.allenmod.allen.Emotion;
import com.allenmod.allen.entity.AllenEntity;
import com.allenmod.allen.entity.AllenVisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Os três olhos (um em cima, dois embaixo), a boca e as bochechas são desenhados por código:
 * pupilas seguem o jogador, piscam, e mudam de formato conforme a emoção.
 */
public class AllenFaceFeature extends FeatureRenderer<AllenEntity, AllenModel> {
	private static final int SKIN = RenderUtil.argb(255, 147, 198, 140);
	private static final int WHITE = RenderUtil.argb(255, 245, 245, 250);
	private static final int PUPIL = RenderUtil.argb(255, 12, 5, 22);
	private static final int BROW = RenderUtil.argb(255, 0, 107, 49);
	private static final int MOUTH = RenderUtil.argb(255, 60, 20, 40);
	private static final int HEART = RenderUtil.argb(255, 255, 70, 120);
	private static final int STAR = RenderUtil.argb(255, 120, 255, 230);
	private static final int TEAR = RenderUtil.argb(255, 110, 170, 255);
	private static final float FRONT = -4.0f;
	// centros dos olhos no rosto (px de modelo): [x, y]
	private static final float[][] EYES = {{0f, -4f}, {-2f, -2f}, {2f, -2f}};

	public AllenFaceFeature(FeatureRendererContext<AllenEntity, AllenModel> context) {
		super(context);
	}

	@Override
	public void render(MatrixStack matrices, VertexConsumerProvider vcp, int light, AllenEntity e, float limbAngle,
			float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
		if (e.isInvisible()) return;
		AllenVisuals v = e.getVisuals();
		Emotion em = e.getEmotion();
		boolean tsun = em == Emotion.TSUNDERE;
		if (tsun) em = Emotion.ANGRY;           // sobrancelhas bravas (+ bochechas vermelhas pelo blush)
		else if (em == Emotion.SURPRISED) em = Emotion.SCARED; // olhos arregalados e boquinha de "o"
		int overlay = OverlayTexture.DEFAULT_UV;

		// -- olhar: acompanha o jogador mais próximo, com um pouco de "olhar solto"
		float gx = AllenVisuals.lerp(v.pGazeX, v.gazeX, tickDelta) * 0.35f;
		float gy = AllenVisuals.lerp(v.pGazeY, v.gazeY, tickDelta) * 0.35f;
		PlayerEntity pl = e.getWorld().getClosestPlayer(e, 10.0);
		if (pl != null && !e.isSleeping()) {
			Vec3d d = pl.getEyePos().subtract(e.getEyePos());
			float yawT = (float) (MathHelper.atan2(d.z, d.x) * 57.2957795) - 90f;
			float bodyYaw = MathHelper.lerpAngleDegrees(tickDelta, e.prevBodyYaw, e.bodyYaw);
			float rel = MathHelper.wrapDegrees(yawT - bodyYaw) - headYaw;
			float pitchT = (float) -(MathHelper.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 57.2957795);
			float relP = pitchT - headPitch;
			gx = -MathHelper.clamp(rel / 35f, -1f, 1f) * 0.5f;
			gy = MathHelper.clamp(relP / 35f, -1f, 1f) * 0.5f;
		}
		if (tsun) { gx = 0.55f; gy = 0.1f; } // desvia o olhar: "não olhei!"
		if (em == Emotion.EMBARRASSED) { gx = (e.age % 80 < 40 ? 0.5f : -0.5f); gy = 0.3f; }
		if (em == Emotion.SAD) gy = 0.5f;

		// -- pálpebras
		float lid = switch (em) {
			case SLEEPY -> 0.55f;
			case HOT -> 0.38f;
			case SAD -> 0.2f;
			default -> 0f;
		};
		if (e.isSleeping()) lid = 1f;
		lid = Math.max(lid, AllenVisuals.lerp(v.pBlink, v.blink, tickDelta));

		matrices.push();
		getContextModel().head.rotate(matrices);
		MatrixStack.Entry en = matrices.peek();
		VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(AllenRenderer.PIXEL));
		boolean pat = e.getPatTicks() > 0;

		for (int i = 0; i < 3; i++) {
			float cx = EYES[i][0], cy = EYES[i][1];
			int side = i == 0 ? 0 : (i == 1 ? -1 : 1);
			drawEye(en, vc, em, pat, lid, cx, cy, side, gx, gy, light, overlay, v, e, tickDelta);
		}
		drawMouth(en, vc, em, pat, light, overlay, e);

		// bochechas (translúcidas)
		float blush = AllenVisuals.lerp(v.pBlush, v.blush, tickDelta);
		if (blush > 0.02f) {
			VertexConsumer tv = vcp.getBuffer(RenderLayer.getEntityTranslucent(AllenRenderer.PIXEL));
			int bc = RenderUtil.argb((int) (170 * Math.min(1f, blush)), 255, 90, 120);
			RenderUtil.rect(en, tv, -3.9f, -1.0f, -2.2f, -0.2f, FRONT - 0.12f, bc, light, overlay);
			RenderUtil.rect(en, tv, 2.2f, -1.0f, 3.9f, -0.2f, FRONT - 0.12f, bc, light, overlay);
		}
		matrices.pop();
	}

	private void drawEye(MatrixStack.Entry en, VertexConsumer vc, Emotion em, boolean pat, float lid, float cx, float cy,
			int side, float gx, float gy, int light, int overlay, AllenVisuals v, AllenEntity e, float td) {
		float zS = FRONT - 0.06f, zP = FRONT - 0.12f, zL = FRONT - 0.18f;
		float t = AllenVisuals.lerp(v.pTime, v.time, td);

		// piscadinha: olho da direita fecha em "^"
		if (e.getAnim() == AllenEntity.ANIM_WINK && side == 1) {
			RenderUtil.line(en, vc, cx - 1.0f, cy + 0.6f, cx, cy - 0.5f, 0.55f, zP, PUPIL, light, overlay);
			RenderUtil.line(en, vc, cx, cy - 0.5f, cx + 1.0f, cy + 0.6f, 0.55f, zP, PUPIL, light, overlay);
			return;
		}
		// olhos fechados felizes: "^ ^"
		if ((em == Emotion.HAPPY || pat) && lid < 0.9f && !e.isSleeping()) {
			RenderUtil.line(en, vc, cx - 1.0f, cy + 0.6f, cx, cy - 0.5f, 0.55f, zP, PUPIL, light, overlay);
			RenderUtil.line(en, vc, cx, cy - 0.5f, cx + 1.0f, cy + 0.6f, 0.55f, zP, PUPIL, light, overlay);
			return;
		}
		// vergonha: olhos espremidos "> <" (linhas inclinadas)
		if (em == Emotion.EMBARRASSED && lid < 0.9f) {
			float s = side == 0 ? 1f : side;
			RenderUtil.line(en, vc, cx - 1.0f, cy - 0.6f, cx + 1.0f * 0.2f, cy, 0.5f, zP, PUPIL, light, overlay);
			RenderUtil.line(en, vc, cx - 1.0f, cy + 0.6f, cx + 1.0f * 0.2f, cy, 0.5f, zP, PUPIL, light, overlay);
			return;
		}

		float sc = em == Emotion.SCARED ? 1.25f : 1f;
		float shake = em == Emotion.SCARED ? MathHelper.sin(t * 2.4f + cx) * 0.12f : 0f;
		float x0 = cx - sc + shake, x1 = cx + sc + shake, y0 = cy - sc, y1 = cy + sc;
		RenderUtil.rect(en, vc, x0, y0, x1, y1, zS, WHITE, light, overlay);

		float px = cx + gx + shake, py = cy + gy;
		switch (em) {
			case LOVE -> drawHeart(en, vc, px, py, zP, light, overlay);
			case EXCITED -> {
				float k = 0.75f + 0.15f * MathHelper.sin(t * 0.6f);
				RenderUtil.rect(en, vc, px - 0.25f, py - k, px + 0.25f, py + k, zP, STAR, light, overlay);
				RenderUtil.rect(en, vc, px - k, py - 0.25f, px + k, py + 0.25f, zP, STAR, light, overlay);
			}
			default -> {
				float ps = switch (em) {
					case SCARED -> 0.3f;
					case ANGRY -> 0.45f;
					default -> 0.5f;
				};
				RenderUtil.rect(en, vc, px - ps, py - ps, px + ps, py + ps, zP, PUPIL, light, overlay);
				RenderUtil.rect(en, vc, px - ps, py - ps, px - ps + 0.22f, py - ps + 0.22f, zP - 0.02f, WHITE, light, overlay);
			}
		}

		// sobrancelhas / pálpebras na cor da pele
		if (em == Emotion.ANGRY) {
			float in = side == 0 ? 0f : -side; // lado de dentro do olho
			float cover = 1.0f;
			if (side == 0) {
				RenderUtil.tri(en, vc, x0, y0, x1, y0, cx, y0 + cover * 1.2f, zL, SKIN, light, overlay);
			} else {
				float innerX = side < 0 ? x1 : x0, outerX = side < 0 ? x0 : x1;
				RenderUtil.tri(en, vc, outerX, y0, innerX, y0, innerX, y0 + cover * 1.6f, zL, SKIN, light, overlay);
			}
			RenderUtil.line(en, vc, x0 - 0.1f, side == 0 ? y0 - 0.1f : (side < 0 ? y0 - 0.3f : y0 + 0.2f),
					x1 + 0.1f, side == 0 ? y0 - 0.1f : (side < 0 ? y0 + 0.2f : y0 - 0.3f), 0.35f, zL - 0.02f, BROW, light, overlay);
		} else if (em == Emotion.SAD) {
			if (side != 0) {
				float innerX = side < 0 ? x1 : x0, outerX = side < 0 ? x0 : x1;
				RenderUtil.tri(en, vc, outerX, y0, innerX, y0, outerX, y0 + 1.1f, zL, SKIN, light, overlay);
			}
			// lágrima caindo
			float f = (t % 24f) / 24f;
			if (side != 0) {
				RenderUtil.rect(en, vc, cx - 0.2f, y1 + f * 2.2f, cx + 0.2f, y1 + f * 2.2f + 0.7f, zL, TEAR, light, overlay);
			}
		}
		if (lid > 0.01f) {
			RenderUtil.rect(en, vc, x0 - 0.05f, y0 - 0.05f, x1 + 0.05f, y0 + 2f * sc * lid, zL - 0.03f, SKIN, light, overlay);
		}
	}

	private void drawHeart(MatrixStack.Entry en, VertexConsumer vc, float cx, float cy, float z, int light, int overlay) {
		float c = 0.55f;
		float ox = cx - 1.5f * c, oy = cy - 1.5f * c;
		int[][] cells = {{0, 0}, {2, 0}, {0, 1}, {1, 1}, {2, 1}, {1, 2}};
		for (int[] cell : cells) {
			RenderUtil.rect(en, vc, ox + cell[0] * c, oy + cell[1] * c, ox + (cell[0] + 1) * c, oy + (cell[1] + 1) * c, z, HEART, light, overlay);
		}
	}

	private void drawMouth(MatrixStack.Entry en, VertexConsumer vc, Emotion em, boolean pat, int light, int overlay, AllenEntity e) {
		float z = FRONT - 0.08f;
		float y = -0.85f;
		if (e.isSleeping()) {
			RenderUtil.line(en, vc, -0.5f, y, 0.5f, y, 0.3f, z, MOUTH, light, overlay);
			return;
		}
		if (pat) em = Emotion.HAPPY;
		switch (em) {
			case HAPPY, LOVE, EXCITED -> {
				RenderUtil.line(en, vc, -1.0f, y - 0.35f, -0.4f, y + 0.1f, 0.3f, z, MOUTH, light, overlay);
				RenderUtil.line(en, vc, -0.4f, y + 0.1f, 0.4f, y + 0.1f, 0.3f, z, MOUTH, light, overlay);
				RenderUtil.line(en, vc, 0.4f, y + 0.1f, 1.0f, y - 0.35f, 0.3f, z, MOUTH, light, overlay);
			}
			case SAD -> {
				RenderUtil.line(en, vc, -0.9f, y + 0.25f, -0.3f, y - 0.1f, 0.3f, z, MOUTH, light, overlay);
				RenderUtil.line(en, vc, -0.3f, y - 0.1f, 0.3f, y - 0.1f, 0.3f, z, MOUTH, light, overlay);
				RenderUtil.line(en, vc, 0.3f, y - 0.1f, 0.9f, y + 0.25f, 0.3f, z, MOUTH, light, overlay);
			}
			case ANGRY -> {
				RenderUtil.line(en, vc, -1.0f, y, -0.3f, y + 0.12f, 0.3f, z, MOUTH, light, overlay);
				RenderUtil.line(en, vc, -0.3f, y + 0.12f, 0.3f, y - 0.12f, 0.3f, z, MOUTH, light, overlay);
				RenderUtil.line(en, vc, 0.3f, y - 0.12f, 1.0f, y, 0.3f, z, MOUTH, light, overlay);
			}
			case SCARED -> RenderUtil.rect(en, vc, -0.45f, y - 0.5f, 0.45f, y + 0.4f, z, MOUTH, light, overlay);
			case EMBARRASSED -> {
				float w = MathHelper.sin(e.age * 0.6f) * 0.15f;
				RenderUtil.line(en, vc, -1.0f, y, -0.5f, y - 0.25f + w, 0.3f, z, MOUTH, light, overlay);
				RenderUtil.line(en, vc, -0.5f, y - 0.25f + w, 0.0f, y, 0.3f, z, MOUTH, light, overlay);
				RenderUtil.line(en, vc, 0.0f, y, 0.5f, y - 0.25f + w, 0.3f, z, MOUTH, light, overlay);
				RenderUtil.line(en, vc, 0.5f, y - 0.25f + w, 1.0f, y, 0.3f, z, MOUTH, light, overlay);
			}
			case HOT -> RenderUtil.rect(en, vc, -0.6f, y - 0.3f, 0.6f, y + 0.25f, z, MOUTH, light, overlay);
			default -> RenderUtil.line(en, vc, -0.7f, y, 0.7f, y, 0.3f, z, MOUTH, light, overlay);
		}
	}
}
