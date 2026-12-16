package com.allenmod.allen.client.screen;

import com.allenmod.allen.net.CommandPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Menu de comandos do Allen (botão direito com a mão vazia no corpo; na cabeça é carinho!). */
public class AllenMenuScreen extends Screen {
	private final int entityId;

	public AllenMenuScreen(int entityId) {
		super(Text.translatable("screen.allen.menu"));
		this.entityId = entityId;
	}

	private void add(int col, int row, String key, int action) {
		int w = 120;
		int x = this.width / 2 - w - 3 + col * (w + 6);
		int y = y0() + row * 22;
		addDrawableChild(ButtonWidget.builder(Text.translatable(key), b -> {
			ClientPlayNetworking.send(new CommandPayload(entityId, action));
			close();
		}).dimensions(x, y, w, 20).build());
	}

	@Override
	protected void init() {
		add(0, 0, "menu.allen.stay", CommandPayload.TOGGLE_STAY);
		add(1, 0, "menu.allen.inventory", CommandPayload.INVENTORY);
		add(0, 1, "menu.allen.wood", CommandPayload.WOOD);
		add(1, 1, "menu.allen.ore", CommandPayload.ORE);
		add(0, 2, "menu.allen.crops", CommandPayload.CROPS);
		add(1, 2, "menu.allen.stop", CommandPayload.STOP_TASK);
		add(0, 3, "menu.allen.sethome", CommandPayload.SET_HOME);
		add(1, 3, "menu.allen.gohome", CommandPayload.GO_HOME);
		add(0, 4, "menu.allen.hug", CommandPayload.ASK_HUG);
		add(1, 4, "menu.allen.wiggle", CommandPayload.WIGGLE);
		add(0, 5, "menu.allen.wink", CommandPayload.WINK);
		add(1, 5, "menu.allen.pout", CommandPayload.POUT);
		add(0, 6, "menu.allen.pose", CommandPayload.POSE);
		add(1, 6, "menu.allen.lounge", CommandPayload.LOUNGE);
		add(0, 7, "menu.allen.build", CommandPayload.BUILD);
		addDrawableChild(ButtonWidget.builder(Text.translatable("menu.allen.close"), b -> close())
				.dimensions(this.width / 2 + 3, y0() + 7 * 22, 120, 20).build());
	}

	private int y0() {
		return Math.max(24, this.height / 2 - 92);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, y0() - 14, 0xFFFFFF);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
