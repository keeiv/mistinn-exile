package life.shizune.mistinn.thorn;

import static life.shizune.mistinn.registry.DragonSounds.CLAW_LAND;
import static life.shizune.mistinn.registry.DragonSounds.CLAW_SWIPE;
import static life.shizune.mistinn.registry.DragonSounds.STEP_HEAVY;
import static life.shizune.mistinn.registry.DragonSounds.TAIL_LAND;
import static life.shizune.mistinn.registry.DragonSounds.TAIL_SWING;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Leg;
import life.shizune.mistinn.registry.DragonSounds;
import life.shizune.mistinn.registry.ThornSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What is heard of the thorncrown's body and what the ground does under it, made where it is heard, off the very body that is seen. */
final class ThornNoise {
	/** Something heard at this moment of a move, from this bone; how hard it shakes the ground, how much of it is thrown up, how wide; and how loud and how high it is. */
	private record Cue(float at, @Nullable SoundEvent sound, String from, float shakes, int dust, float wide, float loud, float pitch) {
		Cue other() {
			return new Cue(this.at, this.sound, ThornStrikes.across(this.from), this.shakes, this.dust, this.wide, this.loud, this.pitch);
		}

		/** The same, only so loud and so high. */
		Cue told(final double loud, final double pitch) {
			return new Cue(this.at, this.sound, this.from, this.shakes, this.dust, this.wide, (float) loud, (float) pitch);
		}
	}

	/** What the white dragon's feet sound like, on something a third lighter: a little higher. */
	private static final float LIGHTER = 1.08F;
	private static final Map<ThornMove, List<Cue>> CUES = new EnumMap<>(ThornMove.class);
	/** What of it is wet, from the end that dries first. */
	private static final List<String> WET = List.of("head", "neck3", "chest", "pelvis", "tail3", "tail7", "club");

