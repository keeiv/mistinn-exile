package life.shizune.mistinn.dragon;

import static life.shizune.mistinn.registry.DragonSounds.BREAKS;
import static life.shizune.mistinn.registry.DragonSounds.CHARGE_BREATH;
import static life.shizune.mistinn.registry.DragonSounds.CLAW_LAND;
import static life.shizune.mistinn.registry.DragonSounds.CLAW_SWIPE;
import static life.shizune.mistinn.registry.DragonSounds.STEP_HEAVY;
import static life.shizune.mistinn.registry.DragonSounds.STRAIN;
import static life.shizune.mistinn.registry.DragonSounds.TAIL_SWING;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Leg;
import life.shizune.mistinn.registry.DragonSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * What is heard of the white dragon's body, and what the ground does under it. It is made where it is heard, off the very
 * body that is seen: a foot is heard as it comes down and not when somebody far away thought it would.
 */
final class DragonNoise {
	/** Something heard at this moment of a move, from this bone; how hard it shakes the ground, and how much of it is thrown up, how wide. */
	private record Cue(float at, SoundEvent sound, String from, float shakes, int dust, float wide) {
		Cue other() {
			return new Cue(this.at, this.sound, DragonStrikes.across(this.from), this.shakes, this.dust, this.wide);
		}
	}

	private static final Map<DragonMove, List<Cue>> CUES = new EnumMap<>(DragonMove.class);

