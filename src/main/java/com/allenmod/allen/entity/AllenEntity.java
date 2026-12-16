package com.allenmod.allen.entity;

import com.allenmod.allen.Emotion;
import com.allenmod.allen.ModSounds;
import com.allenmod.allen.goal.BuildGoal;
import com.allenmod.allen.goal.ButtSlamGoal;
import com.allenmod.allen.goal.LoungeGoal;
import com.allenmod.allen.goal.QuirkGoal;
import com.allenmod.allen.net.HugFxPayload;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.network.packet.s2c.play.SetCameraEntityS2CPacket;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.RaycastContext;
import com.allenmod.allen.ModEntities;
import com.allenmod.allen.ModItems;
import com.allenmod.allen.Task;
import com.allenmod.allen.goal.FollowOwnerGoal;
import com.allenmod.allen.goal.GoHomeGoal;
import com.allenmod.allen.goal.HugGoal;
import com.allenmod.allen.goal.LaserAttackGoal;
import com.allenmod.allen.goal.OwnerThreatGoal;
import com.allenmod.allen.goal.SleepGoal;
import com.allenmod.allen.goal.WorkGoal;
import com.allenmod.allen.net.CommandPayload;
import com.allenmod.allen.net.OpenMenuPayload;
import com.allenmod.allen.util.AllenLines;
import com.allenmod.allen.util.LaserUtil;
import com.allenmod.allen.util.RareItems;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.EscapeDangerGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.mob.ZombifiedPiglinEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.util.ItemScatterer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Allen: alien de 3 olhos, antenas 3D e biquíni, que não aguenta o calor do Overworld (e por isso
 * se recusa a entrar no Nether). Elu (pronome neutro) segue o jogador, luta com uma pistola de raios,
 * corta lenha, minera, colhe, dorme, come, comenta eventos e abraça quando está muito feliz.
 */
