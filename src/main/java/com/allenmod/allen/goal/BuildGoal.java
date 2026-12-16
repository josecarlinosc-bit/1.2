package com.allenmod.allen.goal;

import com.allenmod.allen.entity.AllenEntity;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.FallingBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

/**
 * Iniciativa própria: Allen constrói uma sombrinha 3x3 (4 pilares + teto) com os blocos da mochila,
 * porque o calor do Overworld é demais. Precisa de pelo menos 21 blocos iguais.
 */
public class BuildGoal extends Goal {
	private static final int NEEDED = 21;

	private final AllenEntity allen;
	private final List<BlockPos> plan = new ArrayList<>();
	private BlockPos origin;
	private Block block;
	private int index;
	private int cooldown;
	private int stuck;
	private int shade;
	private boolean done;

	public BuildGoal(AllenEntity allen) {
		this.allen = allen;
		setControls(EnumSet.of(Control.MOVE, Control.LOOK));
	}

	@Override
	public boolean canStart() {
		if (allen.getHobby() != AllenEntity.Hobby.BUILD || allen.getTarget() != null || allen.isSleeping()
				|| allen.isHugging() || allen.isLounging()) return false;
		Block b = pickBlock();
		if (b == null) {
			allen.say("build_no_blocks", 3000, true);
			allen.setHobby(AllenEntity.Hobby.NONE);
			return false;
		}
		BlockPos site = findSite();
		if (site == null) {
			allen.say("build_no_site", 3000, true);
			allen.setHobby(AllenEntity.Hobby.NONE);
			return false;
		}
		block = b;
		origin = site;
		plan.clear();
		for (int y = 0; y < 3; y++) {
			for (int dx = -1; dx <= 1; dx += 2) for (int dz = -1; dz <= 1; dz += 2) plan.add(origin.add(dx, y, dz));
		}
		for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) plan.add(origin.add(dx, 3, dz));
		return true;
	}

	@Override
	public boolean shouldContinue() {
		return !done && allen.getHobby() == AllenEntity.Hobby.BUILD && allen.getTarget() == null && !allen.isSleeping() && stuck < 900;
	}

	@Override
	public void start() {
		index = 0;
		cooldown = 0;
		stuck = 0;
		shade = 0;
		done = false;
		allen.say("build_start", 0, true);
	}

	@Override
	public void stop() {
		allen.getNavigation().stop();
		if (allen.getHobby() == AllenEntity.Hobby.BUILD) allen.setHobby(AllenEntity.Hobby.NONE);
		plan.clear();
	}

	@Override
	public void tick() {
		stuck++;
		World w = allen.getWorld();
		if (index >= plan.size()) {
			// pronto: fica um tempo na sombra
			if (shade == 0) {
				allen.say("build_done", 0, true);
				if (!allen.hasHomeHere()) allen.setHomeHere(origin.toImmutable());
			}
			allen.getNavigation().startMovingTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, 1.0);
			if (++shade > 300) done = true;
			return;
		}
		BlockPos p = plan.get(index);
		if (allen.getEyePos().squaredDistanceTo(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) > 4.6 * 4.6) {
			if (stuck % 10 == 0) allen.getNavigation().startMovingTo(origin.getX() + 0.5, origin.getY(), origin.getZ() - 2.5, 1.1);
			return;
		}
		allen.getNavigation().stop();
		allen.getLookControl().lookAt(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5);
		if (--cooldown > 0) return;
		BlockState cur = w.getBlockState(p);
		if (!cur.isAir() && !cur.isReplaceable()) { index++; return; }
		// não coloca bloco em cima de entidade (inclusive ele mesmo)
		if (!w.getOtherEntities(null, new Box(p), e -> e.isAlive()).isEmpty()) {
			cooldown = 10;
			if (stuck % 20 == 0) allen.getNavigation().startMovingTo(origin.getX() + 0.5, origin.getY(), origin.getZ() - 2.5, 1.1);
			return;
		}
		ItemStack s = findStack();
		if (s == null) { done = true; allen.say("build_no_blocks", 0, true); return; }
		BlockState st = block.getDefaultState();
		w.setBlockState(p, st, Block.NOTIFY_ALL);
		w.playSound(null, p, st.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0f, 0.9f);
		s.decrement(1);
		allen.swingHand(Hand.MAIN_HAND);
		index++;
		cooldown = 6;
	}

	// ---------------------------------------------------------------- helpers
	private static boolean usable(ItemStack s, World w) {
		if (s.isEmpty() || !(s.getItem() instanceof BlockItem bi)) return false;
		Block b = bi.getBlock();
		if (b instanceof BlockEntityProvider || b instanceof FallingBlock || b instanceof LeavesBlock) return false;
		return b.getDefaultState().isFullCube(w, BlockPos.ORIGIN) && b.getDefaultState().isSolid();
	}

	private Block pickBlock() {
		SimpleInventory inv = allen.getAllenInventory();
		Block best = null;
		int bestCount = 0;
		for (int i = 0; i < inv.size(); i++) {
			ItemStack s = inv.getStack(i);
			if (!usable(s, allen.getWorld())) continue;
			Block b = ((BlockItem) s.getItem()).getBlock();
			int c = 0;
			for (int j = 0; j < inv.size(); j++) {
				ItemStack t = inv.getStack(j);
				if (t.getItem() == s.getItem()) c += t.getCount();
			}
			if (c > bestCount) { bestCount = c; best = b; }
		}
		return bestCount >= NEEDED ? best : null;
	}

	private ItemStack findStack() {
		SimpleInventory inv = allen.getAllenInventory();
		for (int i = 0; i < inv.size(); i++) {
			ItemStack s = inv.getStack(i);
			if (!s.isEmpty() && s.getItem() instanceof BlockItem bi && bi.getBlock() == block) return s;
		}
		return null;
	}

	/** Centro 3x3 livre, com chão firme e 4 blocos de ar em cima, perto do Allen. */
	private BlockPos findSite() {
		World w = allen.getWorld();
		BlockPos base = allen.getBlockPos();
		BlockPos best = null;
		double bd = Double.MAX_VALUE;
		for (int dx = -5; dx <= 5; dx++) {
			for (int dz = -5; dz <= 5; dz++) {
				if (Math.abs(dx) < 3 && Math.abs(dz) < 3 && false) continue;
				BlockPos c = base.add(dx, 0, dz);
				if (siteOk(w, c)) {
					double d = c.getSquaredDistance(base);
					if (d < bd) { bd = d; best = c; }
				}
			}
		}
		return best;
	}

	private boolean siteOk(World w, BlockPos c) {
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				BlockPos g = c.add(x, -1, z);
				if (!w.getBlockState(g).isSolid() || !w.getFluidState(g).isEmpty()) return false;
				for (int y = 0; y <= 3; y++) {
					BlockPos q = c.add(x, y, z);
					BlockState st = w.getBlockState(q);
					if (!st.isAir() && !st.isReplaceable()) return false;
					if (!w.getFluidState(q).isEmpty()) return false;
				}
			}
		}
		return true;
	}
}