	static {
		cues(ThornMove.SNAP, cue(0.05, ThornSounds.STRAIN, "head"), cue(0.72, ThornSounds.BITE, "jaw"));
		cues(ThornMove.SLAM_LEFT, cue(0.15, ThornSounds.STRAIN, "head"), cue(1.08, CLAW_SWIPE, "hoof1_l"), hits(1.26, STEP_HEAVY, "hoof1_l", 0.7, 50, 1.8),
			hits(2.95, CLAW_LAND, "hoof1_l", 0.15, 26, 1.2));
		cues(ThornMove.SLAMS, cue(0.20, ThornSounds.SNARL, "head"), cue(1.58, CLAW_SWIPE, "chest"), hits(1.79, STEP_HEAVY, "hoof1_l", 1.0, 90, 2.8), hits(1.81, CLAW_LAND, "hoof1_r", 0.0, 40, 2.0),
			hits(3.10, CLAW_LAND, "hoof1_l", 0.15, 26, 1.2));
		cues(ThornMove.RAKE_LEFT, cue(0.10, ThornSounds.STRAIN, "head"), cue(0.68, CLAW_SWIPE, "hoof1_l"), hits(1.40, CLAW_LAND, "hoof1_l", 0.3, 26, 1.2));
		cues(ThornMove.GORE, cue(0.10, ThornSounds.BRISTLES, "bough2_l"), cue(1.30, ThornSounds.SPLINTERS, "head"), cue(1.60, ThornSounds.SNARL, "head"));
		cues(ThornMove.CHARGE, cue(0.10, ThornSounds.SNARL, "head"), hits(0.98, STEP_HEAVY, "hoof2_l", 0.4, 40, 1.6));
		cues(ThornMove.POUNCE, cue(0.20, ThornSounds.GROWL, "head"), hits(0.94, STEP_HEAVY, "hoof2_l", 0.4, 40, 1.8), cue(1.10, ThornSounds.SNARL, "head"),
			hits(1.77, STEP_HEAVY, "chest", 1.0, 100, 3.4));
		cues(ThornMove.TAIL_ROUND_LEFT, cue(0.95, TAIL_SWING, "tail9"));
		cues(ThornMove.TAIL_DOWN, cue(0.90, TAIL_SWING, "tail9"), hits(1.41, TAIL_LAND, "club", 0.7, 60, 2.0));
		cues(ThornMove.FUNERAL, cue(0.0, ThornSounds.HARDENS, "chest"), cue(0.55, ThornSounds.ROAR, "head"), hits(0.80, null, "head", 0.7, 0, 0.0), hits(2.92, STEP_HEAVY, "pelvis", 0.8, 80, 3.0),
			cue(4.20, CLAW_SWIPE, "chest"), hits(4.85, STEP_HEAVY, "chest", 1.0, 190, 6.0), cue(4.87, ThornSounds.SHATTERS, "chest"), cue(5.70, ThornSounds.BREATH_OUT, "head"),
			cue(6.80, ThornSounds.BREATH_IN, "head"));
		cues(ThornMove.SIDESTEP_LEFT, cue(0.05, ThornSounds.BREATH_OUT, "head"));
		cues(ThornMove.BACKSTEP, cue(0.05, ThornSounds.STRAIN, "head"), hits(0.82, STEP_HEAVY, "hoof2_l", 0.4, 34, 1.8));
		cues(ThornMove.SOAR, cue(0.10, ThornSounds.GROWL, "head"), hits(0.95, STEP_HEAVY, "pelvis", 0.7, 80, 3.0), cue(1.20, ThornSounds.SNARL, "head"), cue(1.80, ThornSounds.BRISTLES, "chest"));
		cues(ThornMove.STOOP, cue(0.10, CLAW_SWIPE, "chest"), hits(0.87, STEP_HEAVY, "chest", 1.0, 130, 4.4));
		cues(ThornMove.LUNGE, cue(0.50, ThornSounds.SNARL, "head"), cue(0.82, ThornSounds.BITE, "jaw"));
		cues(ThornMove.SEIZE_LEFT, cue(0.20, ThornSounds.GROWL, "head"), cue(0.80, ThornSounds.BITE, "jaw"), cue(1.70, ThornSounds.STRAIN, "head"), cue(2.05, CLAW_SWIPE, "head"));
		cues(ThornMove.PIN, cue(0.10, ThornSounds.SNARL, "head"), hits(0.86, CLAW_LAND, "hoof1_l", 0.4, 34, 1.4), hits(1.62, STEP_HEAVY, "hoof1_r", 0.6, 40, 1.6),
			hits(2.30, STEP_HEAVY, "hoof1_r", 0.6, 40, 1.6),
			cue(2.70, ThornSounds.STRAIN, "head"), hits(3.04, STEP_HEAVY, "hoof1_r", 0.9, 70, 2.2));
		cues(ThornMove.ROAR, cue(0.35, ThornSounds.BREATH_IN, "head"), cue(1.10, ThornSounds.ROAR, "head"), hits(1.3, null, "head", 0.7, 0, 0.0), hits(1.9, null, "head", 0.6, 0, 0.0),
			hits(2.6, null, "head", 0.6, 0, 0.0));
		cues(ThornMove.BRISTLES, cue(0.05, ThornSounds.STRAIN, "head"), cue(0.73, ThornSounds.BRISTLES, "chest"));
		cues(ThornMove.RECALL, cue(0.30, ThornSounds.BRISTLES, "chest"), cue(1.20, ThornSounds.GROWL, "head"));
		cues(ThornMove.PLANT, cue(1.72, ThornSounds.SPLINTERS, "bough1_l"), hits(2.84, ThornSounds.PLANTED, "hoof1_l", 0.3, 30, 1.0), cue(3.40, ThornSounds.BREATH_OUT, "head"));
		cues(ThornMove.RISE_UP, cue(1.70, ThornSounds.BREATH_IN, "head"), cue(2.90, ThornSounds.BRISTLES, "chest"), cue(3.50, ThornSounds.GROWL, "head"));
		cues(ThornMove.YAWN, cue(0.90, ThornSounds.BREATH_IN, "head"), cue(2.60, ThornSounds.BREATH_OUT, "head"));
		cues(ThornMove.FLINCH_LEFT, cue(0.0, ThornSounds.HURT, "head"));
		cues(ThornMove.STAGGER, cue(0.0, ThornSounds.HURT, "head"), hits(0.75, STEP_HEAVY, "hoof1_l", 0.4, 34, 1.6));
		cues(ThornMove.CROWN_LEFT, cue(0.0, ThornSounds.SHATTERS, "bough2_l"), cue(0.05, ThornSounds.HURT, "head"), hits(0.90, STEP_HEAVY, "hoof1_r", 0.4, 34, 1.6));
		cues(ThornMove.TAIL_LOST, cue(0.0, ThornSounds.SHATTERS, "club"), cue(0.05, ThornSounds.HURT, "head"), hits(1.00, STEP_HEAVY, "hoof1_l", 0.4, 34, 1.6));
		cues(ThornMove.FALL_LEFT, cue(0.0, ThornSounds.HURT, "head"), hits(1.08, ThornSounds.FALL, "chest", 1.0, 120, 4.4));
		cues(ThornMove.UP_LEFT, cue(0.40, ThornSounds.STRAIN, "head"), hits(1.40, CLAW_LAND, "hoof1_l", 0.25, 26, 1.4));
		cues(ThornMove.DIES, cue(0.0, ThornSounds.HURT, "head"), cue(2.10, ThornSounds.ROAR, "head"), hits(3.40, STEP_HEAVY, "hoof1_l", 0.4, 40, 1.8), cue(4.80, ThornSounds.BREATH_OUT, "head"),
			hits(7.18, ThornSounds.FALL, "chest", 1.0, 160, 5.0), cue(8.60, ThornSounds.BREATH_OUT, "head"), cue(11.10, ThornSounds.BREATH_OUT, "head"), cue(12.30, ThornSounds.BRISTLES, "bough2_l"));
		cues(ThornMove.WITHDRAW, cue(0.95, ThornSounds.GROWL, "head"), hits(2.36, STEP_HEAVY, "pelvis", 0.7, 80, 3.0));
		manners();
	}

