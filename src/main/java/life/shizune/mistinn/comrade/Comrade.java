package life.shizune.mistinn.comrade;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.dragon.DragonAlly;
import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.dragon.DragonQuarter;
import life.shizune.mistinn.dragon.GhostFire;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.path.ApostleArms;
import life.shizune.mistinn.path.ApostleBody;
import life.shizune.mistinn.weapon.ParryService;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One of the three who may be asked along against the white dragon. They live by what a hunter lives by: six parts that are
 * hurt and bleed, breath that is spent, needles that run out, a fall they have to get up from. Only what they do with their
 * arms is their own.
 */
public final class Comrade extends PathfinderMob implements DragonAlly {
	private static final EntityDataAccessor<Integer> DATA_WHO = SynchedEntityData.defineId(Comrade.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_ARM = SynchedEntityData.defineId(Comrade.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_MOVE = SynchedEntityData.defineId(Comrade.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_MOVE_START = SynchedEntityData.defineId(Comrade.class, EntityDataSerializers.INT);
	/** The game time at which they get up again, 0 while they are on their feet. */
	private static final EntityDataAccessor<Integer> DATA_RISES = SynchedEntityData.defineId(Comrade.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_FELT = SynchedEntityData.defineId(Comrade.class, EntityDataSerializers.INT);
	/** All that they brought, as they had it when what they are at began: what was in the hand first, four bits to each. */
	private static final EntityDataAccessor<Integer> DATA_HANDS = SynchedEntityData.defineId(Comrade.class, EntityDataSerializers.INT);
	/** How far off that is which they are at, for a move that goes to something. */
	private static final EntityDataAccessor<Float> DATA_FAR = SynchedEntityData.defineId(Comrade.class, EntityDataSerializers.FLOAT);
	/** The two they have blown that hold, as {@link ComradeSong#read} reads them. */
	private static final EntityDataAccessor<Integer> DATA_SONGS = SynchedEntityData.defineId(Comrade.class, EntityDataSerializers.INT);
	/** How many ticks sooner a hunter's hand has them up, each time it is given. */
	private static final int HAND = 9;
	/** A point of their health is what a point of a hunter's is to the six parts. */
	private static final double HEALTH = 100.0;
	/** How long a hard blow has them reel. */
	private static final int REELS = 7;
	private static final float HARD = 8.0F;

	/** Their six parts. */
	public final ApostleBody flesh = new ApostleBody();
	final ComradeBreath breath = new ComradeBreath();
	final ComradeFeet feet = new ComradeFeet(this);
	final ComradeEyes eyes = new ComradeEyes(this);
	final ComradeMind mind = new ComradeMind(this);
	final ComradeKit kit = new ComradeKit(this);
	final ComradeHorn horn = new ComradeHorn(this);
	/** Whether it is the hunter they have their guard up for. */
	boolean shields;
	private final Map<ComradeMove, Long> done = new EnumMap<>(ComradeMove.class);
	private @Nullable ComradeBand band;
	/** What they brought, the one in hand first and the one they had last at the end. */
	private final List<ComradeArm> arms = new ArrayList<>(List.of(ComradeArm.LONGSWORD));
	private long armed;
	private @Nullable ComradeMove move;
	private int moveTicks;
	/** Which way the move in hand goes, and which way they face in it. */
	private Vec3 way = Vec3.ZERO;
	private float facing;
	private int reels;
	final ComradeFalls falls = new ComradeFalls(this);
	/** How many blows they have stopped since they last gave anything back for them. */
	private int owed;
	/** Where they last cut it. */
	ComradeActs.@Nullable Cut cut;
	private boolean leaving;

	public Comrade(final EntityType<? extends Comrade> type, final Level level) {
		super(type, level);
		this.setPersistenceRequired();
		this.lookControl = new LookControl(this) {
			@Override
			public void tick() {
				// their eyes are where their mind puts them
			}
		};
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMobAttributes()
			.add(Attributes.MAX_HEALTH, HEALTH)
			.add(Attributes.MOVEMENT_SPEED, 0.1)
			.add(Attributes.ARMOR, 7.0)
			.add(Attributes.ARMOR_TOUGHNESS, 3.0)
			.add(Attributes.STEP_HEIGHT, 0.6);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_WHO, 0);
		builder.define(DATA_ARM, 0);
		builder.define(DATA_MOVE, 0);
		builder.define(DATA_MOVE_START, 0);
		builder.define(DATA_RISES, 0);
		builder.define(DATA_FELT, 0);
		builder.define(DATA_HANDS, 0);
		builder.define(DATA_FAR, 0.0F);
		builder.define(DATA_SONGS, ComradeSong.NOTHING);
	}

	/** They have come: who they are, what they brought, and whom they are with. */
	public void comes(final ComradeWho who, final List<ComradeArm> brought, final @Nullable ComradeBand with) {
		this.entityData.set(DATA_WHO, who.ordinal());
		this.arms.clear();
		this.arms.addAll(who.brings(brought));
		this.band = with;
		if (who == ComradeWho.APOSTLE) {
			ApostleArms.dress(this);
		}
		this.takes(this.arms.getFirst());
		this.flesh.wake(this);
		if (with != null) {
			with.joins(this);
		}
	}

	/** How far the bow in their hand is drawn, for whoever draws a picture of it: only ever known where there is somebody to see it. */
	public float drawn;

	// ── What anybody can see of them ───────────────────────────────

	public ComradeWho who() {
		return ComradeWho.of(this.entityData.get(DATA_WHO));
	}

	/** What they have in hand. */
	public ComradeArm arm() {
		return ComradeArm.of(this.entityData.get(DATA_ARM));
	}

	/** What they are at, or null for only being on their feet. */
	public @Nullable ComradeMove move() {
		return this.level().isClientSide() ? ComradeMove.of(this.entityData.get(DATA_MOVE)) : this.move;
	}

	/** The game time at which that began. */
	public int moveStart() {
		return this.entityData.get(DATA_MOVE_START);
	}

	/** The arm that stood in this place, the one in hand first, when what they are at began. */
	public ComradeArm hand(final int place) {
		return ComradeArm.of(this.entityData.get(DATA_HANDS) >> place * 4 & 15);
	}

	/** How far off that is which they are at, or 0 when it is no matter. */
	public float far() {
		return this.entityData.get(DATA_FAR);
	}

	public int songs() {
		return this.entityData.get(DATA_SONGS);
	}

	void sings(final int songs) {
		this.entityData.set(DATA_SONGS, songs);
	}

	/** Which of their wounds they feel, a bit for each ({@link ApostleBody#felt}). */
	public int felt() {
		return this.entityData.get(DATA_FELT);
	}

	@Override
	public boolean fallen() {
		return this.entityData.get(DATA_RISES) != 0;
	}

	/** Ticks until they are up again. */
	public int rises() {
		return this.fallen() ? Math.max(0, this.entityData.get(DATA_RISES) - (int) this.level().getGameTime()) : 0;
	}

	// ── What the dragon has to know of them ────────────────────────

	@Override
	public boolean guards() {
		return this.move != null && this.move.meets(this.moveTicks);
	}

	@Override
	public @Nullable PlayerAction seen() {
		return this.move != null ? this.move.taken() : this.feet.running() ? PlayerAction.SPRINT : null;
	}

	@Override
	public Meets meets(final GhostFire fire) {
		if (this.fallen() || this.untouched()) {
			return Meets.PAST;
		}
		if (this.guards() && this.before(fire.position())) {
			this.owed++;
			return this.timed() && !this.shields ? Meets.TURNS : Meets.STOPS;
		}
		return Meets.TAKES;
	}

	@Override
	public void winded(final float breath) {
		this.breath.spend(breath);
	}

	@Override
	public boolean shields() {
		return this.shields && this.guards();
	}

	@Override
	public float gathers(final DragonQuarter quarter) {
		return this.band == null ? 1.0F : this.band.songs().gathers(quarter);
	}

	@Override
	public void along(final LivingEntity by, final Deed what) {
		if (this.band != null) {
			this.band.hears(by, what, this.level().getGameTime());
		}
	}

	/** Whether they were behind it only just in time, which is the best there is. */
	private boolean timed() {
		return this.move != null && this.move.raised(this.moveTicks) <= ParryService.PERFECT;
	}

	/** How many blows they have stopped and given nothing back for; they are even again from here on if {@code paid}. */
	int owed(final boolean paid) {
		int all = this.owed;
		this.owed = paid ? 0 : all;
		return all;
	}

	// ── Whom they are with ─────────────────────────────────────────

	@Nullable WhiteDragon dragon() {
		return this.band == null ? null : this.band.dragon();
	}

	@Nullable ComradeBand band() {
		return this.band;
	}

	/** The hunter they came with, if the hunter is on their feet. */
	@Nullable LivingEntity hunter() {
		return this.band == null ? null : this.band.standing();
	}

	/** The rest of those who came, on their feet. */
	List<Comrade> others() {
		return this.band == null ? List.of() : this.band.others(this);
	}

	/** Whether they could stand here: it is on the ground of the fight, and the ground does not burn. */
	boolean stands(final Vec3 at) {
		WhiteDragon dragon = this.dragon();
		return dragon == null || DragonOmen.inside(dragon, at) && !DragonOmen.burns(dragon, at, this.level().getGameTime(), 16);
	}

	Vec3 faces() {
		return Vec3.directionFromRotation(0.0F, this.getYRot());
	}

	/** How many ticks ago they last did this. */
	long since(final ComradeMove which) {
		Long last = this.done.get(which);
		return last == null ? 100000L : this.level().getGameTime() - last;
	}

	boolean rested(final ComradeMove which, final int ticks) {
		return this.since(which) >= ticks;
	}

	/** It is over: they are on their way out, with their back to it. */
	void leaves() {
		this.leaving = true;
		this.mind.forgets();
		this.ends();
		this.entityData.set(DATA_RISES, 0);
	}

	boolean leaving() {
		return this.leaving;
	}

	/** What they brought, the one in hand first. */
	List<ComradeArm> arms() {
		return this.arms;
	}

	/** For how many ticks they have had what is in hand now. */
	long armed() {
		return this.level().getGameTime() - this.armed;
	}

	/** This in hand from here on, out of what they brought and nothing else. */
	private void takes(final ComradeArm arm) {
		if (!this.arms.contains(arm)) {
			return;
		}
		while (this.arms.getFirst() != arm) {
			this.arms.add(this.arms.removeFirst());
		}
		if (this.move == null || this.move.kind == ComradeMove.Kind.SWAP) {
			this.armed = this.level().getGameTime();
		}
		this.entityData.set(DATA_ARM, arm.ordinal());
		this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(arm.item()));
		this.setItemInHand(InteractionHand.OFF_HAND, arm == ComradeArm.SHIELD ? new ItemStack(Items.SHIELD) : ItemStack.EMPTY);
	}

	// ── What is done to them ───────────────────────────────────────

	private boolean untouched() {
		return this.move != null && this.move.immune(this.moveTicks);
	}

	private boolean before(final Vec3 at) {
		Vec3 toward = at.subtract(this.position()).multiply(1.0, 0.0, 1.0);
		return toward.lengthSqr() < 1.0E-6 || toward.normalize().dot(this.faces()) >= ParryService.FRONT;
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			this.discard();
			return true;
		}
		Entity by = source.getEntity();
		if (this.leaving || this.fallen() || this.untouched() || by instanceof Player || by instanceof Comrade || source.is(DamageTypeTags.IS_FALL)) {
			return false;
		}
		float comes = ComradeSongs.taken(this, source, null, amount * (this.band == null ? 1.0F : this.band.taken()));
		if (this.guards() && source.getSourcePosition() != null && this.before(source.getSourcePosition())) {
			boolean timed = this.timed();
			this.owed++;
			comes *= timed ? ParryService.GREAT : ParryService.BLOCKED;
			ComradeActs.guarded(level, this, timed);
			this.breath.give(timed ? ParryService.REFUND : 0.0F);
		}
		return super.hurtServer(level, source, comes);
	}

	@Override
	protected void actuallyHurt(final ServerLevel level, final DamageSource source, final float amount) {
		float before = this.getHealth();
		super.actuallyHurt(level, source, amount);
		float lost = before - this.getHealth();
		if (this.getHealth() <= 0.0F) {
			this.setHealth(0.5F);
		}
		Body was = this.flesh.body();
		this.flesh.took(this, source, lost);
		ComradeSongs.spares(this, was);
		this.mind.hurt(lost);
		if (this.getHealth() <= 0.5F || this.flesh.body().lethal()) {
			this.falls.down(level);
		} else if (lost >= HARD && !this.guards()) {
			this.reels = REELS;
			this.ends();
		}
	}

	/** Down until then, or 0 for on their feet. */
	void lies(final long until) {
		this.entityData.set(DATA_RISES, (int) until);
	}

	/** Somebody has them by the arm: they are up so many ticks sooner. */
	public void helped(final int sooner, final LivingEntity by) {
		if (this.fallen()) {
			this.falls.helped(by);
			this.entityData.set(DATA_RISES, Math.max((int) this.level().getGameTime() + 1, this.entityData.get(DATA_RISES) - sooner));
		}
	}

	/** How often they have gone down. */
	public int fell() {
		return this.falls.times();
	}

	// ── Each tick ──────────────────────────────────────────────────

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		long now = level.getGameTime();
		this.flesh.tick(this, this.fallen() ? 1L : now);
		this.breath.tick(this.feet.running(), ComradeSongs.breathes(this, (float) (1.0 / this.flesh.hurt().breath())));
		if (this.band != null) {
			this.band.tick(now);
		}
		this.entityData.set(DATA_FELT, this.flesh.felt(now));
		if (this.fallen()) {
			if (this.rises() <= 0) {
				this.falls.up();
			}
			this.moveTicks++;
			return;
		}
		if (this.reels > 0) {
			this.reels--;
			this.feet.halt();
			this.feet.keeps();
			return;
		}
		this.mind.tick(level);
		if (this.move != null) {
			this.runs(level, this.move);
		} else {
			this.feet.tick(this.mind.looks());
		}
		this.feet.keeps();
	}

