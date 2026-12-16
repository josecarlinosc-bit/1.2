package com.allenmod.allen.client.render;

import com.allenmod.allen.entity.AllenEntity;
import com.allenmod.allen.entity.AllenVisuals;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/**
 * Bumbum redondo com física própria (mola), a marquinha de nascença em estrela NO MEIO e o biquíni de baixo.
 * Ordem de desenho: pele das nádegas -> estrela (pele) -> biquíni por cima (casca ligeiramente maior).
 */
public class AllenButtFeature extends FeatureRenderer<AllenEntity, AllenModel> {
	private static final int SKIN = AllenBustFeature.SKIN;
	private static final int CUP = AllenBustFeature.CUP;
	private static final int CUP_DARK = AllenBustFeature.CUP_DARK;
	private static final int WHITE = RenderUtil.argb(255, 236, 244, 246);
	private static final int BLUE = RenderUtil.argb(255, 40, 120, 215);
	/** verde mais escuro que a pele: a marca de nascença */
	private static final int STAR = RenderUtil.argb(255, 98, 168, 128);

	public AllenButtFeature(FeatureRendererContext<AllenEntity, AllenModel> context) {
		super(context);
	}

	public static final net.minecraft.util.Identifier BUTT_TEX =
			net.minecraft.util.Identifier.of(com.allenmod.allen.AllenMod.MOD_ID, "textures/entity/butt.png");

	@Override
	public void render(MatrixStack matrices, VertexConsumerProvider vcp, int light, AllenEntity e, float limbAngle,
			float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
		if (e.isInvisible()) return;
		AllenVisuals v = e.getVisuals();
		float size = MathHelper.clamp(e.getButtSize(), 0.3f, 18f);
		float g = (float) Math.pow(size, 0.8);
		boolean armor = !e.getEquippedStack(EquipmentSlot.LEGS).isEmpty();

		// bumbum LARGO (quadris largos): bem maior que o corpo, estilo "enderwoman"
		float rx = 2.5f + 0.40f * g;
		float ry = 3.0f + 0.50f * g;
		float rz = (2.6f + 0.80f * g) * (armor ? 0.5f : 1f);
		float cx = Math.min(2.1f, rx * 0.72f), cy = 9.7f;
		float cz = 2.0f - 0.2f * rz;

		float bounce = AllenVisuals.lerp(v.pButtB, v.buttB, tickDelta);
		float sway = AllenVisuals.lerp(v.pButtS, v.buttS, tickDelta);
		float t = AllenVisuals.lerp(v.pTime, v.time, tickDelta);

		// rebolado: ações que "chamam atenção" balançam o quadril de um lado pro outro
		int an = e.getAnim();
		float wag = 0f, wagSpeed = 0.9f;
		if (an == AllenEntity.ANIM_WIGGLE) { wag = 1.0f; }
		else if (an == AllenEntity.ANIM_STUCK) { wag = 1.5f; wagSpeed = 1.25f; }
		else if (an == AllenEntity.ANIM_DANCE) { wag = 0.8f; wagSpeed = 0.7f; }
		float wagS = MathHelper.sin(t * wagSpeed) * wag;

		int overlay = LivingEntityRenderer.getOverlay(e, 0.0f);
		VertexConsumer skinVc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(BUTT_TEX));
		VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(AllenRenderer.PIXEL));
		AllenModel model = getContextModel();

		// as peças ficam presas ao QUADRIL (não ao tronco): na pose empinada o tronco dobra e o bumbum fica no lugar certo.
		// Elas acompanham só uma parte da inclinação do tronco, para o bumbum "subir" de forma natural.
		float tilt = model.body.pitch * 0.45f;

		for (int pass = 0; pass < 2; pass++) {
			for (int side = -1; side <= 1; side += 2) {
				matrices.push();
				pelvis(matrices, tilt, wagS, model.body.yaw);
				matrices.translate(side * cx * RenderUtil.S + side * (sway * 0.25f + wagS * 0.5f) * RenderUtil.S,
						(cy + (bounce * 0.8f) + side * wagS * 0.5f) * RenderUtil.S, cz * RenderUtil.S);
				matrices.multiply(RotationAxis.POSITIVE_X.rotation(-bounce * 0.12f));
				MatrixStack.Entry en = matrices.peek();
				if (pass == 0) {
					// pele com a estrela de nascença como TEXTURA (projeção de trás), entre as nádegas
					RenderUtil.ellipsoidTex(en, skinVc, side * cx + side * (sway * 0.25f + wagS * 0.5f), cy + bounce * 0.8f + side * wagS * 0.5f,
							rx, ry, -rz, 22, 16, light, overlay);
				} else {
					// biquíni cavado: casca um pouco maior, por cima da pele (e da estrela)
					RenderUtil.ellipsoid(en, vc, 0, 0, 0, rx + 0.14f, ry + 0.14f, -(rz + 0.14f), 22, 16, light, overlay,
							(nx, ny, nz) -> {
								float up = -ny;
								if (nz < -0.35f) return 0;
								if (up > 0.18f || up < -0.40f) return 0;
								if (up > 0.08f) return WHITE;
								if (up > 0.0f) return BLUE;
								return CUP;
							});
				}
				matrices.pop();
			}
		}

		// peças fixas do biquíni (quadril): faixa e painel frontal
		matrices.push();
		pelvis(matrices, tilt, wagS, model.body.yaw);
		MatrixStack.Entry en = matrices.peek();
		float z0 = -2.06f;
		RenderUtil.box(en, vc, -4.06f, 9.1f, z0, 4.06f, 9.55f, 2.06f, WHITE, light, overlay);
		RenderUtil.box(en, vc, -4.07f, 9.55f, -2.07f, 4.07f, 9.85f, 2.07f, BLUE, light, overlay);
		RenderUtil.box(en, vc, -4.06f, 9.85f, z0, 4.06f, 10.6f, -1.8f, CUP, light, overlay);
		RenderUtil.box(en, vc, -3.0f, 10.6f, z0, 3.0f, 11.4f, -1.8f, CUP, light, overlay);
		RenderUtil.box(en, vc, -1.7f, 11.4f, z0, 1.7f, 11.95f, -1.8f, CUP_DARK, light, overlay);
		matrices.pop();
	}

	/** Sistema de coordenadas do quadril (pivô em y=12), com inclinação parcial e balanço lateral. */
	private static void pelvis(MatrixStack m, float tilt, float wagS, float bodyYaw) {
		m.translate(0, 12 * RenderUtil.S, 0);
		m.multiply(RotationAxis.POSITIVE_X.rotation(tilt));
		m.multiply(RotationAxis.POSITIVE_Y.rotation(bodyYaw + wagS * 0.30f));
		m.multiply(RotationAxis.POSITIVE_Z.rotation(wagS * 0.06f));
		m.translate(0, -12 * RenderUtil.S, 0);
	}
}
