package life.shizune.mistinn.dawn;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Leg;
import life.shizune.mistinn.registry.DawnSounds;
import life.shizune.mistinn.wits.Strike;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What is heard of the dawnmane's body and what the ground does under it, made where it is heard, off the very body that is seen. */
final class DawnNoise {
	/** Something heard at this moment of a move, from this bone; how hard it shakes the ground, how much of it is thrown up, how wide; and how loud and how high it is. */
	private record Cue(float at, @Nullable SoundEvent sound, String from, float shakes, int dust, float wide, float loud, float pitch) {
		Cue other() {
			return new Cue(this.at, this.sound, Strike.across(this.from), this.shakes, this.dust, this.wide, this.loud, this.pitch);
		}

		/** The same, only so loud and so high. */
		Cue told(final double loud, final double pitch) {
			return new Cue(this.at, this.sound, this.from, this.shakes, this.dust, this.wide, (float) loud, (float) pitch);
		}
	}

	private static final Map<DawnMove, List<Cue>> CUES = new EnumMap<>(DawnMove.class);

	static {
		cues(DawnMove.BITE, cue(0.05, DawnSounds.STRAIN, "head"), cue(0.72, DawnSounds.BITE, "jaw"));
		cues(DawnMove.TEAR_LEFT, cue(0.05, DawnSounds.STRAIN, "head"), cue(0.76, DawnSounds.BITE, "jaw"), cue(1.05, DawnSounds.BARK, "head"));
		cues(DawnMove.CLAW_LEFT, cue(0.05, DawnSounds.RATTLES, "arm_l"), cue(0.52, DawnSounds.SCRAPES, "hoof1_l"), hits(1.06, DawnSounds.STEP, "hoof1_l", 0.2, 22, 1.2));
		cues(DawnMove.CLAWS_LEFT, cue(0.05, DawnSounds.GROWL, "head"), cue(0.60, DawnSounds.SCRAPES, "hoof1_l"), cue(1.14, DawnSounds.SCRAPES, "hoof1_r"),
			cue(1.50, DawnSounds.STRAIN, "head"), cue(1.68, DawnSounds.SCRAPES, "hoof1_l"), hits(2.10, DawnSounds.STEP, "hoof1_l", 0.4, 34, 1.6));
		cues(DawnMove.SMASH, cue(0.15, DawnSounds.LIFTS, "chest"), cue(0.40, DawnSounds.GROWL, "head"), hits(1.42, DawnSounds.FALL, "hoof1_l", 0.9, 90, 3.0), cue(1.44, DawnSounds.RATTLES, "chest"),
			hits(2.90, DawnSounds.STEP, "hoof1_l", 0.15, 20, 1.2));
		cues(DawnMove.HOOK, cue(0.10, DawnSounds.STRAIN, "head"), cue(0.96, DawnSounds.SICKLE, "head"), cue(1.20, DawnSounds.SNORTS, "head"));
		cues(DawnMove.PASS_LEFT, cue(0.10, DawnSounds.GROWL, "head"), hits(0.62, DawnSounds.STEP, "hoof2_l", 0.3, 34, 1.6), cue(0.74, DawnSounds.SCRAPES, "hoof1_l"),
			hits(1.12, DawnSounds.STEP, "hoof1_l", 0.4, 40, 1.8), hits(1.50, DawnSounds.SCRAPES, "hoof2_l", 0.1, 50, 2.4));
		cues(DawnMove.POUNCE, cue(0.10, DawnSounds.GROWL, "head"), hits(0.80, DawnSounds.STEP, "hoof2_l", 0.4, 44, 2.0), cue(0.90, DawnSounds.BARK, "head"),
			hits(1.62, DawnSounds.FALL, "chest", 0.9, 100, 3.4), cue(1.66, DawnSounds.RATTLES, "chest"));
		cues(DawnMove.RUSH, cue(0.10, DawnSounds.BARK, "head"), hits(0.95, DawnSounds.STEP, "hoof2_l", 0.4, 40, 1.8), cue(1.0, DawnSounds.RATTLES, "chest"),
			hits(2.45, DawnSounds.SCRAPES, "hoof1_l", 0.4, 90, 3.0),
			cue(2.55, DawnSounds.SICKLE, "tail9"));
		cues(DawnMove.SICKLE_LEFT, cue(0.10, DawnSounds.RATTLES, "tail5"), cue(0.90, DawnSounds.SICKLE, "tail9"));
		cues(DawnMove.SICKLE_DOWN, cue(0.10, DawnSounds.RATTLES, "tail5"), cue(0.98, DawnSounds.SICKLE, "tail9"), hits(1.30, DawnSounds.FALL, "blade", 0.6, 60, 2.0));
		cues(DawnMove.FLARE, cue(0.10, DawnSounds.SCRAPES, "chest"), cue(0.40, DawnSounds.BREATH_IN, "head"), cue(1.12, DawnSounds.LIFTS, "chest"),
			hits(1.13, DawnSounds.IGNITES, "chest", 0.6, 70, 4.4).told(0.6, 1.2));
		cues(DawnMove.SPRING_BACK, cue(0.05, DawnSounds.SNORTS, "head"), hits(0.27, DawnSounds.STEP, "hoof1_l", 0.2, 30, 1.8), hits(0.80, DawnSounds.STEP, "hoof2_l", 0.4, 40, 2.0));
		cues(DawnMove.SLIP_LEFT, cue(0.05, DawnSounds.BREATH_OUT, "head"), hits(0.66, DawnSounds.STEP, "hoof1_l", 0.3, 34, 2.0));
		cues(DawnMove.RETURN, cue(0.10, DawnSounds.GROWL, "head"), hits(0.60, DawnSounds.STEP, "hoof1_l", 0.2, 26, 1.6), cue(DawnLight.GOES, DawnSounds.GOES, "chest"),
			hits(DawnLight.THERE, DawnSounds.STOPS, "hoof1_l", 0.7, 90, 3.0));
		cues(DawnMove.PACK, cue(0.20, DawnSounds.BREATH_IN, "head"), cue(0.90, DawnSounds.CALL, "head"));
		cues(DawnMove.IGNITE, cue(0.0, DawnSounds.OPENS, "chest"), cue(0.15, DawnSounds.SCRAPES, "chest").told(0.5, 0.9), hits(1.44, DawnSounds.CRY, "head", 0.9, 90, 5.0),
			cue(1.48, DawnSounds.LIFTS, "chest"));
		cues(DawnMove.DAYBREAK_RISE, cue(0.0, DawnSounds.GATHERS, "chest"), hits(1.28, DawnSounds.STEP, "pelvis", 0.9, 110, 4.0), cue(1.30, DawnSounds.GOES, "chest"),
			cue(1.50, DawnSounds.CRY, "head"));
		cues(DawnMove.DAYBREAK, hits(1.14, DawnSounds.DAYBREAK, "chest", 1.0, 220, 9.0), hits(1.16, DawnSounds.FALL, "chest", 1.0, 80, 4.0));
		cues(DawnMove.SPENT, cue(0.05, DawnSounds.GUTTERS, "chest"), cue(0.35, DawnSounds.RATTLES, "chest"), cue(0.8, DawnSounds.PANTS, "head"), cue(2.0, DawnSounds.PANTS, "head"),
			cue(3.2, DawnSounds.PANTS, "head"),
			cue(4.9, DawnSounds.SNORTS, "head"), cue(5.55, DawnSounds.RATTLES, "head"));
		cues(DawnMove.TREAD, cue(0.10, DawnSounds.GROWL, "head"), hits(0.55, DawnSounds.STEP, "pelvis", 0.6, 70, 3.0), cue(0.56, DawnSounds.KINDLES, "hoof2_l"),
			cue(1.0, DawnSounds.KINDLES, "hoof2_r").told(1.0, 1.12),
			cue(1.44, DawnSounds.KINDLES, "hoof2_l").told(1.0, 1.26), cue(1.60, DawnSounds.BITE, "jaw"));
		cues(DawnMove.PLUNGE, cue(0.20, DawnSounds.BARK, "head"), hits(0.84, DawnSounds.FALL, "chest", 1.0, 130, 4.4), cue(0.88, DawnSounds.RATTLES, "chest"));
		cues(DawnMove.HOWL, cue(0.60, DawnSounds.BREATH_IN, "head"), cue(1.85, DawnSounds.HOWL, "head"), cue(15.8, DawnSounds.BREATH_OUT, "head"));
		cues(DawnMove.ROAR, cue(0.30, DawnSounds.BREATH_IN, "head"), hits(0.64, DawnSounds.STEP, "hoof1_l", 0.3, 30, 1.4), cue(1.04, DawnSounds.ROAR, "head"), cue(1.10, DawnSounds.LIFTS, "chest"),
			hits(1.3, null, "head", 0.7, 0, 0.0), hits(1.9, null, "head", 0.6, 0, 0.0));
		cues(DawnMove.MARKS, cue(0.10, DawnSounds.GROWL, "head"), cue(0.30, DawnSounds.RATTLES, "chest").told(0.6, 0.95), cue(1.10, DawnSounds.BARK, "head"));
		cues(DawnMove.LEAVE, cue(1.15, DawnSounds.SNORTS, "head"), hits(2.30, DawnSounds.STEP, "pelvis", 0.8, 90, 3.0), cue(2.32, DawnSounds.GOES, "chest"));
		suffers();
		manners();
	}

