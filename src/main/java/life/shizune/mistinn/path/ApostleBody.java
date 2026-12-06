package life.shizune.mistinn.path;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.HitPlace;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.medical.InjectorItem;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * 3412's body in a fight between equals: a hunter's six parts, struck where the blow lands. Their health is the sum
 * of the parts and nothing else, so the bar over the fight says what the body says: a blow takes the same from both,
 * once. A part that has given out takes no more, and what falls on it goes on to the rest in full, so the fight is as
 * long as it was; what changes is what they can still do ({@link ApostleHurt}). Wounds bleed, a little; a strap left
 * on too long starves the limb under it, by the world's own clock.
 * <p>
 * Asleep (sent for the thing, or as the Helm) none of this is kept: they are struck as they always were.
 */
public final class ApostleBody {
	/** Part health a bleeding part loses each second: half a hunter's. They bleed little. */
	public static final float BLEED_PER_SECOND = WoundService.BLEED_PER_SECOND * 0.5F;
	/** A blow must take at least this much part health to open a wound. */
	public static final float BLEED_FROM = 14.0F;
	/** The most likely a blow is to open one. */
	public static final float BLEED_CHANCE = 0.3F;
	/** A wound closes of itself once the part is down to this: bleeding alone never takes a part. */
	public static final float CLOTS_AT = 8.0F;
	/** How widely a blow strays from where the eyes were set, in blocks. */
	private static final double STRAY = 0.12;
	private static final Identifier LEGS_ID = Mistinn.id("apostle_legs");

	private boolean awake;
	private Body body = Body.FULL;
	private final boolean[] bleeding = new boolean[BodyPart.values().length];
	/** The game time a strap went on each part, 0 for none. */
	private final long[] tied = new long[BodyPart.values().length];
	private long numbUntil;
	/** Part health a needle's dose has still to give. */
	private float mending;
	private ApostleHurt hurt = ApostleHurt.WHOLE;
	/** The part the last blow fell on, for tests and for what they do about it. */
	private BodyPart last = BodyPart.TORSO;

	/** Part health for each point of their health. */
	private static float perHealth(final LivingEntity self) {
		return BodyPart.MAX * BodyPart.values().length / self.getMaxHealth();
	}

	/** A fight between equals begins: whole, nothing bleeding, nothing taken. */
	void wake(final LivingEntity self) {
		this.awake = true;
		this.body = Body.FULL;
		java.util.Arrays.fill(this.bleeding, false);
		java.util.Arrays.fill(this.tied, 0L);
		this.numbUntil = 0L;
		this.mending = 0.0F;
		this.feel(self);
	}

	public boolean awake() {
		return this.awake;
	}

	public Body body() {
		return this.body;
	}

	public ApostleHurt hurt() {
		return this.hurt;
	}

	public BodyPart last() {
		return this.last;
	}

	public boolean bleeding(final BodyPart part) {
		return this.bleeding[part.ordinal()] && this.tied[part.ordinal()] == 0L && !this.body.destroyed(part);
	}

	public boolean tied(final BodyPart part) {
		return this.tied[part.ordinal()] != 0L;
	}

	/** Whether a strap has been on this part past what the limb can stand. */
	public boolean starved(final BodyPart part, final long now) {
		return this.tied(part) && now - this.tied[part.ordinal()] > WoundService.TOURNIQUET_SAFE;
	}

	public boolean numb(final long now) {
		return this.numbUntil > now;
	}

	/** Ticks of numbness left. */
	public long numbLeft(final long now) {
		return Math.max(0L, this.numbUntil - now);
	}

	/** Ticks a strap has been on this part, 0 for none. */
	public long tiedFor(final BodyPart part, final long now) {
		return this.tied(part) ? now - this.tied[part.ordinal()] : 0L;
	}

	// ── Pure reckoning ─────────────────────────────────────────────

	/** Takes {@code amount} from one part; what a part that has given out cannot take falls on the living ones, whole. */
	public static Body damage(final Body before, final BodyPart part, final float amount) {
		Body body = before;
		float left = body.get(part);
		float spill = amount;
		if (left > 0.0F) {
			body = body.with(part, left - amount);
			spill = Math.max(0.0F, amount - left);
		}
		// shared evenly, and again for whatever a part giving out on the way could not take
		for (int round = 0; round < BodyPart.values().length && spill > 1.0E-3F; round++) {
			int living = BodyPart.values().length - body.destroyedCount();
			if (living == 0) {
				break;
			}
			float each = spill / living;
			spill = 0.0F;
			for (BodyPart other : BodyPart.values()) {
				float has = body.get(other);
				if (has > 0.0F) {
					body = body.with(other, has - each);
					spill += Math.max(0.0F, each - has);
				}
			}
		}
		return body;
	}

