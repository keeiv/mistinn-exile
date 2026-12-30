package life.shizune.mistinn.thorn;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.living.Embodied;
import life.shizune.mistinn.registry.HuntEntities;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * 插下的棘: a thorn that has left it, on its way through the air, or standing where it came down, or on its way home. A hunter
 * cannot walk through one that stands, and can cut it down; no beast takes any notice of it. It is counted among the living
 * only so that a blade can find it.
 */
public final class ThornStake extends LivingEntity implements Embodied {
	private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(ThornStake.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> DATA_BLACK = SynchedEntityData.defineId(ThornStake.class, EntityDataSerializers.BOOLEAN);

	/** What one may be doing. */
	public enum State {
		FLUNG, STANDS, STIRS, HOMES;

		private static final State[] ALL = values();
	}

	/** How much a pale one stands before it goes, and a black one, in points of harm. */
	private static final float BEARS = 16.0F;
	private static final float BEARS_BLACK = 30.0F;
	/** How long it stands if nobody sees to it, how long it takes coming up, and how long one may be in the air, in ticks. */
	private static final int LASTS = 1100;
	private static final float COMES_UP = 5.0F;
	private static final int FLIES = 60;
	static final double FALLS = 0.035;
	/** What one does to whoever is in its way, and how near it has to come to them. */
	private static final float FLUNG_HARM = 9.0F;
	private static final float HOMES_HARM = 12.0F;
	private static final double THICK = 0.45;
	/** How fast it goes home, in blocks a tick, and how much faster with every tick. */
	private static final double SETS_OFF = 0.35;
	private static final double HASTENS = 0.16;
	private static final double FASTEST = 1.9;
	/** How high off the ground it goes home, and how near it is when it begins to go up to where it grew. */
	private static final double SKIMS = 1.0;
	private static final double GOES_UP = 8.0;

	private final Set<UUID> struck = new HashSet<>();
	private @Nullable Thorncrown crown;
	private float cut;
	private int since;
	private double fast;

	public ThornStake(final EntityType<? extends ThornStake> type, final Level level) {
		super(type, level);
		this.setNoGravity(true);
	}

	/** One of its thorns, here, doing this; null if the world will not have it. */
	static @Nullable ThornStake of(final Thorncrown crown, final Vec3 at, final State state, final boolean black) {
		if (!(crown.level() instanceof ServerLevel level)) {
			return null;
		}
		ThornStake stake = HuntEntities.THORN_STAKE.create(level, EntitySpawnReason.TRIGGERED);
		if (stake == null) {
			return null;
		}
		stake.crown = crown;
		stake.snapTo(at.x, at.y, at.z, Mth.wrapDegrees((float) (at.x * 97.0 + at.z * 61.0)), 0.0F);
		stake.entityData.set(DATA_STATE, state.ordinal());
		stake.entityData.set(DATA_BLACK, black);
		return level.addFreshEntity(stake) ? stake : null;
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_STATE, State.STANDS.ordinal());
		builder.define(DATA_BLACK, false);
	}

	@Override
	public void onSyncedDataUpdated(final EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (DATA_STATE.equals(key)) {
			this.since = this.tickCount;
		}
	}

	public State state() {
		return State.ALL[Math.clamp(this.entityData.get(DATA_STATE), 0, State.ALL.length - 1)];
	}

	private void turns(final State to) {
		this.since = this.tickCount;
		this.struck.clear();
		this.entityData.set(DATA_STATE, to.ordinal());
	}

	public boolean black() {
		return this.entityData.get(DATA_BLACK);
	}

	/** Whether it is in the ground. */
	public boolean stands() {
		return this.state() == State.STANDS || this.state() == State.STIRS;
	}

	/** Sends it off this way, this many blocks a tick. */
	void flies(final Vec3 way) {
		this.setDeltaMovement(way);
	}

	/** It is called for: it works itself loose, and then it comes. */
	void stirs() {
		if (this.state() == State.STANDS) {
			this.turns(State.STIRS);
		}
	}

	void homes() {
		if (this.stands()) {
			this.turns(State.HOMES);
			this.fast = SETS_OFF;
			this.snapTo(this.getX(), this.getY() + 1.0, this.getZ(), this.getYRot(), 0.0F);
			this.level().playSound(null, this.getX(), this.getY(), this.getZ(), ThornSay.SPLINTERS.sound, SoundSource.HOSTILE, 0.8F, 1.3F);
		}
	}