	/** How high off the ground what they are at has them, at this tick of it. */
	double height(final int tick) {
		return this.move == null ? 0.0 : Math.max(0.0, this.move.take().up(tick));
	}

	/** What a blow of theirs does, beside a hunter's. */
	float share() {
		return this.band == null ? 1.0F : this.band.share();
	}

	/** How far into it they are, in ticks. */
	int moveTicks() {
		return this.moveTicks;
	}

	void begins(final ComradeMove next, final Vec3 toward) {
		this.begins(next, toward, 0.0F);
	}

	/**
	 * Something begun, going this way; a roll goes there side on, and everything else with their face to it. {@code far} is how
	 * far off what it goes to is, for one that goes to something.
	 */
	void begins(final ComradeMove next, final Vec3 toward, final float far) {
		if (this.move != null) {
			this.ends();
		}
		Vec3 flat = toward.multiply(1.0, 0.0, 1.0);
		this.way = flat.lengthSqr() < 1.0E-6 ? this.faces() : flat.normalize();
		ComradeMove which = next;
		float yaw = yaw(this.way);
		if (next.aside()) {
			// whichever side takes less turning
			which = Mth.wrapDegrees(yaw - this.getYRot()) < 0.0F ? ComradeMove.ROLL_LEFT : ComradeMove.ROLL_RIGHT;
			yaw += which == ComradeMove.ROLL_LEFT ? 90.0F : -90.0F;
			this.flesh.rolled(this, this.level().getGameTime());
		}
		this.facing = yaw;
		this.move = which;
		this.moveTicks = 0;
		this.feet.halt();
		this.breath.spend(ComradeSongs.spends(this, which.price));
		this.done.put(which, this.level().getGameTime());
		this.tells(which, far);
	}