	/** Spreads a blow over the body by where it fell. */
	public static Body apply(final Body before, final BodyService.Hit hit, final float amount) {
		Body body = before;
		if (hit.whole()) {
			for (BodyPart part : BodyPart.values()) {
				body = damage(body, part, amount / BodyPart.values().length);
			}
			return body;
		}
		if (hit.legs()) {
			return damage(damage(body, BodyPart.LEFT_LEG, amount / 2.0F), BodyPart.RIGHT_LEG, amount / 2.0F);
		}
		return damage(body, hit.part() == null ? BodyPart.TORSO : hit.part(), amount);
	}

	/**
	 * How high on a body a hunter's blow falls, as a share of its height: where their eyes are set, carried out to
	 * the body. {@code flat} is how far off the body stands and {@code pitch} how far down they look, in degrees.
	 */
	public static double aimed(final double eyeAbove, final double flat, final float pitch, final double height) {
		double drop = Math.tan(Math.clamp(pitch, -80.0F, 80.0F) * Math.PI / 180.0) * flat;
		return Math.clamp((eyeAbove - drop) / height, 0.02, 0.98);
	}

	// ── Taking a blow ──────────────────────────────────────────────

	/** A blow has taken {@code lost} of their health: the same is taken from the body, where it fell. */
	void took(final LivingEntity self, final DamageSource source, final float lost) {
		if (self instanceof RustApostle apostle && source.getEntity() != null) {
			apostle.eyes.felt(source.getEntity());
		}
		if (!this.awake || lost <= 0.0F) {
			return;
		}
		BodyService.Hit hit = locate(self, source);
		float amount = lost * perHealth(self);
		BodyPart part = hit.part();
		if (part != null) {
			this.last = part;
			boolean blow = source.getDirectEntity() != null && !source.is(DamageTypeTags.IS_EXPLOSION);
			if (blow && !this.body.destroyed(part) && !this.bleeding[part.ordinal()]
				&& self.getRandom().nextFloat() < Math.min(BLEED_CHANCE, (amount - BLEED_FROM) / 40.0F)) {
				this.bleeding[part.ordinal()] = true;
			}
		}
		this.body = apply(this.body, hit, amount);
		this.feel(self);
	}

