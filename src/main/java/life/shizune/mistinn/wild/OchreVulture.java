package life.shizune.mistinn.wild;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.team.DownService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 赭鷲, the ochre vulture: a great carrion bird of the ochre spires. It roosts on the top of a chalk pillar and by day
 * wheels high over the grit on still wings. It knows a hunter who is badly hurt: over one at half their strength or less
 * the vultures gather, lower and lower, crying, so that a hunter who looks up sees how near the end looks from above.
 * Once the hunter is close to falling (or down) they come down one after another to peck and climb away again. Struck,
 * a vulture climbs out of reach and leaves that hunter be for a while; at nightfall, and while a dust storm blows, it
 * keeps to its pillar. Where something has lately died under the open sky it circles low; if the place stays quiet a while
 * it comes down to tear at what lies there, and goes up at once when a hunter comes near.
 */
public class OchreVulture extends PathfinderMob {
	private static final EntityDataAccessor<Integer> DATA_MODE = SynchedEntityData.defineId(OchreVulture.class, EntityDataSerializers.INT);

	/** What it is doing. */
	public enum Mode {
		PERCH, SOAR, GATHER, DIVE, FLEE
	}

	/** Whether the air will carry it now: by day, and not in a dust storm. */
	private boolean canRide(final ServerLevel level) {
		return level.isBrightOutside() && !DustStorm.raging(level, this.getX(), this.getZ());
	}

	/** How much of their strength a hunter has left for the vultures to gather over them, and to come down at them. */
	public static final float GATHERS = 0.5F;
	public static final float DIVES = 0.3F;
	/** How far off it sees a hurt hunter, across the ground. */
	public static final double SEES = 48.0;
	/** How high it wheels over its roost, and over a hunter it gathers over. */
	public static final double SOARS = 24.0;
	public static final double GATHERS_AT = 11.0;
	/** How high it circles over a place where something has lately died. */
	public static final double CARRION_AT = 9.0;
	/** How long it circles a quiet carrion place before it comes down to feed, how near a hunter keeps it off, and how long it feeds. */
	public static final int CIRCLES_FOR = 200;
	public static final double SHY = 12.0;
	private static final int FEEDS = 400;
	/** The least and most time between its dives at one hunter. */
	public static final int DIVE_MIN = 50;
	public static final int DIVE_MAX = 110;
	/** How long a struck vulture keeps away from the one who struck it. */
	public static final int WARY = 400;
	/** How long it soars before it rests again on its pillar, and how long it rests. */
	private static final int SOAR_TIME = 1200;
	private static final int REST_TIME = 600;
	private static final double CIRCLE_SPEED = 0.42;
	private static final double DIVE_SPEED = 0.85;
	private static final int DIVE_TIMEOUT = 80;
	private static final int ROOST_REACH = 14;

	private @Nullable BlockPos roost;
	private @Nullable ServerPlayer quarry;
	private @Nullable ServerPlayer shunned;
	private int wary;
	private int timer = SOAR_TIME;
	private int diveIn = DIVE_MAX;
	private double angle;
	private double radius = 10.0;
	private boolean clockwise;
	private Vec3 aim = Vec3.ZERO;
	private @Nullable Vec3 home;
	private int circled;
	private @Nullable BlockPos feeding;
	private boolean cried;
	private int pecks;
	private int dives;

