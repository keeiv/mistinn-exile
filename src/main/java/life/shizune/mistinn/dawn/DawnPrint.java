package life.shizune.mistinn.dawn;

import life.shizune.mistinn.living.Embodied;
import life.shizune.mistinn.registry.HuntEntities;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 掌印: a print of the dawnmane's that has kept some of its light, on the ground or on the air it trod. It can be back in it in
 * no time at all; it can have something get up out of it; and a hunter can put it out with a blow or two. It is counted among
 * the living only so that a blade can find it.
 */
public final class DawnPrint extends LivingEntity implements Embodied {
	private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(DawnPrint.class, EntityDataSerializers.INT);
	/** What one may be doing. */
	public enum State {
		LIES, FLARES, CALLS;

		private static final State[] ALL = values();
	}

	/** How much it stands, in points of harm, and how long it keeps its light if nothing comes of it, on the ground and on the air, in ticks. */
	private static final float BEARS = 11.0F;
	static final int LASTS = 560;
	private static final int LASTS_ALOFT = 44;
	/** How long it takes to come up, and to go. */
	private static final float COMES = 6.0F;
	private static final float GOES = 24.0F;
	static final DustParticleOptions LIGHT = new DustParticleOptions(0xFFD766, 1.0F);

	private @Nullable Dawnmane dawn;
	private float cut;
	private int since;
	private int lasts = LASTS;

	public DawnPrint(final EntityType<? extends DawnPrint> type, final Level level) {
		super(type, level);
		this.setNoGravity(true);
	}

	/** One of its prints, here, pointing this way; null if the world will not have it. */
	static @Nullable DawnPrint of(final Dawnmane dawn, final Vec3 at, final float yaw, final boolean aloft) {
		if (!(dawn.level() instanceof ServerLevel level)) {
			return null;
		}
		DawnPrint print = HuntEntities.DAWN_PRINT.create(level, EntitySpawnReason.TRIGGERED);
		if (print == null) {
			return null;
		}
		print.dawn = dawn;
		print.lasts = aloft ? LASTS_ALOFT : LASTS;
		print.snapTo(at.x, at.y, at.z, yaw, 0.0F);
		return level.addFreshEntity(print) ? print : null;
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_STATE, 0);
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

	void turns(final State to) {
		if (this.state() != to) {
			this.since = this.tickCount;
			this.entityData.set(DATA_STATE, to.ordinal());
			if (to == State.FLARES) {
				this.level().playSound(null, this.getX(), this.getY(), this.getZ(), DawnSay.KINDLES.sound, SoundSource.HOSTILE, 1.0F, 1.0F);
			}
		}
	}

	/** Light that stands up here for a moment and is nothing else: it is no way back for it, and nobody hears it. */
	static void stands(final Dawnmane dawn, final Vec3 at, final float yaw, final int lasts) {
		DawnPrint print = of(dawn, at, yaw, true);
		if (print != null) {
			print.lasts = lasts;
			print.entityData.set(DATA_STATE, State.FLARES.ordinal());
		}
	}

	/** How much longer it has, in ticks. */
	int left() {
		return this.lasts - this.tickCount;
	}

	@Override
	public void tick() {
		super.tick();
		this.setDeltaMovement(Vec3.ZERO);
		if (this.level() instanceof ServerLevel && (this.dawn == null || this.dawn.isRemoved() || !this.dawn.isAlive() || (this.state() == State.LIES || this.lasts != LASTS) && this.left() <= 0)) {
			this.discard();
		}
	}

	@Override
	public void travel(final Vec3 input) {
	}

	/** Only a hunter's own hand or shot does anything to it. */
	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		if (this.dawn == null || !(source.getEntity() instanceof Player) || amount <= 0.0F || this.isRemoved()) {
			return false;
		}
		this.cut += amount;
		level.sendParticles(LIGHT, this.getX(), this.getY() + 0.3, this.getZ(), 8, 0.6, 0.2, 0.6, 0.02);
		if (this.cut >= BEARS) {
			this.goesOut(level);
			this.dawn.prints().snuffed(this, source.getEntity());
		}
		return true;
	}

	/** It is out, and there is a wisp of it left for a moment. */
	void goesOut(final ServerLevel level) {
		level.sendParticles(LIGHT, this.getX(), this.getY() + 0.4, this.getZ(), 36, 0.9, 0.4, 0.9, 0.03);
		level.playSound(null, this.getX(), this.getY(), this.getZ(), DawnSay.SNUFFED.sound, SoundSource.HOSTILE, 0.8F, 1.15F);
		this.discard();
	}

	@Override
	public void kill(final ServerLevel level) {
		this.discard();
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

	/** The print itself, and the light that stands up out of it once it is meant for something. */
	@Override
	public int boneCount() {
		return 2;
	}

	@Override
	public void bones(final float partial, final float[] into) {
		float age = this.tickCount + partial;
		float turned = this.tickCount - this.since + partial;
		float size = Math.min(1.0F, age / COMES) * Math.clamp((this.lasts - age) / GOES + 0.25F, 0.0F, 1.0F);
		float yaw = this.getYRot() * Mth.DEG_TO_RAD;
		boolean up = this.state() != State.LIES;
		lay(into, 0, yaw, up ? 1.0F + 0.06F * Mth.sin(age * 0.9F) : size, up ? 1.0F : size);
		// it comes up fast and stands there shaking
		float tall = up ? Math.min(1.0F, turned / 5.0F) * (1.0F + 0.08F * Mth.sin(age * 1.7F)) : 0.0F;
		lay(into, 1, yaw + age * 0.12F, 0.7F + 0.3F * tall, tall);
	}

	private static void lay(final float[] into, final int bone, final float yaw, final float wide, final float tall) {
		int b = bone * 12;
		float cos = Mth.cos(yaw);
		float sin = Mth.sin(yaw);
		java.util.Arrays.fill(into, b, b + 12, 0.0F);
		into[b] = cos * wide;
		into[b + 2] = -sin * wide;
		into[b + 5] = tall;
		into[b + 8] = sin * wide;
		into[b + 10] = cos * wide;
	}

	@Override
	public String hide() {
		return "dawn_print";
	}

	@Override
	public String paint() {
		return "dawnmane";
	}

	@Override
	public String glow() {
		return "dawnmane_glow";
	}

	@Override
	public void lamps(final float partial, final float[] into) {
		float beat = 0.5F + 0.5F * Mth.sin((this.tickCount + partial) * 0.16F);
		into[DawnLooks.HALO] = this.state() == State.LIES ? Math.clamp((this.left() + partial) / 60.0F, 0.2F, 1.0F) * (0.55F + 0.25F * beat) : 1.0F;
	}

	@Override
	public float reach() {
		return 6.0F;
	}

	@Override
	public float shade() {
		return 0.0F;
	}

	@Override
	public long groups() {
		return this.state() == State.LIES ? 1L : 3L;
	}
}