	/** What is heard of it at its ease. */
	private static void manners() {
		cues(ThornMove.SETTLES, sniff(0.72), sniff(1.45), sniff(1.98), sniff(2.85), sniff(3.55), sniff(4.3),
			hits(6.72, STEP_HEAVY, "pelvis", 0.35, 50, 2.8).told(0.8, 0.9), cue(7.1, ThornSounds.BREATH_OUT, "head"));
		cues(ThornMove.CHIN, cue(0.4, ThornSounds.BREATH_IN, "head").told(0.9, 0.85), cue(1.35, ThornSounds.BREATH_OUT, "head").told(1.0, 0.7), hits(2.12, null, "head", 0.06, 10, 0.9),
			hits(6.92, TAIL_LAND, "club", 0.08, 12, 0.9).told(0.35, 1.1));
		cues(ThornMove.SCRATCH_LEFT, cue(0.5, ThornSounds.STRAIN, "head").told(0.5, 1.1), cue(1.3, ThornSounds.BRISTLES, "hoof2_l").told(0.6, 1.3),
			cue(2.2, ThornSounds.BRISTLES, "hoof2_l").told(0.6, 1.35),
			cue(3.1, ThornSounds.BRISTLES, "hoof2_l").told(0.6, 1.3), cue(3.9, ThornSounds.SPLINTERS, "chest").told(0.4, 1.3), cue(4.8, ThornSounds.BREATH_OUT, "head").told(0.8, 1.2),
			hits(5.7, STEP_HEAVY, "pelvis", 0.25, 36, 2.4).told(0.6, 0.95));
		cues(ThornMove.WAG, Stream.concat(DoubleStream.of(ThornManners.THUMPS).mapToObj(at -> hits(at, TAIL_LAND, "club", 0.14, 16, 1.1).told(0.55, 1.1)),
			DoubleStream.of(0.5, 0.9, 1.3, 1.7, 2.1, 2.5, 2.9).mapToObj(at -> cue(at, ThornSounds.BREATH_OUT, "head").told(0.3, 1.6))).sorted(Comparator.comparing(Cue::at)).toArray(Cue[]::new));
		cues(ThornMove.TILT, cue(0.5, ThornSounds.GROWL, "head").told(0.35, 1.7), cue(2.1, ThornSounds.GROWL, "head").told(0.35, 1.9));
		cues(ThornMove.STRETCH, cue(1.0, ThornSounds.BREATH_IN, "head"), cue(1.7, ThornSounds.STRAIN, "head").told(0.6, 1.25), cue(2.5, ThornSounds.BREATH_OUT, "head"),
			hits(3.52, CLAW_LAND, "hoof1_l", 0.12, 14, 0.9).told(0.6, 1.0), hits(3.72, CLAW_LAND, "hoof1_r", 0.12, 14, 0.9).told(0.6, 1.0));
		cues(ThornMove.DRIES, cue(0.72, ThornSounds.BRISTLES, "head"), cue(1.2, ThornSounds.BRISTLES, "chest").told(0.9, 0.9), cue(1.8, ThornSounds.BRISTLES, "pelvis").told(0.8, 0.85),
			cue(2.98, ThornSounds.BREATH_OUT, "head").told(1.0, 1.3));
		cues(ThornMove.DIGS, Stream.concat(Stream.of(sniff(0.45), sniff(0.8)), IntStream.range(0, ThornManners.RAKES.length)
			.mapToObj(i -> hits(ThornManners.RAKES[i] + 0.06, CLAW_LAND, i % 2 == 0 ? "hoof1_l" : "hoof1_r", 0.12, 40, 1.5).told(0.8, 0.9))).toArray(Cue[]::new));
	}

	private static Cue sniff(final double at) {
		return cue(at, ThornSounds.BREATH_IN, "head").told(0.55, 1.6);
	}

	private final Thorncrown crown;
	private int seen = -1;
	private int next;
	private boolean filling;

	ThornNoise(final Thorncrown crown) {
		this.crown = crown;
	}

