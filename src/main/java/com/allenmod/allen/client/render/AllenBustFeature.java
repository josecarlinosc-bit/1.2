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
import org.joml.Vector3f;

/**
 * Busto REDONDO (elipsoides suaves, estilo anime) com física própria. Inspirado nas ideias do FGM Plus
 * (malha redonda, firmeza/"perk" e escala por eixo), mas é código original: o FGM Plus só funciona em jogadores.
 */
public class AllenBustFeature extends FeatureRenderer<AllenEntity, AllenModel> {
	static final int SKIN = RenderUtil.argb(255, 147, 198, 140);
	static final int CUP = RenderUtil.argb(255, 31, 220, 180);
	static final int CUP_DARK = RenderUtil.argb(255, 3, 164, 129);
	static final int STRAP = RenderUtil.argb(255, 12, 5, 22);

	public AllenBustFeature(FeatureRendererContext<AllenEntity, AllenModel> context) {
		super(context);
	}

	@Override
	public void render(MatrixStack matrices, VertexConsumerProvider vcp, int light, AllenEntity e, float limbAngle,
			float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
		if (e.isInvisible()) return;
		AllenVisuals v = e.getVisuals();
		float size = MathHelper.clamp(e.getBustSize(), 0.3f, 18f);
		float g = (float) Math.pow(size, 0.8);
		float perk = MathHelper.clamp(e.getBustPerk(), 0f, 1f);
		boolean armor = !e.getEquippedStack(EquipmentSlot.CHEST).isEmpty();

		// cheio e redondo (referência: busto grande e cheio de modelos de jogadora), bem juntinho no meio
		float rx = 2.0f + 0.40f * g;
		float ry = 2.3f + 0.55f * g;
		float rz = (2.2f + 0.70f * g) * (armor ? 0.45f : 1f);
		float cx = Math.min(2.0f, rx * 0.8f);
		float cy = 4.9f + 0.1f * g - 0.8f * perk;
		float cz = -2f + 0.28f * rz; // 28% afundado no peito, o resto pra fora

		float bounce = AllenVisuals.lerp(v.pBounce, v.bounce, tickDelta);
		float sway = AllenVisuals.lerp(v.pSway, v.sway, tickDelta);
		float squish = AllenVisuals.lerp(v.pSquish, v.squish, tickDelta);

		int overlay = LivingEntityRenderer.getOverlay(e, 0.0f);
		VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(AllenRenderer.PIXEL));

		RenderUtil.ColorFn fn = (nx, ny, nz) -> {
			float front = -nz, up = -ny;
			if (front > 0.15f && up < 0.52f) return front < 0.32f ? CUP_DARK : CUP;
			return SKIN;
		};

		for (int side = -1; side <= 1; side += 2) {
			matrices.push();
			getContextModel().body.rotate(matrices);
			// pivô no ponto de fixação (topo do peito) para a mola balançar de forma natural
			matrices.translate(side * cx * RenderUtil.S, (cy - ry * 0.6f) * RenderUtil.S, cz * RenderUtil.S);
			matrices.translate(side * sway * 0.12f * RenderUtil.S, bounce * 0.9f * RenderUtil.S, 0);
			matrices.multiply(RotationAxis.POSITIVE_X.rotation(bounce * 0.14f));
			matrices.multiply(RotationAxis.POSITIVE_Z.rotation(sway * 0.09f * side));
			matrices.scale(1f + 0.10f * squish, 1f - 0.12f * squish, 1f - 0.55f * squish);
			matrices.translate(0, ry * 0.6f * RenderUtil.S, 0);
			MatrixStack.Entry en = matrices.peek();
			RenderUtil.ellipsoid(en, vc, 0, 0, 0, rx, ry, rz, 20, 14, light, overlay, fn);
			matrices.pop();
		}

		// alças do biquíni (pescoço) e faixa das costas
		matrices.push();
		getContextModel().body.rotate(matrices);
		MatrixStack.Entry en = matrices.peek();
		float topY = Math.max(0.6f, cy - ry * 0.85f);
		for (int side = -1; side <= 1; side += 2) {
			RenderUtil.tube(en, vc, new Vector3f(side * (cx - 0.2f), topY + 0.4f, -2.25f), new Vector3f(side * 1.05f, -0.2f, -2.1f),
					0.45f, 0.45f, STRAP, light, overlay);
			RenderUtil.tube(en, vc, new Vector3f(side * 1.05f, -0.2f, -2.1f), new Vector3f(side * 1.05f, -0.2f, 2.1f),
					0.45f, 0.45f, STRAP, light, overlay);
		}
		RenderUtil.box(en, vc, -4.06f, cy + ry * 0.55f, -2.06f, 4.06f, cy + ry * 0.55f + 0.7f, 2.06f, CUP_DARK, light, overlay);
		matrices.pop();
	}
}
