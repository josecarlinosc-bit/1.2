package com.allenmod.allen.net;

import com.allenmod.allen.AllenMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Servidor -> cliente: abre o menu de comandos do Allen. */
public record OpenMenuPayload(int entityId) implements CustomPayload {
	public static final CustomPayload.Id<OpenMenuPayload> ID = new CustomPayload.Id<>(Identifier.of(AllenMod.MOD_ID, "open_menu"));
	public static final PacketCodec<RegistryByteBuf, OpenMenuPayload> CODEC =
			PacketCodec.tuple(PacketCodecs.VAR_INT, OpenMenuPayload::entityId, OpenMenuPayload::new);

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
