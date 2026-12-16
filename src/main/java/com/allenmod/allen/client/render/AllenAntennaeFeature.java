package com.allenmod.allen.client.render;

import com.allenmod.allen.Emotion;
import com.allenmod.allen.entity.AllenEntity;
import com.allenmod.allen.entity.AllenVisuals;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.joml.Vector3f;

/**
 * Duas antenas 3D de 4 segmentos + bulbo brilhante. A pose vem da emoção (curvatura, abertura, balanço,
 * cor da ponta) e da inércia do movimento; no carinho elas "dançam".
 */
public class AllenAntennaeFeature extends FeatureRenderer<AllenEntity, AllenModel> {
	private static final int SEGMENTS = 4;
	private static final float SEG_LEN = 2.7f;
	private static final int STALK_A = RenderUtil.argb(255, 0, 159, 73);
	private static final int STALK_B = RenderUtil.argb(255, 0, 107, 49);

	public AllenAntennaeFeature(FeatureRendererContext<AllenEntity, AllenModel> context) {
		super(context);
	}

	@Override
	public void render(MatrixStack matrices, VertexConsumerProvider vcp, int light, AllenEntity e, float limbAngle,
			float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
		if (e.isInvisible()) return;
		AllenVisuals v = e.getVisuals();
		Emotion em = e.getEmotion();

		float t = AllenVisuals.lerp(v.pTime, v.time, tickDelta);
		float curl = AllenVisuals.lerp(v.pCurl, v.curl, tickDelta);
		float lean = AllenVisuals.lerp(v.pLean, v.lean, tickDelta);
		float splay = AllenVisuals.lerp(v.pSplay, v.splay, tickDelta);
		float lagP = AllenVisuals.lerp(v.pLagPitch, v.lagPitch, tickDelta);
		float lagR = AllenVisuals.lerp(v.pLagRoll, v.lagRoll, tickDelta);
		float swayAmp = v.swayAmp;
		float swaySpeed = v.swaySpeed;
		if (e.getPatTicks() > 0) { // carinho: antenas fazem festa
			swayAmp += 12f;
			swaySpeed += 0.5f;
			curl -= 12f;
			splay += 10f;
		}
		if (e.isSleeping()) {
			curl = Math.max(curl, 55f);
		}
		int overlay = LivingEntityRenderer.getOverlay(e, 0.0f);
		VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(AllenRenderer.PIXEL));

		float pulse = 0.82f + 0.18f * MathHelper.sin(t * 0.32f);
		if (em == Emotion.SCARED) pulse = 0.6f + 0.4f * (MathHelper.sin(t * 2.9f) > 0 ? 1f : 0f);
		if (em == Emotion.SLEEPY || e.isSleeping()) pulse *= 0.45f;
		int tip = RenderUtil.argb(255,
				MathHelper.clamp((int) (v.tipR * pulse), 0, 255),
				MathHelper.clamp((int) (v.tipG * pulse), 0, 255),
				MathHelper.clamp((int) (v.tipB * pulse), 0, 255));
		int tipCore = RenderUtil.argb(255,
				Math.min(255, (int) (v.tipR * pulse) + 60), Math.min(255, (int) (v.tipG * pulse) + 60), Math.min(255, (int) (v.tipB * pulse) + 60));

		for (int side = -1; side <= 1; side += 2) {
			matrices.push();
			getContextModel().head.rotate(matrices);
			MatrixStack.Entry en = matrices.peek();

			Vector3f p = new Vector3f(side * 2.2f, -8.2f, -1.2f);
			float phase = side > 0 ? 0f : 1.3f;
			Vector3f dir = new Vector3f();
			for (int i = 0; i < SEGMENTS; i++) {
				float g = i / (float) (SEGMENTS - 1);
				float pitchFwd = lean * (0.4f + 0.6f * g) - curl * (float) Math.pow(g, 1.4)
						+ lagP * g * 0.9f
						+ MathHelper.sin(t * swaySpeed * 1.6f + i * 0.75f + phase) * swayAmp * (0.3f + 0.7f * g) * 0.5f;
				float outward = splay * (0.5f + 0.5f * g) + curl * 0.45f * (float) Math.pow(g, 1.4)
						+ MathHelper.sin(t * swaySpeed * 1.3f + i * 0.6f + phase + 1.1f) * swayAmp * g * 0.6f;
				if (v.jitter > 0.01f) {
					pitchFwd += MathHelper.sin(t * 2.3f + i * 5.1f + phase * 3f) * v.jitter * g;
					outward += MathHelper.sin(t * 3.1f + i * 4.3f + phase * 2f) * v.jitter * g;
				}
				float lateral = lagR * g * 0.8f;
				float p1 = pitchFwd * MathHelper.RADIANS_PER_DEGREE;
				float o1 = outward * MathHelper.RADIANS_PER_DEGREE;
				float l1 = lateral * MathHelper.RADIANS_PER_DEGREE;
				dir.set(side * MathHelper.sin(o1) * MathHelper.cos(p1) + MathHelper.sin(l1),
						-MathHelper.cos(o1) * MathHelper.cos(p1),
						-MathHelper.sin(p1));
				dir.normalize();
				Vector3f next = new Vector3f(p).fma(SEG_LEN, dir);
				float w0 = 1.0f - 0.12f * i, w1 = 1.0f - 0.12f * (i + 1);
				RenderUtil.tube(en, vc, p, next, w0, w1, (i % 2 == 0) ? STALK_A : STALK_B, light, overlay);
				p = next;
			}
			// bulbo brilhante (luz máxima)
			Vector3f c = new Vector3f(p).fma(0.9f, dir);
			RenderUtil.box(en, vc, c.x - 1.1f, c.y - 1.1f, c.z - 1.1f, c.x + 1.1f, c.y + 1.1f, c.z + 1.1f, tip,
					LightmapTextureManager.MAX_LIGHT_COORDINATE, overlay);
			RenderUtil.box(en, vc, c.x - 0.5f, c.y - 0.5f, c.z - 1.25f, c.x + 0.5f, c.y + 0.5f, c.z - 0.9f, tipCore,
					LightmapTextureManager.MAX_LIGHT_COORDINATE, overlay);
			matrices.pop();
		}
	}
}
