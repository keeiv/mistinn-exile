package life.shizune.mistinn.rift;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 裂隙之子: what came down out of the tear over Shi-da's observatory. It hangs in the air over the observatory's deck, held
 * by a tether of crystal that runs up into the tear, and drifts slowly round above the deck; it does not walk, and blows on
 * it glance off its hide, half as hard, while its core is closed (arrows and the like a little less so).
 *
 * <p>It has three works, in turn, and a fourth for whoever comes too close:
 * <ul>
 * <li><b>Skyfall</b>: a ring of light under each hunter near (and a few more about the deck), and a moment later
 * shards of the tear fall into each ring. Step out of it.</li>
 * <li><b>The pull</b>: its arms spread and its core brightens, rising in pitch; then it drags every hunter near towards
 * itself, over the deck towards where it hangs. The parapet holds; so does a hunter who crouches and holds on (they are
 * dragged a third as hard).</li>
 * <li><b>Spent</b>: after the pull it sinks to the deck and its ribs open on its core for a few seconds. Then a
 * blow struck close lands twice as hard.</li>
 * <li><b>The sweep</b>: a hunter within reach of its blades, between its works, is cut at.</li>
 * </ul>
 * Below half its strength its tether cracks: it calls two hounds down out of the tear onto the deck, once, works faster
 * after, and its skyfall spreads wider. Brought down, it falls apart into shards and leaves what the forebears' last craft
 * carried.
 */
public class RiftChild extends Monster implements RiftTouched {
	/** How long the rings burn before the shards fall, how hard they strike and how wide the ring. */
	public static final int SKYFALL_WARNING = 30;
	public static final float SKYFALL_DAMAGE = 8.0F;
	public static final double SKYFALL_REACH = 1.8;
	/** The pull: how long its warning, how long it drags, how far it reaches, and how hard (a crouching hunter a third). */
	public static final int PULL_WINDUP = 30;
	public static final int PULL_TIME = 24;
	public static final double PULL_REACH = 26.0;
	public static final double PULL_STRENGTH = 0.2;
	/** How long it lies spent after the pull, and how much harder blows land meanwhile; how much softer while closed. */
	public static final int SPENT = 70;
	public static final float OPEN = 2.0F;
	public static final float CLOSED = 0.5F;
	public static final float CLOSED_FAR = 0.7F;
	/** The sweep: how near, how long the wind-up, how hard. */
	public static final double SWEEP_REACH = 4.5;
	public static final int SWEEP_WINDUP = 12;
	public static final int SWEEP_TIME = 6;
	public static final float SWEEP_DAMAGE = 10.0F;
	/** Between works, and once it is wounded. */
	public static final int GAP = 40;
	public static final int GAP_WOUNDED = 26;
	/** Below this share of its strength it is wounded: its tether cracks, it works faster and its skyfall spreads wider. */
	public static final float WOUNDED = 0.5F;
	/** How many hounds it calls down out of the tear, once, as it is wounded. */
	public static final int CALLED = 2;
	/** How high it hangs over its post, and how far round it it drifts. */
	public static final double HANG = 6.0;
	public static final double DRIFT = 6.0;

	/** What it is doing, shown to the clients so each work is seen coming. */
	public enum Move {
		NONE, SKYFALL, PULL_WINDUP, PULL, SPENT, SWEEP_WINDUP, SWEEP
	}

	private static final EntityDataAccessor<Integer> DATA_MOVE = SynchedEntityData.defineId(RiftChild.class, EntityDataSerializers.INT);
	private static final DustParticleOptions RING = new DustParticleOptions(0xFF5A3A, 1.4F);
	private static final DustParticleOptions SHARD = new DustParticleOptions(0xFFB08A, 1.0F);