	/** What anybody who sees them is told of what they are at. */
	private void tells(final ComradeMove which, final float far) {
		int hands = 0;
		for (int i = 0; i < this.arms.size(); i++) {
			hands |= this.arms.get(i).ordinal() << i * 4;
		}
		this.entityData.set(DATA_HANDS, hands);
		this.entityData.set(DATA_FAR, far);
		this.entityData.set(DATA_MOVE, which.ordinal() + 1);
		this.entityData.set(DATA_MOVE_START, (int) this.level().getGameTime());
	}

	/** Only for a picture of them, where nothing is fought: they are at this, or on their feet again. */
	public void shown(final @Nullable ComradeMove which) {
		this.entityData.set(DATA_MOVE, 0);
		if (which != null) {
			this.tells(which, 0.0F);
		}
	}

	void ends() {
		if (this.move != null) {
			ComradeMove before = this.move;
			this.move = null;
			this.shields = false;
			this.horn.ends(this.moveTicks);
			this.entityData.set(DATA_MOVE, 0);
			this.mind.ended(before);
		}
	}

	private void runs(final ServerLevel level, final ComradeMove now) {
		int t = this.moveTicks;
		if (t < now.lock) {
			Vec3 toward = this.mind.aims().subtract(this.position()).multiply(1.0, 0.0, 1.0);
			if (toward.lengthSqr() > 0.04) {
				this.way = toward.normalize();
				this.facing = yaw(this.way);
			}
		}
		this.turns(this.facing, now.aside() ? 60.0F : 34.0F);
		int held = now.held(t);
		if (held >= 0 && this.arm() != this.hand(held) && held < this.arms.size()) {
			this.takes(this.hand(held));
		}
		this.feet.carried(now, t, this.facing);
		for (ComradeMove.Hit hit : now.hits) {
			if (hit.tick() == t) {
				ComradeActs.strikes(level, this, now, hit, this.way);
			}
		}
		this.kit.uses(level, now, t);
		this.horn.tick(level, t);
		if (++this.moveTicks >= now.length) {
			this.ends();
		}
	}

