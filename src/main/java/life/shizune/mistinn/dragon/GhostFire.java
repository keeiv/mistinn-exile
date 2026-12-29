package life.shizune.mistinn.dragon;

import life.shizune.mistinn.registry.DragonSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 鬼火: one of the lamps about the white dragon. It is a thing in the world, with a place, a pace and a weight of its own.
 * With a thread to a bone it is the dragon's, and a blow on it runs up the thread; with none it is anybody's. A lost one
 * lies low on the ground and goes out if it is struck; one sent at a hunter bursts on them, or goes back where it is struck.
 * One laid down is one sent that waits: it has the same white heart, and is struck back the same way.
 */
public final class GhostFire extends BareFlame {
	private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(GhostFire.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_DRAGON = SynchedEntityData.defineId(GhostFire.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_LAMP = SynchedEntityData.defineId(GhostFire.class, EntityDataSerializers.INT);
	/** How near its thread is to parting, 0 to 1. */
	private static final EntityDataAccessor<Float> DATA_STRAIN = SynchedEntityData.defineId(GhostFire.class, EntityDataSerializers.FLOAT);

	private static final int HUNTED = 16;

	/** What one of them may be doing. */
	public enum State {
		/** About the dragon, on its thread. */
		KEPT,
		/** On its thread still, and swelling: it is about to be let go at someone. */
		READY,
		/** On its way to someone. */
		SENT,
		/** On its way back, by a hunter's hand. */
		TURNED,
		/** Low on the ground, and nobody's. */
		LOST,
		/** Carried in the dragon's teeth. */
		HELD,
		/** Going out. */
		OUT,
		/** Laid on the salt, and waiting for somebody to come near. */
		LAID;

		private static final State[] ALL = values();
	}

	/** How long it swells before it is let go, in ticks: as seen, and longer for someone who is looking away. */
	public static final int WINDUP = 17;
	public static final int WINDUP_UNSEEN = 23;
	/** In the last of those it no longer follows whoever it is meant for. */
	private static final int LOCKED = 3;
	/** Blocks a tick: as it is let go, at its fastest, and near whoever it is for. */
	private static final double SLOWEST = 8.0 / 20.0;
	private static final double FASTEST = 14.0 / 20.0;
	private static final double NEAR = 9.0 / 20.0;
	private static final double GAINS = 0.6 / 20.0;
	/** How long it bends after them, and how far round it may come in all, in radians. */
	private static final int FOLLOWS = 11;
	private static final double BENDS = 28.0 * Mth.DEG_TO_RAD;
	/** How far it goes before it is lost, and how fast and how far once it is struck back. */
	private static final double FARTHEST = 22.0;
	private static final double BACK = 26.0 / 20.0;
	private static final double BACK_FARTHEST = 56.0;
	/** A lost one cannot be taken up again before this many ticks. */
	public static final int COOLS = 44;
	/** How long one takes to go out. */
	public static final int DIES = 8;
	/** A swing that begins this many ticks before it could reach is still a swing at it. */
	private static final int EARLY = 3;
	private static final double REACHED = 4.0;
	/** How long one takes to come down where it is laid, how long until it wakes there, and how long it waits. */
	public static final int FALLS = 14;
	public static final int WAKES = 34;
	private static final int WAITS = 190;
	/** How near somebody has to come to it, and how long after that it bursts. */
	public static final double WOKEN = 2.2;
	public static final int WARNS = 11;

	private Vec3 way = Vec3.ZERO;
	private double gone;
	private double bent;
	private int since;
	private int windup;
	private double pace = 1.0;
	private @Nullable Entity meant;
	private Vec3 lockedOn = Vec3.ZERO;
	/** Where one that is laid comes down, and the tick somebody woke it. */
	private Vec3 lies = Vec3.ZERO;
	private int woken;
	/** Where one on the ground is being drawn to, for the tick it is. */
	private @Nullable Vec3 drawn;
	/** Where one on its thread hangs in place of its own, while something else has it. */
	private @Nullable Vec3 snare;
	private int seenState = -1;
	private int before;
	private int stateSince;

	public GhostFire(final EntityType<? extends GhostFire> type, final Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return LivingEntity.createLivingAttributes().add(Attributes.MAX_HEALTH, 4.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
	}

	/** Makes it this one of the dragon's lamps. */
	void belongs(final WhiteDragon dragon, final DragonLamp lamp) {
		this.entityData.set(DATA_DRAGON, dragon.getId());
		this.entityData.set(DATA_LAMP, lamp.ordinal());
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_STATE, 0);
		builder.define(DATA_DRAGON, -1);
		builder.define(DATA_LAMP, 0);
		builder.define(DATA_STRAIN, 0.0F);
	}

	// ── What it is ─────────────────────────────────────────────────

	public State state() {
		return State.ALL[Math.clamp(this.entityData.get(DATA_STATE), 0, State.ALL.length - 1)];
	}

	void become(final State state) {
		this.entityData.set(DATA_STATE, state.ordinal());
		this.since = 0;
	}

	/** What it was before that, on this side. */
	public State before() {
		return State.ALL[this.before];
	}

	/** Ticks since it became what it is, on this side. */
	public float age(final float partial) {
		return this.tickCount - this.stateSince + partial;
	}

	public @Nullable WhiteDragon dragon() {
		return this.level().getEntity(this.entityData.get(DATA_DRAGON)) instanceof WhiteDragon dragon ? dragon : null;
	}

	public DragonLamp lamp() {
		return DragonLamp.of(this.entityData.get(DATA_LAMP) & HUNTED - 1);
	}

	/** Whether it is a hunter it was last meant for, and not somebody who has come with them. */
	public boolean meantForHunter() {
		return (this.entityData.get(DATA_LAMP) & HUNTED) != 0;
	}

	private void means(final Entity whom) {
		this.meant = whom;
		this.entityData.set(DATA_LAMP, this.lamp().ordinal() | (whom instanceof Player ? HUNTED : 0));
	}

	void tie(final DragonLamp lamp) {
		this.entityData.set(DATA_LAMP, lamp.ordinal());
		this.entityData.set(DATA_STRAIN, 0.0F);
		this.become(State.KEPT);
	}

	/** Whether there is a thread from it to a bone. */
	public boolean tied() {
		State state = this.state();
		return state == State.KEPT || state == State.READY;
	}

	public float strain() {
		return this.entityData.get(DATA_STRAIN);
	}

	void strain(final float strain) {
		if (Math.abs(strain - this.strain()) > 0.02F) {
			this.entityData.set(DATA_STRAIN, strain);
		}
	}

	/** Something warmer than the dragon has it, here: it hangs about that, and cannot be let go. None gives it back. */
	void snared(final @Nullable Vec3 at) {
		this.snare = at;
	}

	/** Whether it could be let go at somebody now. */
	boolean free() {
		return this.state() == State.KEPT && this.snare == null;
	}

	/** Whether the dragon may take it up again. */
	boolean cooled() {
		return this.state() == State.LOST && this.since >= COOLS && this.onGround();
	}

	/** Who it is meant for, while it swells or flies. */
	@Nullable Entity meant() {
		return this.meant;
	}

	/** Whether it is on its way to a hunter: nobody else puts themselves in its way. */
	boolean huntersOwn() {
		return this.state() == State.SENT && this.meant instanceof Player;
	}

	/** How many seconds it is from somebody, the rest of its swelling and all of its way. */
	float reaches(final LivingEntity who) {
		double far = who.position().add(0.0, who.getBbHeight() * 0.55, 0.0).distanceTo(this.middle());
		int swells = this.state() == State.READY ? this.windup - this.since : 0;
		return (float) (swells + far / (this.pace * Math.min(FASTEST, SLOWEST + GAINS * 8.0))) * 0.05F;
	}

	public Vec3 middle() {
		return this.position().add(0.0, this.getBbHeight() * 0.5, 0.0);
	}

	// ── Each tick ──────────────────────────────────────────────────

	@Override
	public void onSyncedDataUpdated(final EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (DATA_STATE.equals(key) && this.seenState != this.entityData.get(DATA_STATE)) {
			this.before = Math.max(0, this.seenState);
			this.seenState = this.entityData.get(DATA_STATE);
			this.stateSince = this.tickCount;
		}
	}

	/** It has no limbs, no breath and no hunger: nothing of a creature's tick is its own. */
	@Override
	public void tick() {
		this.baseTick();
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		this.since++;
		WhiteDragon dragon = this.dragon();
		if (dragon == null || dragon.isRemoved()) {
			this.discard();
			return;
		}
		switch (this.state()) {
			case KEPT -> this.keep(dragon, 0.0);
			case READY -> this.swell(level, dragon);
			case SENT -> this.fly(level, dragon);
			case TURNED -> this.back(level, dragon);
			case LOST -> this.lie();
			case HELD -> {
				Vec3 at = dragon.where("jaw").subtract(0.0, this.getBbHeight() * 0.5, 0.0);
				this.setDeltaMovement(at.subtract(this.position()));
				this.setPos(at);
			}
			case LAID -> this.waits(level, dragon);
			case OUT -> {
				if (this.since >= DIES) {
					this.discard();
				}
			}
		}
	}

	/** Drawn after the bone it is tied to, as something light on a thread is: it lags, swings past, and comes to rest. */
	private void keep(final WhiteDragon dragon, final double ahead) {
		Vec3 home = this.snare != null ? this.snare : dragon.lines().home(this.lamp(), this.tickCount);
		if (ahead > 0.0 && this.meant != null) {
			Vec3 toward = this.meant.position().subtract(home).multiply(1.0, 0.0, 1.0);
			home = home.add(toward.normalize().scale(ahead)).add(0.0, ahead * 0.5, 0.0);
		}
		Vec3 off = home.subtract(this.middle());
		Vec3 moves = this.getDeltaMovement().scale(0.72).add(off.scale(0.14));
		double most = 1.4 + off.length() * 0.12;
		if (moves.length() > most) {
			moves = moves.normalize().scale(most);
		}
		this.setDeltaMovement(moves);
		this.setPos(this.position().add(moves));
		// its thread is only so long
		Vec3 tied = dragon.lampTied(this.lamp());
		Vec3 from = this.middle().subtract(tied);
		double longest = this.lamp().off.length() * dragon.getScale() * 2.0 + ahead;
		if (this.snare == null && from.length() > longest) {
			this.setPos(tied.add(from.normalize().scale(longest)).subtract(0.0, this.getBbHeight() * 0.5, 0.0));
		}
	}

	/** Sets it to swell, and to be let go at someone when it has. */
	void ready(final Entity meant, final boolean seen, final double pace) {
		this.means(meant);
		this.windup = seen ? WINDUP : WINDUP_UNSEEN;
		this.pace = pace;
		this.become(State.READY);
		this.say(DragonSounds.FIRE_READY);
	}

	private void swell(final ServerLevel level, final WhiteDragon dragon) {
		if (this.meant == null || !this.meant.isAlive()) {
			this.become(State.KEPT);
			return;
		}
		float share = Math.min(1.0F, this.since / (float) this.windup);
		this.keep(dragon, 2.2 * share);
		if (this.windup - this.since >= LOCKED) {
			this.lockedOn = this.meant.position().add(0.0, this.meant.getBbHeight() * 0.55, 0.0);
		}
		if (this.since >= this.windup) {
			this.way = this.lockedOn.subtract(this.middle()).normalize();
			this.gone = 0.0;
			this.bent = 0.0;
			this.become(State.SENT);
			this.setDeltaMovement(this.way.scale(SLOWEST * this.pace));
			this.say(DragonSounds.FIRE_SEND);
			dragon.fires().sent(this);
		}
	}

	/** Lets it go from here at a place, as it is thrown from the dragon's teeth or shaken off a wing. */
	void cast(final Entity meant, final Vec3 at, final double pace) {
		this.means(meant);
		this.pace = pace;
		this.way = at.subtract(this.middle()).normalize();
		this.gone = 0.0;
		// thrown, it goes where it was thrown
		this.bent = BENDS;
		this.become(State.SENT);
		this.say(DragonSounds.FIRE_SEND);
	}

	/** Shaken off its thread, to come down here and wait. */
	void lay(final Vec3 where) {
		this.lies = where;
		this.woken = 0;
		this.become(State.LAID);
		this.setDeltaMovement(where.subtract(this.position()).multiply(1.0 / FALLS, 0.0, 1.0 / FALLS).add(0.0, (where.y - this.getY()) / FALLS + 0.05 * (FALLS + 1) * 0.5, 0.0));
		this.say(DragonSounds.FIRE_SNAP);
	}

	/** Whether it lies awake: whoever comes near it now sets it off. */
	public boolean awake() {
		return this.state() == State.LAID && this.since >= WAKES;
	}

	private void waits(final ServerLevel level, final WhiteDragon dragon) {
		if (this.since <= FALLS) {
			this.setPos(this.position().add(this.getDeltaMovement()));
			this.setDeltaMovement(this.getDeltaMovement().subtract(0.0, 0.05, 0.0));
			if (this.since == FALLS) {
				this.setPos(this.lies);
				this.setDeltaMovement(Vec3.ZERO);
				this.say(DragonSounds.FIRE_LOST);
			}
			return;
		}
		if (dragon.fires().doused() || this.since >= WAITS && this.woken == 0) {
			this.lose(Vec3.ZERO);
			return;
		}
		if (this.woken > 0) {
			if (this.since - this.woken >= WARNS) {
				this.burst(level, dragon, this.middle());
			}
			return;
		}
		if (this.since >= WAKES && dragon.fires().wakes() && !level.getEntitiesOfClass(LivingEntity.class, new AABB(this.position(), this.position()).inflate(WOKEN, 2.0, WOKEN),
			each -> DragonBlows.harms(each) && each.position().subtract(this.position()).horizontalDistance() < WOKEN).isEmpty()) {
			this.woken = this.since;
			this.entityData.set(DATA_STRAIN, 1.0F);
			this.say(DragonSounds.FIRE_READY);
		}
	}

	/** Draws one that lies about towards a place, for this tick. */
	void drawTo(final Vec3 place) {
		this.drawn = place;
	}

	private void fly(final ServerLevel level, final WhiteDragon dragon) {
		double speed = Math.min(FASTEST, SLOWEST + this.since * GAINS);
		if (this.meant != null && this.meant.isAlive()) {
			Vec3 toward = this.meant.position().add(0.0, this.meant.getBbHeight() * 0.55, 0.0).subtract(this.middle());
			double far = toward.length();
			if (far < 5.0) {
				speed = Math.min(speed, NEAR);
			}
			if (far > 3.0 && this.since <= FOLLOWS && this.bent < BENDS && this.way.dot(toward) > 0.0) {
				double off = Math.acos(Math.clamp(this.way.dot(toward.normalize()), -1.0, 1.0));
				double turn = Math.min(Math.min(off, BENDS / FOLLOWS * 1.6), BENDS - this.bent);
				if (off > 1.0E-4) {
					this.way = this.way.lerp(toward.normalize(), turn / off).normalize();
					this.bent += turn;
				}
			}
		}
		Vec3 from = this.middle();
		Vec3 step = this.way.scale(speed * this.pace);
		if (this.lateTurn(level, dragon)) {
			return;
		}
		Vec3 wall = this.wall(level, from, from.add(step));
		LivingEntity met = this.met(level, from, wall == null ? from.add(step) : wall);
		if (met != null) {
			this.meets(level, dragon, met);
			return;
		}
		this.go(step);
		this.gone += step.length();
		if (wall != null || this.gone >= FARTHEST || dragon.fires().doused()) {
			this.lose(step.scale(wall == null ? 0.35 : -0.15));
		}
	}

	/** It has come to someone: they are past it, or they turn it, or they stop it, or it bursts on them. */
	private void meets(final ServerLevel level, final WhiteDragon dragon, final LivingEntity met) {
		switch (dragon.fires().meets(met, this)) {
			case PAST -> this.go(this.way.scale(SLOWEST * this.pace));
			case STOPS -> this.stopped(level, met);
			case TURNS -> this.turn(met, met instanceof Player ? met.getLookAngle() : dragon.position().add(0.0, 5.0, 0.0).subtract(this.middle()));
			case TAKES -> this.burst(level, dragon, met.getBoundingBox().clip(this.middle(), met.getBoundingBox().getCenter()).orElse(this.middle()));
		}
	}

	/** Stopped on a shield: it breaks over it and drops in front of whoever holds it. */
	void stopped(final ServerLevel level, final LivingEntity by) {
		Vec3 look = by.getLookAngle().multiply(1.0, 0.0, 1.0);
		look = look.lengthSqr() < 1.0E-4 ? this.way.scale(-1.0) : look.normalize();
		Vec3 at = by.position().add(look.scale(2.0)).add(0.0, 0.6, 0.0);
		this.setPos(this.wall(level, by.getEyePosition(), at) == null ? at : by.position().add(look.scale(0.7)));
		this.lose(look.scale(0.06).add(0.0, 0.12, 0.0));
		this.say(DragonSounds.FIRE_BLOCKED);
	}

	/** Struck back by someone, the way they mean it to go. */
	void turn(final LivingEntity by, final Vec3 look) {
		WhiteDragon dragon = this.dragon();
		this.struckBy = by;
		this.way = look.normalize();
		if (dragon != null) {
			// near enough to where they looked is where they looked
			Vec3 toward = dragon.lines().nearestPart(this.middle(), this.way).subtract(this.middle());
			if (toward.normalize().dot(this.way) > 0.94) {
				this.way = toward.normalize();
			}
		}
		this.gone = 0.0;
		this.become(State.TURNED);
		this.setDeltaMovement(this.way.scale(BACK));
		this.say(DragonSounds.FIRE_TURNED);
		if (dragon != null) {
			dragon.fires().turned(this, by);
		}
	}

	private void back(final ServerLevel level, final WhiteDragon dragon) {
		Vec3 from = this.middle();
		Vec3 step = this.way.scale(BACK);
		Vec3 wall = this.wall(level, from, from.add(step));
		Vec3 at = dragon.isAlive() ? dragon.crossed(from, wall == null ? from.add(step) : wall, 0.35) : null;
		if (at != null) {
			this.setPos(at.subtract(0.0, this.getBbHeight() * 0.5, 0.0));
			dragon.fires().cameBack(level, this, at, this.struckBy);
			this.become(State.OUT);
			this.setDeltaMovement(Vec3.ZERO);
			return;
		}
		this.go(step);
		this.gone += step.length();
		if (wall != null || this.gone >= BACK_FARTHEST) {
			this.lose(step.scale(wall == null ? 0.2 : -0.1));
		}
	}

	/** Its thread has parted. */
	void snapped(final Vec3 moves) {
		this.say(DragonSounds.FIRE_SNAP);
		this.lose(moves);
	}

	/** Its thread is gone, or nobody was where it was going: it drops, and lies where it drops. */
	void lose(final Vec3 moves) {
		this.meant = null;
		this.entityData.set(DATA_STRAIN, 0.0F);
		this.become(State.LOST);
		this.setDeltaMovement(moves);
		WhiteDragon dragon = this.dragon();
		if (dragon != null) {
			dragon.fires().lost(this);
		}
	}

	private void lie() {
		if (this.drawn != null) {
			// it skims over the salt, the quicker the longer it is drawn, and lifts as it comes near
			Vec3 toward = this.drawn.subtract(this.middle());
			Vec3 moves = this.getDeltaMovement().scale(0.86).add(toward.normalize().scale(0.1));
			this.setDeltaMovement(moves.x, moves.y * (toward.horizontalDistance() > 6.0 ? 0.3 : 1.0), moves.z);
			this.setOnGround(false);
			this.move(MoverType.SELF, this.getDeltaMovement());
			this.drawn = null;
			return;
		}
		boolean was = this.onGround();
		Vec3 moves = this.getDeltaMovement();
		this.setDeltaMovement(moves.x * (was ? 0.7 : 0.96), moves.y - 0.045, moves.z * (was ? 0.7 : 0.96));
		double fell = this.getDeltaMovement().y;
		this.move(MoverType.SELF, this.getDeltaMovement());
		if (this.onGround() && !was) {
			this.say(DragonSounds.FIRE_LOST);
			if (fell < -0.2) {
				this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 0.0, 0.6).add(0.0, -fell * 0.35, 0.0));
				this.setOnGround(false);
			}
		}
		if (this.getY() < this.level().getMinY()) {
			this.discard();
		}
	}