	private static void suffers() {
		cues(DawnMove.FLINCH_LEFT, cue(0.0, DawnSounds.HURT, "head"));
		cues(DawnMove.STAGGER, cue(0.0, DawnSounds.HURT, "head"), cue(0.1, DawnSounds.RATTLES, "chest"), hits(0.75, DawnSounds.STEP, "hoof1_l", 0.4, 34, 1.6));
		cues(DawnMove.TRIP, cue(0.0, DawnSounds.HURT, "head"), hits(0.55, DawnSounds.FALL, "chest", 0.8, 100, 3.6), cue(0.7, DawnSounds.RATTLES, "chest"),
			cue(1.4, DawnSounds.RATTLES, "pelvis"), cue(2.2, DawnSounds.PANTS, "head"),
			cue(3.6, DawnSounds.SNORTS, "head"));
		cues(DawnMove.HORN_LEFT, cue(0.02, DawnSounds.HURT, "head"), hits(0.90, DawnSounds.STEP, "hoof1_r", 0.4, 34, 1.6), cue(2.0, DawnSounds.WHINE, "head"));
		cues(DawnMove.TAIL_LOST, cue(0.02, DawnSounds.HURT, "head"), hits(1.00, DawnSounds.STEP, "hoof1_l", 0.4, 34, 1.6), cue(2.1, DawnSounds.WHINE, "head"));
		cues(DawnMove.FALL_LEFT, cue(0.0, DawnSounds.HURT, "head"), hits(1.08, DawnSounds.FALL, "chest", 1.0, 120, 4.4), cue(1.1, DawnSounds.RATTLES, "chest"));
		cues(DawnMove.UP_LEFT, cue(0.40, DawnSounds.STRAIN, "head"), hits(1.40, DawnSounds.STEP, "hoof1_l", 0.25, 26, 1.4), cue(2.0, DawnSounds.RATTLES, "chest"));
		cues(DawnMove.DIES, cue(0.0, DawnSounds.HURT, "head"), cue(1.6, DawnSounds.PANTS, "head"), cue(3.9, DawnSounds.FAILS, "head"), cue(6.6, DawnSounds.BREATH_OUT, "head"),
			hits(8.2, DawnSounds.FALL, "chest", 0.4, 60, 3.6).told(0.7, 0.95), cue(8.3, DawnSounds.RATTLES, "chest"), cue(11.4, DawnSounds.LAST, "head"),
				cue(12.6, DawnSounds.GUTTERS, "chest").told(0.6, 0.8));
	}

