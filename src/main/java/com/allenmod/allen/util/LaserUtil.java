package com.allenmod.allen.util;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Vector3f;

/** Raio laser instantâneo (hitscan) usado pela pistola de raios do Allen e do jogador. */
public final class LaserUtil {
	private static final DustParticleEffect BEAM = new DustParticleEffect(new Vector3f(0.35f, 1.0f, 0.45f), 1.1f);
	private static final DustParticleEffect BEAM_CORE = new DustParticleEffect(new Vector3f(0.9f, 1.0f, 0.5f), 0.7f);

	private LaserUtil() {}

	/**
	 * @param ignore entidades que o raio atravessa (ex.: o dono do Allen)
	 * @return a entidade atingida, ou null
	 */
	public static LivingEntity fire(ServerWorld world, LivingEntity shooter, Vec3d from, Vec3d dir, double range,
			float damage, Predicate<Entity> ignore) {
		Vec3d end = from.add(dir.normalize().multiply(range));
		BlockHitResult blockHit = world.raycast(new RaycastContext(from, end, RaycastContext.ShapeType.COLLIDER,
				RaycastContext.FluidHandling.NONE, shooter));
		if (blockHit.getType() != HitResult.Type.MISS) {
			end = blockHit.getPos();
		}

		LivingEntity hit = null;
		Vec3d hitPos = end;
		double best = from.squaredDistanceTo(end);
		Box search = new Box(from, end).expand(1.0);
		for (Entity e : world.getOtherEntities(shooter, search, ent -> ent instanceof LivingEntity && ent.isAlive()
				&& !ent.isSpectator() && !ignore.test(ent))) {
			Optional<Vec3d> p = e.getBoundingBox().expand(e.getTargetingMargin() + 0.1).raycast(from, end);
			if (p.isPresent()) {
				double d = from.squaredDistanceTo(p.get());
				if (d < best) {
					best = d;
					hit = (LivingEntity) e;
					hitPos = p.get();
				}
			}
		}

		// feixe (partículas)
		double len = from.distanceTo(hitPos);
		Vec3d step = hitPos.subtract(from).normalize().multiply(0.35);
		Vec3d p = from.add(step.multiply(1.5));
		int n = (int) Math.max(0, (len - 0.5) / 0.35);
		for (int i = 0; i < n; i++) {
			world.spawnParticles(BEAM, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
			if (i % 2 == 0) {
				world.spawnParticles(BEAM_CORE, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
			}
			p = p.add(step);
		}
		world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, hitPos.x, hitPos.y, hitPos.z, 6, 0.15, 0.15, 0.15, 0.2);

		world.playSound(null, from.x, from.y, from.z, SoundEvents.ENTITY_GUARDIAN_ATTACK, SoundCategory.NEUTRAL, 0.5f, 2.0f);
		world.playSound(null, from.x, from.y, from.z, SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.NEUTRAL, 0.6f, 2.0f);

		if (hit != null) {
			DamageSource source = shooter instanceof PlayerEntity pl
					? world.getDamageSources().playerAttack(pl)
					: world.getDamageSources().mobAttack(shooter);
			hit.damage(source, damage);
		}
		return hit;
	}
}
