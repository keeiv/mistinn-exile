package life.shizune.mistinn.rouge;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Leg;
import life.shizune.mistinn.registry.DawnSounds;
import life.shizune.mistinn.registry.RougeSounds;
import life.shizune.mistinn.wits.Strike;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What is heard of the rougeveil's body and what the ground does under it, made where it is heard, off the very body that is seen. */
final class RougeNoise {
	/** Something heard at this moment of a move, from this bone; how hard it shakes the ground and how much of it is thrown up; and how high it is. */
	private record Cue(float at, @Nullable SoundEvent sound, String from, float shakes, int dust, float pitch) {
		Cue other() {
			return new Cue(this.at, this.sound, Strike.across(this.from), this.shakes, this.dust, this.pitch);
		}
	}

	private static final DustParticleOptions LIGHT = new DustParticleOptions(0xFFD27A, 1.6F);
	private static final Map<RougeMove, List<Cue>> CUES = new EnumMap<>(RougeMove.class);

	static {
		cues(RougeMove.BITE, cue(0.05, RougeSounds.SNORTS, "head"), cue(0.76, DawnSounds.BITE, "jaw", 1.3));
		cues(RougeMove.CLAW_LEFT, cue(0.05, RougeSounds.SHIVERS, "arm_l"), cue(0.68, RougeSounds.SWEEPS, "hoof1_l", 1.35), hits(1.22, RougeSounds.STEP, "hoof1_l", 0.2, 16));
		cues(RougeMove.TWICE_LEFT, cue(0.05, RougeSounds.SHIVERS, "arm_l"), cue(0.70, RougeSounds.SWEEPS, "hoof1_l", 1.35), cue(1.20, RougeSounds.SNORTS, "head"),
			cue(1.62, RougeSounds.SWEEPS, "hoof1_r", 1.2), hits(2.02, RougeSounds.STEP, "hoof1_r", 0.3, 24));
		cues(RougeMove.LUNGE, cue(0.10, RougeSounds.PURR, "head"), cue(1.05, RougeSounds.YIPS, "head"), hits(1.15, RougeSounds.SWEEPS, "chest", 0.3, 60), hits(1.6, null, "chest", 0.2, 50));
		cues(RougeMove.COIL_LEFT, cue(0.10, RougeSounds.PURR, "head"), cue(1.10, RougeSounds.SWEEPS, "chest"), cue(1.75, RougeSounds.NINE, "tail6"), hits(2.2, null, "tail6", 0.2, 40));
		cues(RougeMove.SWEEP_LEFT, cue(0.10, RougeSounds.SHIVERS, "tail6"), cue(0.90, RougeSounds.NINE, "tail6"), cue(1.20, RougeSounds.SWEEPS, "tail8", 0.85));
		cues(RougeMove.LASH, cue(0.10, RougeSounds.SHIVERS, "tail6"), cue(1.18, RougeSounds.SWEEPS, "tail8", 0.8), hits(1.44, DawnSounds.FALL, "tail8", 0.6, 60, 1.25));
		cues(RougeMove.POUNCE, cue(0.10, RougeSounds.PURR, "head"), hits(0.98, RougeSounds.STEP, "hoof2_l", 0.3, 30), cue(1.0, RougeSounds.YIPS, "head"),
			hits(1.72, DawnSounds.FALL, "chest", 0.7, 80, 1.25));
		cues(RougeMove.SPRING_BACK, cue(0.05, RougeSounds.SNORTS, "head"), cue(0.30, RougeSounds.SWEEPS, "chest", 1.2), hits(0.80, RougeSounds.STEP, "hoof2_l", 0.3, 30));
		cues(RougeMove.SLIP_LEFT, cue(0.05, RougeSounds.SWEEPS, "chest", 1.3), hits(0.66, RougeSounds.STEP, "hoof1_l", 0.2, 26));
		cues(RougeMove.SCATTER, cue(0.20, RougeSounds.GATHERS, "chest"), cue(1.10, RougeSounds.PETALS, "chest"));
		cues(RougeMove.VEIL, cue(0.05, RougeSounds.FOLDS, "chest"), cue(0.66, RougeSounds.PETALS, "chest"), cue(1.66, RougeSounds.OPENS, "chest", 1.2), cue(1.95, RougeSounds.YIPS, "head"));
		cues(RougeMove.SONG, cue(0.20, RougeSounds.BREATH_IN, "head"), cue(0.55, RougeSounds.SONG, "head"));
		cues(RougeMove.OPEN, cue(0.10, RougeSounds.GATHERS, "chest"), hits(1.58, RougeSounds.OPENS, "chest", 0.7, 70), cue(1.62, RougeSounds.ROAR, "head", 1.1));
		cues(RougeMove.NINE, cue(0.10, RougeSounds.GATHERS, "chest"), cue(0.90, RougeSounds.NINE, "tail6"), cue(2.5, RougeSounds.NINE, "tail6", 1.1), cue(4.0, RougeSounds.NINE, "tail6", 1.2));
		cues(RougeMove.SPENT, cue(0.05, RougeSounds.FOLDS, "chest"), cue(0.9, RougeSounds.BREATH_OUT, "head"), cue(2.2, RougeSounds.BREATH_OUT, "head"), cue(3.6, RougeSounds.BREATH_OUT, "head"),
			cue(5.5, RougeSounds.SNORTS, "head"));
		cues(RougeMove.ROAR, cue(0.40, RougeSounds.BREATH_IN, "head"), cue(1.10, RougeSounds.ROAR, "head"), cue(1.15, RougeSounds.OPENS, "chest", 1.15), hits(1.5, null, "head", 0.5, 0));
		cues(RougeMove.SHAM, cue(0.05, RougeSounds.PURR, "head"), cue(0.45, RougeSounds.OPENS, "chest", 1.25), cue(0.55, RougeSounds.YIPS, "head", 0.9));
		cues(RougeMove.BALK, cue(0.0, RougeSounds.SHIVERS, "head", 1.3));
		cues(RougeMove.LEAVE, cue(1.6, RougeSounds.CALL, "head"), cue(2.5, RougeSounds.PETALS, "chest"));
		suffers();
	}

