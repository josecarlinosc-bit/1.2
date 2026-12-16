package com.allenmod.allen.client.render;

import com.allenmod.allen.AllenMod;
import com.allenmod.allen.entity.AllenEntity;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

public class AllenRenderer extends BipedEntityRenderer<AllenEntity, AllenModel> {
	public static final Identifier TEXTURE = Identifier.of(AllenMod.MOD_ID, "textures/entity/allen.png");
	public static final Identifier PIXEL = Identifier.of(AllenMod.MOD_ID, "textures/entity/pixel.png");

	public AllenRenderer(EntityRendererFactory.Context ctx) {
		super(ctx, new AllenModel(ctx.getPart(EntityModelLayers.PLAYER_SLIM)), 0.5f);
		this.addFeature(new ArmorFeatureRenderer<>(this,
				new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_INNER_ARMOR)),
				new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_OUTER_ARMOR)),
				ctx.getModelManager()));
		this.addFeature(new AllenBustFeature(this));
		this.addFeature(new AllenButtFeature(this));
		this.addFeature(new AllenAntennaeFeature(this));
		this.addFeature(new AllenFaceFeature(this));
	}

	@Override
	protected void setupTransforms(AllenEntity e, MatrixStack matrices, float animationProgress, float bodyYaw,
			float tickDelta, float scale) {
		super.setupTransforms(e, matrices, animationProgress, bodyYaw, tickDelta, scale);
		int pose = e.getLoungePose();
		// aqui: +y = pra cima, frente = -z. Deita o corpo em torno do centro do tronco.
		if (pose == 1) {          // de barriga pra cima (cabeça pra trás)
			matrices.translate(0.0f, 0.24f, 0.0f);
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90f));
			matrices.translate(0.0f, -0.9f, 0.0f);
		} else if (pose == 2) {   // de bruços
			matrices.translate(0.0f, 0.26f, 0.0f);
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90f));
			matrices.translate(0.0f, -0.9f, 0.0f);
		} else if (pose == 4) {   // sentade na beirada
			matrices.translate(0.0f, -0.62f, 0.0f);
		}
	}

	@Override
	public Identifier getTexture(AllenEntity entity) {
		return TEXTURE;
	}
}