	/** What is heard of it at its ease. */
	private static void manners() {
		cues(DawnMove.SNIFFS, cue(0.8, DawnSounds.SNIFFS, "head"), cue(2.4, DawnSounds.SNIFFS, "head"), cue(4.4, DawnSounds.SNORTS, "head").told(0.7, 1.0));
		cues(DawnMove.LIES_DOWN, cue(0.6, DawnSounds.SNIFFS, "head"), hits(6.6, DawnSounds.STEP, "pelvis", 0.2, 40, 2.6), cue(7.4, DawnSounds.BREATH_OUT, "head"));
		cues(DawnMove.GETS_UP, cue(0.3, DawnSounds.RATTLES, "pelvis").told(0.6, 0.9), cue(1.4, DawnSounds.WHINE, "head").told(0.6, 0.9), cue(3.4, DawnSounds.RATTLES, "chest").told(0.6, 1.0));
		cues(DawnMove.SHAKE, cue(0.6, DawnSounds.RATTLES, "head"), cue(1.1, DawnSounds.RATTLES, "chest"), cue(1.6, DawnSounds.RATTLES, "pelvis"), cue(2.8, DawnSounds.SNORTS, "head"));
		cues(DawnMove.TILT, cue(0.6, DawnSounds.WHINE, "head").told(0.5, 1.1), cue(2.2, DawnSounds.SNIFFS, "head"));
	}

	private final Dawnmane dawn;
	private int seen = -1;
	private int next;
	private boolean filling;

	DawnNoise(final Dawnmane dawn) {
		this.dawn = dawn;
	}

	private static Cue cue(final double at, final SoundEvent sound, final String from) {
		return new Cue((float) at, sound, from, 0.0F, 0, 0.0F, 1.0F, 1.0F);
	}