	/** Turned toward this, no faster than {@code step} degrees a tick, with their eyes still on what they mind. */
	void turns(final float yaw, final float step) {
		float to = Mth.approachDegrees(this.getYRot(), yaw, step);
		this.setYRot(to);
		this.yBodyRot = to;
		Vec3 looks = this.mind.looks().subtract(this.getEyePosition());
		float head = Mth.clamp(Mth.wrapDegrees(yaw(looks) - to), -70.0F, 70.0F);
		this.yHeadRot = to + Mth.approachDegrees(Mth.wrapDegrees(this.yHeadRot - to), head, 22.0F);
		float pitch = (float) -(Mth.atan2(looks.y, looks.horizontalDistance()) * Mth.RAD_TO_DEG);
		this.setXRot(Mth.approachDegrees(this.getXRot(), Mth.clamp(pitch, -50.0F, 40.0F), 14.0F));
	}

	static float yaw(final Vec3 way) {
		return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
	}

	// ── Their body among the others' ───────────────────────────────

	/** Nobody's blow and nobody's eye stops at them while they are on their feet; down, they can be given a hand. */
	@Override
	public boolean isPickable() {
		return this.fallen() || ComradeAids.offered(this);
	}

	/** A hand to somebody who is down, or a foot on the shield held up for them. */
	@Override
	protected InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		if (player instanceof ServerPlayer hunter && hand == InteractionHand.MAIN_HAND && this.band != null && !this.band.aids().steps(this, hunter)) {
			this.helped(HAND, hunter);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void push(final Entity entity) {
		if (!(entity instanceof Player)) {
			super.push(entity);
		}
	}

	@Override
	protected void doPush(final Entity entity) {
		if (!(entity instanceof Player)) {
			super.doPush(entity);
		}
	}

	@Override
	public boolean removeWhenFarAway(final double distance) {
		return false;
	}
}
