package com.allenmod.allen;

import com.allenmod.allen.entity.AllenEntity;
import com.allenmod.allen.net.CommandPayload;
import com.allenmod.allen.net.OpenMenuPayload;
import com.allenmod.allen.util.AllenLines;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.TypeFilter;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AllenMod implements ModInitializer {
	public static final String MOD_ID = "allen";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModEntities.register();
		ModSounds.register();
		ModItems.register();
		AllenLines.load();
		FabricDefaultAttributeRegistry.register(ModEntities.ALLEN, AllenEntity.createAllenAttributes());

		PayloadTypeRegistry.playS2C().register(OpenMenuPayload.ID, OpenMenuPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(com.allenmod.allen.net.HugFxPayload.ID, com.allenmod.allen.net.HugFxPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(CommandPayload.ID, CommandPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(CommandPayload.ID, (payload, context) -> {
			ServerPlayerEntity player = context.player();
			if (player.getWorld().getEntityById(payload.entityId()) instanceof AllenEntity a
					&& a.isOwner(player) && a.squaredDistanceTo(player) < 20 * 20) {
				a.handleCommand(payload.action(), player);
			}
		});

		registerEvents();
		registerCommands();
	}

		public static List<? extends AllenEntity> ownedBy(ServerWorld world, ServerPlayerEntity player) {
		return world.getEntitiesByType(TypeFilter.instanceOf(AllenEntity.class),
				a -> player.getUuid().equals(a.getOwnerUuid()));
	}

	private void registerEvents() {
		// o dono matou alguma coisa
		ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killed) -> {
			if (entity instanceof ServerPlayerEntity p) {
				for (AllenEntity a : ownedBy(world, p)) {
					if (a.squaredDistanceTo(p) < 40 * 40 && killed instanceof LivingEntity le) a.onOwnerKilled(le);
				}
			}
		});
		// o dono morreu
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayerEntity p) {
				for (AllenEntity a : ownedBy(p.getServerWorld(), p)) a.onOwnerDied();
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldP, newP, alive) -> {
			for (AllenEntity a : ownedBy(newP.getServerWorld(), newP)) a.onOwnerRespawned();
		});
		// o dono mudou de dimensão: elu fica no Overworld, reclamando por "rádio alienígena"
		ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
			if (destination.getRegistryKey().equals(World.NETHER)) {
				for (AllenEntity a : ownedBy(origin, player)) {
					String line = com.allenmod.allen.util.AllenLines.pick("nether_radio", a.getRandom());
					if (line != null) {
						player.sendMessage(Text.literal("Allen (rádio alien) » ").formatted(Formatting.GREEN, Formatting.BOLD)
								.append(Text.literal(line.replaceAll("^\\{\\w+}", "")).formatted(Formatting.GOLD)), false);
					}
				}
			}
		});
	}

	private void registerCommands() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(CommandManager.literal("allen")
					.then(CommandManager.literal("emote").requires(s -> s.hasPermissionLevel(2))
							.then(CommandManager.argument("emocao", StringArgumentType.word())
									.suggests((c, b) -> {
										for (Emotion e : Emotion.values()) b.suggest(e.key());
										return b.buildFuture();
									})
									.executes(c -> {
										ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
										AllenEntity a = AllenEntity.nearest(p.getWorld(), p.getPos(), 32);
										Emotion em = Emotion.byName(StringArgumentType.getString(c, "emocao"));
										if (a == null || em == null) {
											c.getSource().sendError(Text.literal("Nenhum Allen por perto ou emoção inválida."));
											return 0;
										}
										a.emote(em, 400);
										return 1;
									})))
					.then(CommandManager.literal("hug").requires(s -> s.hasPermissionLevel(2))
							.executes(c -> {
								ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
								AllenEntity a = AllenEntity.nearest(p.getWorld(), p.getPos(), 32);
								if (a == null) return 0;
								a.boostJoy(1.5f);
								return 1;
							}))
					.then(CommandManager.literal("butt")
							.then(CommandManager.argument("valor", FloatArgumentType.floatArg(0.3f, 18f))
									.executes(c -> {
										AllenEntity a = near(c.getSource().getPlayerOrThrow());
										if (a == null) return 0;
										a.setButtSize(FloatArgumentType.getFloat(c, "valor"));
										return 1;
									})))
					.then(CommandManager.literal("bust")
							.then(CommandManager.literal("size")
									.then(CommandManager.argument("valor", FloatArgumentType.floatArg(0.3f, 18f))
											.executes(c -> {
												AllenEntity a = near(c.getSource().getPlayerOrThrow());
												if (a == null) return 0;
												a.setBustSize(FloatArgumentType.getFloat(c, "valor"));
												return 1;
											})))
							.then(CommandManager.literal("perk")
									.then(CommandManager.argument("valor", FloatArgumentType.floatArg(0f, 1f))
											.executes(c -> {
												AllenEntity a = near(c.getSource().getPlayerOrThrow());
												if (a == null) return 0;
												a.setBustPerk(FloatArgumentType.getFloat(c, "valor"));
												return 1;
											})))));
		});
	}

	private static AllenEntity near(ServerPlayerEntity p) {
		AllenEntity a = AllenEntity.nearest(p.getWorld(), p.getPos(), 16);
		if (a == null) {
			p.sendMessage(Text.literal("Nenhum Allen por perto (16 blocos)."), false);
		}
		return a;
	}
}
