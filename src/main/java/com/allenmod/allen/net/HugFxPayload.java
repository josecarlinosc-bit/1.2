package com.allenmod.allen.net;

import com.allenmod.allen.AllenMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Servidor -> cliente: liga/desliga o efeito de "afogado no abraço" (visão em 1ª pessoa + tela de água). */
public record HugFxPayload(boolean on) implements CustomPayload {
	public static final CustomPayload.Id<HugFxPayload> ID = new CustomPayload.Id<>(Identifier.of(AllenMod.MOD_ID, "hug_fx"));
	public static final PacketCodec<RegistryByteBuf, HugFxPayload> CODEC =
			PacketCodec.tuple(PacketCodecs.BOOL, HugFxPayload::on, HugFxPayload::new);

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
