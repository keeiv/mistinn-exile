package life.shizune.mistinn.path;

import life.shizune.mistinn.gear.Flashbang;
import life.shizune.mistinn.gear.SmokeRing;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.tool.ThrownTool;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What {@link RustApostle} sees of the one they fight, and what takes it from them. They are a hunter, with a
 * hunter's eyes: a flashbang going off in their sight leaves them white-blind as long as it would a hunter, ears
 * ringing for the first of it, and a ring of smoke between hides the other from them as it hides them from the
 * other. Blind, they do not follow what they cannot see: they turn to where the other last was, or to where a step,
 * a run, a swing or a blow of the other's was last heard or felt, and cut wide at a sound close by; with nothing to
 * go by they stand behind their guard, which covers the front and nothing else. Someone crouched makes no sound,
 * and hands busy with a wound are not heard from outside a ring of smoke: what smoke gives is the time it takes
 * them to walk, warily, to where the other last was, and all of it to one who has moved off quietly by then.
 *
 * <p>They carry flashbangs of their own and use them as a hunter does, on someone who holds off and looks their
 * way: the canister from the belt, the pin (heard), the throw, the face turned away behind the weapon arm before
 * it goes off. They carry no smoke.
 */
public final class ApostleEyes {
	/** How many they carry sent for the thing, and in a fight between equals (for tests, changeable). */
	public static int carried = 1;
	public static final int CARRIED_FAIR = 2;
	/** The tick of the throw the canister leaves the hand, and from which the face is turned away from it. */
	public static final int THROWN = 16;
	/** A flash this strong or stronger breaks off what they were doing. */
	public static final float FLINCH = 0.3F;
	/** The longest their ears ring, hearing nothing. */
	public static final int DEAF = 40;
	/** How far off they hear the other walking, running, swinging, and busy with their hands. */
	public static final double HEARS_STEP = 7.0;
	public static final double HEARS_RUN = 12.0;
	public static final double HEARS_SWING = 8.0;
	public static final double HEARS_HANDS = 3.0;
	/** How fast they go, unseeing, to where the other last was, of their own pace: a hunter does not hurry into smoke. */
	public static final double WARY = 0.6;
	/** A sound nearer than this is cut at; ticks before the next such cut; ticks between guards raised at nothing. */
	public static final double CUTS_AT = 4.2;
	private static final int CUT_EVERY = 40;
	private static final int GUARD_EVERY = 34;
	/** The share of the other's blindness they make use of before it is taken to be over. */
	private static final float USED = 0.6F;

	private final RustApostle self;
	private long dazzledUntil = -1;
	private long deafUntil = -1;
	private boolean hidden;
	private boolean blind;
	private boolean heard;
	/** Where they take the other to be: seen, or last seen, heard or felt. */
	private @Nullable Vec3 last;
	/** Where the other stood a tick ago, to tell a step by. */
	private @Nullable Vec3 was;
	private int flashes = carried;
	private int sinceFlash;
	/** Ticks left of the other's sight being gone to a flash of theirs. */
	private int chance;
	private int cutWait;
	private int guardWait;
	/** The tick of the throw they are at, -1 when they are not throwing. */
	private int throwTick = -1;

	ApostleEyes(final RustApostle self) {
		this.self = self;
	}

	/** A fight between equals begins: what a hunter carries into one. */
	void supply() {
		this.flashes = CARRIED_FAIR;
	}

	/** How many they have left. */
	public int flashes() {
		return this.flashes;
	}

	/** Whether they cannot see the other now: white-blind, or smoke between. */
	public boolean blind() {
		return this.blind;
	}

	/** Whether a flash has their sight. */
	public boolean dazzled() {
		return this.self.level().getGameTime() < this.dazzledUntil;
	}

	/** Whether their ears are ringing. */
	public boolean deaf() {
		return this.self.level().getGameTime() < this.deafUntil;
	}

	/** Where they take the other to be, null before anything is known of them. */
	public @Nullable Vec3 last() {
		return this.last;
	}

	/** Whether the other's sight is gone to a flash of theirs: the time to go in. */
	public boolean struck() {
		return this.chance > 0;
	}

	/** One tick of looking for the other. Returns whether they are seen. */
	boolean watch(final ServerLevel level, final ServerPlayer target) {
		this.sinceFlash++;
		if (this.chance > 0) {
			this.chance--;
		}
		if (this.cutWait > 0) {
			this.cutWait--;
		}
		// how far they went this tick, over the ground: a step, unless it is further than feet carry anyone
		double went = this.was == null ? 0.0 : target.position().subtract(this.was).multiply(1.0, 0.0, 1.0).length();
		this.was = target.position();
		this.hidden = SmokeRing.hides(level, this.self.getEyePosition(), target.getEyePosition());
		this.blind = this.hidden || this.dazzled();
		if (!this.blind) {
			this.heard = false;
			this.last = target.position();
			return true;
		}
		Vec3 sound = this.hears(target, went);
		this.heard = sound != null;
		if (sound != null) {
			this.last = sound;
		}
		return false;
	}

	/** Where the other is heard, null when they make no sound that carries this far or the ears are ringing. */
	private @Nullable Vec3 hears(final ServerPlayer target, final double went) {
		if (this.deaf()) {
			return null;
		}
		return this.self.distanceTo(target) <= loud(target, went) ? target.position() : null;
	}

