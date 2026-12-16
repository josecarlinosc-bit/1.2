package com.allenmod.allen.net;

import com.allenmod.allen.AllenMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Cliente -> servidor: uma ação escolhida no menu. */
public record CommandPayload(int entityId, int action) implements CustomPayload {
	public static final CustomPayload.Id<CommandPayload> ID = new CustomPayload.Id<>(Identifier.of(AllenMod.MOD_ID, "command"));
	public static final PacketCodec<RegistryByteBuf, CommandPayload> CODEC = PacketCodec.tuple(
			PacketCodecs.VAR_INT, CommandPayload::entityId,
			PacketCodecs.VAR_INT, CommandPayload::action,
			CommandPayload::new);

	// ids das ações (usados também pela tela)
	public static final int TOGGLE_STAY = 0;
	public static final int INVENTORY = 1;
	public static final int WOOD = 2;
	public static final int ORE = 3;
	public static final int CROPS = 4;
	public static final int STOP_TASK = 5;
	public static final int SET_HOME = 6;
	public static final int GO_HOME = 7;
	public static final int ASK_HUG = 8;
	public static final int WIGGLE = 9;
	public static final int WINK = 10;
	public static final int POUT = 11;
	public static final int POSE = 12;
	public static final int LOUNGE = 13;
	public static final int BUILD = 14;

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
