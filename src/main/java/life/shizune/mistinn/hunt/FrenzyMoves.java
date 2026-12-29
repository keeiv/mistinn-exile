package life.shizune.mistinn.hunt;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What a frenzied great beast ({@link Frenzy}) does that its kind does not, each from a level of its own on. None of it
 * comes unannounced, and each leaves the hunter who reads it more of an opening than there was without it.
 * <p>
 * 追牙, from {@link #CHASE_FROM}: every {@link #CHASE_EVERY} blows its eyes flare and it comes again at once. If that second
 * blow lands on nobody it has overreached, and stands winded.
 * <p>
 * 殘痕, from {@link #SCARS_FROM}: every other blow opens the ground where its quarry was ({@link FrenzyScars}).
 * <p>
 * 背水, from {@link #STAND_FROM}: worn down to {@link #STAND_AT} it draws one long breath, once in its life, and throws
 * {@link #STAND_BLOWS} blows with hardly a rest between them. Then it has nothing left, and goes down. It never limps home.
 * <p>
 * 反撲, from {@link #RISE_FROM}: brought down by a hunter, it does not get up quietly ({@link FrenzyRise}).
 */
public final class FrenzyMoves {
	public static final int CHASE_FROM = 3;
	public static final int CHASE_EVERY = 3;
	/** Between a blow and the one that chases it: as long as its eyes burn first. */
	public static final int CHASE_AFTER = 14;
	/** How much longer it rests after a chase that landed on nobody. */
	public static final int WINDED = 30;
	public static final int SCARS_FROM = 5;
	public static final int STAND_FROM = 7;
	public static final float STAND_AT = 0.25F;
	/** The breath before its last stand, how many blows it throws, and the rest between them. */
	public static final int BREATH = 40;
	public static final int STAND_BLOWS = 3;
	public static final int STAND_REST = 4;
	public static final int RISE_FROM = 9;
	private static final DustParticleOptions FLARE = new DustParticleOptions(0xFF2A1A, 2.2F);

	private final GreatBeast beast;
	private final FrenzyScars scars;
	private final FrenzyRise rise;
	/** The move it was in as this tick began: what is ending, when one ends. */
	private int ending;
	private int blows;
	private boolean chasing;
	private boolean landed;
	/** Whether the last blow opened the ground: the next one does not. */
	private boolean scarred;
	/** Its last stand: whether it has begun, the breath left before it, and the blows left in it. */
	private boolean stood;
	private int breath;
	private int left;
	/** Whether it is down because its last stand took all it had: it gets up from that like anything else. */
	private boolean emptied;

	public FrenzyMoves(final GreatBeast beast) {
		this.beast = beast;
		this.scars = new FrenzyScars(beast);
		this.rise = new FrenzyRise(beast);
	}

	public FrenzyScars scars() {
		return this.scars;
	}

	/** One tick of its fight, which is its kind's own ({@code fight}). */
	public void tick(final ServerLevel level, final @Nullable LivingEntity target, final Runnable fight) {
		this.ending = this.beast.move();
		if (this.rise.tick(level, this.ending) || this.breathes(level, target)) {
			this.scars.tick(level);
			return;
		}
		if (this.chasing && this.ending == 0 && this.beast.tickCount % 2 == 0) {
			Vec3 eyes = this.eyes();
			level.sendParticles(FLARE, eyes.x, eyes.y, eyes.z, 4, 0.25, 0.15, 0.25, 0.0);
		}
		if (this.chasing && target == null) {
			this.chasing = false;
		}
		fight.run();
		if (target != null && Frenzy.of(this.beast) >= SCARS_FROM) {
			int begun = this.beast.move();
			if (begun != this.ending && this.ending == 0 && BeastTrips.blow(this.beast, begun)) {
				this.scarred = !this.scarred && this.scars.open(level, target.position());
			}
		}
		this.scars.tick(level);
	}

	/** Whether it is drawing the breath before its last stand, and does nothing else. */
	private boolean breathes(final ServerLevel level, final @Nullable LivingEntity target) {
		if (!this.stood && this.ending == 0 && target != null && Frenzy.of(this.beast) >= STAND_FROM && this.beast.getHealth() < this.beast.getMaxHealth() * STAND_AT) {
			this.stood = true;
			this.chasing = false;
			this.breath = BREATH;
			this.beast.playSound(SoundEvents.WARDEN_SNIFF, 4.0F, 0.6F);
		}
		if (this.breath <= 0) {
			return false;
		}
		if (this.ending != 0) {
			// brought down in the middle of it: it is thrown away
			this.breath = 0;
			return false;
		}
		this.beast.getNavigation().stop();
		if (target != null) {
			this.beast.face(target, 6.0F);
		}
		// drawn in from all round it, tighter as it fills
		double wide = this.beast.getBbWidth() * (0.6 + 1.6 * this.breath / BREATH);
		for (int i = 0; i < 5; i++) {
			double round = this.beast.getRandom().nextDouble() * Mth.TWO_PI;
			level.sendParticles(FLARE, this.beast.getX() + Math.cos(round) * wide, this.beast.getRandomY(), this.beast.getZ() + Math.sin(round) * wide, 1, 0.0, 0.0, 0.0, 0.0);
		}
		if (--this.breath == 0) {
			this.left = STAND_BLOWS;
			this.beast.gap = 1;
			this.beast.playSound(SoundEvents.RAVAGER_ROAR, 5.0F, 0.6F);
		}
		return true;
	}

	/** After one of the blows of its last stand: hardly a rest, until the last of them, and then it is down. */
	private int stand() {
		if (--this.left > 0) {
			return STAND_REST;
		}
		if (this.beast.level() instanceof ServerLevel level) {
			BeastTrips.trip(this.beast, level);
			this.emptied = true;
		}
		return STAND_REST;
	}

	/** Whether a blow of its own landed, kept until the move is over; the same answer handed back. */
	public boolean landing(final boolean hit) {
		this.landed |= hit;
		return hit;
	}

	/** The rest it takes after the move now ending, from the one it would have taken. */
	public int rest(final int plain) {
		return this.after(this.beast.ailments().wind().rest(this.ending, WritTwist.rest(this.beast, plain)));
	}

	private int after(final int plain) {
		boolean hit = this.landed;
		this.landed = false;
		if (BeastTrips.down(this.beast, this.ending) && Frenzy.of(this.beast) >= RISE_FROM) {
			if (!this.emptied) {
				this.rise.begin();
			}
			this.emptied = false;
		}
		if (this.left > 0 && this.ending != 0) {
			return BeastTrips.blow(this.beast, this.ending) ? this.stand() : this.spent(plain);
		}
		if (Frenzy.of(this.beast) < CHASE_FROM || !BeastTrips.blow(this.beast, this.ending)) {
			return plain;
		}
		if (this.chasing) {
			this.chasing = false;
			this.blows = 0;
			return hit ? plain : this.winded(plain);
		}
		if (this.beast.ailments().wind().tired() || ++this.blows < CHASE_EVERY) {
			return plain;
		}
		this.chasing = true;
		this.beast.playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 1.5F);
		return CHASE_AFTER;
	}

	/** Brought down in the middle of its last stand, it does not take it up again. */
	private int spent(final int plain) {
		this.left = 0;
		return plain;
	}

	private int winded(final int plain) {
		if (this.beast.level() instanceof ServerLevel level) {
			Vec3 mouth = this.eyes();
			level.sendParticles(ParticleTypes.CLOUD, mouth.x, mouth.y - 0.4, mouth.z, 14, 0.3, 0.2, 0.3, 0.03);
			this.beast.playSound(SoundEvents.RAVAGER_STUNNED, 2.0F, 0.8F);
		}
		return plain + WINDED;
	}

	private Vec3 eyes() {
		return this.beast.ahead(this.beast.length() * 0.45, this.beast.getBbHeight() / this.beast.size() * 0.8);
	}
}