	private final ServerBossEvent bar = new ServerBossEvent(java.util.UUID.randomUUID(), this.getDisplayName(), BossEvent.BossBarColor.RED,
		BossEvent.BossBarOverlay.NOTCHED_10);
	private final List<Vec3> rings = new ArrayList<>();
	private Vec3 post = Vec3.ZERO;
	private boolean posted;
	private int moveTimer;
	private int ringTimer;
	private int gap = GAP;
	private boolean called;
	private int nextWork;
	private int shownAge;
	private Move shownMove = Move.NONE;

	public RiftChild(final EntityType<? extends RiftChild> type, final Level level) {
		super(type, level);
		this.xpReward = 150;
		this.setNoGravity(true);
		this.setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 300.0)
			.add(Attributes.ARMOR, 8.0)
			.add(Attributes.ATTACK_DAMAGE, 10.0)
			.add(Attributes.MOVEMENT_SPEED, 0.25)
			.add(Attributes.FOLLOW_RANGE, 48.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_MOVE, 0);
	}

	/** Hangs it over the point it keeps (the observatory's middle). */
	public void post(final Vec3 at) {
		this.post = at;
		this.posted = true;
	}

	/** What it is doing now. */
	public Move move() {
		return Move.values()[Mth.clamp(this.entityData.get(DATA_MOVE), 0, Move.values().length - 1)];
	}

	/** The move its age ({@code moveAge}) counts. News of a new move can come between ticks, and would be drawn at the old one's age. */
	public Move shownMove() {
		return this.shownMove;
	}

	/** Ticks since the move it is in began, as this side has seen it. */
	public int moveAge() {
		return this.shownAge;
	}

	/** Whether it is wounded past half: it works faster and its skyfall spreads wider. */
	public boolean wounded() {
		return this.getHealth() < this.getMaxHealth() * WOUNDED;
	}

	/** Whether it has called its hounds down. */
	public boolean called() {
		return this.called;
	}

	/** Wounded: its tether cracks with a sound like ice, and it calls hounds down out of the tear onto the deck below it. */
	private void call(final ServerLevel level) {
		level.playSound(null, this.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 4.0F, 0.5F);
		level.sendParticles(SHARD, this.getX(), this.getY() + 5.0, this.getZ(), 40, 0.3, 1.5, 0.3, 0.05);
		for (int i = 0; i < CALLED; i++) {
			RiftHound hound = life.shizune.mistinn.registry.MistinnEntities.RIFT_HOUND.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
			if (hound == null) {
				continue;
			}
			double angle = this.random.nextDouble() * Math.PI * 2.0;
			hound.snapTo(this.post.x + Math.cos(angle) * 5.0, this.post.y + 0.2, this.post.z + Math.sin(angle) * 5.0, this.random.nextFloat() * 360.0F, 0.0F);
			hound.setPersistenceRequired();
			level.addFreshEntity(hound);
			level.sendParticles(ParticleTypes.CRIMSON_SPORE, hound.getX(), hound.getY() + 0.6, hound.getZ(), 30, 0.4, 0.6, 0.4, 0.02);
		}
	}

	/** Whether its core is open: blows land harder. */
	public boolean open() {
		return this.move() == Move.SPENT;
	}

	private void set(final Move move, final int ticks) {
		this.entityData.set(DATA_MOVE, move.ordinal());
		this.moveTimer = ticks;
	}

	@Override
	public void tick() {
		super.tick();
		Move now = this.move();
		if (now != this.shownMove) {
			this.shownMove = now;
			this.shownAge = 0;
		} else {
			this.shownAge++;
		}
		// it hangs: nothing holds it up but the tether
		this.fallDistance = 0.0;
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (!this.posted) {
			this.post(this.position());
		}
		this.bar.setProgress(this.getHealth() / this.getMaxHealth());
		if (!this.called && this.wounded()) {
			this.called = true;
			this.call(level);
		}
		List<ServerPlayer> near = this.hunters(level, PULL_REACH);
		if (!near.isEmpty()) {
			life.shizune.mistinn.team.PartyScale.engage(this, level, PULL_REACH, life.shizune.mistinn.team.PartyScale.HERALD_HP);
		}
		this.drift(near);
		this.tickRings(level);
		Move move = this.move();
		if (move != Move.NONE) {
			this.moveTimer--;
		}
		switch (move) {
			case NONE -> {
				if (near.isEmpty()) {
					return;
				}
				ServerPlayer close = this.closest(near);
				if (close != null && close.distanceTo(this) <= SWEEP_REACH) {
					this.set(Move.SWEEP_WINDUP, SWEEP_WINDUP);
					level.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 2.0F, 0.6F);
					return;
				}
				if (--this.gap > 0) {
					return;
				}
				this.gap = this.wounded() ? GAP_WOUNDED : GAP;
				if (this.nextWork++ % 2 == 0) {
					this.skyfall(level, near);
				} else {
					this.set(Move.PULL_WINDUP, PULL_WINDUP);
					level.playSound(null, this.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 3.0F, 0.5F);
				}
			}
			case SKYFALL -> {
				if (this.moveTimer <= 0) {
					this.set(Move.NONE, 0);
				}
			}
			case PULL_WINDUP -> {
				if (this.tickCount % 4 == 0) {
					level.sendParticles(ParticleTypes.CRIMSON_SPORE, this.getX(), this.getY() + 2.6, this.getZ(), 6, 0.4, 0.4, 0.4, 0.02);
				}
				if (this.moveTimer <= 0) {
					this.set(Move.PULL, PULL_TIME);
					level.playSound(null, this.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 2.0F, 1.4F);
				}
			}
			case PULL -> {
				for (ServerPlayer hunter : near) {
					this.pull(hunter);
				}
				if (this.moveTimer <= 0) {
					this.set(Move.SPENT, SPENT);
					level.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 3.0F, 0.5F);
				}
			}
			case SPENT -> {
				if (this.tickCount % 5 == 0) {
					level.sendParticles(ParticleTypes.FALLING_LAVA, this.getX(), this.getY() + 2.4, this.getZ(), 2, 0.3, 0.2, 0.3, 0.0);
				}
				if (this.moveTimer <= 0) {
					this.set(Move.NONE, 0);
				}
			}
			case SWEEP_WINDUP -> {
				if (this.moveTimer <= 0) {
					this.set(Move.SWEEP, SWEEP_TIME);
					this.sweep(level, near);
				}
			}
			case SWEEP -> {
				if (this.moveTimer <= 0) {
					this.set(Move.NONE, 0);
				}
			}
		}
	}

	/** The hunters within a reach of it, alive and playing (not watching, not in creative). */
	private List<ServerPlayer> hunters(final ServerLevel level, final double reach) {
		List<ServerPlayer> near = new ArrayList<>();
		for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(reach))) {
			if (player.isAlive() && !player.isSpectator() && !player.isCreative()) {
				near.add(player);
			}
		}
		return near;
	}

	private @Nullable ServerPlayer closest(final List<ServerPlayer> near) {
		ServerPlayer best = null;
		for (ServerPlayer player : near) {
			if (best == null || player.distanceToSqr(this) < best.distanceToSqr(this)) {
				best = player;
			}
		}
		return best;
	}

	/**
	 * Drifts round its post, high over the deck, turned towards the nearest hunter; spent, it sinks to the deck's
	 * height where it is.
	 */
	private void drift(final List<ServerPlayer> near) {
		ServerPlayer facing = this.closest(near);
		Vec3 aim;
		if (this.move() == Move.SPENT) {
			aim = new Vec3(this.getX(), this.post.y + 0.5, this.getZ());
		} else if (this.move() == Move.PULL_WINDUP || this.move() == Move.PULL || this.move() == Move.SWEEP_WINDUP || this.move() == Move.SWEEP) {
			aim = this.position();
		} else {
			double angle = this.tickCount * 0.008;
			aim = this.post.add(Math.cos(angle) * DRIFT, HANG, Math.sin(angle) * DRIFT);
		}
		Vec3 to = aim.subtract(this.position());
		double length = to.length();
		// it comes down out of the tear quickly, and drifts slowly once over the deck
		Vec3 step = length < 0.05 ? Vec3.ZERO : to.scale(Math.min(length > 6.0 ? 0.35 : 0.12, length) / length);
		this.setDeltaMovement(step);
		this.move(net.minecraft.world.entity.MoverType.SELF, step);
		// the nearest hunter is its mark, so whoever it hangs over feels hunted
		if (facing != this.getTarget()) {
			this.setTarget(facing);
		}
		if (facing != null) {
			double dx = facing.getX() - this.getX();
			double dz = facing.getZ() - this.getZ();
			float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
			this.setYRot(yaw);
			this.setYHeadRot(yaw);
			this.yBodyRot = yaw;
		}
	}

	/** Rings under each hunter near, and two more about the first of them; the shards fall when they have burned a while. */
	private void skyfall(final ServerLevel level, final List<ServerPlayer> near) {
		this.rings.clear();
		for (ServerPlayer hunter : near) {
			this.rings.add(hunter.position());
		}
		Vec3 first = near.getFirst().position();
		for (int i = 0; i < (this.wounded() ? 5 : 2); i++) {
			double angle = this.random.nextDouble() * Math.PI * 2.0;
			double out = this.wounded() ? 3.0 + this.random.nextDouble() * 4.0 : 3.5;
			this.rings.add(first.add(Math.cos(angle) * out, 0.0, Math.sin(angle) * out));
		}
		this.set(Move.SKYFALL, SKYFALL_WARNING + 10);
		this.ringTimer = SKYFALL_WARNING;
		level.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 3.0F, 0.5F);
	}

	private void tickRings(final ServerLevel level) {
		if (this.rings.isEmpty()) {
			return;
		}
		if (--this.ringTimer > 0) {
			if (this.tickCount % 3 == 0) {
				for (Vec3 at : this.rings) {
					for (int i = 0; i < 12; i++) {
						double angle = i * Math.PI / 6.0;
						level.sendParticles(RING, at.x + Math.cos(angle) * SKYFALL_REACH, at.y + 0.15, at.z + Math.sin(angle) * SKYFALL_REACH, 1, 0.0, 0.0,
							0.0, 0.0);
					}
				}
			}
			return;
		}
		for (Vec3 at : this.rings) {
			level.sendParticles(SHARD, at.x, at.y + 4.0, at.z, 30, 0.3, 2.0, 0.3, 0.0);
			level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 0.3, at.z, 16, 0.6, 0.2, 0.6, 0.3);
			level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 2.0F, 0.7F);
			for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(SKYFALL_REACH, 2.0, SKYFALL_REACH),
				e -> e != this && !(e instanceof RiftTouched))) {
				if (Math.hypot(hit.getX() - at.x, hit.getZ() - at.z) <= SKYFALL_REACH) {
					hit.hurtServer(level, level.damageSources().mobAttack(this), SKYFALL_DAMAGE);
				}
			}
		}
		this.rings.clear();
	}

	/** One tick of the pull on one hunter: towards it, level, as hard as they are near; a third as hard if they crouch. */
	private void pull(final ServerPlayer hunter) {
		Vec3 to = new Vec3(this.getX() - hunter.getX(), 0.0, this.getZ() - hunter.getZ());
		double distance = to.length();
		if (distance < 1.5) {
			return;
		}
		double strength = PULL_STRENGTH * (0.5 + 0.5 * (1.0 - Math.min(1.0, distance / PULL_REACH))) * (hunter.isShiftKeyDown() ? 1.0 / 3.0 : 1.0);
		Vec3 drag = to.scale(strength / distance);
		hunter.setDeltaMovement(hunter.getDeltaMovement().add(drag));
		hunter.syncVelocity = true;
	}

	/** The sweep: every hunter within reach before it is cut. */
	private void sweep(final ServerLevel level, final List<ServerPlayer> near) {
		level.playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 2.0F, 0.6F);
		Vec3 facing = Vec3.directionFromRotation(0.0F, this.getYRot());
		for (ServerPlayer hunter : near) {
			Vec3 to = hunter.position().subtract(this.position());
			if (to.horizontalDistance() <= SWEEP_REACH && to.normalize().dot(facing) > -0.2) {
				hunter.hurtServer(level, level.damageSources().mobAttack(this), SWEEP_DAMAGE);
			}
		}
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		Entity direct = source.getDirectEntity();
		boolean close = direct instanceof Player;
		float scale = this.open() ? (close ? OPEN : 1.0F) : close ? CLOSED : direct != null ? CLOSED_FAR : 1.0F;
		return super.hurtServer(level, source, amount * scale);
	}

	@Override
	public void die(final DamageSource source) {
		super.die(source);
		this.bar.removeAllPlayers();
		if (this.level() instanceof ServerLevel) {
			ServerPlayer killer = source.getEntity() instanceof ServerPlayer player ? player
				: this.getLastHurtByPlayer() instanceof ServerPlayer striker ? striker : null;
			if (killer != null) {
				for (ServerPlayer hunter : life.shizune.mistinn.salt.Spoils.sharers(killer, this, 0.0)) {
					life.shizune.mistinn.achievement.AchievementService.grant(hunter, life.shizune.mistinn.achievement.Achievement.RIFT_CHILD_SLAIN);
				}
			}
		}
	}

	@Override
	protected void tickDeath() {
		super.tickDeath();
		if (this.level() instanceof ServerLevel level && this.deathTime % 4 == 0) {
			level.sendParticles(SHARD, this.getX(), this.getY() + 2.0, this.getZ(), 12, 0.6, 1.4, 0.6, 0.05);
		}
	}

	@Override
	public void startSeenByPlayer(final ServerPlayer player) {
		super.startSeenByPlayer(player);
		this.bar.addPlayer(player);
	}

	@Override
	public void stopSeenByPlayer(final ServerPlayer player) {
		super.stopSeenByPlayer(player);
		this.bar.removePlayer(player);
	}

	@Override
	public void remove(final RemovalReason reason) {
		this.bar.removeAllPlayers();
		super.remove(reason);
	}

	@Override
	protected void addAdditionalSaveData(final net.minecraft.world.level.storage.ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("called", this.called);
		output.putDouble("post_x", this.post.x);
		output.putDouble("post_y", this.post.y);
		output.putDouble("post_z", this.post.z);
		output.putBoolean("posted", this.posted);
	}

	@Override
	protected void readAdditionalSaveData(final net.minecraft.world.level.storage.ValueInput input) {
		super.readAdditionalSaveData(input);
		this.called = input.getBooleanOr("called", false);
		this.posted = input.getBooleanOr("posted", false);
		this.post = new Vec3(input.getDoubleOr("post_x", 0.0), input.getDoubleOr("post_y", 0.0), input.getDoubleOr("post_z", 0.0));
	}

	@Override
	public boolean removeWhenFarAway(final double distance) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected float getSoundVolume() {
		return 4.0F;
	}

	@Override
	public float getVoicePitch() {
		return 0.4F + this.random.nextFloat() * 0.1F;
	}

	@Override
	protected net.minecraft.sounds.SoundEvent getAmbientSound() {
		return SoundEvents.AMETHYST_BLOCK_RESONATE;
	}

	@Override
	protected net.minecraft.sounds.SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.AMETHYST_CLUSTER_HIT;
	}

	@Override
	protected net.minecraft.sounds.SoundEvent getDeathSound() {
		return SoundEvents.AMETHYST_CLUSTER_BREAK;
	}
}