	private static void suffers() {
		cues(RougeMove.FLINCH_LEFT, cue(0.0, RougeSounds.HURT, "head"));
		cues(RougeMove.STAGGER, cue(0.0, RougeSounds.HURT, "head"), hits(0.75, RougeSounds.STEP, "hoof1_l", 0.3, 26));
		cues(RougeMove.SEEN, cue(0.0, RougeSounds.HURT, "head", 1.15), cue(0.2, RougeSounds.FOLDS, "chest"), hits(0.9, RougeSounds.STEP, "hoof1_l", 0.4, 40), cue(2.0, RougeSounds.BREATH_OUT, "head"),
			cue(3.6, RougeSounds.SNORTS, "head"));
		cues(RougeMove.CREST_LOST, cue(0.02, RougeSounds.HURT, "head", 1.1), cue(1.9, RougeSounds.PURR, "head"));
		cues(RougeMove.TAIL_LOST, cue(0.02, RougeSounds.HURT, "head", 1.1), cue(2.0, RougeSounds.PURR, "head"));
		cues(RougeMove.FALL_LEFT, cue(0.0, RougeSounds.HURT, "head"), hits(1.08, DawnSounds.FALL, "chest", 0.8, 90, 1.2), cue(1.15, RougeSounds.FOLDS, "chest"));
		cues(RougeMove.UP_LEFT, cue(0.40, RougeSounds.SNORTS, "head"), hits(1.40, RougeSounds.STEP, "hoof1_l", 0.2, 20), cue(1.9, RougeSounds.SHIVERS, "chest"));
		cues(RougeMove.DIES, cue(0.0, RougeSounds.HURT, "head"), cue(2.3, RougeSounds.FAILS, "head"), cue(5.6, RougeSounds.BREATH_OUT, "head"), hits(7.9, DawnSounds.FALL, "chest", 0.3, 40, 1.3),
			cue(8.1, RougeSounds.FOLDS, "chest"), cue(10.6, RougeSounds.LAST, "head"));
		cues(RougeMove.PREENS, cue(1.2, RougeSounds.SHIVERS, "chest"), cue(2.6, RougeSounds.PURR, "head"), cue(4.0, RougeSounds.SHIVERS, "chest"));
		cues(RougeMove.LISTENS, cue(1.2, RougeSounds.SNORTS, "head"));
		cues(RougeMove.LIES_DOWN, hits(2.5, RougeSounds.STEP, "pelvis", 0.1, 30), cue(3.0, RougeSounds.BREATH_OUT, "head"));
		cues(RougeMove.GETS_UP, cue(1.5, RougeSounds.YIPS, "head", 0.9), cue(3.0, RougeSounds.SHIVERS, "chest"));
	}

	private final Rougeveil rouge;
	private int seen = -1;
	private int next;
	private boolean filling;

	RougeNoise(final Rougeveil rouge) {
		this.rouge = rouge;
	}

	private static Cue cue(final double at, final SoundEvent sound, final String from) {
		return cue(at, sound, from, 1.0);
	}

	private static Cue cue(final double at, final SoundEvent sound, final String from, final double pitch) {
		return new Cue((float) at, sound, from, 0.0F, 0, (float) pitch);
	}

