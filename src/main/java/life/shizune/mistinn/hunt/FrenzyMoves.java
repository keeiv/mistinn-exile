package life.shizune.mistinn.hunt;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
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
 */
public final class FrenzyMoves {
	public static final int CHASE_FROM = 3;
	public static final int CHASE_EVERY = 3;
	/** Between a blow and the one that chases it: as long as its eyes burn first. */
	public static final int CHASE_AFTER = 14;
	/** How much longer it rests after a chase that landed on nobody. */
	public static final int WINDED = 30;
	public static final int SCARS_FROM = 5;
	private static final DustParticleOptions FLARE = new DustParticleOptions(0xFF2A1A, 2.2F);

	private final GreatBeast beast;
	private final FrenzyScars scars;
	/** The move it was in as this tick began: what is ending, when one ends. */
	private int ending;
	private int blows;
	private boolean chasing;
	private boolean landed;
	/** Whether the last blow opened the ground: the next one does not. */
	private boolean scarred;

	public FrenzyMoves(final GreatBeast beast) {
		this.beast = beast;
		this.scars = new FrenzyScars(beast);
	}

	public FrenzyScars scars() {
		return this.scars;
	}

	/** One tick of its fight, which is its kind's own ({@code fight}). */
	public void tick(final ServerLevel level, final @Nullable LivingEntity target, final Runnable fight) {
		this.ending = this.beast.move();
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

	/** Whether a blow of its own landed, kept until the move is over; the same answer handed back. */
	public boolean landing(final boolean hit) {
		this.landed |= hit;
		return hit;
	}

	/** The rest it takes after the move now ending, from the one it would have taken. */
	public int rest(final int plain) {
		boolean hit = this.landed;
		this.landed = false;
		if (Frenzy.of(this.beast) < CHASE_FROM || !BeastTrips.blow(this.beast, this.ending)) {
			return plain;
		}
		if (this.chasing) {
			this.chasing = false;
			this.blows = 0;
			return hit ? plain : this.winded(plain);
		}
		if (++this.blows < CHASE_EVERY) {
			return plain;
		}
		this.chasing = true;
		this.beast.playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 1.5F);
		return CHASE_AFTER;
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