	static {
		cues(DragonMove.BITES, cue(0.54, DragonSounds.BITE, "jaw"), cue(1.36, DragonSounds.BITE, "jaw"));
		cues(DragonMove.SIDE_BITE_LEFT, cue(0.75, DragonSounds.BITE, "jaw"));
		cues(DragonMove.LOOK_BACK_LEFT, cue(0.10, DragonSounds.LOW_ASK, "head"), cue(0.90, DragonSounds.BITE, "jaw"));
		cues(DragonMove.CLAW_LEFT, cue(0.36, STRAIN, "head"), cue(0.70, CLAW_SWIPE, "hoof1_l"), hits(1.46, CLAW_LAND, "hoof1_l", 0.35, 22, 1.1));
		cues(DragonMove.STAMP_LEFT, hits(0.86, STEP_HEAVY, "hoof1_l", 0.5, 26, 1.4), hits(1.46, STEP_HEAVY, "hoof1_r", 0.5, 26, 1.4), hits(1.96, STEP_HEAVY, "hoof1_l", 0.8, 44, 1.9));
		cues(DragonMove.TOSS, cue(0.40, STRAIN, "head"), cue(0.72, CLAW_SWIPE, "head"));
		cues(DragonMove.KICK_LEFT, cue(0.30, STRAIN, "head"), cue(0.64, CLAW_SWIPE, "hoof2_l"));
		cues(DragonMove.BELLY, cue(0.20, DragonSounds.LOW_IMPATIENT, "head"), hits(1.34, STEP_HEAVY, "chest", 1.0, 90, 3.4), cue(1.36, DragonSounds.SALT_CRACK, "chest"));
		cues(DragonMove.CHARGE, cue(0.10, DragonSounds.LOW_WARN, "head"), cue(1.10, STRAIN, "head"));
		cues(DragonMove.TAIL_ROUND_LEFT, cue(0.63, TAIL_SWING, "tail9"));
		cues(DragonMove.TAIL_DOWN, cue(0.92, TAIL_SWING, "tail9"), hits(1.56, DragonSounds.TAIL_LAND, "ring", 0.6, 44, 1.6));
		cues(DragonMove.WING_DRAG_LEFT, cue(0.30, DragonSounds.WING_OPEN, "wing2_l"), hits(1.18, DragonSounds.WING_STRIKE, "thumb_l", 0.45, 36, 1.5));
		cues(DragonMove.BREATH_LINE, cue(0.42, CHARGE_BREATH, "neck5"));
		cues(DragonMove.REAR_FALL, cue(0.35, DragonSounds.WING_OPEN, "chest"), cue(0.70, STRAIN, "head"), hits(2.12, STEP_HEAVY, "hoof1_l", 1.0, 100, 3.8),
			cue(2.16, CLAW_LAND, "hoof1_r"), cue(2.20, DragonSounds.SALT_BURST, "chest"));
		cues(DragonMove.LEAP_BACK, cue(0.20, STRAIN, "head"));
		cues(DragonMove.SHAKE, cue(0.05, DragonSounds.SHAKE, "chest"));
		cues(DragonMove.BOW, cue(0.0, DragonSounds.FLOOD_WARN, "head"), hits(2.52, DragonSounds.HORN_IN, "head", 0.35, 30, 1.2), hits(2.60, DragonSounds.FLOOD, "head", 0.0, 0, 0.0),
			hits(3.80, DragonSounds.SALT_BURST, "head", 0.9, 0, 0.0), cue(4.17, TAIL_SWING, "tail9"), cue(5.70, STRAIN, "head"), hits(6.90, DragonSounds.HORN_OUT, "head", 0.3, 36, 1.3));
		cues(DragonMove.BOW_CLAWS, cue(0.0, DragonSounds.FLOOD_WARN, "head"), hits(2.45, DragonSounds.WING_STRIKE, "thumb_l", 0.45, 30, 1.2),
			cue(2.60, DragonSounds.FLOOD, "head"), hits(3.80, DragonSounds.SALT_BURST, "head", 0.9, 0, 0.0), cue(4.17, TAIL_SWING, "tail9"));
		cues(DragonMove.GATE, cue(0.10, DragonSounds.WING_OPEN, "chest"), hits(0.80, DragonSounds.WING_CLOSE, "chest", 0.0, 0, 0.0));
		cues(DragonMove.ROAR, hits(0.0, DragonSounds.ROAR, "head", 0.0, 0, 0.0), hits(0.52, null, "head", 0.7, 0, 0.0), hits(1.2, null, "head", 0.6, 0, 0.0),
			hits(1.9, null, "head", 0.7, 0, 0.0), hits(3.08, null, "head", 0.9, 0, 0.0));
		cues(DragonMove.CRY, cue(0.0, DragonSounds.ROAR_SHORT, "head"), hits(0.25, null, "head", 0.4, 0, 0.0));
		cues(DragonMove.TAKE_LAMP, cue(0.35, DragonSounds.SNORT, "head"));
		cues(DragonMove.SLING_LEFT, cue(0.75, STRAIN, "head"));
		cues(DragonMove.DRAW_IN, cue(0.90, DragonSounds.BREATH_IN, "head"));
		cues(DragonMove.BLOW_OUT, cue(1.48, DragonSounds.BLOW_OUT, "jaw"));
		cues(DragonMove.TAKE_OFF, cue(0.30, DragonSounds.WING_OPEN, "chest"), hits(0.92, STRAIN, "head", 0.35, 40, 3.0));
		cues(DragonMove.DROP, cue(0.55, DragonSounds.WING_FOLD, "chest"), hits(1.88, STEP_HEAVY, "chest", 1.0, 110, 4.0),
			cue(1.86, CLAW_LAND, "hoof1_l"), cue(1.95, DragonSounds.SALT_BURST, "chest"));
		cues(DragonMove.LAND, hits(1.98, STEP_HEAVY, "hoof2_l", 0.6, 60, 2.8), cue(2.10, DragonSounds.WING_FOLD, "chest"));
		cues(DragonMove.SHOT_LEFT, cue(0.0, DragonSounds.STAGGER, "head"), hits(1.32, STEP_HEAVY, "chest", 1.0, 120, 4.0),
			cue(1.36, DragonSounds.WING_STRIKE, "wing2_l"), cue(1.40, DragonSounds.SALT_BURST, "chest"));
		cues(DragonMove.FLINCH_HEAD, cue(0.0, DragonSounds.HURT, "head"));
		cues(DragonMove.FLINCH_LEFT, cue(0.0, DragonSounds.HURT, "head"));
		cues(DragonMove.FLINCH_BACK, cue(0.0, DragonSounds.HURT, "head"));
		cues(DragonMove.STAGGER, cue(0.0, DragonSounds.STAGGER, "head"));
		cues(DragonMove.HORN_LEFT, cue(0.0, DragonSounds.HORN_BREAK, "head"), cue(0.06, BREAKS, "head"));
		cues(DragonMove.WING_LEFT, cue(0.0, DragonSounds.SALT_BURST, "wing2_l"), cue(0.06, BREAKS, "head"));
		cues(DragonMove.CHEST, cue(0.0, DragonSounds.SALT_BURST, "chest"), cue(0.06, BREAKS, "head"));
		cues(DragonMove.TAIL, cue(0.0, DragonSounds.SALT_BURST, "tail9"), cue(0.06, BREAKS, "head"));
		cues(DragonMove.LEG_LEFT, cue(0.0, DragonSounds.SALT_BURST, "arm_l"), cue(0.06, BREAKS, "head"));
		cues(DragonMove.FALL_LEFT, cue(0.0, DragonSounds.TOPPLE, "head"), hits(0.70, CLAW_LAND, "hoof1_l", 0.3, 30, 1.6), hits(1.20, STEP_HEAVY, "chest", 1.0, 110, 4.0),
			cue(1.22, DragonSounds.WING_STRIKE, "wing2_l"));
		cues(DragonMove.UP_LEFT, cue(0.40, STRAIN, "head"), hits(1.36, CLAW_LAND, "hoof1_l", 0.25, 26, 1.4));
		cues(DragonMove.EMPTY, cue(0.0, DragonSounds.TOPPLE, "head"), hits(1.38, STEP_HEAVY, "chest", 0.9, 80, 3.4), cue(6.30, DragonSounds.BREATH_IN, "head"));
		cues(DragonMove.GUTTER, cue(0.0, DragonSounds.STAGGER, "head"));
		cues(DragonMove.WALL, hits(0.0, DragonSounds.WING_STRIKE, "head", 0.9, 60, 2.2), cue(0.10, DragonSounds.STAGGER, "head"));
		cues(DragonMove.SLIP_LEFT, cue(0.0, DragonSounds.HURT, "head"), cue(0.30, CLAW_LAND, "hoof1_l"));
		cues(DragonMove.LOOK_LEFT, cue(0.70, DragonSounds.LOW_ASK, "head"));
		cues(DragonMove.SNIFF, cue(1.05, DragonSounds.SNORT, "head"));
		cues(DragonMove.TILT_LEFT, cue(0.55, DragonSounds.LOW_KNOWS, "head"));
		cues(DragonMove.COUNT, cue(0.80, DragonSounds.COUNT, "neck5"), cue(1.60, DragonSounds.COUNT, "neck5"), cue(2.60, DragonSounds.COUNT, "neck5"), cue(4.10, DragonSounds.COUNT, "neck5"));
		cues(DragonMove.WAVER_LEFT, cue(0.15, DragonSounds.LOW_UNSURE, "head"));
		cues(DragonMove.SNORT, cue(0.60, DragonSounds.SNORT, "head"));
		cues(DragonMove.GROWL, cue(0.50, DragonSounds.LOW_WARN, "head"));
		cues(DragonMove.PAW_LEFT, cue(0.55, DragonSounds.LOW_IMPATIENT, "head"), hits(1.1, CLAW_LAND, "hoof1_l", 0.1, 16, 0.8));
		cues(DragonMove.SWALLOW, cue(1.50, DragonSounds.GULP, "neck5"));
		cues(DragonMove.TAIL_AWAY, cue(1.10, DragonSounds.SLIDE, "tail9"), cue(2.90, DragonSounds.SLIDE, "tail9"));
		cues(DragonMove.WAKES, cue(1.10, DragonSounds.WING_OPEN, "wing2_l"), cue(4.70, DragonSounds.WING_OPEN, "chest"), cue(6.60, STRAIN, "head"), hits(8.05, CLAW_LAND, "hoof1_l", 0.25, 26, 1.4),
			hits(8.80, STEP_HEAVY, "hoof1_r", 0.4, 34, 1.6), hits(9.90, STEP_HEAVY, "hoof2_l", 0.45, 34, 1.6), cue(12.60, DragonSounds.WING_FOLD, "chest"));
		cues(DragonMove.LOOMS, cue(7.60, DragonSounds.LOW_ASK, "head"), cue(12.70, DragonSounds.BREATH_IN, "head"), cue(13.70, DragonSounds.BREATH_OUT, "jaw"));
		cues(DragonMove.KINDLES, cue(0.70, DragonSounds.BREATH_IN, "chest"), cue(1.20, DragonSounds.COUNT, "neck5"), cue(2.20, DragonSounds.COUNT, "neck5"), cue(3.20, DragonSounds.COUNT, "neck5"));
		cues(DragonMove.DIES, cue(0.0, DragonSounds.STAGGER, "head"), hits(0.95, CLAW_LAND, "hoof1_l", 0.3, 26, 1.4), hits(1.60, CLAW_LAND, "hoof1_r", 0.3, 26, 1.4), cue(2.60, STRAIN, "head"),
			hits(4.20, STEP_HEAVY, "chest", 1.0, 120, 4.4), cue(4.22, DragonSounds.SALT_CRACK, "chest"), cue(4.26, DragonSounds.SALT_BURST, "chest"), hits(4.95, STEP_HEAVY, "pelvis", 0.5, 60, 3.0),
			hits(6.72, DragonSounds.HORN_IN, "head", 0.35, 40, 1.6), cue(7.10, DragonSounds.BREATH_OUT, "head"));
		cues(DragonMove.STILL_LEFT, cue(1.40, STRAIN, "head"), hits(4.25, DragonSounds.HORN_IN, "head", 0.25, 26, 1.2), cue(4.60, DragonSounds.BREATH_OUT, "head"));
		cues(DragonMove.PEERS, cue(2.35, DragonSounds.SNORT, "head"), cue(4.07, DragonSounds.LOW_KNOWS, "head"));
	}

