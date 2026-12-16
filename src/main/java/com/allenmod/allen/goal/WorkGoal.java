package com.allenmod.allen.goal;

import com.allenmod.allen.Task;
import com.allenmod.allen.entity.AllenEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Trabalho autônomo: cortar árvores, minerar minérios expostos ou colher plantações maduras
 * (replantando). Tudo vai pro inventário do Allen; ferramentas gastam durabilidade.
 */
public class WorkGoal extends Goal {
	private static final TagKey<net.minecraft.block.Block> C_ORES = TagKey.of(RegistryKeys.BLOCK, Identifier.of("c", "ores"));

	private final AllenEntity allen;
	private final ArrayList<BlockPos> queue = new ArrayList<>();
	private final Map<BlockPos, Long> ignored = new HashMap<>();

	private Task activeTask = Task.NONE;
	private BlockPos target;
	private BlockPos navPos;
	private BlockPos treeBase;
	private int progress;
	private int needed;
	private int repath;
	private int stuck;
	private int searchCooldown;
	private int sweepTicks;
	private boolean sweeping;
	private int harvested;

	public WorkGoal(AllenEntity allen) {
		this.allen = allen;
		setControls(EnumSet.of(Control.MOVE, Control.LOOK));
	}

	// ------------------------------------------------------------ ciclo de vida
	@Override
	public boolean canStart() {
		Task t = allen.getTask();
		if (t == Task.NONE || allen.isStaying() || allen.isSleeping() || allen.isHugging() || allen.isGoingHome()) return false;
		if (allen.getTarget() != null) return false;
		PlayerEntity owner = allen.getOwner();
		if (owner == null || allen.squaredDistanceTo(owner) > 40 * 40) return false;
		if (searchCooldown > 0) {
			searchCooldown--;
			return false;
		}
		if (!prepareTool(t, true)) {
			searchCooldown = 300;
			return false;
		}
		if (!findTargets(t, owner)) {
			searchCooldown = 160;
			allen.say("task_none_found", 3000);
			allen.stowMainHand();
			return false;
		}
		return true;
	}

	@Override
	public boolean shouldContinue() {
		if (allen.getTask() != activeTask || allen.isStaying() || allen.isSleeping() || allen.isHugging() || allen.getTarget() != null) return false;
		PlayerEntity owner = allen.getOwner();
		if (owner == null || allen.squaredDistanceTo(owner) > 48 * 48) return false;
		return target != null || !queue.isEmpty() || sweeping;
	}

	@Override
	public void start() {
		activeTask = allen.getTask();
		progress = 0;
		stuck = 0;
		repath = 0;
		sweeping = false;
		sweepTicks = 0;
		harvested = 0;
		target = null;
	}

	@Override
	public void stop() {
		clearBreaking();
		allen.getNavigation().stop();
		allen.stowMainHand();
		queue.clear();
		target = null;
		if (harvested > 0) allen.say(allen.getTask() == Task.NONE ? "task_done" : "task_batch_done", 1200);
		searchCooldown = 40;
	}

	// ------------------------------------------------------------ ferramentas
	private boolean prepareTool(Task t, boolean announce) {
		switch (t) {
			case WOOD -> {
				if (!allen.equipTool(ItemTags.AXES) && announce) allen.say("task_no_axe", 3000);
				return true; // dá pra cortar na mão (devagar)
			}
			case ORE -> {
				if (!allen.equipTool(ItemTags.PICKAXES)) {
					if (announce) allen.say("task_no_pickaxe", 2400, true);
					return false;
				}
				return true;
			}
			default -> {
				allen.stowMainHand();
				return true;
			}
		}
	}

	// ------------------------------------------------------------ busca
	private boolean isCandidate(Task t, World w, BlockPos p, BlockState st) {
		switch (t) {
			case WOOD:
				return st.isIn(BlockTags.LOGS);
			case ORE:
				return isOre(st) && exposed(w, p) && !lavaNear(w, p);
			case CROPS:
				return st.getBlock() instanceof CropBlock c && c.isMature(st);
			default:
				return false;
		}
	}

	private static boolean isOre(BlockState st) {
		return st.isIn(C_ORES) || st.isIn(BlockTags.COAL_ORES) || st.isIn(BlockTags.IRON_ORES) || st.isIn(BlockTags.GOLD_ORES)
				|| st.isIn(BlockTags.COPPER_ORES) || st.isIn(BlockTags.DIAMOND_ORES) || st.isIn(BlockTags.EMERALD_ORES)
				|| st.isIn(BlockTags.LAPIS_ORES) || st.isIn(BlockTags.REDSTONE_ORES);
	}