	/** Goes out where it is. */
	void goOut() {
		if (this.state() != State.OUT) {
			this.become(State.OUT);
			this.setDeltaMovement(Vec3.ZERO);
			this.say(DragonSounds.FIRE_OUT);
		}
	}

	private void burst(final ServerLevel level, final WhiteDragon dragon, final Vec3 at) {
		this.setPos(at.subtract(0.0, this.getBbHeight() * 0.5, 0.0));
		level.playSound(null, at.x, at.y, at.z, DragonSounds.FIRE_BURST, SoundSource.HOSTILE, 1.0F, 1.0F);
		dragon.fires().burst(level, this, at, this.way);
		this.become(State.OUT);
		this.setDeltaMovement(Vec3.ZERO);
	}

	// ── Struck ─────────────────────────────────────────────────────

	/** A swing that came a moment before it was here still finds it, if it has come that way since. */
	private boolean lateTurn(final ServerLevel level, final WhiteDragon dragon) {
		LivingEntity by = this.struckBy;
		if (by == null || this.tickCount - this.struckAt > EARLY || !by.isAlive() || by.getEyePosition().distanceTo(this.middle()) > REACHED) {
			return false;
		}
		this.turn(by, this.struckWay);
		return true;
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		WhiteDragon dragon = this.dragon();
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			this.discard();
			return true;
		}
		if (dragon == null || !(source.getEntity() instanceof LivingEntity by) || by == dragon || by instanceof GhostFire) {
			return false;
		}
		switch (this.state()) {
			case KEPT, READY -> dragon.fires().tugged(level, this, source, amount);
			case SENT, LAID -> this.turn(by, source.isDirect() ? by.getLookAngle() : this.way.scale(-1.0));
			case LOST -> dragon.fires().putOut(level, this, by);
			default -> {
				return false;
			}
		}
		return true;
	}

	@Override
	public boolean isPickable() {
		return this.state() != State.OUT && this.state() != State.HELD;
	}

	/** One that is flying is easier met than it looks. */
	@Override
	public float getPickRadius() {
		return this.state() == State.SENT ? 0.6F : this.state() == State.LOST ? 0.25F : 0.1F;
	}
}