	/** The iron in its ring is not heard again within this many ticks. */
	private static final int RINGS = 5;

	private final WhiteDragon dragon;
	private int seen = -1;
	private int next;
	private int rang;
	private boolean filling;
	/** The tick at which something went down its throat, less than nothing if nothing has. */
	private int fedAt = -1;

	DragonNoise(final WhiteDragon dragon) {
		this.dragon = dragon;
	}

	private static Cue cue(final double at, final SoundEvent sound, final String from) {
		return new Cue((float) at, sound, from, 0.0F, 0, 0.0F);
	}

	private static Cue hits(final double at, final SoundEvent sound, final String from, final double shakes, final int dust, final double wide) {
		return new Cue((float) at, sound, from, (float) shakes, dust, (float) wide);
	}

	private static void cues(final DragonMove move, final Cue... cues) {
		CUES.put(move, List.of(cues));
		if (move.other() != move) {
			CUES.put(move.other(), Stream.of(cues).map(Cue::other).toList());
		}
	}

	/** How long ago something went down its throat, in seconds; less than nothing if nothing warms it. */
	float fedFor(final float partial) {
		return this.fedAt < 0 ? -1.0F : (this.dragon.tickCount + partial - this.fedAt) / 20.0F;
	}

	/** One step of the body has gone by, where it is seen. */
	void step(final Body now) {
		DragonMove move = this.dragon.doing();
		if (this.dragon.times() != this.seen) {
			this.seen = this.dragon.times();
			this.next = 0;
			// come upon in the middle of a move, what was heard before is not heard now
			while (this.next < CUES.getOrDefault(move, List.of()).size() && CUES.get(move).get(this.next).at < now.playing.moment() - 0.3F) {
				this.next++;
			}
		}
		if (!this.dragon.fed()) {
			this.fedAt = -1;
		} else if (this.fedAt < 0) {
			this.fedAt = this.dragon.tickCount;
			this.say(this.dragon.where("neck5"), DragonSounds.GULP, 1.0F);
		}
		List<Cue> cues = CUES.getOrDefault(move, List.of());
		while (this.next < cues.size() && now.playing.moment() >= cues.get(this.next).at) {
			this.heard(cues.get(this.next++));
		}
		this.feet(now, move);
		if (now.clink() > 0.12F && this.dragon.tickCount - this.rang > RINGS && !this.dragon.broken(DragonQuarter.TAIL)) {
			this.rang = this.dragon.tickCount;
			this.say(this.dragon.where("iron"), DragonSounds.IRON, Math.min(1.0F, 0.35F + now.clink()));
		}
		if (now.aloft() > 0.35F && now.beats()) {
			this.say(this.dragon.where("chest"), DragonSounds.WING_BEAT, Math.min(1.0F, 0.5F + 0.5F * now.effort()));
			if (now.above < 11.0F) {
				Vec3 under = this.dragon.position();
				this.dragon.scuff(under.x, under.y - this.dragon.high(), under.z, 26, 6.0, 0.35);
			}
		}
		boolean fills = now.full() > 0.5F;
		if (fills != this.filling) {
			this.filling = fills;
			if (move == DragonMove.NONE && this.dragon.isAlive()) {
				this.say(this.dragon.where("head"), fills ? DragonSounds.BREATH_IN : DragonSounds.BREATH_OUT, 1.0F);
			}
		}
	}