	private static boolean exposed(World w, BlockPos p) {
		for (Direction d : Direction.values()) {
			BlockPos n = p.offset(d);
			if (w.getBlockState(n).getCollisionShape(w, n).isEmpty() && w.getFluidState(n).isEmpty()) return true;
		}
		return false;
	}

	private static boolean lavaNear(World w, BlockPos p) {
		for (BlockPos q : BlockPos.iterate(p.add(-1, -1, -1), p.add(1, 1, 1))) {
			if (w.getFluidState(q).isIn(FluidTags.LAVA)) return true;
		}
		return false;
	}

	/** Árvore de verdade (com folhas naturais por perto), pra não destruir casas de madeira. */
	private static boolean naturalTree(World w, BlockPos log) {
		for (BlockPos q : BlockPos.iterate(log.add(-3, 0, -3), log.add(3, 8, 3))) {
			BlockState s = w.getBlockState(q);
			if (s.getBlock() instanceof LeavesBlock && !s.get(LeavesBlock.PERSISTENT)) return true;
		}
		return false;
	}

	private boolean findTargets(Task t, PlayerEntity owner) {
		World w = allen.getWorld();
		long now = w.getTime();
		ignored.values().removeIf(v -> now - v > 3000);
		queue.clear();
		target = null;
		navPos = null;
		treeBase = null;

		BlockPos origin = allen.getBlockPos();
		int rh = t == Task.ORE ? 12 : 14;
		int down = t == Task.ORE ? 8 : 5;
		int up = t == Task.ORE ? 8 : 9;
		double best = Double.MAX_VALUE;
		BlockPos bestPos = null;
		for (BlockPos p : BlockPos.iterate(origin.add(-rh, -down, -rh), origin.add(rh, up, rh))) {
			double d = origin.getSquaredDistance(p);
			if (d >= best) continue;
			BlockState st = w.getBlockState(p);
			if (st.isAir() || !isCandidate(t, w, p, st)) continue;
			if (ignored.containsKey(p)) continue;
			if (owner.squaredDistanceTo(Vec3d.ofCenter(p)) > 32 * 32) continue;
			if (t == Task.WOOD && !naturalTree(w, p)) continue;
			best = d;
			bestPos = p.toImmutable();
		}
		if (bestPos == null) return false;

		if (t == Task.WOOD) {
			// junta o tronco todo (e galhos) e corta de baixo pra cima
			Set<BlockPos> seen = new HashSet<>();
			ArrayDeque<BlockPos> open = new ArrayDeque<>();
			open.add(bestPos);
			seen.add(bestPos);
			List<BlockPos> cluster = new ArrayList<>();
			while (!open.isEmpty() && cluster.size() < 90) {
				BlockPos c = open.poll();
				cluster.add(c);
				for (BlockPos q : BlockPos.iterate(c.add(-1, -1, -1), c.add(1, 1, 1))) {
					if (!seen.contains(q) && w.getBlockState(q).isIn(BlockTags.LOGS)) {
						BlockPos qi = q.toImmutable();
						seen.add(qi);
						open.add(qi);
					}
				}
			}
			final BlockPos sortRef = bestPos;
			cluster.sort((a, b) -> a.getY() != b.getY() ? Integer.compare(a.getY(), b.getY())
										: Double.compare(a.getSquaredDistance(sortRef), b.getSquaredDistance(sortRef)));
			queue.addAll(cluster);
			treeBase = cluster.get(0);
			navPos = treeBase;
		} else {
			queue.add(bestPos);
		}
		return !queue.isEmpty();
	}

	private boolean stillValid(BlockPos p) {
		World w = allen.getWorld();
		BlockState st = w.getBlockState(p);
		return switch (activeTask) {
			case WOOD -> st.isIn(BlockTags.LOGS);
			case ORE -> isOre(st);
			case CROPS -> st.getBlock() instanceof CropBlock c && c.isMature(st);
			default -> false;
		};
	}

