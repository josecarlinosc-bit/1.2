package com.allenmod.allen.util;

import com.allenmod.allen.entity.AllenEntity;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class BedFinder {
	private BedFinder() {}

	/** Cama livre (parte da cabeça) mais próxima do centro, ou null. */
	public static BlockPos find(AllenEntity allen, BlockPos center, int radius) {
		World w = allen.getWorld();
		BlockPos best = null;
		double bd = Double.MAX_VALUE;
		for (BlockPos p : BlockPos.iterate(center.add(-radius, -4, -radius), center.add(radius, 4, radius))) {
			BlockState st = w.getBlockState(p);
			if (st.getBlock() instanceof BedBlock && st.get(BedBlock.PART) == BedPart.HEAD && !st.get(BedBlock.OCCUPIED)) {
				double d = allen.squaredDistanceTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
				if (d < bd) {
					bd = d;
					best = p.toImmutable();
				}
			}
		}
		return best;
	}
}