public class AllenEntity extends PathAwareEntity {
	// ---------------------------------------------------------------- dados sincronizados
	private static final TrackedData<Integer> EMOTION = DataTracker.registerData(AllenEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Optional<UUID>> OWNER = DataTracker.registerData(AllenEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);
	private static final TrackedData<Boolean> STAYING = DataTracker.registerData(AllenEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	private static final TrackedData<Boolean> AIMING = DataTracker.registerData(AllenEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	private static final TrackedData<Boolean> HUGGING = DataTracker.registerData(AllenEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	private static final TrackedData<Integer> PAT_TICKS = DataTracker.registerData(AllenEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> TASK = DataTracker.registerData(AllenEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Float> BUST_SIZE = DataTracker.registerData(AllenEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private static final TrackedData<Float> BUST_PERK = DataTracker.registerData(AllenEntity.class, TrackedDataHandlerRegistry.FLOAT);

	private static final TrackedData<Integer> ANIM = DataTracker.registerData(AllenEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> LOUNGE = DataTracker.registerData(AllenEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Float> BUTT_SIZE = DataTracker.registerData(AllenEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private static final TrackedData<Integer> BUTT_HIT = DataTracker.registerData(AllenEntity.class, TrackedDataHandlerRegistry.INTEGER);

	// animações (ANIM)
	public static final int ANIM_NONE = 0, ANIM_WIGGLE = 1, ANIM_WINK = 2, ANIM_POUT = 3, ANIM_POSE = 4, ANIM_SLAM = 5,
			ANIM_STRETCH = 6, ANIM_DANCE = 7, ANIM_FAN = 8, ANIM_WAVE = 9, ANIM_ANTENNA = 10, ANIM_SNIFF = 11, ANIM_STUCK = 12;
	// poses na cama (LOUNGE): 0 = não está deitade
	public static final int POSE_SUPINE = 1, POSE_PRONE = 2, POSE_BENT = 3, POSE_SIT = 4;
	public enum Hobby { NONE, LOUNGE, BUILD }

	public static final float LASER_DAMAGE = 5.0f;
	public static final float SLAM_DAMAGE = 5.0f;
	public static final float SLAM_WALL_BONUS = 17.0f;
	public static final int HUG_LENGTH = 80;
	private static final Pattern TAG = Pattern.compile("^\\{(\\w+)}(.*)$", Pattern.DOTALL);

	// ---------------------------------------------------------------- estado (servidor)
	private final SimpleInventory inventory = new SimpleInventory(27);
	private final Map<String, Long> lastSaid = new HashMap<>();
	private final Map<Item, Integer> highWater = new HashMap<>();
	private final Map<Item, Long> highWaterTick = new HashMap<>();
	private boolean rareInit;
	private long nextTalk;

	private int emotionTicks;
	private float hunger = 16f;
	private int affection = 25;
	private float joy;
	private boolean gunGiven;

	private int patCooldown;
	private int patCombo;
	private long lastPatTick;

	private boolean hugRequested;
	private int hugCooldown = 1200;
	private int hugTimer;
	private Vec3d hugAnchor;

	private BlockPos home;
	private String homeDim = "";
	private boolean goingHome;
	private int sleepCooldown;

	// observação do dono (para detectar eventos)
	private float lastOwnerHp = -1f;
	private boolean lastOwnerSleeping;
	private boolean lastRaining, lastThundering, lastNight, lastHot;
	private String lastBiomeGroup = "";
	private int ownerAbsentTicks;
	private long nextIdleChat = 6000;
	private boolean lastWorking;

	private int animTicks;
	private int tsundereTimer;
	private int slamCooldown;
	private Hobby hobby = Hobby.NONE;
	private int hobbyCooldown = 2400;
	private BlockPos loungeBed;
	private int loungeTicks;
	private int nextPoseChange;
	private HugCamEntity hugCam;

	// ---------------------------------------------------------------- estado (cliente)
	private AllenVisuals visuals;

	public AllenEntity(EntityType<? extends AllenEntity> type, World world) {
		super(type, world);
		this.setPersistent();
		this.experiencePoints = 0;
		this.setPathfindingPenalty(PathNodeType.LAVA, -1.0f);
		this.setPathfindingPenalty(PathNodeType.DANGER_FIRE, 16.0f);
		this.setPathfindingPenalty(PathNodeType.DAMAGE_FIRE, -1.0f);
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			this.setEquipmentDropChance(slot, 2.0f); // o que está equipado sempre cai quando elu morre
		}
	}

	public static DefaultAttributeContainer.Builder createAllenAttributes() {
		return MobEntity.createMobAttributes()
				.add(EntityAttributes.GENERIC_MAX_HEALTH, 30.0)
				.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.30)
				.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 3.0)
				.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		super.initDataTracker(builder);
		builder.add(EMOTION, Emotion.NEUTRAL.ordinal());
		builder.add(OWNER, Optional.empty());
		builder.add(STAYING, false);
		builder.add(AIMING, false);
		builder.add(HUGGING, false);
		builder.add(PAT_TICKS, 0);
		builder.add(TASK, 0);
		builder.add(BUST_SIZE, 1.2f);
		builder.add(BUST_PERK, 0.6f);
		builder.add(ANIM, 0);
		builder.add(LOUNGE, 0);
		builder.add(BUTT_SIZE, 1.2f);
		builder.add(BUTT_HIT, 0);
	}

	@Override
	protected void initGoals() {
		this.goalSelector.add(0, new SwimGoal(this));
		this.goalSelector.add(1, new EscapeDangerGoal(this, 1.6) {
			@Override
			public boolean canStart() {
				return AllenEntity.this.getHealth() < AllenEntity.this.getMaxHealth() * 0.3f && super.canStart();
			}
		});
		this.goalSelector.add(2, new SleepGoal(this));
		this.goalSelector.add(3, new HugGoal(this));
		this.goalSelector.add(4, new ButtSlamGoal(this));
		this.goalSelector.add(5, new LaserAttackGoal(this));
		this.goalSelector.add(6, new GoHomeGoal(this));
		this.goalSelector.add(7, new LoungeGoal(this));
		this.goalSelector.add(7, new BuildGoal(this));
		this.goalSelector.add(8, new WorkGoal(this));
		this.goalSelector.add(9, new FollowOwnerGoal(this));
		this.goalSelector.add(10, new WanderAroundFarGoal(this, 0.7) {
			@Override
			public boolean canStart() {
				if (AllenEntity.this.isStaying() || AllenEntity.this.isLounging()) return false;
				PlayerEntity o = AllenEntity.this.getOwner();
				if (o != null && o.squaredDistanceTo(AllenEntity.this) > 100) return false;
				return super.canStart();
			}
		});
		this.goalSelector.add(10, new QuirkGoal(this));
		this.goalSelector.add(11, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
		this.goalSelector.add(12, new LookAroundGoal(this));

		this.targetSelector.add(1, new OwnerThreatGoal(this));
		this.targetSelector.add(2, new RevengeGoal(this));
		this.targetSelector.add(3, new ActiveTargetGoal<>(this, HostileEntity.class, 10, true, false, e -> shouldEngage(e)));
	}

	private boolean shouldEngage(LivingEntity e) {
		if (e instanceof EndermanEntity || e instanceof ZombifiedPiglinEntity || e instanceof WardenEntity) return false;
		if (isSleeping() || isHugging()) return false;
		PlayerEntity owner = getOwner();
		if (owner != null && owner.squaredDistanceTo(e) > 24 * 24) return false;
		return this.squaredDistanceTo(e) < 16 * 16;
	}

	// ================================================================ acessores
	public Emotion getEmotion() { return Emotion.byId(dataTracker.get(EMOTION)); }
	@Nullable public UUID getOwnerUuid() { return dataTracker.get(OWNER).orElse(null); }
	public boolean isStaying() { return dataTracker.get(STAYING); }
	public void setStaying(boolean v) { dataTracker.set(STAYING, v); }
	public boolean isAiming() { return dataTracker.get(AIMING); }
	public void setAiming(boolean v) { dataTracker.set(AIMING, v); }
	public boolean isHugging() { return dataTracker.get(HUGGING); }
	public void setHugging(boolean v) { dataTracker.set(HUGGING, v); }
	public int getPatTicks() { return dataTracker.get(PAT_TICKS); }
	public Task getTask() { return Task.byId(dataTracker.get(TASK)); }
	public void setTask(Task t) { dataTracker.set(TASK, t.ordinal()); }
	public float getBustSize() { return dataTracker.get(BUST_SIZE); }
	public float getBustPerk() { return dataTracker.get(BUST_PERK); }
	public void setBustSize(float v) { dataTracker.set(BUST_SIZE, MathHelper.clamp(v, 0.3f, 18f)); }
	public void setBustPerk(float v) { dataTracker.set(BUST_PERK, MathHelper.clamp(v, 0f, 1f)); }
	public SimpleInventory getAllenInventory() { return inventory; }
	@Nullable public BlockPos getHome() { return home; }
	public boolean hasHomeHere() { return home != null && homeDim.equals(getWorld().getRegistryKey().getValue().toString()); }
	public float getHunger() { return hunger; }
	public int getAffection() { return affection; }
	public void setGoingHome(boolean v) { goingHome = v; }
	public boolean isGoingHome() { return goingHome; }
	public void setSleepCooldown(int t) { sleepCooldown = t; }
	public int getSleepCooldown() { return sleepCooldown; }

	public int getAnim() { return dataTracker.get(ANIM); }
	public void setAnim(int id, int ticks) { dataTracker.set(ANIM, id); animTicks = ticks; }
	public int getLoungePose() { return dataTracker.get(LOUNGE); }
	public boolean isLounging() { return dataTracker.get(LOUNGE) > 0; }
	public float getButtSize() { return dataTracker.get(BUTT_SIZE); }
	public void setButtSize(float v) { dataTracker.set(BUTT_SIZE, MathHelper.clamp(v, 0.3f, 18f)); }
	public int getButtHit() { return dataTracker.get(BUTT_HIT); }
	public Hobby getHobby() { return hobby; }
	public void setHobby(Hobby h) { hobby = h; }
	public int getSlamCooldown() { return slamCooldown; }
	public void setSlamCooldown(int t) { slamCooldown = t; }

	public AllenVisuals getVisuals() {
		if (visuals == null) visuals = new AllenVisuals();
		return visuals;
	}

	@Nullable
	public PlayerEntity getOwner() {
		UUID id = getOwnerUuid();
		return id == null ? null : getWorld().getPlayerByUuid(id);
	}

	public boolean isOwner(PlayerEntity p) {
		UUID id = getOwnerUuid();
		return id != null && id.equals(p.getUuid());
	}

	public void setOwner(PlayerEntity p) {
		dataTracker.set(OWNER, Optional.of(p.getUuid()));
	}

	public boolean isHotHere() {
		World w = getWorld();
		if (!w.getRegistryKey().equals(World.OVERWORLD)) return w.getRegistryKey().equals(World.NETHER);
		if (!w.isDay() || w.isRaining() || !w.isSkyVisible(getBlockPos())) return false;
		return !"cold".equals(biomeGroup(getBlockPos()));
	}

	// ================================================================ emoções e falas
	public void emote(Emotion e, int ticks) {
		if (getWorld().isClient) return;
		Emotion cur = getEmotion();
		if (emotionTicks > 0 && cur.priority > e.priority) return;
		dataTracker.set(EMOTION, e.ordinal());
		emotionTicks = ticks;
	}

	private Emotion baseline() {
		PlayerEntity owner = getOwner();
		if (isSleeping()) return Emotion.SLEEPY;
		if (hunger < 4f) return Emotion.SAD;
		if (getHealth() < getMaxHealth() * 0.3f) return Emotion.SCARED;
		if (isHotHere()) return Emotion.HOT;
		if (affection >= 80 && owner != null && owner.squaredDistanceTo(this) < 36) return Emotion.HAPPY;
		return Emotion.NEUTRAL;
	}

	public boolean say(String key) { return say(key, 0, false); }

	public boolean say(String key, int cooldown) { return say(key, cooldown, false); }

	/**
	 * Fala uma frase do grupo {@code key}. {@code kv} = pares chave/valor para placeholders ({item}, {player}).
	 */
	public boolean say(String key, int cooldown, boolean force, String... kv) {
		if (!(getWorld() instanceof ServerWorld sw)) return false;
		long now = sw.getTime();
		if (!force && now < nextTalk) return false;
		Long last = lastSaid.get(key);
		if (cooldown > 0 && last != null && now - last < cooldown) return false;
		String raw = AllenLines.pick(key, random);
		if (raw == null) return false;

		Emotion tagged = null;
		Matcher m = TAG.matcher(raw);
		if (m.matches()) {
			tagged = Emotion.byName(m.group(1));
			raw = m.group(2);
		}
		PlayerEntity owner = getOwner();
		raw = raw.replace("{player}", owner != null ? owner.getName().getString() : "terráquee");
		for (int i = 0; i + 1 < kv.length; i += 2) {
			raw = raw.replace("{" + kv[i] + "}", kv[i + 1]);
		}
		lastSaid.put(key, now);
		nextTalk = now + 50;
		if (tagged != null) emote(tagged, 100);

		Emotion em = getEmotion();
		int rgb = (em.tipR << 16) | (em.tipG << 8) | em.tipB;
		Text msg = Text.empty()
				.append(Text.literal("Allen ").formatted(Formatting.GREEN, Formatting.BOLD))
				.append(Text.literal("» ").formatted(Formatting.DARK_GRAY))
				.append(Text.literal(raw).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb)).withItalic(false)));
		for (ServerPlayerEntity p : sw.getPlayers()) {
			if ((owner != null && p == owner) || p.squaredDistanceTo(this) < 12 * 12) {
				p.sendMessage(msg, false);
			}
		}
		return true;
	}

	// ================================================================ tick
	@Override
	public void tick() {
		super.tick();
		if (getWorld().isClient) {
			getVisuals().tick(this);
			return;
		}
		serverTick();
	}

	private void serverTick() {
		if (!gunGiven) {
			gunGiven = true;
			if (getEquippedStack(EquipmentSlot.OFFHAND).isEmpty()) {
				equipStack(EquipmentSlot.OFFHAND, new ItemStack(ModItems.RAY_GUN));
			}
		}
		if (emotionTicks > 0) {
			if (--emotionTicks == 0) dataTracker.set(EMOTION, baseline().ordinal());
		} else if (age % 40 == 0) {
			Emotion b = baseline();
			if (b != getEmotion()) dataTracker.set(EMOTION, b.ordinal());
		}
		int pat = getPatTicks();
		if (pat > 0) dataTracker.set(PAT_TICKS, pat - 1);
		if (patCooldown > 0) patCooldown--;
		if (hugCooldown > 0) hugCooldown--;
		if (sleepCooldown > 0) sleepCooldown--;
		if (joy > 0) joy = Math.max(0f, joy - 0.0003f);
		if (slamCooldown > 0) slamCooldown--;
		if (hobbyCooldown > 0) hobbyCooldown--;
		if (animTicks > 0 && --animTicks == 0 && getAnim() != ANIM_SLAM) dataTracker.set(ANIM, ANIM_NONE);
		int bh = getButtHit();
		if (bh > 0) dataTracker.set(BUTT_HIT, bh - 1);
		if (tsundereTimer > 0 && --tsundereTimer == 0) {
			emote(Emotion.TSUNDERE, 40);
			say("smack_tsundere", 0, true);
			if (isLounging()) endLounge(false);
		}
		if (isLounging()) tickLounge();
		maybeStartHobby();
		if (age % 5 == 0) tickFenceStuck();

		if (isSleeping() && (!getWorld().isNight() || hurtTime > 0 || getTarget() != null)) {
			wakeUp();
			sleepCooldown = 400;
			say("sleep_wake", 2000);
			emote(Emotion.SLEEPY, 60);
		}

		if (age % 10 == 0) every10();
		if (age % 20 == 0) everySecond();
	}

	private void every10() {
		PlayerEntity owner = getOwner();
		if (owner == null) {
			ownerAbsentTicks += 10;
			return;
		}
		if (ownerAbsentTicks > 1200) {
			say("owner_found", 0, true);
			emote(Emotion.HAPPY, 100);
			boostJoy(0.2f);
		}
		ownerAbsentTicks = 0;

		// vida do dono
		float hp = owner.getHealth();
		if (lastOwnerHp >= 0 && hp < lastOwnerHp - 0.5f) {
			if (hp <= 6f) {
				emote(Emotion.SCARED, 100);
				say("owner_low_hp", 600, true);
			} else if (lastOwnerHp - hp >= 4f) {
				say("owner_hurt", 400);
			}
		}
		lastOwnerHp = hp;

		boolean sl = owner.isSleeping();
		if (sl && !lastOwnerSleeping) say("owner_sleep", 1200);
		if (!sl && lastOwnerSleeping) say("owner_wake", 1200);
		lastOwnerSleeping = sl;

		scanRare(owner);

		// portal do Nether
		if (owner.squaredDistanceTo(this) < 24 * 24
				&& getWorld().getBlockState(owner.getBlockPos()).isOf(Blocks.NETHER_PORTAL)) {
			emote(Emotion.ANGRY, 100);
			say("nether_refuse", 900, true);
		}

		if (age % 40 == 0) environment(owner);
		if (age % 20 == 0) autoEquipArmor();
	}

	private void everySecond() {
		boolean working = getTarget() != null || getTask() != Task.NONE;
		hunger -= (working ? 2f : 1f) * 0.0133f;
		if (hunger < 0f) hunger = 0f;
		if (hunger <= 8f) tryAutoEat();
		if (hunger <= 8f && hunger > 3f) say("hunger_low", 2400);
		if (hunger <= 3f && hunger > 0f) say("hunger_critical", 1500, true);
		if (hunger <= 0f && age % 80 == 0 && getHealth() > 6f) {
			damage(getWorld().getDamageSources().starve(), 1.0f);
			say("hunger_starving", 1200, true);
		}
		if (hunger > 12f && getHealth() < getMaxHealth() && age % 80 == 0) heal(1.0f);
		if (getHealth() < 8f) say("allen_low_hp", 1500);

		if (!getWorld().isClient && lastWorking && !working) lastWorking = false;
		if (working) lastWorking = true;

		// conversa solta
		long now = getWorld().getTime();
		PlayerEntity owner = getOwner();
		if (owner != null && now >= nextIdleChat && getTarget() == null && !isSleeping()) {
			nextIdleChat = now + 4800 + random.nextInt(6000);
			if (owner.squaredDistanceTo(this) < 20 * 20) {
				say(isHotHere() ? "idle_hot" : "idle", 0);
			} else if (owner.squaredDistanceTo(this) > 40 * 40) {
				say("lonely", 0);
			}
		}

		// perto de lava
		if (age % 60 == 0) {
			BlockPos p = getBlockPos();
			outer:
			for (int dx = -2; dx <= 2; dx++) {
				for (int dy = -2; dy <= 1; dy++) {
					for (int dz = -2; dz <= 2; dz++) {
						if (getWorld().getBlockState(p.add(dx, dy, dz)).isOf(Blocks.LAVA)) {
							emote(Emotion.SCARED, 50);
							say("lava_near", 1200);
							break outer;
						}
					}
				}
			}
			// creeper prestes a explodir
			for (CreeperEntity c : getWorld().getEntitiesByClass(CreeperEntity.class, getBoundingBox().expand(8), e -> e.getFuseSpeed() > 0)) {
				emote(Emotion.SCARED, 60);
				say("creeper_fuse", 300, true);
				break;
			}
		}
	}

	private void environment(PlayerEntity owner) {
		World w = getWorld();
		boolean rain = w.isRaining();
		boolean thunder = w.isThundering();
		boolean night = w.isNight();
		boolean hot = isHotHere();
		if (rain && !lastRaining) say("rain_start", 3000);
		if (!rain && lastRaining) say("rain_stop", 3000);
		if (thunder && !lastThundering) {
			emote(Emotion.SCARED, 120);
			say("thunder", 3000, true);
		}
		if (night && !lastNight) say("night_start", 6000);
		if (!night && lastNight) say("morning", 6000);
		if (hot && !lastHot && w.getRegistryKey().equals(World.OVERWORLD)) say("heat_day", 4800);
		lastRaining = rain;
		lastThundering = thunder;
		lastNight = night;
		lastHot = hot;

		String group = biomeGroup(owner.getBlockPos());
		if (!group.equals(lastBiomeGroup)) {
			lastBiomeGroup = group;
			if (AllenLines.has("biome_" + group)) say("biome_" + group, 2400);
		}
	}

	private String biomeGroup(BlockPos pos) {
		var entry = getWorld().getBiome(pos);
		String id = entry.getKey().map(k -> k.getValue().getPath()).orElse("");
		if (id.contains("desert") || id.contains("badlands") || id.contains("savanna")) return "hot";
		if (id.contains("snow") || id.contains("frozen") || id.contains("ice") || id.contains("peaks") || id.contains("grove")) return "cold";
		if (id.contains("ocean") || id.contains("river") || id.contains("beach")) return "water";
		if (id.contains("jungle")) return "jungle";
		if (id.contains("cherry")) return "cherry";
		if (id.contains("deep_dark")) return "deepdark";
		if (id.contains("mushroom")) return "mushroom";
		if (id.contains("swamp") || id.contains("mangrove")) return "swamp";
		if (id.contains("lush")) return "lush";
		if (id.contains("dripstone")) return "dripstone";
		return "plain";
	}

	// ---------------------------------------------------------------- itens raros / alegria
	private void scanRare(PlayerEntity owner) {
		PlayerInventory inv = owner.getInventory();
		Map<Item, Integer> counts = new HashMap<>();
		for (int i = 0; i < inv.size(); i++) {
			ItemStack s = inv.getStack(i);
			if (s.isEmpty()) continue;
			if (RareItems.get(s.getItem()) != null) counts.merge(s.getItem(), s.getCount(), Integer::sum);
		}
		long now = getWorld().getTime();
		if (!rareInit) {
			highWater.putAll(counts);
			for (Item it : counts.keySet()) highWaterTick.put(it, now);
			rareInit = true;
			return;
		}
		for (Item it : RareItems.tracked()) {
			int cur = counts.getOrDefault(it, 0);
			int prev = highWater.getOrDefault(it, 0);
			if (cur > prev) {
				highWater.put(it, cur);
				highWaterTick.put(it, now);
				onRareFound(it, cur - prev);
			} else if (cur < prev) {
				long t = highWaterTick.getOrDefault(it, now);
				if (now - t > 2400) { // sumiu faz tempo: se achar de novo, comemora de novo
					highWater.put(it, cur);
					highWaterTick.put(it, now);
				}
			} else {
				highWaterTick.put(it, now);
			}
		}
	}

	private void onRareFound(Item item, int delta) {
		RareItems.Entry en = RareItems.get(item);
		if (en == null) return;
		float add = en.joy() * Math.min(delta, 4);
		say(en.lineKey(), 0, true, "item", item.getName().getString());
		emote(add >= 0.5f ? Emotion.EXCITED : Emotion.HAPPY, 120);
		boostJoy(add);
	}

	public void boostJoy(float amount) {
		joy = Math.min(1.5f, joy + amount);
		if (joy >= 1f) requestHug();
	}

	// ================================================================ comer
	private void tryAutoEat() {
		for (int i = 0; i < inventory.size(); i++) {
			ItemStack s = inventory.getStack(i);
			if (isGoodFood(s)) {
				eat(s);
				return;
			}
		}
	}

	private boolean isGoodFood(ItemStack s) {
		if (s.isEmpty() || s.get(DataComponentTypes.FOOD) == null) return false;
		Item it = s.getItem();
		return it != Items.ROTTEN_FLESH && it != Items.SPIDER_EYE && it != Items.POISONOUS_POTATO && it != Items.PUFFERFISH
				&& it != Items.CHORUS_FRUIT;
	}

	private void eat(ItemStack stack) {
		FoodComponent food = stack.get(DataComponentTypes.FOOD);
		if (food == null) return;
		hunger = Math.min(20f, hunger + food.nutrition());
		heal(food.nutrition() * 0.4f);
		if (getWorld() instanceof ServerWorld sw) {
			sw.spawnParticles(new ItemStackParticleEffect(ParticleTypes.ITEM, stack.copyWithCount(1)), getX(), getEyeY() - 0.2, getZ(), 8, 0.2, 0.1, 0.2, 0.05);
		}
		playSound(SoundEvents.ENTITY_GENERIC_EAT, 0.8f, 1.0f);
		Item item = stack.getItem();
		stack.decrement(1);
		if (item == Items.GOLDEN_APPLE || item == Items.ENCHANTED_GOLDEN_APPLE || item == Items.CAKE || item == Items.COOKIE
				|| item == Items.PUMPKIN_PIE || item == Items.MELON_SLICE || item == Items.HONEY_BOTTLE || item == Items.GLOW_BERRIES
				|| item == Items.SWEET_BERRIES) {
			emote(Emotion.HAPPY, 100);
			boostJoy(0.1f);
			say("eat_love", 600, false, "item", item.getName().getString());
		} else {
			say("eat_thanks", 600);
		}
	}

	// ================================================================ interação
	@Override
	public ActionResult interactAt(PlayerEntity player, Vec3d hitPos, Hand hand) {
		// carinho na cabeça: mão vazia, sem agachar, clicando na altura da cabeça
		if (hand == Hand.MAIN_HAND && player.getMainHandStack().isEmpty() && !player.isSneaking()
				&& hitPos.y >= this.getHeight() * 0.80) {
			if (!getWorld().isClient) pat(player);
			return ActionResult.success(getWorld().isClient);
		}
		// carinho na bunda: mão vazia, clicando na parte de trás
		if (hand == Hand.MAIN_HAND && player.getMainHandStack().isEmpty() && isRear(hitPos)) {
			if (!getWorld().isClient) patButt(player);
			return ActionResult.success(getWorld().isClient);
		}
		return super.interactAt(player, hitPos, hand);
	}

	/** O ponto (relativo aos pés) está na parte de trás, na altura da bunda? */
	private boolean isRear(Vec3d rel) {
		float yaw = getBodyYaw() * MathHelper.RADIANS_PER_DEGREE;
		double dot = rel.x * -MathHelper.sin(yaw) + rel.z * MathHelper.cos(yaw);
		return dot < -0.05 && rel.y > 0.45 && rel.y < 1.05;
	}

	/** O atacante está atrás do Allen? */
	private boolean isBehind(net.minecraft.entity.Entity e) {
		float yaw = getBodyYaw() * MathHelper.RADIANS_PER_DEGREE;
		Vec3d d = e.getPos().subtract(getPos());
		return d.x * -MathHelper.sin(yaw) + d.z * MathHelper.cos(yaw) < -0.15;
	}

	public void patButt(PlayerEntity player) {
		if (patCooldown > 0) return;
		patCooldown = 8;
		if (!isOwner(player)) {
			emote(Emotion.TSUNDERE, 60);
			say("butt_stranger", 300, true);
			return;
		}
		dataTracker.set(BUTT_HIT, 8);
		playSound(ModSounds.BUTT_CLAP, 0.5f, 1.5f);
		long now = getWorld().getTime();
		patCombo = (now - lastPatTick < 60) ? patCombo + 1 : 1;
		lastPatTick = now;
		if (patCombo >= 4) {
			patCombo = 0;
			emote(Emotion.TSUNDERE, 80);
			say("butt_pat_many", 0, true);
		} else {
			emote(Emotion.EMBARRASSED, 60);
			boostJoy(0.03f);
			say("butt_pat", 120);
		}
		if (getWorld() instanceof ServerWorld sw) {
			sw.spawnParticles(ParticleTypes.HEART, getX(), getY() + 1.0, getZ(), 2, 0.3, 0.1, 0.3, 0.0);
		}
	}

	/** Tapa na bunda (ataque do dono por trás): susto -> 1 segundo de tsundere. */
	// ---- preso na cerca: pede ajuda rebolando
	private boolean fenceStuck;
	private int stillChecks, stuckSayCd;
	private net.minecraft.util.math.Vec3d lastCheckPos = net.minecraft.util.math.Vec3d.ZERO;

	private static boolean fenceLike(net.minecraft.block.BlockState s) {
		if (s.isIn(net.minecraft.registry.tag.BlockTags.FENCES) || s.isIn(net.minecraft.registry.tag.BlockTags.WALLS)) return true;
		return s.isIn(net.minecraft.registry.tag.BlockTags.FENCE_GATES) && !s.get(net.minecraft.block.FenceGateBlock.OPEN);
	}

	private void tickFenceStuck() {
		if (isSleeping() || isLounging() || isHugging() || hasVehicle() || getTarget() != null) { fenceStuck = false; return; }
		BlockPos p = getBlockPos();
		int sides = 0;
		for (net.minecraft.util.math.Direction d : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
			if (fenceLike(getWorld().getBlockState(p.offset(d)))) sides++;
		}
		double moved = getPos().squaredDistanceTo(lastCheckPos);
		lastCheckPos = getPos();
		if (!getNavigation().isIdle() && moved < 0.0025) stillChecks++; else stillChecks = 0;
		boolean stuck = sides >= 3 || (sides >= 1 && stillChecks >= 12);
		if (stuck) {
			if (!fenceStuck) { stuckSayCd = 0; }
			fenceStuck = true;
			setAnim(ANIM_STUCK, 14);
			emote(Emotion.EMBARRASSED, 30);
			if (stuckSayCd-- <= 0) {
				say("stuck_fence", 0, true);
				stuckSayCd = 16;
			}
		} else if (fenceStuck) {
			fenceStuck = false;
			setAnim(ANIM_NONE, 0);
			say("stuck_free", 0, true);
			emote(Emotion.HAPPY, 60);
		}
	}

	/** Pulinho (usado pelas manias): toca o clap do bumbum como qualquer pulo. */
	public void hop() {
		if (isOnGround()) jump();
	}

	public void smack(PlayerEntity attacker) {
		dataTracker.set(BUTT_HIT, 10);
		playSound(ModSounds.BUTT_CLAP, 1.0f, 1.0f);
		playSound(ModSounds.BUTT_YIPE, 1.1f, 0.95f + random.nextFloat() * 0.2f);
		emote(Emotion.SURPRISED, 24);
		tsundereTimer = 20;
		affection = Math.max(0, affection - 1);
		say("smack_surprise", 0, true);
		if (getWorld() instanceof ServerWorld sw) {
			sw.spawnParticles(ParticleTypes.CRIT, getX(), getY() + 0.9, getZ(), 6, 0.3, 0.1, 0.3, 0.1);
		}
	}

	@Override
	protected ActionResult interactMob(PlayerEntity player, Hand hand) {
		if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
		ItemStack stack = player.getStackInHand(hand);
		boolean client = getWorld().isClient;

		if (getOwnerUuid() == null) {
			if (!client) {
				setOwner(player);
				emote(Emotion.EXCITED, 120);
				say("greet_first", 0, true);
				boostJoy(0.3f);
			}
			return ActionResult.success(client);
		}
		if (!isOwner(player)) {
			if (!client) say("stranger", 600);
			return ActionResult.success(client);
		}

		if (isLounging() && !client) {
			endLounge(true);
			return ActionResult.success(false);
		}
		if (!stack.isEmpty()) {
			if (stack.get(DataComponentTypes.FOOD) != null) {
				if (!client) feedFromPlayer(player, stack);
				return ActionResult.success(client);
			}
			if (!client) receiveGift(player, stack);
			return ActionResult.success(client);
		}

		if (client) return ActionResult.success(true);
		ServerPlayerEntity sp = (ServerPlayerEntity) player;
		if (player.isSneaking()) {
			openInventory(sp);
		} else {
			ServerPlayNetworking.send(sp, new OpenMenuPayload(getId()));
		}
		return ActionResult.success(false);
	}

	private void feedFromPlayer(PlayerEntity player, ItemStack stack) {
		Item it = stack.getItem();
		if (it == Items.ROTTEN_FLESH || it == Items.SPIDER_EYE || it == Items.POISONOUS_POTATO || it == Items.PUFFERFISH) {
			emote(Emotion.ANGRY, 80);
			say("eat_dislike", 200, true, "item", it.getName().getString());
			affection = Math.max(0, affection - 1);
			return;
		}
		if (hunger >= 19f) {
			say("not_hungry", 400);
			return;
		}
		ItemStack one = stack.copyWithCount(1);
		eat(one);
		stack.decrement(1);
		affection = Math.min(100, affection + 1);
	}

	private void receiveGift(PlayerEntity player, ItemStack stack) {
		ItemStack copy = stack.copy();
		ItemStack rest = inventory.addStack(copy);
		int accepted = stack.getCount() - rest.getCount();
		if (accepted <= 0) {
			say("inventory_full", 600, true);
			return;
		}
		stack.decrement(accepted); // sempre tira da mão (inclusive no criativo) para não duplicar
		playSound(SoundEvents.ENTITY_ALLAY_ITEM_TAKEN, 1.0f, 1.2f);
		RareItems.Entry en = RareItems.get(copy.getItem());
		String name = copy.getItem().getName().getString();
		if (en != null) {
			emote(Emotion.EXCITED, 100);
			boostJoy(en.joy() * 0.8f);
			say("gift_rare", 0, true, "item", name);
			affection = Math.min(100, affection + 4);
		} else {
			emote(Emotion.HAPPY, 60);
			say("gift_common", 300, false, "item", name);
			affection = Math.min(100, affection + 1);
		}
	}

	private void openInventory(ServerPlayerEntity player) {
		player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
				(syncId, playerInv, p) -> GenericContainerScreenHandler.createGeneric9x3(syncId, playerInv, inventory),
				Text.translatable("screen.allen.inventory")));
	}

	public void pat(PlayerEntity player) {
		if (patCooldown > 0) return;
		patCooldown = 6;
		if (getOwnerUuid() == null) {
			setOwner(player);
			say("greet_first", 0, true);
			emote(Emotion.EXCITED, 120);
			return;
		}
		if (!isOwner(player)) {
			emote(Emotion.SCARED, 50);
			say("pat_stranger", 400);
			return;
		}
		if (getEmotion() == Emotion.ANGRY && affection < 40) {
			say("pat_reject", 300, true);
			affection = Math.max(0, affection - 1);
			return;
		}
		long now = getWorld().getTime();
		patCombo = (now - lastPatTick < 40) ? patCombo + 1 : 1;
		lastPatTick = now;
		dataTracker.set(PAT_TICKS, 26);
		affection = Math.min(100, affection + 1);
		boostJoy(0.03f);
		if (getWorld() instanceof ServerWorld sw) {
			sw.spawnParticles(ParticleTypes.HEART, getX(), getY() + 2.1, getZ(), 2, 0.25, 0.1, 0.25, 0.0);
		}
		playSound(SoundEvents.ENTITY_ALLAY_AMBIENT_WITH_ITEM, 0.8f, 1.5f);
		if (patCombo >= 6) {
			patCombo = 0;
			emote(Emotion.EMBARRASSED, 140);
			say("pat_many", 200, true);
		} else if (patCombo >= 3) {
			emote(Emotion.LOVE, 100);
			say("pat_love", 160);
		} else {
			emote(Emotion.HAPPY, 70);
			say("pat_ok", 160);
		}
	}

	public void handleCommand(int action, PlayerEntity player) {
		switch (action) {
			case CommandPayload.TOGGLE_STAY -> {
				boolean now = !isStaying();
				setStaying(now);
				setGoingHome(false);
				say(now ? "cmd_stay" : "cmd_follow", 0, true);
			}
			case CommandPayload.INVENTORY -> {
				if (player instanceof ServerPlayerEntity sp) openInventory(sp);
			}
			case CommandPayload.WOOD -> startTask(Task.WOOD);
			case CommandPayload.ORE -> startTask(Task.ORE);
			case CommandPayload.CROPS -> startTask(Task.CROPS);
			case CommandPayload.STOP_TASK -> {
				setTask(Task.NONE);
				say("cmd_task_stop", 0, true);
			}
			case CommandPayload.SET_HOME -> {
				home = getBlockPos();
				homeDim = getWorld().getRegistryKey().getValue().toString();
				say("cmd_home_set", 0, true);
			}
			case CommandPayload.GO_HOME -> {
				if (hasHomeHere()) {
					setGoingHome(true);
					setStaying(false);
					say("cmd_home_go", 0, true);
				} else {
					say("cmd_home_none", 0, true);
				}
			}
			case CommandPayload.ASK_HUG -> {
				if (hugCooldown > 0 && affection < 60) {
					say("hug_refuse", 0, true);
				} else {
					hugCooldown = 0;
					hugRequested = true;
					say("hug_ask_yes", 0, true);
				}
			}
			case CommandPayload.WIGGLE -> {
				setAnim(ANIM_WIGGLE, 90);
				emote(Emotion.EXCITED, 90);
				say("act_wiggle", 0, true);
			}
			case CommandPayload.WINK -> {
				setAnim(ANIM_WINK, 50);
				emote(Emotion.LOVE, 60);
				say("act_wink", 0, true);
				if (getWorld() instanceof ServerWorld sw) sw.spawnParticles(ParticleTypes.HEART, getX(), getY() + 2.0, getZ(), 4, 0.3, 0.2, 0.3, 0.0);
			}
			case CommandPayload.POUT -> {
				setAnim(ANIM_POUT, 100);
				emote(Emotion.TSUNDERE, 100);
				say("act_pout", 0, true);
			}
			case CommandPayload.POSE -> {
				setAnim(ANIM_POSE, 100);
				emote(Emotion.HAPPY, 100);
				say("act_pose", 0, true);
			}
			case CommandPayload.LOUNGE -> {
				if (isLounging()) endLounge(true);
				else { hobby = Hobby.LOUNGE; setStaying(false); say("lounge_ok", 0, true); }
			}
			case CommandPayload.BUILD -> {
				hobby = Hobby.BUILD;
				setStaying(false);
			}
			default -> { }
		}
	}

	private void startTask(Task t) {
		setTask(t);
		setStaying(false);
		setGoingHome(false);
		say(switch (t) {
			case WOOD -> "task_wood_start";
			case ORE -> "task_ore_start";
			case CROPS -> "task_crops_start";
			default -> "cmd_task_stop";
		}, 0, true);
	}

	// ================================================================ ferramentas / armaduras
	public void giveToInventory(ItemStack stack) {
		ItemStack rest = inventory.addStack(stack);
		if (!rest.isEmpty()) {
			dropStack(rest);
			say("inventory_full", 1200);
		}
	}

	/** Pega do inventário a melhor ferramenta de uma tag e coloca na mão principal. */
	public boolean equipTool(net.minecraft.registry.tag.TagKey<Item> tag) {
		ItemStack cur = getMainHandStack();
		if (!cur.isEmpty() && cur.isIn(tag)) return true;
		int best = -1;
		float bestSpeed = 0f;
		for (int i = 0; i < inventory.size(); i++) {
			ItemStack s = inventory.getStack(i);
			if (s.isEmpty() || !s.isIn(tag)) continue;
			float sp = s.getMiningSpeedMultiplier(Blocks.STONE.getDefaultState()) + s.getMiningSpeedMultiplier(Blocks.OAK_LOG.getDefaultState());
			if (best < 0 || sp > bestSpeed) {
				best = i;
				bestSpeed = sp;
			}
		}
		if (best < 0) return false;
		stowMainHand();
		equipStack(EquipmentSlot.MAINHAND, inventory.removeStack(best));
		return true;
	}

	/** Guarda o que estiver na mão principal de volta no inventário. */
	public void stowMainHand() {
		ItemStack cur = getMainHandStack();
		if (!cur.isEmpty()) {
			equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			giveToInventory(cur);
		}
	}

	private void autoEquipArmor() {
		for (int i = 0; i < inventory.size(); i++) {
			ItemStack s = inventory.getStack(i);
			if (s.isEmpty() || !(s.getItem() instanceof ArmorItem armor)) continue;
			EquipmentSlot slot = armor.getSlotType();
			if (slot != EquipmentSlot.HEAD && slot != EquipmentSlot.CHEST && slot != EquipmentSlot.LEGS && slot != EquipmentSlot.FEET) continue;
			ItemStack cur = getEquippedStack(slot);
			boolean better = cur.isEmpty()
					|| (cur.getItem() instanceof ArmorItem ca && armor.getProtection() > ca.getProtection());
			if (better) {
				ItemStack worn = s.copyWithCount(1);
				s.decrement(1);
				equipStack(slot, worn);
				if (!cur.isEmpty()) giveToInventory(cur);
				playSound(SoundEvents.ENTITY_ALLAY_ITEM_TAKEN, 0.8f, 1.1f);
				say("armor_equipped", 600, false, "item", worn.getItem().getName().getString());
				return;
			}
		}
	}

	// ================================================================ laser
	public void fireLaser(LivingEntity target) {
		if (!(getWorld() instanceof ServerWorld sw)) return;
		float yaw = getBodyYaw() * MathHelper.RADIANS_PER_DEGREE;
		Vec3d left = new Vec3d(MathHelper.cos(yaw), 0, MathHelper.sin(yaw));
		Vec3d fwd = new Vec3d(-MathHelper.sin(yaw), 0, MathHelper.cos(yaw));
		Vec3d from = getPos().add(0, 1.3, 0).add(left.multiply(0.35)).add(fwd.multiply(0.65));
		Vec3d to = target.getPos().add(0, target.getHeight() * 0.6, 0);
		LaserUtil.fire(sw, this, from, to.subtract(from), 28.0, LASER_DAMAGE,
				e -> e instanceof AllenEntity || (e instanceof PlayerEntity p && isOwner(p)));
		swingHand(Hand.OFF_HAND);
		emote(Emotion.ANGRY, 50);
		say("laser_fire", 500);
	}

	// ================================================================ abraço
	public boolean wantsHug() { return hugRequested; }

	public void requestHug() {
		if (hugCooldown <= 0 && !isHugging() && !isSleeping()) hugRequested = true;
	}

	public void cancelHug() {
		hugRequested = false;
		if (isHugging() || hugCam != null) releaseHugCam(getOwner());
		setHugging(false);
	}

	public void beginHug(PlayerEntity owner) {
		if (isLounging()) endLounge(false);
		hugRequested = false;
		setHugging(true);
		hugTimer = 0;
		Vec3d d = getPos().subtract(owner.getPos());
		d = new Vec3d(d.x, 0, d.z);
		if (d.lengthSquared() < 0.01) d = owner.getRotationVec(1f).multiply(1, 0, 1);
		d = d.normalize();
		hugAnchor = owner.getPos().add(d.multiply(0.85));
		// o jogador fica "preso" no abraço, com o rosto afundado no peitoral
		owner.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, HUG_LENGTH + 10, 6, false, false, true));
		if (getWorld() instanceof ServerWorld sw) {
			hugCam = new HugCamEntity(ModEntities.HUG_CAM, sw);
			updateHugCam(owner, 0);
			sw.spawnEntity(hugCam);
		}
		getNavigation().stop();
		emote(Emotion.LOVE, 60);
		playSound(SoundEvents.ENTITY_ALLAY_ITEM_GIVEN, 1.0f, 1.3f);
		say("hug_start", 0, true);
	}

	public void hugTick(PlayerEntity owner, int t) {
		hugTimer = t;
		if (hugAnchor != null && squaredDistanceTo(hugAnchor) > 0.01) {
			Vec3d delta = hugAnchor.subtract(getPos());
			if (getWorld().isSpaceEmpty(this, getBoundingBox().offset(delta.x, 0, delta.z))) {
				refreshPositionAndAngles(hugAnchor.x, getY(), hugAnchor.z, getYaw(), getPitch());
			}
		}
		double dx = owner.getX() - getX();
		double dz = owner.getZ() - getZ();
		float yaw = (float) (MathHelper.atan2(dz, dx) * 57.2957795) - 90f;
		setYaw(yaw);
		setBodyYaw(yaw);
		setHeadYaw(yaw);
		getLookControl().lookAt(owner, 60f, 60f);

		// câmera: só depois de uns ticks (o cliente precisa receber a entidade antes)
		if (hugCam != null) updateHugCam(owner, t);
		if (t == 5 && hugCam != null && owner instanceof ServerPlayerEntity sp) {
			sp.networkHandler.sendPacket(new SetCameraEntityS2CPacket(hugCam));
			ServerPlayNetworking.send(sp, new HugFxPayload(true));
		}
		if (t >= 8) {
			// "afogando": só o efeito (bolhas), sem dano. O ar nunca passa de ~30%.
			owner.setAir(Math.max(90, owner.getMaxAir() - (t - 8) * 3));
			if (t % 9 == 0 && getWorld() instanceof ServerWorld sw2) {
				sw2.spawnParticles(ParticleTypes.BUBBLE, hugCam != null ? hugCam.getX() : getX(), getY() + 1.3, hugCam != null ? hugCam.getZ() : getZ(), 5, 0.15, 0.1, 0.15, 0.02);
				sw2.playSound(null, getX(), getY() + 1.2, getZ(), SoundEvents.BLOCK_BUBBLE_COLUMN_BUBBLE_POP, SoundCategory.PLAYERS, 0.7f, 0.8f + random.nextFloat() * 0.4f);
			}
		}
		if (t == 24) {
			emote(Emotion.EMBARRASSED, 200);
			say("hug_awkward", 0, true);
		}
		if (t == 52) {
			say("hug_awkward2", 0, true);
		}
		if (t % 12 == 0 && getWorld() instanceof ServerWorld sw) {
			sw.spawnParticles(ParticleTypes.HEART, getX(), getY() + 1.9, getZ(), 1, 0.3, 0.1, 0.3, 0.0);
		}
	}

	/** Posiciona a câmera entre os seios, olhando pro corpo do Allen. */
	private void updateHugCam(PlayerEntity owner, int t) {
		if (hugCam == null) return;
		float y = getBodyYaw();
		float rad = y * MathHelper.RADIANS_PER_DEGREE;
		double wob = MathHelper.sin(t * 0.35f) * 0.02;
		double x = getX() + -MathHelper.sin(rad) * 0.33 + wob;
		double z = getZ() + MathHelper.cos(rad) * 0.33 + wob;
		hugCam.refreshPositionAndAngles(x, getY() + 1.17, z, y + 180f, 12f + MathHelper.sin(t * 0.2f) * 3f);
	}

	private void releaseHugCam(PlayerEntity owner) {
		if (owner instanceof ServerPlayerEntity sp) {
			sp.networkHandler.sendPacket(new SetCameraEntityS2CPacket(sp));
			ServerPlayNetworking.send(sp, new HugFxPayload(false));
			sp.setAir(sp.getMaxAir());
		}
		if (hugCam != null) {
			hugCam.discard();
			hugCam = null;
		}
	}

	public void endHug(PlayerEntity owner) {
		releaseHugCam(owner);
		setHugging(false);
		hugRequested = false;
		hugCooldown = 6000;
		joy = 0.2f;
		affection = Math.min(100, affection + 6);
		owner.heal(4.0f);
		owner.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 0));
		emote(Emotion.EMBARRASSED, 200);
		say("hug_end", 0, true);
		playSound(SoundEvents.ENTITY_ALLAY_AMBIENT_WITH_ITEM, 1.0f, 1.6f);
	}

	public int getHugTimer() { return hugTimer; }

	// ================================================================ golpe especial: butt slam
	/**
	 * Bunda-bomba: acerta todo mob hostil num raio de 2 blocos, causa 5 de dano e arremessa longe.
	 * Se tiver uma parede atrás do alvo, aparecem partículas do bloco e leva +17 de dano.
	 */
	public void slamImpact() {
		if (!(getWorld() instanceof ServerWorld sw)) return;
		slamCooldown = 120;
		playSound(ModSounds.BUTT_SLAM, 1.3f, 1.0f);
		sw.spawnParticles(ParticleTypes.POOF, getX(), getY() + 0.8, getZ(), 12, 0.5, 0.3, 0.5, 0.05);
		for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(2.0, 0.6, 2.0),
				t -> t != this && t.isAlive() && !(t instanceof PlayerEntity) && !(t instanceof AllenEntity))) {
			Vec3d dir = e.getPos().subtract(getPos());
			dir = new Vec3d(dir.x, 0, dir.z);
			dir = dir.lengthSquared() < 1.0E-4 ? new Vec3d(0, 0, 1) : dir.normalize();
			float dmg = SLAM_DAMAGE;
			Vec3d from = e.getPos().add(0, e.getHeight() * 0.5, 0);
			BlockHitResult wall = sw.raycast(new RaycastContext(from, from.add(dir.multiply(3.5)),
					RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, e));
			if (wall.getType() == HitResult.Type.BLOCK) {
				dmg += SLAM_WALL_BONUS;
				BlockState st = sw.getBlockState(wall.getBlockPos());
				Vec3d hp = wall.getPos();
				sw.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, st), hp.x, hp.y, hp.z, 40, 0.35, 0.35, 0.35, 0.2);
				sw.playSound(null, hp.x, hp.y, hp.z, st.getSoundGroup().getBreakSound(), SoundCategory.BLOCKS, 1.0f, 0.7f);
				say("slam_wall", 200, true);
			} else {
				say("slam", 300);
			}
			e.damage(sw.getDamageSources().mobAttack(this), dmg);
			e.takeKnockback(2.2, -dir.x, -dir.z);
			e.addVelocity(0, 0.55, 0);
			e.velocityModified = true;
		}
	}

	// ================================================================ hobbies (iniciativa própria)
	private void maybeStartHobby() {
		if (hobby != Hobby.NONE || hobbyCooldown > 0 || age % 40 != 0) return;
		PlayerEntity owner = getOwner();
		if (owner == null || owner.squaredDistanceTo(this) > 16 * 16) return;
		if (getTarget() != null || isSleeping() || isHugging() || isLounging() || getTask() != Task.NONE || isStaying()) return;
		if (getWorld().isNight()) return;
		if (random.nextInt(8) != 0) return;
		hobbyCooldown = 4800 + random.nextInt(6000);
		hobby = random.nextBoolean() ? Hobby.LOUNGE : Hobby.BUILD;
	}

	public void setHomeHere(BlockPos p) {
		home = p;
		homeDim = getWorld().getRegistryKey().getValue().toString();
	}

	// ---------------------------------------------------------------- cama (sem dormir)
	public void beginLounge(BlockPos bed, int pose) {
		BlockState st = getWorld().getBlockState(bed);
		if (!(st.getBlock() instanceof BedBlock)) return;
		loungeBed = bed;
		loungeTicks = 900 + random.nextInt(900);
		nextPoseChange = 260 + random.nextInt(220);
		getNavigation().stop();
		dataTracker.set(LOUNGE, pose);
		applyLoungePlacement(pose);
		say(pose == POSE_BENT ? "lounge_butt" : "lounge_start", 0, true);
		emote(pose == POSE_BENT ? Emotion.HAPPY : Emotion.SLEEPY, 200);
	}

	private void applyLoungePlacement(int pose) {
		if (loungeBed == null) return;
		BlockState st = getWorld().getBlockState(loungeBed);
		if (!(st.getBlock() instanceof BedBlock)) { endLounge(false); return; }
		Direction d = st.get(BedBlock.FACING); // pé -> cabeceira
		double cx = loungeBed.getX() + 0.5 - d.getOffsetX() * 0.5;
		double cz = loungeBed.getZ() + 0.5 - d.getOffsetZ() * 0.5;
		double y = loungeBed.getY() + 0.5625;
		float yaw = switch (pose) {
			case POSE_SUPINE -> d.getOpposite().asRotation();
			default -> d.asRotation();
		};
		if (pose == POSE_BENT) { cx -= d.getOffsetX() * 0.3; cz -= d.getOffsetZ() * 0.3; }
		refreshPositionAndAngles(cx, y, cz, yaw, 0f);
		setBodyYaw(yaw);
		setHeadYaw(yaw);
		setVelocity(Vec3d.ZERO);
	}

	private void tickLounge() {
		if (hurtTime > 0 || getTarget() != null || getWorld().isNight()) { endLounge(false); return; }
		loungeTicks--;
		nextPoseChange--;
		if (nextPoseChange <= 0) {
			nextPoseChange = 260 + random.nextInt(260);
			int np = 1 + random.nextInt(4);
			dataTracker.set(LOUNGE, np);
			say(np == POSE_BENT ? "lounge_butt" : "lounge_change", 300);
			emote(np == POSE_BENT ? Emotion.HAPPY : Emotion.NEUTRAL, 120);
		}
		applyLoungePlacement(getLoungePose());
		if (loungeTicks <= 0) endLounge(true);
	}

	public void endLounge(boolean speak) {
		dataTracker.set(LOUNGE, 0);
		loungeBed = null;
		hobby = Hobby.NONE;
		hobbyCooldown = 3000;
		if (speak) say("lounge_end", 0, true);
	}

	// ================================================================ eventos externos
	public void onOwnerKilled(LivingEntity victim) {
		if (victim instanceof CreeperEntity) {
			say("kill_creeper", 300);
		} else if (victim instanceof EndermanEntity) {
			say("kill_enderman", 300);
		} else if (victim instanceof WardenEntity || victim instanceof EnderDragonEntity || victim instanceof WitherEntity) {
			emote(Emotion.EXCITED, 200);
			boostJoy(1.0f);
			say("kill_boss", 0, true);
		} else if (victim instanceof HostileEntity) {
			say("kill_generic", 900);
		}
	}

	public void onOwnerDied() {
		emote(Emotion.SAD, 400);
		say("owner_death", 0, true);
	}

	public void onOwnerRespawned() {
		emote(Emotion.HAPPY, 200);
		boostJoy(0.4f);
		say("owner_respawn", 0, true);
	}

	// ================================================================ dano, morte, persistência
	@Override
	public boolean damage(DamageSource source, float amount) {
		if (getWorld().isClient) return super.damage(source, amount);
		if (source.getAttacker() instanceof PlayerEntity p && isOwner(p)) {
			if (isBehind(p) || isLounging()) {
				smack(p);
				return false;
			}
			affection = Math.max(0, affection - 3);
			emote(affection < 30 ? Emotion.ANGRY : Emotion.SAD, 120);
			say("allen_hurt_by_owner", 100, true);
			return false; // elu não se machuca com o dono
		}
		boolean r = super.damage(source, amount);
		if (r && amount > 0) {
			if (getHealth() < getMaxHealth() * 0.3f) emote(Emotion.SCARED, 100);
			else emote(Emotion.ANGRY, 60);
			say("allen_hurt", 300);
			if (isSleeping()) wakeUp();
		}
		return r;
	}

	@Override
	public void onDeath(DamageSource source) {
		super.onDeath(source);
		if (!getWorld().isClient) {
			if (hugCam != null) releaseHugCam(getOwner());
			ItemScatterer.spawn(getWorld(), getBlockPos(), inventory);
			PlayerEntity owner = getOwner();
			if (owner instanceof ServerPlayerEntity sp) {
				sp.sendMessage(Text.translatable("message.allen.died", getBlockPos().getX(), getBlockPos().getY(), getBlockPos().getZ())
						.formatted(Formatting.RED), false);
			}
		}
	}

	/** Elu odeia calor: não atravessa portais (principalmente os do Nether). */
	public boolean canUsePortals(boolean allowVehicles) {
		return false;
	}

	protected boolean isImmobile() {
		return super.isImmobile() || isSleeping() || isLounging();
	}

	/** Todo pulo faz um "CLAP" engraçado. */
	@Override
	protected void jump() {
		super.jump();
		if (!getWorld().isClient) {
			getWorld().playSound(null, getX(), getY(), getZ(), ModSounds.BUTT_CLAP, SoundCategory.NEUTRAL, 0.9f,
					0.85f + random.nextFloat() * 0.35f);
		}
	}

	@Override
	public boolean canImmediatelyDespawn(double distanceSquared) {
		return false;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return switch (getEmotion()) {
			case HAPPY, EXCITED, LOVE -> SoundEvents.ENTITY_ALLAY_AMBIENT_WITH_ITEM;
			case ANGRY -> SoundEvents.ENTITY_VEX_AMBIENT;
			case SLEEPY -> null;
			default -> SoundEvents.ENTITY_ALLAY_AMBIENT_WITHOUT_ITEM;
		};
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ENTITY_ALLAY_HURT;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return SoundEvents.ENTITY_ALLAY_DEATH;
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound nbt) {
		super.writeCustomDataToNbt(nbt);
		UUID owner = getOwnerUuid();
		if (owner != null) nbt.putUuid("Owner", owner);
		nbt.putBoolean("Staying", isStaying());
		nbt.putInt("Task", getTask().ordinal());
		nbt.putFloat("Hunger", hunger);
		nbt.putInt("Affection", affection);
		nbt.putFloat("Joy", joy);
		nbt.putBoolean("GunGiven", gunGiven);
		nbt.putInt("HugCooldown", hugCooldown);
		nbt.putFloat("BustSize", getBustSize());
		nbt.putFloat("BustPerk", getBustPerk());
		nbt.putFloat("ButtSize", getButtSize());
		if (home != null) {
			nbt.putInt("HomeX", home.getX());
			nbt.putInt("HomeY", home.getY());
			nbt.putInt("HomeZ", home.getZ());
			nbt.putString("HomeDim", homeDim);
		}
		nbt.put("AllenInventory", inventory.toNbtList(getRegistryManager()));
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound nbt) {
		super.readCustomDataFromNbt(nbt);
		if (nbt.containsUuid("Owner")) dataTracker.set(OWNER, Optional.of(nbt.getUuid("Owner")));
		setStaying(nbt.getBoolean("Staying"));
		setTask(Task.byId(nbt.getInt("Task")));
		if (nbt.contains("Hunger")) hunger = nbt.getFloat("Hunger");
		if (nbt.contains("Affection")) affection = nbt.getInt("Affection");
		joy = nbt.getFloat("Joy");
		gunGiven = nbt.getBoolean("GunGiven");
		if (nbt.contains("HugCooldown")) hugCooldown = nbt.getInt("HugCooldown");
		if (nbt.contains("BustSize")) setBustSize(nbt.getFloat("BustSize"));
		if (nbt.contains("BustPerk")) setBustPerk(nbt.getFloat("BustPerk"));
		if (nbt.contains("ButtSize")) setButtSize(nbt.getFloat("ButtSize"));
		if (nbt.contains("HomeX")) {
			home = new BlockPos(nbt.getInt("HomeX"), nbt.getInt("HomeY"), nbt.getInt("HomeZ"));
			homeDim = nbt.getString("HomeDim");
		}
		inventory.readNbtList(nbt.getList("AllenInventory", NbtElement.COMPOUND_TYPE), getRegistryManager());
	}

	/** Útil para comandos: acha o Allen mais próximo de uma posição. */
	@Nullable
	public static AllenEntity nearest(World world, Vec3d pos, double radius) {
		AllenEntity best = null;
		double bd = radius * radius;
		for (AllenEntity a : world.getEntitiesByType(ModEntities.ALLEN, new net.minecraft.util.math.Box(pos, pos).expand(radius), e -> true)) {
			double d = a.squaredDistanceTo(pos);
			if (d < bd) {
				bd = d;
				best = a;
			}
		}
		return best;
	}
}