	private static Cue hits(final double at, final @Nullable SoundEvent sound, final String from, final double shakes, final int dust) {
		return hits(at, sound, from, shakes, dust, 1.0);
	}

	private static Cue hits(final double at, final @Nullable SoundEvent sound, final String from, final double shakes, final int dust, final double pitch) {
		return new Cue((float) at, sound, from, (float) shakes, dust, (float) pitch);
	}

	private static void cues(final RougeMove move, final Cue... cues) {
		CUES.put(move, List.of(cues));
		if (move.other() != move) {
			CUES.put(move.other(), Stream.of(cues).map(Cue::other).toList());
		}
	}

	/** One step of the body has gone by, where it is seen. */
	void step(final Body now) {
		RougeMove move = this.rouge.doing();
		List<Cue> cues = CUES.getOrDefault(move, List.of());
		if (this.rouge.times() != this.seen) {
			this.seen = this.rouge.times();
			this.next = 0;
			// come upon in the middle of a move, what was heard before is not heard now
			while (this.next < cues.size() && cues.get(this.next).at < now.playing.moment() - 0.3F) {
				this.next++;
			}
		}
		while (this.next < cues.size() && now.playing.moment() >= cues.get(this.next).at) {
			this.heard(cues.get(this.next++));
		}
		if (this.rouge.veiled()) {
			return;
		}
		if (this.rouge.means() && this.rouge.isAlive()) {
			this.shines();
		}
		this.feet(now);
		boolean fills = now.full() > 0.5F;
		if (fills != this.filling) {
			this.filling = fills;
			if (move.idle() && this.rouge.isAlive()) {
				this.say(this.rouge.where("head"), fills ? RougeSounds.BREATH_IN : RougeSounds.BREATH_OUT, 1.0F);
			}
		}
	}

	/** Grains of light come off its flower for as long as that is lit. */
	private void shines() {
		net.minecraft.util.RandomSource random = this.rouge.getRandom();
		String petal = "petal" + (1 + random.nextInt(5)) + "_end_" + (random.nextBoolean() ? "l" : "r");
		Vec3 at = this.rouge.where(petal);
		this.rouge.level().addParticle(LIGHT, at.x + (random.nextDouble() - 0.5) * 0.7, at.y + (random.nextDouble() - 0.5) * 0.7, at.z + (random.nextDouble() - 0.5) * 0.7, 0.0, 0.02, 0.0);
	}

	private void heard(final Cue cue) {
		Vec3 at = this.rouge.where(cue.from);
		if (cue.sound != null) {
			this.say(at, cue.sound, cue.pitch);
		}
		if (cue.shakes > 0.0F) {
			this.rouge.shaken(cue.shakes);
		}
		if (cue.dust > 0) {
			this.rouge.scuff(at.x, this.rouge.getY() - this.rouge.high(), at.z, cue.dust, 1.8 * this.rouge.getScale(), 0.18);
		}
	}

	private void feet(final Body now) {
		float scale = this.rouge.getScale();
		for (Leg leg : now.gait.legs) {
			if (leg.struck <= 0.0F || now.airborne) {
				continue;
			}
			Vec3 at = new Vec3(leg.x * scale, leg.y * scale, leg.z * scale);
			this.say(at, RougeSounds.STEP, 0.95F + 0.06F * leg.struck);
			this.rouge.shaken(Math.min(0.2F, 0.03F + leg.struck * 0.07F));
			this.rouge.scuff(at.x, at.y, at.z, 3 + (int) (leg.struck * 5.0F), 0.6 * scale, 0.06);
			if (this.rouge.level().getFluidState(BlockPos.containing(at.x, at.y - 0.2, at.z)).is(FluidTags.WATER)) {
				this.opens(at, 0.7 * scale);
			}
		}
	}

	/** Where it treads on water a ring of petals goes out from under its foot. */
	private void opens(final Vec3 at, final double wide) {
		for (int i = 0; i < 9; i++) {
			double turn = i * Math.PI * 2.0 / 9.0;
			this.rouge.level().addParticle(i % 3 == 0 ? RougeFlowers.PALE : RougeFlowers.RED, at.x + Math.cos(turn) * wide, at.y + 0.08, at.z + Math.sin(turn) * wide,
				Math.cos(turn) * 0.05, 0.0, Math.sin(turn) * 0.05);
		}
	}

	private void say(final Vec3 at, final SoundEvent sound, final float pitch) {
		if (!this.rouge.isSilent()) {
			this.rouge.level().playLocalSound(at.x, at.y, at.z, sound, SoundSource.HOSTILE, 1.0F, pitch, false);
		}
	}
}