	// ── Each tick ──────────────────────────────────────────────────

	@Override
	public void tick() {
		Vec3 way = this.getDeltaMovement();
		super.tick();
		// nothing slows it that slows the living
		this.setDeltaMovement(way);
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		if (this.crown == null || this.crown.isRemoved() || this.stands() && this.tickCount - this.since > LASTS) {
			this.goesToPieces(level);
			return;
		}
		switch (this.state()) {
			case FLUNG -> this.flung(level);
			case HOMES -> this.homing(level, this.crown);
			default -> {
			}
		}
	}

	/** It goes by its own way and not by its legs. */
	@Override
	public void travel(final Vec3 input) {
	}

	private void flung(final ServerLevel level) {
		Vec3 from = this.position();
		Vec3 way = this.getDeltaMovement().add(0.0, -FALLS, 0.0);
		Vec3 to = from.add(way);
		this.setDeltaMovement(way);
		this.meets(level, from, to, FLUNG_HARM);
		HitResult ground = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		if (ground.getType() == HitResult.Type.MISS) {
			this.setPos(to);
			if (this.tickCount > FLIES) {
				this.goesToPieces(level);
			}
			return;
		}
		// against a wall it slides down to whatever the wall stands on
		Vec3 at = ground.getLocation().subtract(way.normalize().scale(0.3));
		HitResult under = level.clip(new ClipContext(at, at.add(0.0, -12.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		if (under.getType() == HitResult.Type.MISS) {
			this.goesToPieces(level);
			return;
		}
		this.setDeltaMovement(Vec3.ZERO);
		this.snapTo(under.getLocation().x, under.getLocation().y, under.getLocation().z, this.getYRot(), 0.0F);
		this.turns(State.STANDS);
		level.playSound(null, this.getX(), this.getY(), this.getZ(), ThornSay.PLANTED.sound, SoundSource.HOSTILE, 0.9F, 1.1F);
	}

	private void homing(final ServerLevel level, final Thorncrown to) {
		Vec3 goal = to.where("chest");
		Vec3 from = this.position();
		if (goal.subtract(from).horizontalDistance() > GOES_UP) {
			// at the height of whoever is standing there, until it is nearly home
			goal = goal.with(Direction.Axis.Y, to.getY() - to.high() + SKIMS);
		}
		Vec3 way = goal.subtract(from);
		this.fast = Math.min(FASTEST, this.fast + HASTENS);
		if (way.length() < this.fast + 1.6 || !to.isAlive()) {
			if (to.isAlive()) {
				to.will().stakes.home(this);
			}
			this.discard();
			return;
		}
		Vec3 step = way.normalize().scale(this.fast);
		this.setDeltaMovement(step);
		this.setPos(from.add(step));
		this.meets(level, from, this.position(), HOMES_HARM);
	}

	/** Whoever is on this stretch of its way is run through by it, once. */
	private void meets(final ServerLevel level, final Vec3 from, final Vec3 to, final float harm) {
		if (this.crown == null) {
			return;
		}
		Vec3 mid = new Vec3(0.0, this.state() == State.HOMES ? 0.4 : 0.0, 0.0);
		for (LivingEntity each : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(THICK + 0.6), ThornBlows::harms)) {
			if (!this.struck.contains(each.getUUID()) && ThornBlows.reaches(each.getBoundingBox(), from.add(mid), to.add(mid), THICK)) {
				this.struck.add(each.getUUID());
				if (this.crown.strikes(level, each, this.black() ? harm * 1.3F : harm, from)) {
					Vec3 along = to.subtract(from).multiply(1.0, 0.0, 1.0);
					Vec3 thrown = along.lengthSqr() < 1.0E-4 ? Vec3.ZERO : along.normalize().scale(0.55);
					each.push(thrown.x, 0.22, thrown.z);
					each.syncVelocity = true;
					this.crown.harmed(each);
				}
			}
		}
	}

	// ── What is done to it ─────────────────────────────────────────

	/** Only a hunter's own hand or shot does anything to it. */
	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		if (!this.stands() || !(source.getEntity() instanceof Player) || amount <= 0.0F) {
			return false;
		}
		this.cut += amount;
		Vec3 at = this.position().add(0.0, 1.3, 0.0);
		if (this.cut >= (this.black() ? BEARS_BLACK : BEARS)) {
			this.goesToPieces(level);
		} else {
			ThornShards.chips(level, at, this.black());
			level.playSound(null, at.x, at.y, at.z, ThornSay.SPLINTERS.sound, SoundSource.HOSTILE, 0.5F, 1.4F);
		}
		return true;
	}

	/** It is gone, and there is a little of it left lying about for a moment. */
	void goesToPieces(final ServerLevel level) {
		ThornShards.fly(level, this.position().add(0.0, 1.2, 0.0), this.black());
		level.playSound(null, this.getX(), this.getY() + 1.0, this.getZ(), ThornSay.SPLINTERS.sound, SoundSource.HOSTILE, 0.8F, 1.1F);
		this.discard();
	}

	@Override
	public void kill(final ServerLevel level) {
		this.discard();
	}

	/** A hunter walks round it. Nothing else has to. */
	@Override
	public boolean canBeCollidedWith(final @Nullable Entity other) {
		return other instanceof Player && this.stands() && this.isAlive();
	}

	@Override
	public boolean isPickable() {
		return this.stands() && super.isPickable();
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(final Entity entity) {
	}

	@Override
	protected void pushEntities() {
	}

	@Override
	public boolean isAffectedByPotions() {
		return false;
	}

	@Override
	public boolean isAffectedByFluids() {
		return false;
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return false;
	}

	@Override
	public boolean causeFallDamage(final double distance, final float multiplier, final DamageSource source) {
		return false;
	}

	@Override
	public boolean fireImmune() {
		return true;
	}

	@Override
	public HumanoidArm getMainArm() {
		return HumanoidArm.RIGHT;
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
	}

	// ── How it looks ───────────────────────────────────────────────

	@Override
	public int boneCount() {
		return 1;
	}

	/** Up out of the ground with a jerk, leaning a little, and trembling once it is called; along its way while it has one. */
	@Override
	public void bones(final float partial, final float[] into) {
		float age = this.tickCount - this.since + partial;
		Matrix4f at = new Matrix4f();
		Vec3 way = this.getDeltaMovement();
		if (!this.stands() && way.lengthSqr() > 1.0E-4) {
			Vec3 along = way.normalize();
			at.rotate(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), new Vector3f((float) along.x, (float) along.y, (float) along.z)));
			at.rotateY(age * 0.7F).scale(0.8F).translate(0.0F, -1.4F, 0.0F);
		} else {
			float up = Math.min(1.0F, age / COMES_UP);
			float over = this.state() == State.STANDS ? (1.0F - up) * (1.0F - up) * -3.4F : 0.0F;
			float shakes = this.state() == State.STIRS ? 0.05F * Math.min(1.0F, age / 10.0F) : 0.0F;
			float yaw = this.getYRot() * Mth.DEG_TO_RAD;
			at.translate((float) Math.sin(age * 2.9F) * shakes, over + (this.state() == State.STIRS ? Math.min(0.35F, age * 0.02F) : 0.0F), (float) Math.cos(age * 3.7F) * shakes);
			at.rotateY(-yaw).rotateZ(0.12F * (float) Math.sin(yaw * 3.0F)).rotateX(0.1F * (float) Math.cos(yaw * 5.0F));
		}
		into[0] = at.m00();
		into[1] = at.m10();
		into[2] = at.m20();
		into[3] = at.m30();
		into[4] = at.m01();
		into[5] = at.m11();
		into[6] = at.m21();
		into[7] = at.m31();
		into[8] = at.m02();
		into[9] = at.m12();
		into[10] = at.m22();
		into[11] = at.m32();
	}

	@Override
	public String hide() {
		return "thorn_stake";
	}

	@Override
	public String paint() {
		return "thorncrown";
	}

	@Override
	public String glow() {
		return "thorncrown_glow";
	}

	@Override
	public void lamps(final float partial, final float[] into) {
		into[1] = this.state() == State.STANDS ? 0.45F : 0.95F;
	}

	@Override
	public float reach() {
		return 2.5F;
	}

	@Override
	public float shade() {
		return this.stands() ? 0.8F : 0.4F;
	}

	@Override
	public long groups() {
		return this.black() ? 2L : 1L;
	}
}