	private void heard(final Cue cue) {
		Vec3 at = this.dragon.where(cue.from);
		if (cue.sound != null) {
			this.say(at, cue.sound, 1.0F);
		}
		if (cue.shakes > 0.0F) {
			this.dragon.shaken(cue.shakes);
		}
		if (cue.dust > 0) {
			this.dragon.scuff(at.x, this.dragon.getY(), at.z, cue.dust, cue.wide * this.dragon.getScale(), 0.22);
		}
	}

	private void feet(final Body now, final DragonMove move) {
		float scale = this.dragon.getScale();
		for (Leg leg : now.gait.legs) {
			if (leg.struck <= 0.0F || now.aloft() > 0.5F) {
				continue;
			}
			Vec3 at = new Vec3(leg.x * scale, leg.y * scale, leg.z * scale);
			boolean runs = Math.abs(now.speed()) > 5.0F;
			// a stamp has its own sound
			if (!CUES.containsKey(move) || leg.struck < 1.1F) {
				this.say(at, leg.struck > 1.6F ? STEP_HEAVY : runs ? DragonSounds.STEP_RUN : DragonSounds.STEP, Math.min(1.0F, 0.45F + 0.4F * leg.struck));
			}
			this.dragon.shaken(Math.min(0.5F, 0.1F + leg.struck * (runs ? 0.22F : 0.12F)));
			this.dragon.scuff(at.x, at.y, at.z, 6 + (int) (leg.struck * 9.0F), 0.8 * scale, 0.08 + 0.06 * leg.struck);
		}
		for (int side = 0; side < 2; side++) {
			if (now.clawed(side) > 0.25F && !CUES.containsKey(move)) {
				Vec3 at = this.dragon.where(side == 0 ? "thumb_l" : "thumb_r");
				this.say(at, CLAW_LAND, Math.min(0.8F, now.clawed(side)));
				this.dragon.scuff(at.x, this.dragon.getY(), at.z, 10, 0.6, 0.12);
			}
		}
	}

	private void say(final Vec3 at, final SoundEvent sound, final float volume) {
		if (!this.dragon.isSilent()) {
			this.dragon.level().playLocalSound(at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, 1.0F, true);
		}
	}
}
