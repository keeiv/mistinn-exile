package life.shizune.mistinn.comrade;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.dragon.DragonAlly;
import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.dragon.GhostFire;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.path.ApostleArms;
import life.shizune.mistinn.path.ApostleBody;
import life.shizune.mistinn.weapon.ParryService;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
	/** A point of their health is what a point of a hunter's is to the six parts. */
	private static final double HEALTH = 100.0;
	/** How long they are down the first time, how much longer each time after, and the longest it comes to, in ticks. */
	private static final int DOWN = 240;
	private static final int LONGER = 60;
	private static final int LONGEST = 420;
	/** What share of its whole health every part is back to when they get up. */
	private static final float SHARE = 0.5F;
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
	private final Map<ComradeMove, Long> done = new EnumMap<>(ComradeMove.class);
	private @Nullable ComradeBand band;
	private List<ComradeArm> arms = List.of(ComradeArm.LONGSWORD);
	private @Nullable ComradeMove move;
	private int moveTicks;
	/** Which way the move in hand goes, and which way they face in it. */
	private Vec3 way = Vec3.ZERO;
	private float facing;
	private int reels;
	private int falls;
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
	}

	/** They have come: who they are, what they brought, and whom they are with. */
	public void comes(final ComradeWho who, final List<ComradeArm> brought, final ComradeBand with) {
		this.entityData.set(DATA_WHO, who.ordinal());
		this.arms = who.brings(brought);
		this.band = with;
		if (who == ComradeWho.APOSTLE) {
			ApostleArms.dress(this);
		}
		this.takes(this.arms.getFirst());
		this.flesh.wake(this);
		with.joins(this);
	}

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
		return this.move == ComradeMove.GUARD;
	}

	@Override
	public @Nullable PlayerAction seen() {
		if (this.move == null) {
			return this.feet.running() ? PlayerAction.SPRINT : null;
		}
		return switch (this.move.kind) {
			case ROLL -> PlayerAction.ROLL;
			case TEND, HELP -> PlayerAction.TREAT;
			case BLOW -> PlayerAction.SWING;
			default -> null;
		};
	}

	@Override
	public Meets meets(final GhostFire fire) {
		if (this.fallen() || this.untouched()) {
			return Meets.PAST;
		}
		if (this.guards() && this.before(fire.position())) {
			return this.moveTicks <= ParryService.PERFECT ? Meets.TURNS : Meets.STOPS;
		}
		return Meets.TAKES;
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

	/** What all of them brought, in the order they would rather use it. */
	List<ComradeArm> arms() {
		return this.arms;
	}

	void takes(final ComradeArm arm) {
		this.entityData.set(DATA_ARM, arm.ordinal());
		Item item = arm.item();
		this.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, item == null ? ItemStack.EMPTY : new ItemStack(item));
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
		float comes = amount * (this.band == null ? 1.0F : this.band.taken());
		if (this.guards() && source.getSourcePosition() != null && this.before(source.getSourcePosition())) {
			boolean timed = this.moveTicks <= ParryService.PERFECT;
			comes *= timed ? ParryService.GREAT : ParryService.BLOCKED;
			ComradeActs.guarded(level, this, timed);
			if (timed) {
				this.breath.give(ParryService.REFUND);
			}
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
		this.flesh.took(this, source, lost);
		this.mind.hurt(lost);
		if (this.getHealth() <= 0.5F || this.flesh.body().lethal()) {
			this.falls(level);
		} else if (lost >= HARD && !this.guards()) {
			this.reels = REELS;
			this.ends();
		}
	}

	/** They go down where they are, and will be up again by themselves. */
	private void falls(final ServerLevel level) {
		int lasts = Math.min(LONGEST, DOWN + LONGER * this.falls);
		this.falls++;
		this.setHealth(Math.max(1.0F, this.getHealth()));
		this.entityData.set(DATA_RISES, (int) level.getGameTime() + lasts);
		this.feet.halt();
		this.mind.forgets();
		this.begins(ComradeMove.DOWN, this.faces());
	}

	/** Somebody has them by the arm: they are up so many ticks sooner. */
	public void helped(final int sooner) {
		if (this.fallen()) {
			this.entityData.set(DATA_RISES, Math.max((int) this.level().getGameTime() + 1, this.entityData.get(DATA_RISES) - sooner));
		}
	}

	private void gets() {
		this.entityData.set(DATA_RISES, 0);
		for (BodyPart part : BodyPart.values()) {
			this.flesh.operate(this, part, 0.0F);
			this.flesh.set(this, part, BodyPart.MAX * SHARE);
		}
		this.setHealth(this.getMaxHealth() * SHARE);
		this.breath.give(60.0F);
		this.begins(ComradeMove.RISE, this.faces());
	}

	/** How often they have gone down. */
	public int fell() {
		return this.falls;
	}

	// ── Each tick ──────────────────────────────────────────────────

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		long now = level.getGameTime();
		this.flesh.tick(this, this.fallen() ? 1L : now);
		this.breath.tick(this.feet.running(), (float) (1.0 / this.flesh.hurt().breath()));
		this.entityData.set(DATA_FELT, this.flesh.felt(now));
		if (this.fallen()) {
			if (this.rises() <= 0) {
				this.gets();
			}
			this.moveTicks++;
			return;
		}
		if (this.reels > 0) {
			this.reels--;
			this.feet.halt();
			return;
		}
		this.mind.tick(level);
		if (this.move != null) {
			this.runs(level, this.move);
		} else {
			this.feet.tick(this.mind.looks());
		}
	}

	/** A blow of theirs meets the dragon here: whether it was hurt by it. */
	boolean lands(final ServerLevel level, final WhiteDragon dragon, final Vec3 at, final float harm) {
		float yaw = this.getYRot();
		float pitch = this.getXRot();
		Vec3 toward = at.subtract(this.getEyePosition());
		// which part it falls on is told from their eye and the way it looks
		this.setYRot(yaw(toward));
		this.setXRot((float) -(Mth.atan2(toward.y, toward.horizontalDistance()) * Mth.RAD_TO_DEG));
		boolean hurt = dragon.hurtServer(level, this.damageSources().mobAttack(this), harm);
		this.setYRot(yaw);
		this.setXRot(pitch);
		return hurt;
	}

	/** How far into it they are, in ticks. */
	int moveTicks() {
		return this.moveTicks;
	}

	/** Something begun, going this way; a roll goes there side on, and everything else with their face to it. */
	void begins(final ComradeMove next, final Vec3 toward) {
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
		this.breath.spend(which.price);
		this.done.put(which, this.level().getGameTime());
		this.entityData.set(DATA_MOVE, which.ordinal() + 1);
		this.entityData.set(DATA_MOVE_START, (int) this.level().getGameTime());
	}

	void ends() {
		if (this.move != null) {
			ComradeMove before = this.move;
			this.move = null;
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
		for (ComradeMove.Impulse impulse : now.impulses) {
			if (impulse.tick() == t) {
				Vec3 right = new Vec3(-this.way.z, 0.0, this.way.x);
				Vec3 push = this.way.scale(impulse.forward() * (now.kind == ComradeMove.Kind.ROLL ? this.flesh.hurt().roll() : 1.0)).add(right.scale(impulse.side()));
				this.setDeltaMovement(push.x, impulse.up() > 0.0 ? impulse.up() : this.getDeltaMovement().y, push.z);
				this.syncVelocity = true;
			}
		}
		for (ComradeMove.Hit hit : now.hits) {
			if (hit.tick() == t) {
				ComradeActs.strikes(level, this, hit, this.way);
			}
		}
		this.kit.uses(level, now, t);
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
		return this.fallen();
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