	// ------------------------------------------------------------ execução
	@Override
	public void tick() {
		if (sweeping) {
			sweep();
			return;
		}
		if (target == null) {
			if (queue.isEmpty()) {
				finishBatch();
				return;
			}
			target = queue.remove(0);
			progress = 0;
			needed = -1;
			stuck = 0;
			if (activeTask != Task.WOOD) navPos = target;
			if (activeTask == Task.ORE && !allen.getMainHandStack().isIn(ItemTags.PICKAXES) && !prepareTool(Task.ORE, true)) {
				allen.setTask(Task.NONE);
				queue.clear();
				target = null;
				return;
			}
		}
		if (!stillValid(target)) {
			clearBreaking();
			target = null;
			return;
		}

		Vec3d center = Vec3d.ofCenter(target);
		double reach = activeTask == Task.WOOD ? 6.2 : 4.2;
		if (allen.getEyePos().squaredDistanceTo(center) > reach * reach) {
			if (--repath <= 0) {
				repath = 10;
				BlockPos nav = navPos != null ? navPos : target;
				if (!allen.getNavigation().startMovingTo(nav.getX() + 0.5, nav.getY(), nav.getZ() + 0.5, 1.15)) stuck += 10;
			}
			if (++stuck > 220) {
				// não consegui chegar: ignora esse alvo por um tempo
				ignored.put(target, allen.getWorld().getTime());
				if (activeTask == Task.WOOD) queue.removeIf(q -> true); // desiste da árvore inteira
				clearBreaking();
				target = null;
			}
			return;
		}

		allen.getNavigation().stop();
		allen.getLookControl().lookAt(center.x, center.y, center.z);
		BlockState st = allen.getWorld().getBlockState(target);
		if (needed < 0) needed = breakTicks(st, target);
		progress++;
		if (progress % 5 == 0) allen.swingHand(Hand.MAIN_HAND);
		int stage = Math.min(9, (int) (10f * progress / needed));
		allen.getWorld().setBlockBreakingInfo(allen.getId(), target, stage);
		if (progress >= needed) {
			harvest(target, st);
			clearBreaking();
			target = null;
		}
	}

	private int breakTicks(BlockState st, BlockPos p) {
		ItemStack tool = allen.getMainHandStack();
		float hardness = st.getHardness(allen.getWorld(), p);
		if (hardness < 0) return 40;
		float speed = Math.max(1f, tool.getMiningSpeedMultiplier(st));
		boolean good = !st.isToolRequired() || tool.isSuitableFor(st);
		float ticks = hardness * (good ? 30f : 100f) / speed;
		return Math.max(6, Math.min(200, (int) ticks));
	}

	private void harvest(BlockPos p, BlockState st) {
		if (!(allen.getWorld() instanceof ServerWorld sw)) return;
		ItemStack tool = allen.getMainHandStack();
		BlockEntity be = sw.getBlockEntity(p);
		List<ItemStack> drops = Block.getDroppedStacks(st, sw, p, be, allen, tool);
		boolean crop = st.getBlock() instanceof CropBlock;
		sw.breakBlock(p, false, allen);
		if (crop) {
			sw.setBlockState(p, ((CropBlock) st.getBlock()).withAge(0)); // replanta de graça
		}
		for (ItemStack s : drops) allen.giveToInventory(s);
		if (!crop && !tool.isEmpty() && tool.isDamageable()) {
			tool.damage(1, allen, EquipmentSlot.MAINHAND);
		}
		harvested++;
		if (activeTask == Task.ORE) allen.say("ore_found", 600);
	}

	private void clearBreaking() {
		if (target != null) allen.getWorld().setBlockBreakingInfo(allen.getId(), target, -1);
	}

	private void finishBatch() {
		if (activeTask == Task.WOOD && treeBase != null) replant();
		sweeping = true;
		sweepTicks = 0;
	}

	/** Replanta uma muda onde a árvore começava, se tiver. */
	private void replant() {
		World w = allen.getWorld();
		BlockPos b = treeBase;
		treeBase = null;
		if (!w.getBlockState(b).isAir() || !w.getBlockState(b.down()).isIn(BlockTags.DIRT)) return;
		for (int i = 0; i < allen.getAllenInventory().size(); i++) {
			ItemStack s = allen.getAllenInventory().getStack(i);
			if (!s.isEmpty() && s.isIn(ItemTags.SAPLINGS) && s.getItem() instanceof BlockItem bi) {
				w.setBlockState(b, bi.getBlock().getDefaultState());
				s.decrement(1);
				allen.say("task_replant", 1800);
				return;
			}
		}
	}

	/** Recolhe itens soltos (mudas, maçãs, sementes) por alguns segundos. */
	private void sweep() {
		if (++sweepTicks > 100) {
			sweeping = false;
			return;
		}
		if (sweepTicks % 5 != 0) return;
		List<ItemEntity> items = allen.getWorld().getEntitiesByClass(ItemEntity.class, allen.getBoundingBox().expand(10, 4, 10), e -> e.isAlive());
		ItemEntity nearest = null;
		double bd = Double.MAX_VALUE;
		for (ItemEntity e : items) {
			double d = allen.squaredDistanceTo(e);
			if (d < bd) {
				bd = d;
				nearest = e;
			}
		}
		if (nearest == null) {
			if (sweepTicks > 40) sweeping = false;
			return;
		}
		if (bd < 2.0 * 2.0) {
			allen.giveToInventory(nearest.getStack().copy());
			nearest.discard();
		} else {
			allen.getNavigation().startMovingTo(nearest, 1.2);
		}
	}
}