	private static BodyService.Hit locate(final LivingEntity self, final DamageSource source) {
		Entity direct = source.getDirectEntity();
		Vec3 from = source.getSourcePosition();
		if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_FREEZING)
			|| source.is(DamageTypeTags.IS_LIGHTNING) || direct == null && from == null) {
			return BodyService.Hit.WHOLE;
		}
		RandomSource random = self.getRandom();
		Vec3 origin = direct != null ? direct.position() : from;
		double share;
		if (direct instanceof Player hunter && direct == source.getEntity()) {
			double flat = Math.sqrt(hunter.distanceToSqr(self.getX(), hunter.getY(), self.getZ()));
			share = aimed(hunter.getEyeY() - self.getY() + random.nextGaussian() * STRAY, flat, hunter.getXRot(), self.getBbHeight());
		} else if (direct instanceof LivingEntity attacker && direct == source.getEntity()) {
			share = (attacker.getEyeY() - 0.4 + random.nextGaussian() * 0.35 - self.getY()) / self.getBbHeight();
		} else {
			share = ((direct != null ? direct.getY() + direct.getBbHeight() / 2.0 : from.y) - self.getY()) / self.getBbHeight();
		}
		return HitPlace.locate(self.getX(), self.getZ(), self.yBodyRot, share, origin, random);
	}

	// ── Each tick ──────────────────────────────────────────────────

	/** Once a second: wounds bleed, a strap left on too long starves its limb, and the body and the bar are made to agree. */
	void tick(final LivingEntity self, final long now) {
		if (!this.awake || !self.isAlive()) {
			return;
		}
		this.settle(self);
		if (this.mending > 0.0F) {
			// the dose goes in over a few seconds, as it does for anyone
			float drip = Math.min(this.mending, InjectorItem.HEAL / InjectorItem.HEAL_TICKS);
			this.mending -= drip;
			this.dose(self, drip);
		}
		if (this.numbUntil != 0L && this.numbUntil <= now) {
			// the pills wear off: all of it is felt again
			this.numbUntil = 0L;
			this.feel(self);
		}
		if (now % 20L != 0L) {
			return;
		}
		Body before = this.body;
		for (BodyPart part : BodyPart.values()) {
			float has = this.body.get(part);
			if (has <= 0.0F) {
				// nothing left to bleed or to strap
				this.bleeding[part.ordinal()] = false;
				this.tied[part.ordinal()] = 0L;
			} else if (this.starved(part, now)) {
				this.body = this.body.with(part, has - WoundService.NECROSIS_PER_SECOND);
			} else if (this.bleeding(part)) {
				if (has <= CLOTS_AT) {
					this.bleeding[part.ordinal()] = false;
				} else {
					this.body = this.body.with(part, Math.max(CLOTS_AT, has - BLEED_PER_SECOND));
				}
			}
		}
		if (!this.body.equals(before)) {
			// what bleeding and a starved limb take never ends them: only a blow does
			self.setHealth(Math.max(1.0F, this.body.total() / perHealth(self)));
		}
		this.feel(self);
	}

	/** Health changed by anything but a blow (mending, a command) is matched in the body, whole parts first to last. */
	private void settle(final LivingEntity self) {
		float want = self.getHealth() * perHealth(self);
		float has = this.body.total();
		if (Math.abs(want - has) < 0.5F) {
			return;
		}
		this.body = want > has ? BodyService.mend(this.body, want - has) : apply(this.body, BodyService.Hit.WHOLE, has - want);
		if (this.body.total() < want - 0.5F) {
			// only parts that have given out had room: the bar is not let run ahead of the body
			self.setHealth(Math.max(1.0F, this.body.total() / perHealth(self)));
		}
		this.feel(self);
	}

	/**
	 * What is felt of each part, for those who watch: a bit for each that is badly hurt, and six bits up a bit for
	 * each that has given out. Numbed, or not yet awake to it, nothing.
	 */
	public int felt(final long now) {
		if (!this.awake || this.numb(now)) {
			return 0;
		}
		int out = 0;
		for (BodyPart part : BodyPart.values()) {
			out |= this.body.destroyed(part) ? 1 << part.ordinal() + 6 : this.body.get(part) < BodyPart.MAX * ApostleHurt.BAD ? 1 << part.ordinal() : 0;
		}
		return out;
	}

	/** What the wounds take now, and the legs' share of it laid on their pace. */
	private void feel(final LivingEntity self) {
		this.hurt = this.awake ? ApostleHurt.of(this.body, this.numb(self.level().getGameTime())) : ApostleHurt.WHOLE;
		AttributeInstance speed = self.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed == null) {
			return;
		}
		if (this.hurt.pace() >= 1.0) {
			speed.removeModifier(LEGS_ID);
		} else {
			speed.addOrUpdateTransientModifier(new AttributeModifier(LEGS_ID, this.hurt.pace() - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	// ── Tending it (see ApostleMedic) ──────────────────────────────

	void strap(final BodyPart part, final long now) {
		this.tied[part.ordinal()] = Math.max(1L, now);
	}

	/** One part seen to: its wound closed and its strap off, and brought back to {@code revive} if it had given out. */
	void operate(final LivingEntity self, final BodyPart part, final float revive) {
		this.bleeding[part.ordinal()] = false;
		this.tied[part.ordinal()] = 0L;
		if (this.body.destroyed(part) && revive > 0.0F) {
			this.body = this.body.with(part, revive);
			self.setHealth(Math.min(self.getMaxHealth(), this.body.total() / perHealth(self)));
		}
		this.feel(self);
	}

	/** A needle: {@code amount} of part health, given over the seconds a dose takes. */
	void inject(final float amount) {
		this.mending += amount;
	}

	/** {@code amount} of part health to the living parts, the most hurt first. */
	private void dose(final LivingEntity self, final float amount) {
		this.body = BodyService.mend(this.body, amount);
		self.setHealth(Math.min(self.getMaxHealth(), this.body.total() / perHealth(self)));
		this.feel(self);
	}

	void numbFor(final LivingEntity self, final long until) {
		this.numbUntil = until;
		this.feel(self);
	}

	/** A roll: numbed, with a part gone, the body pays for it what any hunter's does. */
	void rolled(final LivingEntity self, final long now) {
		if (this.awake && this.numb(now) && this.body.destroyedCount() > 0) {
			this.strain(self, life.shizune.mistinn.medical.TreatmentService.NUMB_STRAIN);
		}
	}

	/** Strain taken by the whole body: never the last of them. */
	private void strain(final LivingEntity self, final float amount) {
		float room = this.body.total() - perHealth(self);
		if (room <= 0.0F) {
			return;
		}
		this.body = apply(this.body, BodyService.Hit.WHOLE, Math.min(amount, room));
		self.setHealth(Math.max(1.0F, this.body.total() / perHealth(self)));
		this.feel(self);
	}

	/** For tests: sets one part's health outright, and the bar with it. */
	public void set(final LivingEntity self, final BodyPart part, final float value) {
		this.body = this.body.with(part, value);
		self.setHealth(Math.max(1.0F, this.body.total() / perHealth(self)));
		this.feel(self);
	}
}