	private static Cue cue(final double at, final SoundEvent sound, final String from) {
		return new Cue((float) at, sound, from, 0.0F, 0, 0.0F, 1.0F, 1.0F);
	}

	private static Cue hits(final double at, final @Nullable SoundEvent sound, final String from, final double shakes, final int dust, final double wide) {
		return new Cue((float) at, sound, from, (float) shakes, dust, (float) wide, 1.0F, 1.0F);
	}

	private static void cues(final ThornMove move, final Cue... cues) {
		CUES.put(move, List.of(cues));
		if (move.other() != move) {
			CUES.put(move.other(), Stream.of(cues).map(Cue::other).toList());
		}
	}

	/** One step of the body has gone by, where it is seen. */
	void step(final Body now) {
		ThornMove move = this.crown.doing();
		List<Cue> cues = CUES.getOrDefault(move, List.of());
		if (this.crown.times() != this.seen) {
			this.seen = this.crown.times();
			this.next = 0;
			// come upon in the middle of a move, what was heard before is not heard now
			while (this.next < cues.size() && cues.get(this.next).at < now.playing.moment() - 0.3F) {
				this.next++;
			}
		}
		while (this.next < cues.size() && now.playing.moment() >= cues.get(this.next).at) {
			this.heard(cues.get(this.next++));
		}
		if (move == ThornMove.DRIES && now.playing.moment() > ThornManners.SHAKES && now.playing.moment() < ThornManners.SHAKEN) {
			this.sprays(now.playing.moment());
		}
		this.feet(now, move);
		boolean fills = now.full() > 0.5F;
		if (fills != this.filling) {
			this.filling = fills;
			if (move.idle() && this.crown.isAlive()) {
				this.say(this.crown.where("head"), fills ? ThornSounds.BREATH_IN : ThornSounds.BREATH_OUT, 1.0F, 1.0F);
			}
		}
	}

	private void heard(final Cue cue) {
		Vec3 at = this.crown.where(cue.from);
		if (cue.sound != null) {
			this.say(at, cue.sound, cue.loud, cue.pitch);
		}
		if (cue.shakes > 0.0F) {
			this.crown.shaken(cue.shakes);
		}
		if (cue.dust > 0) {
			this.crown.scuff(at.x, this.crown.getY() - this.crown.high(), at.z, cue.dust, cue.wide * this.crown.getScale(), 0.22);
		}
	}

	/** The water goes off it to both sides, first off its head and last off its tail. */
	private void sprays(final float moment) {
		float along = (moment - ThornManners.SHAKES) / (ThornManners.SHAKEN - ThornManners.SHAKES) * (WET.size() - 1);
		RandomSource random = this.crown.getRandom();
		for (int i = 0; i < 26; i++) {
			int part = Math.clamp(Math.round(along + (random.nextFloat() - 0.5F) * 2.4F), 0, WET.size() - 1);
			Vec3 at = this.crown.where(WET.get(part));
			Vec3 out = Vec3.directionFromRotation(0.0F, this.crown.getYRot() + (random.nextBoolean() ? 90.0F : -90.0F) + (random.nextFloat() - 0.5F) * 70.0F);
			double wide = 0.9 + random.nextDouble() * 2.2;
			this.crown.level().addParticle(i % 3 == 0 ? ParticleTypes.FALLING_WATER : ParticleTypes.SPLASH, at.x + out.x * wide, at.y + random.nextDouble() * 2.0, at.z + out.z * wide,
				out.x * 0.5, 0.35, out.z * 0.5);
		}
	}

	private void feet(final Body now, final ThornMove move) {
		float scale = this.crown.getScale();
		for (Leg leg : now.gait.legs) {
			if (leg.struck <= 0.0F || now.airborne) {
				continue;
			}
			Vec3 at = new Vec3(leg.x * scale, leg.y * scale, leg.z * scale);
			boolean runs = Math.abs(now.speed()) > 5.0F;
			// a paw that strikes has its own sound
			if (!CUES.containsKey(move) || leg.struck < 1.1F) {
				this.say(at, leg.struck > 1.6F ? STEP_HEAVY : runs ? DragonSounds.STEP_RUN : DragonSounds.STEP, Math.min(1.0F, 0.45F + 0.4F * leg.struck), LIGHTER);
			}
			this.crown.shaken(Math.min(0.45F, 0.08F + leg.struck * (runs ? 0.2F : 0.1F)));
			this.crown.scuff(at.x, at.y, at.z, 6 + (int) (leg.struck * 9.0F), 0.9 * scale, 0.08 + 0.06 * leg.struck);
		}
	}

	private void say(final Vec3 at, final SoundEvent sound, final float volume, final float pitch) {
		if (!this.crown.isSilent()) {
			this.crown.level().playLocalSound(at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch, true);
		}
	}
}