	/**
	 * How far what this hunter is doing carries, having gone {@code went} blocks over the ground this tick: nothing,
	 * standing still or crouched with idle hands.
	 */
	public static double loud(final ServerPlayer hunter, final double went) {
		double far = 0.0;
		boolean moving = went > 0.05 && went < 1.5;
		if (moving && !hunter.isCrouching()) {
			far = hunter.isSprinting() ? HEARS_RUN : HEARS_STEP;
		}
		if (hunter.isSwinging()) {
			far = Math.max(far, HEARS_SWING);
		}
		return hunter.isUsingItem() ? Math.max(far, HEARS_HANDS) : far;
	}

	/** A blow came from this one: blind or not, they know where from. */
	void felt(final Entity from) {
		if (this.blind) {
			this.last = from.position();
			this.heard = true;
			this.cutWait = 0;
		}
	}

	/** The way to turn for the other: to them while they are seen, else to where they are taken to be (nowhere, with nothing to go by). */
	float yaw(final LivingEntity target) {
		if (this.blind && this.last == null) {
			return this.self.getYRot();
		}
		Vec3 at = this.blind ? this.last : target.position();
		return (float) Math.toDegrees(Math.atan2(-(at.x - this.self.getX()), at.z - this.self.getZ()));
	}

	/** The head turned the same way. */
	void look(final LivingEntity target) {
		if (!this.blind) {
			this.self.getLookControl().setLookAt(target, 60.0F, 30.0F);
		} else if (this.last != null) {
			this.self.getLookControl().setLookAt(this.last.x, this.last.y + target.getEyeHeight(), this.last.z, 60.0F, 30.0F);
		}
	}

	/**
	 * What they do between moves, unable to see: a wide cut at a sound close by; white-blind with nothing to go by,
	 * the guard, again and again; in smoke, a walk to where the other last was. Null for no move.
	 */
	@Nullable ApostleMove grope(final ApostleHurt hurt) {
		double off = this.last == null ? Double.MAX_VALUE : this.last.subtract(this.self.position()).multiply(1.0, 0.0, 1.0).length();
		if (this.heard && off <= CUTS_AT && this.cutWait <= 0) {
			this.cutWait = CUT_EVERY;
			return off > 3.0 && hurt.allows(ApostleMove.SPIN_CLEAVE) ? ApostleMove.SPIN_CLEAVE : ApostleMove.CROSS_CUT;
		}
		this.self.getMoveControl().strafe(0.0F, 0.0F);
		if (this.dazzled()) {
			this.self.getNavigation().stop();
			if (--this.guardWait <= 0) {
				this.guardWait = GUARD_EVERY;
				return ApostleMove.GUARD;
			}
			return null;
		}
		if (this.last != null && off > 1.5) {
			this.self.getNavigation().moveTo(this.last.x, this.last.y, this.last.z, WARY);
		} else {
			this.self.getNavigation().stop();
		}
		return null;
	}

	/** A flash went off in their sight, this strong (0 to 1) before anything of theirs was in its way. */
	public void flashed(final ServerLevel level, final float strength) {
		ApostleMove doing = this.self.move();
		float seen = strength;
		if (doing == ApostleMove.GUARD || doing == ApostleMove.FLASH && this.throwTick >= THROWN) {
			// the weapon arm is between their eyes and it
			seen *= Flashbang.GUARDED;
		}
		if (seen <= 0.05F) {
			return;
		}
		long now = level.getGameTime();
		int ticks = Math.max(20, Math.round(Flashbang.LONGEST * seen));
		this.dazzledUntil = Math.max(this.dazzledUntil, now + ticks);
		this.deafUntil = Math.max(this.deafUntil, now + Math.min(DEAF, ticks / 2));
		this.blind = true;
		this.guardWait = 0;
		boolean busy = doing != null && (doing.floors() || doing.binds() || doing.treats() || doing == ApostleMove.IAI || doing == ApostleMove.DAZZLED);
		if (seen >= FLINCH && !busy && !this.self.bind.holding()) {
			this.self.begin(ApostleMove.DAZZLED);
		}
	}

	/** Whether to throw one now, as they read it. */
	boolean throwsNow(final ApostleChoice.Situation s) {
		return !this.blind && ApostleChoice.flash(s, this.flashes, this.sinceFlash, this.self.getRandom());
	}

	/** One tick of the throw: the canister in the free hand from the belt to the throw, and the throw itself. */
	void run(final ApostleMove move, final int tick) {
		this.throwTick = move == ApostleMove.FLASH ? tick : -1;
		if (move != ApostleMove.FLASH || tick != THROWN || !(this.self.level() instanceof ServerLevel level)) {
			return;
		}
		this.flashes--;
		this.sinceFlash = 0;
		Vec3 from = this.self.getEyePosition();
		Vec3 forward = Vec3.directionFromRotation(0.0F, this.self.getYRot());
		Vec3 to = this.last != null ? this.last.add(0.0, 0.4, 0.0) : from.add(forward.scale(8.0)).add(0.0, -1.2, 0.0);
		double dx = to.x - from.x;
		double dz = to.z - from.z;
		double flat = Math.sqrt(dx * dx + dz * dz);
		ThrownTool thrown = new ThrownTool(level, this.self, new ItemStack(MistinnItems.FLASHBANG));
		thrown.setPos(from.x, from.y - 0.3, from.z);
		thrown.shoot(dx, to.y - from.y + flat * 0.22, dz, 0.85F + (float) flat * 0.02F, 2.0F);
		level.addFreshEntity(thrown);
		level.playSound(null, this.self.getX(), this.self.getY(), this.self.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.HOSTILE, 0.7F, 0.5F);
	}

	/** Their own flash went off, and took the other's sight for this many ticks (0: it took nothing). */
	public void threw(final int ticks) {
		this.chance = Math.round(ticks * USED);
	}
}