	public OchreVulture(final EntityType<? extends OchreVulture> type, final Level level) {
		super(type, level);
		this.xpReward = 4;
		this.clockwise = this.random.nextBoolean();
		this.angle = this.random.nextDouble() * Math.PI * 2.0;
		// it starts on the wing, as its mode does
		this.setNoGravity(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 14.0)
			.add(Attributes.ATTACK_DAMAGE, 2.0)
			.add(Attributes.MOVEMENT_SPEED, 0.25)
			.add(Attributes.FLYING_SPEED, 0.5)
			.add(Attributes.FOLLOW_RANGE, SEES);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_MODE, Mode.SOAR.ordinal());
	}

	public Mode mode() {
		return Mode.values()[this.entityData.get(DATA_MODE)];
	}

	private void setMode(final Mode next) {
		this.entityData.set(DATA_MODE, next.ordinal());
		this.setNoGravity(next != Mode.PERCH);
		if (next != Mode.PERCH) {
			this.feeding = null;
		}
	}

	/** The hunter it is gathered over, if any, for tests. */
	public @Nullable ServerPlayer quarry() {
		return this.quarry;
	}

	/** How many times it has come down, for tests. */
	public int dives() {
		return this.dives;
	}

	/** How many times it has pecked, for tests. */
	public int pecks() {
		return this.pecks;
	}

	public @Nullable BlockPos roost() {
		return this.roost;
	}

	// ── Where it roosts ───────────────────────────────────────────

	/** Whether a block is chalk of the spires. */
	static boolean chalk(final BlockState state) {
		return state.is(MistinnBlocks.CHALK_STONE) || state.is(MistinnBlocks.BANDED_CHALK);
	}

	/** Finds the highest chalk top near it to roost on, and takes it as its roost; false if there is none. */
	public boolean findRoost() {
		BlockPos at = this.blockPosition();
		BlockPos best = null;
		for (int dx = -ROOST_REACH; dx <= ROOST_REACH; dx++) {
			for (int dz = -ROOST_REACH; dz <= ROOST_REACH; dz++) {
				int x = at.getX() + dx;
				int z = at.getZ() + dz;
				if (!this.level().isLoaded(new BlockPos(x, at.getY(), z))) {
					continue;
				}
				BlockPos top = this.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
				if (chalk(this.level().getBlockState(top.below())) && (best == null || top.getY() > best.getY())) {
					best = top;
				}
			}
		}
		this.roost = best;
		return best != null;
	}

	/** Sets it down on its roost at once, folded and still. */
	public void settle() {
		if (this.roost != null) {
			this.snapTo(this.roost.getX() + 0.5, this.roost.getY(), this.roost.getZ() + 0.5, this.random.nextFloat() * 360.0F, 0.0F);
			this.setMode(Mode.PERCH);
			this.timer = REST_TIME + this.random.nextInt(REST_TIME);
		}
	}

	// ── What it does ──────────────────────────────────────────────

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.roost == null && this.tickCount % 40 == 0) {
			this.findRoost();
		}
		if (this.wary > 0 && --this.wary == 0) {
			this.shunned = null;
		}
		this.timer--;
		if (this.tickCount % 10 == 0) {
			this.look(level);
		}
		switch (this.mode()) {
			case PERCH -> this.perch(level);
			case SOAR -> this.soar(level);
			case GATHER -> this.gather(level);
			case DIVE -> this.dive(level);
			case FLEE -> this.flee();
		}
		if (this.mode() != Mode.PERCH) {
			this.steer(this.mode() == Mode.DIVE ? DIVE_SPEED : CIRCLE_SPEED, this.mode() == Mode.DIVE ? 0.35 : 0.12);
		}
	}

	/** Looks for the most hurt hunter in sight of it, and takes up over them or lets them go. */
	private void look(final ServerLevel level) {
		ServerPlayer weakest = null;
		float least = GATHERS;
		for (ServerPlayer player : level.players()) {
			if (player == this.shunned || !player.isAlive() || player.isSpectator() || player.isCreative()
				|| Math.hypot(player.getX() - this.getX(), player.getZ() - this.getZ()) > SEES) {
				continue;
			}
			float left = strength(player);
			if (left <= least) {
				least = left;
				weakest = player;
			}
		}
		if (!this.canRide(level) && this.mode() == Mode.PERCH) {
			// grounded by night or storm: it marks no one until the air will carry it again
			weakest = null;
		}
		// one it marked while it could not follow is followed once it can
		if (weakest == this.quarry && (weakest == null || this.mode() != Mode.SOAR && this.mode() != Mode.PERCH)) {
			return;
		}
		this.quarry = weakest;
		if (weakest != null && this.mode() != Mode.FLEE && this.canRide(level)) {
			if (this.mode() == Mode.PERCH) {
				this.takeOff();
			}
			this.setMode(Mode.GATHER);
			this.diveIn = DIVE_MIN + this.random.nextInt(DIVE_MAX - DIVE_MIN);
			this.radius = 6.0 + this.random.nextDouble() * 6.0;
			this.cried = false;
		} else if (weakest == null && (this.mode() == Mode.GATHER || this.mode() == Mode.DIVE)) {
			this.setMode(Mode.SOAR);
		}
	}

	/** How much of their strength a hunter has left: none once they are down. */
	public static float strength(final ServerPlayer player) {
		if (DownService.isDown(player)) {
			return 0.0F;
		}
		return player.getHealth() / Math.max(1.0F, player.getMaxHealth());
	}

	private void perch(final ServerLevel level) {
		if (this.feeding != null) {
			this.feed(level, this.feeding);
			return;
		}
		if (this.roost != null && !chalk(level.getBlockState(this.roost.below()))) {
			// its pillar is gone from under it
			this.roost = null;
			this.takeOff();
			return;
		}
		if (this.timer <= 0 && this.canRide(level)) {
			this.takeOff();
		}
	}

	/** On the ground at a carrion place, tearing at it, until it is done or a hunter comes too near. */
	private void feed(final ServerLevel level, final BlockPos at) {
		if (watched(level, at) || !this.canRide(level)) {
			// up and away at once, and back to circling overhead
			this.circled = 0;
			this.takeOff();
			return;
		}
		if (this.timer <= 0) {
			Carrion.eaten(at);
			this.circled = 0;
			this.takeOff();
			return;
		}
		if (this.random.nextInt(25) == 0) {
			this.playSound(MistinnSounds.OCHRE_VULTURE_PECK, 0.6F, 0.8F + this.random.nextFloat() * 0.2F);
			this.setXRot(40.0F);
		} else if (this.random.nextInt(6) == 0) {
			this.setXRot(0.0F);
		}
	}

	/** Whether a hunter is near enough a place to keep the birds off it. */
	private static boolean watched(final ServerLevel level, final BlockPos at) {
		for (ServerPlayer player : level.players()) {
			if (player.isAlive() && !player.isSpectator() && !player.isCreative()
				&& player.position().distanceTo(Vec3.atBottomCenterOf(at)) < SHY) {
				return true;
			}
		}
		return false;
	}

	/** The carrion place it is down at, feeding, if any; for tests. */
	public @Nullable BlockPos feeding() {
		return this.feeding;
	}

	private void takeOff() {
		this.setMode(Mode.SOAR);
		this.timer = SOAR_TIME + this.random.nextInt(SOAR_TIME);
		this.setDeltaMovement(this.getDeltaMovement().add(0.0, 0.5, 0.0));
		this.playSound(MistinnSounds.OCHRE_VULTURE_FLAP, 1.0F, 0.9F + this.random.nextFloat() * 0.2F);
	}

	private void soar(final ServerLevel level) {
		BlockPos fallen = Carrion.near(this.position(), SEES);
		if (fallen != null && this.canRide(level)) {
			if (++this.circled >= CIRCLES_FOR && !watched(level, fallen)) {
				// the place has stayed quiet: it comes down to it
				this.aim = Vec3.atBottomCenterOf(fallen).add(0.0, 0.2, 0.0);
				if (this.position().distanceTo(this.aim) < 1.5) {
					this.setMode(Mode.PERCH);
					this.setDeltaMovement(Vec3.ZERO);
					this.feeding = fallen;
					this.timer = FEEDS;
				}
				return;
			}
			// something has died within sight: it circles low over the place
			this.circle(Vec3.atBottomCenterOf(fallen).add(0.0, CARRION_AT, 0.0), 7.0);
			return;
		}
		this.circled = 0;
		if (this.home == null) {
			this.home = this.position();
		}
		// without a pillar it keeps to one fixed piece of sky, or it would drift down after its own wheeling
		Vec3 over = this.roost != null ? Vec3.atBottomCenterOf(this.roost).add(0.0, SOARS - 6.0, 0.0) : this.home;
		this.circle(over, 16.0);
		if (this.roost != null && (this.timer <= 0 || !this.canRide(level))) {
			// down again to its pillar to rest, for the night, or out of a dust storm
			this.aim = Vec3.atBottomCenterOf(this.roost).add(0.0, 0.2, 0.0);
			if (this.position().distanceTo(this.aim) < 1.5) {
				this.settle();
			}
		}
	}

	private void gather(final ServerLevel level) {
		ServerPlayer hunter = this.quarry;
		if (hunter == null || !hunter.isAlive() || !this.canRide(level)) {
			this.setMode(Mode.SOAR);
			return;
		}
		this.circle(hunter.position().add(0.0, GATHERS_AT - 3.0, 0.0), this.radius);
		if (!this.cried && this.random.nextInt(60) == 0) {
			// a cry from overhead: the hunter is being watched
			this.cried = true;
			level.playSound(null, this.getX(), this.getY(), this.getZ(), MistinnSounds.OCHRE_VULTURE_CRY, SoundSource.NEUTRAL, 3.0F,
				0.9F + this.random.nextFloat() * 0.2F);
		}
		if (strength(hunter) <= DIVES && --this.diveIn <= 0 && this.hasLineOfSight(hunter)) {
			this.setMode(Mode.DIVE);
			this.dives++;
			this.timer = DIVE_TIMEOUT;
			this.playSound(MistinnSounds.OCHRE_VULTURE_DIVE, 2.0F, 1.0F);
		}
	}

	private void dive(final ServerLevel level) {
		ServerPlayer hunter = this.quarry;
		if (hunter == null || !hunter.isAlive() || hunter.isUnderWater() || this.timer <= 0) {
			this.climb();
			return;
		}
		this.aim = hunter.getEyePosition();
		if (this.getBoundingBox().inflate(0.6).intersects(hunter.getBoundingBox())) {
			if (this.doHurtTarget(level, hunter)) {
				this.pecks++;
				this.playSound(MistinnSounds.OCHRE_VULTURE_PECK, 1.0F, 0.9F + this.random.nextFloat() * 0.2F);
			}
			this.climb();
		}
	}

	/** Up out of a dive, back to wheeling over the hunter, a while before it comes down again. */
	private void climb() {
		this.setMode(this.quarry != null ? Mode.GATHER : Mode.SOAR);
		this.diveIn = DIVE_MIN + this.random.nextInt(DIVE_MAX - DIVE_MIN);
		this.setDeltaMovement(this.getDeltaMovement().multiply(0.5, 0.0, 0.5).add(0.0, 0.5, 0.0));
		this.playSound(MistinnSounds.OCHRE_VULTURE_FLAP, 1.0F, 1.0F);
	}

	private void flee() {
		this.circle(this.position().add(0.0, 4.0, 0.0), 20.0);
		if (this.timer <= 0) {
			this.setMode(Mode.SOAR);
			this.timer = SOAR_TIME;
		}
	}

	/** Sets its course round a ring about a point, a little higher and lower as it goes. */
	private void circle(final Vec3 centre, final double ring) {
		this.angle += (this.clockwise ? 1.0 : -1.0) * CIRCLE_SPEED / ring;
		this.aim = centre.add(Math.cos(this.angle) * ring, Math.sin(this.tickCount * 0.03) * 1.5, Math.sin(this.angle) * ring);
	}

	/** Turns its course toward where it is going, slowly, as a big bird does. */
	private void steer(final double speed, final double turn) {
		Vec3 to = this.aim.subtract(this.position());
		if (to.lengthSqr() < 0.01) {
			this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
			return;
		}
		Vec3 want = to.normalize().scale(Math.min(speed, to.length() * 0.5));
		Vec3 now = this.getDeltaMovement().scale(1.0 - turn).add(want.scale(turn));
		this.setDeltaMovement(now);
		if (now.horizontalDistanceSqr() > 1.0E-4) {
			float yaw = (float) (Mth.atan2(now.z, now.x) * Mth.RAD_TO_DEG) - 90.0F;
			this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 8.0F));
			this.yBodyRot = this.getYRot();
			this.yHeadRot = this.getYRot();
		}
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && this.isAlive()) {
			// struck, it climbs out of reach and leaves whoever struck it be for a while
			if (source.getEntity() instanceof ServerPlayer player) {
				this.shunned = player;
				this.wary = WARY;
				if (player == this.quarry) {
					this.quarry = null;
				}
			}
			this.setMode(Mode.FLEE);
			this.timer = 200;
			this.setDeltaMovement(this.getDeltaMovement().add(0.0, 0.6, 0.0));
		}
		return hurt;
	}

	@Override
	public boolean causeFallDamage(final double fallDistance, final float multiplier, final DamageSource source) {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(final double distance) {
		return false;
	}

	@Override
	protected void checkFallDamage(final double y, final boolean onGround, final BlockState state, final BlockPos pos) {
	}

	@Override
	public boolean isPushable() {
		return this.mode() != Mode.PERCH && super.isPushable();
	}

	/** Comes of itself by day under the open sky, on the spires' grit or a chalk top. */
	public static boolean checkSpawnRules(final EntityType<OchreVulture> type, final LevelAccessor level, final EntitySpawnReason reason,
		final BlockPos pos, final RandomSource random) {
		BlockState ground = level.getBlockState(pos.below());
		return (ground.is(MistinnBlocks.OCHRE_GRIT) || chalk(ground)) && level.canSeeSky(pos);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return this.mode() == Mode.PERCH ? MistinnSounds.OCHRE_VULTURE_HISS : null;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 400;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return MistinnSounds.OCHRE_VULTURE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return MistinnSounds.OCHRE_VULTURE_DEATH;
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		if (this.roost != null) {
			output.putLong("roost", this.roost.asLong());
		}
		output.putBoolean("perched", this.mode() == Mode.PERCH);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.roost = input.getLong("roost").map(BlockPos::of).orElse(null);
		this.setMode(input.getBooleanOr("perched", false) ? Mode.PERCH : Mode.SOAR);
	}
}
