package com.allenmod.allen.client;

import com.allenmod.allen.ModEntities;
import com.allenmod.allen.client.render.AllenRenderer;
import com.allenmod.allen.client.screen.AllenMenuScreen;
import com.allenmod.allen.net.HugFxPayload;
import com.allenmod.allen.net.OpenMenuPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.entity.EmptyEntityRenderer;
import net.minecraft.util.math.MathHelper;

public class AllenClient implements ClientModInitializer {
	private static boolean hugFx;
	private static Perspective savedPerspective;
	private static int fxTicks;

	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(ModEntities.ALLEN, AllenRenderer::new);
		EntityRendererRegistry.register(ModEntities.HUG_CAM, EmptyEntityRenderer::new);
		ClientPlayNetworking.registerGlobalReceiver(OpenMenuPayload.ID,
				(payload, context) -> context.client().setScreen(new AllenMenuScreen(payload.entityId())));

		// Abraço "afogado": força 1ª pessoa (a câmera já foi movida pro meio do peito pelo servidor) e põe a tela debaixo d'água
		ClientPlayNetworking.registerGlobalReceiver(HugFxPayload.ID, (payload, context) -> {
			MinecraftClient mc = context.client();
			if (payload.on()) {
				if (!hugFx) savedPerspective = mc.options.getPerspective();
				hugFx = true;
				fxTicks = 0;
				mc.options.setPerspective(Perspective.FIRST_PERSON);
			} else if (hugFx) {
				hugFx = false;
				if (savedPerspective != null) mc.options.setPerspective(savedPerspective);
				savedPerspective = null;
			}
		});

		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (hugFx) {
				fxTicks++;
				if (mc.options.getPerspective() != Perspective.FIRST_PERSON) mc.options.setPerspective(Perspective.FIRST_PERSON);
			}
		});

		HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
			if (!hugFx) return;
			int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
			float t = fxTicks + tickCounter.getTickDelta(false);
			float ramp = MathHelper.clamp(t / 40f, 0f, 1f);
			float pulse = 0.5f + 0.5f * MathHelper.sin(t * 0.18f);
			int a = (int) (ramp * (70 + 25 * pulse));
			ctx.fill(0, 0, w, h, (a << 24) | 0x1b4fb0);
			// vinheta azul escura nas bordas
			int edge = (int) (ramp * 150);
			int ew = Math.max(20, w / 6), eh = Math.max(20, h / 6);
			int dark = (edge << 24) | 0x06204f;
			ctx.fillGradient(0, 0, w, eh, dark, 0x00000000);
			ctx.fillGradient(0, h - eh, w, h, 0x00000000, dark);
		});
	}
}