	private static Cue hits(final double at, final @Nullable SoundEvent sound, final String from, final double shakes, final int dust, final double wide) {
		return new Cue((float) at, sound, from, (float) shakes, dust, (float) wide, 1.0F, 1.0F);
	}

	private static void cues(final DawnMove move, final Cue... cues) {
		CUES.put(move, List.of(cues));
		if (move.other() != move) {
			CUES.put(move.other(), Stream.of(cues).map(Cue::other).toList());
		}
	}

	/** One step of the body has gone by, where it is seen. */
	void step(final Body now) {
		DawnMove move = this.dawn.doing();
		List<Cue> cues = CUES.getOrDefault(move, List.of());
		if (this.dawn.times() != this.seen) {
			this.seen = this.dawn.times();
			this.next = 0;
			// come upon in the middle of a move, what was heard before is not heard now
			while (this.next < cues.size() && cues.get(this.next).at < now.playing.moment() - 0.3F) {
				this.next++;
			}
		}
		while (this.next < cues.size() && now.playing.moment() >= cues.get(this.next).at) {
			this.heard(cues.get(this.next++));
		}
		this.feet(now, move);
		this.glows(move);
		boolean fills = now.full() > 0.5F;
		if (fills != this.filling) {
			this.filling = fills;
			if (move.idle() && move != DawnMove.HOWL && this.dawn.isAlive()) {
				this.say(this.dawn.where("head"), fills ? DawnSounds.BREATH_IN : DawnSounds.BREATH_OUT, move.lies() ? 0.6F : 1.0F, 1.0F);
			}
		}
	}

	private void heard(final Cue cue) {
		Vec3 at = this.dawn.where(cue.from);
		if (cue.sound != null) {
			this.say(at, cue.sound, cue.loud, cue.pitch);
		}
		if (cue.shakes > 0.0F) {
			this.dawn.shaken(cue.shakes);
		}
		if (cue.dust > 0) {
			this.dawn.scuff(at.x, this.dawn.getY() - this.dawn.high(), at.z, cue.dust, cue.wide * this.dawn.getScale(), 0.22);
		}
	}

	/** Grains of what it burns with come off it as it goes, the more the more there is in it; and where it has gone back to a print there is a streak of them. */
	private void glows(final DawnMove move) {
		boolean goes = move == DawnMove.RETURN && this.dawn.moment() > DawnLight.GOES && this.dawn.moment() < DawnLight.THERE + 0.1F;
		float much = goes ? 9.0F : this.dawn.burning() ? 1.1F : this.dawn.light() * 0.04F;
		RandomSource random = this.dawn.getRandom();
		for (float left = much; left > 0.0F; left--) {
			if (left < 1.0F && random.nextFloat() > left) {
				return;
			}
			Vec3 at = this.dawn.where(switch (random.nextInt(5)) {
				case 0 -> "chest";
				case 1 -> "back1";
				case 2 -> "pelvis";
				case 3 -> "neck3";
				default -> "tail4";
			});
			this.dawn.level().addParticle(goes ? ParticleTypes.END_ROD : DawnPrint.LIGHT, at.x + (random.nextDouble() - 0.5) * 3.6, at.y + (random.nextDouble() - 0.3) * 3.2, at.z
				+ (random.nextDouble() - 0.5) * 3.6, 0.0, 0.03, 0.0);
		}
	}

	private void feet(final Body now, final DawnMove move) {
		float scale = this.dawn.getScale();
		int legs = 0;
		for (Leg leg : now.gait.legs) {
			legs++;
			if (leg.struck <= 0.0F || now.airborne) {
				continue;
			}
			Vec3 at = new Vec3(leg.x * scale, leg.y * scale, leg.z * scale);
			boolean runs = Math.abs(now.speed()) > 5.0F;
			// a paw that strikes has its own sound
			if (!CUES.containsKey(move) || leg.struck < 1.1F) {
				this.say(at, DawnSounds.STEP, Math.min(1.0F, 0.4F + 0.4F * leg.struck), (runs ? 1.06F : 0.96F) + 0.03F * (now.gait.legs.length - 2 * legs));
			}
			this.dawn.shaken(Math.min(0.4F, 0.06F + leg.struck * (runs ? 0.17F : 0.08F)));
			this.dawn.scuff(at.x, at.y, at.z, 5 + (int) (leg.struck * 8.0F), 0.8 * scale, 0.08 + 0.06 * leg.struck);
		}
	}

	private void say(final Vec3 at, final SoundEvent sound, final float volume, final float pitch) {
		if (!this.dawn.isSilent()) {
			this.dawn.level().playLocalSound(at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch, true);
		}
	}
}
