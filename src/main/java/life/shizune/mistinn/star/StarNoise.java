package life.shizune.mistinn.star;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Leg;
import life.shizune.mistinn.registry.DawnSounds;
import life.shizune.mistinn.registry.StarSounds;
import life.shizune.mistinn.wits.Strike;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What is heard of the starwake's body, what the ground does under it and what it leaves in the air, made where it is heard, off the very body that is seen. */
final class StarNoise {
	/** Something heard at this moment of a move, from this bone; how hard it shakes the ground and how much of it is thrown up; and how high it is. */
	private record Cue(float at, @Nullable SoundEvent sound, String from, float shakes, int dust, float pitch) {
		Cue other() {
			return new Cue(this.at, this.sound, Strike.across(this.from), this.shakes, this.dust, this.pitch);
		}
	}

	private static final Map<StarMove, List<Cue>> CUES = new EnumMap<>(StarMove.class);
	private static final String[] TIPS = {"lance1b", "lance2b", "lance3b"};
	/** How often it is heard burning again for as long as it does, in ticks, and how hard it has to. */
	private static final int AGAIN = 21;
	private static final float BURNS = 0.25F;
	/** How near the ground it has to be to draw that up behind it. */
	private static final float WAKE = 5.0F;
	/** How wide the ring on the ground is where it will come down out of the sky, and how long it is there, in ticks. */
	private static final double WIDE = 7.0;
	private static final double LASTS = 44.0;

	static {
		cues(StarMove.STAB_LEFT, cue(0.05, StarSounds.GLINTS, "lance1b_l"), cue(0.66, StarSounds.SWINGS, "lance2b_l"), hits(0.90, StarSounds.STRIKES, "lance2b_l", 0.45, 60));
		cues(StarMove.HELD_LEFT, cue(0.05, StarSounds.GLINTS, "lance1b_l"), cue(0.44, StarSounds.CUTS, "lance1b_l", 1.5), cue(0.76, StarSounds.GLINTS, "lance1b_l", 1.45),
			cue(1.36, StarSounds.SWINGS, "lance2b_l", 0.9),
			hits(1.62, StarSounds.STRIKES, "lance2b_l", 0.55, 70, 0.9));
		cues(StarMove.TWICE_LEFT, cue(0.05, StarSounds.GLINTS, "lance1b_l"), cue(0.66, StarSounds.SWINGS, "lance2b_l", 1.1), hits(0.90, StarSounds.STRIKES, "lance2b_l", 0.35, 50, 1.1),
			cue(0.95, StarSounds.GLINTS, "lance1b_r", 1.1),
			cue(1.28, StarSounds.SWINGS, "lance2b_r"), hits(1.52, StarSounds.STRIKES, "lance2b_r", 0.5, 60));
		cues(StarMove.SWATHE_LEFT, cue(0.10, StarSounds.GLINTS, "lance1b_l", 0.9), cue(0.96, StarSounds.SWINGS, "lance2b_l", 0.8), cue(1.0, StarSounds.DRAGS, "lance3b_l", 1.25),
			hits(1.1, null, "lance3b_l", 0.15, 40),
			hits(1.3, null, "lance3b_l", 0.15, 40));
		cues(StarMove.DRAWN_LEFT, cue(0.10, StarSounds.GLINTS, "lance1b_l", 0.9), cue(0.53, StarSounds.CUTS, "lance1b_l", 1.5), cue(0.96, StarSounds.GLINTS, "lance1b_l", 1.4),
			cue(1.58, StarSounds.SWINGS, "lance2b_l", 0.75),
			cue(1.62, StarSounds.DRAGS, "lance3b_l", 1.2), hits(1.72, null, "lance3b_l", 0.15, 40), hits(1.92, null, "lance3b_l", 0.15, 40));
		cues(StarMove.BITE, cue(0.05, StarSounds.BREATH_IN, "head", 1.3), cue(0.76, DawnSounds.BITE, "jaw", 1.2));
		cues(StarMove.RAKE_LEFT, cue(0.05, StarSounds.CRY, "head", 1.2), cue(0.66, StarSounds.SWINGS, "hoof1_l", 1.35), hits(1.10, StarSounds.STEP, "hoof1_l", 0.25, 24),
			cue(1.24, StarSounds.SWINGS, "hoof1_r", 1.2),
			hits(1.74, StarSounds.STEP, "hoof1_r", 0.35, 30));
		cues(StarMove.TAIL_LEFT, cue(0.15, StarSounds.CRY, "head", 0.8), cue(1.15, StarSounds.SWINGS, "tail8", 0.75), hits(1.5, null, "tail8", 0.15, 30));
		cues(StarMove.CRUSH, cue(0.10, StarSounds.GLINTS, "chest", 0.85), cue(0.55, StarSounds.CRY, "head"), cue(1.22, StarSounds.SWINGS, "chest", 0.8),
			hits(1.46, StarSounds.STRIKES, "lance2b_l", 0.8, 90, 0.85),
			hits(1.50, StarSounds.STRIKES, "lance2b_r", 0.3, 60, 0.95));
		cues(StarMove.LOOM, cue(0.10, StarSounds.GLINTS, "chest", 0.85), cue(0.55, StarSounds.CRY, "head"), cue(0.93, StarSounds.CUTS, "chest", 1.4),
			cue(1.44, StarSounds.GLINTS, "chest", 1.3), cue(2.04, StarSounds.SWINGS, "chest", 0.75),
			hits(2.28, StarSounds.STRIKES, "lance2b_l", 0.9, 100, 0.8), hits(2.32, StarSounds.STRIKES, "lance2b_r", 0.3, 60, 0.9));
		cues(StarMove.HOP_LEFT, hits(0.24, StarSounds.STEP, "hoof2_r", 0.15, 20), hits(0.66, StarSounds.STEP, "hoof1_l", 0.25, 30));
		cues(StarMove.BURST, cue(0.05, StarSounds.SPOOLS, "chest", 1.05), hits(1.03, StarSounds.LIGHTS, "chest", 0.7, 90), cue(1.45, StarSounds.CRACKS, "tail6"),
			hits(1.85, StarSounds.DRAGS, "lance2b_l", 0.3, 70),
			hits(2.0, StarSounds.DRAGS, "lance2b_r", 0.2, 70, 1.08));
		cues(StarMove.TAKE_OFF, cue(0.10, StarSounds.SPOOLS, "chest", 0.95), hits(1.15, StarSounds.LIGHTS, "chest", 0.7, 110), cue(1.3, StarSounds.CRY, "head"));
		cues(StarMove.RECOIL, cue(0.02, StarSounds.SPOOLS, "chest", 1.25), cue(0.45, StarSounds.GLINTS, "lance2b_l", 0.9), hits(0.83, StarSounds.LIGHTS, "lance2a_l", 0.9, 120, 0.92),
			cue(0.95, StarSounds.CRY, "head", 1.1),
			cue(1.5, StarSounds.LIGHTS, "chest", 1.3));
		cues(StarMove.PASS, cue(0.32, StarSounds.CUTS, "chest", 1.3), cue(0.64, StarSounds.LIGHTS, "chest", 1.1), cue(1.18, StarSounds.CRACKS, "tail6"));
		cues(StarMove.CUT, cue(0.40, StarSounds.CUTS, "chest", 0.9), cue(1.02, StarSounds.LIGHTS, "chest", 1.2), cue(1.06, StarSounds.CRY, "head", 1.15), cue(2.06, StarSounds.CRACKS, "tail6"));
		cues(StarMove.SHEAR_LEFT, cue(0.25, StarSounds.GLINTS, "lance2b_l", 0.85), cue(0.62, StarSounds.LIGHTS, "chest", 1.2), cue(0.72, StarSounds.DRAGS, "lance3b_l", 1.15),
			hits(0.9, null, "lance3b_l", 0.3, 60),
			hits(1.1, null, "lance3b_l", 0.3, 60), cue(1.25, StarSounds.CRACKS, "tail6"));
		cues(StarMove.DROP, cue(0.05, StarSounds.LIGHTS, "chest", 1.3), cue(0.6, StarSounds.CUTS, "chest"), cue(0.72, StarSounds.CRY, "head", 0.9), cue(0.98, StarSounds.SWINGS, "chest", 0.75),
			hits(1.22, StarSounds.LANDS, "chest", 1.0, 120, 1.35), cue(1.26, StarSounds.STRIKES, "lance2b_l", 0.8));
		cues(StarMove.LAND, cue(0.30, StarSounds.CUTS, "chest"), hits(0.62, StarSounds.DRAGS, "lance2b_r", 0.6, 90), hits(0.77, StarSounds.DRAGS, "lance2b_l", 0.5, 90, 1.1),
			hits(1.0, null, "lance2b_r", 0.2, 50),
			hits(1.2, null, "lance2b_l", 0.15, 40), cue(1.78, StarSounds.BREATH_OUT, "chest", 0.8));
		cues(StarMove.VENT, cue(0.1, StarSounds.BREATH_IN, "head"), cue(0.7, StarSounds.BREATH_OUT, "head"), cue(1.3, StarSounds.BREATH_IN, "head"), cue(1.9, StarSounds.BREATH_OUT, "head"),
			cue(2.5, StarSounds.BREATH_IN, "head"),
			cue(3.1, StarSounds.BREATH_OUT, "head"), cue(3.7, StarSounds.GLINTS, "chest", 0.8));
		cues(StarMove.INTAKE, cue(0.15, StarSounds.DRAWS, "chest"), cue(2.72, StarSounds.GLINTS, "chest", 0.7), cue(2.9, StarSounds.CRY, "head", 1.1));
		cues(StarMove.CHOKE, hits(0.0, StarSounds.CHOKES, "chest", 0.6, 20), cue(0.05, StarSounds.HURT, "head"), hits(0.55, StarSounds.CHOKES, "chest", 0.3, 0, 1.15),
			cue(1.2, StarSounds.CHOKES, "chest", 1.3),
			cue(1.8, StarSounds.BREATH_OUT, "head"), cue(2.5, StarSounds.BREATH_IN, "head"), cue(3.0, StarSounds.BREATH_OUT, "head"));
		cues(StarMove.ROAR, cue(0.35, StarSounds.BREATH_IN, "head"), cue(0.95, StarSounds.ROAR, "head"), cue(1.0, StarSounds.GLINTS, "chest", 0.7), hits(1.3, null, "head", 0.5, 0));
		cues(StarMove.SHOWS, cue(0.3, StarSounds.BREATH_IN, "head"), cue(1.9, StarSounds.GLINTS, "chest", 0.7), cue(7.0, StarSounds.BREATH_OUT, "head"));
		cues(StarMove.ASCEND, cue(0.05, StarSounds.SPOOLS, "chest", 0.85), cue(0.4, StarSounds.SPOOLS, "chest"), hits(1.30, StarSounds.LIGHTS, "chest", 1.0, 150, 0.8),
			cue(1.34, StarSounds.ROAR, "head", 1.1),
			cue(1.9, StarSounds.CRACKS, "tail6", 0.8));
		cues(StarMove.COMET, hits(StarWill.STRIKES, StarSounds.LANDS, "chest", 1.0, 200), cue(0.8, StarSounds.DRAGS, "lance2b_l", 0.8), cue(1.7, StarSounds.BREATH_OUT, "head"));
		suffers();
	}

	private static void suffers() {
		cues(StarMove.FLINCH_LEFT, cue(0.0, StarSounds.HURT, "head"));
		cues(StarMove.STAGGER, cue(0.0, StarSounds.HURT, "head"), hits(0.75, StarSounds.STEP, "hoof1_l", 0.3, 26));
		cues(StarMove.CROWN_LOST, cue(0.02, StarSounds.HURT, "head", 1.15), cue(0.02, StarSounds.STRIKES, "head", 1.5), cue(2.0, StarSounds.BREATH_OUT, "head"));
		cues(StarMove.BLADES_LOST_LEFT, cue(0.02, StarSounds.HURT, "head", 1.1), cue(0.02, StarSounds.STRIKES, "lance2a_l", 1.3), hits(0.9, StarSounds.STRIKES, "lance2b_l", 0.5, 80, 0.8),
			cue(2.1, StarSounds.CRY, "head", 0.8));
		cues(StarMove.TAIL_LOST, cue(0.02, StarSounds.HURT, "head", 1.1), cue(2.0, StarSounds.CRY, "head", 0.8));
		cues(StarMove.FALL_LEFT, cue(0.0, StarSounds.HURT, "head"), hits(1.08, DawnSounds.FALL, "chest", 0.8, 90, 1.1), cue(1.15, StarSounds.STRIKES, "lance2b_l"));
		cues(StarMove.SHOT_LEFT, cue(0.0, StarSounds.CHOKES, "chest", 1.1), cue(0.04, StarSounds.HURT, "head", 1.1), hits(0.72, StarSounds.LANDS, "chest", 1.0, 130, 1.3),
			hits(0.85, StarSounds.DRAGS, "lance2b_r", 0.4, 90, 0.85),
			hits(1.05, null, "chest", 0.3, 90), hits(1.3, StarSounds.DRAGS, "chest", 0.2, 60, 0.75));
		cues(StarMove.UP_LEFT, cue(0.40, StarSounds.BREATH_OUT, "head"), hits(1.40, StarSounds.STEP, "hoof1_l", 0.2, 20), cue(1.9, StarSounds.CRY, "head"));
		cues(StarMove.DIES, cue(0.0, StarSounds.HURT, "head"), cue(1.2, StarSounds.BREATH_OUT, "head"), cue(2.2, StarSounds.SPOOLS, "chest", 0.8), cue(3.0, StarSounds.CHOKES, "chest", 0.9),
			cue(3.15, StarSounds.ROAR, "head", 0.9),
			cue(4.1, StarSounds.CUTS, "chest", 0.7), cue(5.8, StarSounds.BREATH_OUT, "head"), hits(7.9, DawnSounds.FALL, "chest", 0.4, 50, 1.2),
				hits(8.4, StarSounds.STRIKES, "lance2b_l", 0.2, 40, 0.8),
			cue(10.6, StarSounds.LAST, "head"));
	}

	private final Starwake star;
	private int seen = -1;
	private int next;
	private int burnt;
	private int counts;
	private boolean filling;

	StarNoise(final Starwake star) {
		this.star = star;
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

	private static void cues(final StarMove move, final Cue... cues) {
		CUES.put(move, List.of(cues));
		if (move.other() != move) {
			CUES.put(move.other(), Stream.of(cues).map(Cue::other).toList());
		}
	}

	/** One step of the body has gone by, where it is seen. */
	void step(final Body now) {
		StarMove move = this.star.doing();
		List<Cue> cues = CUES.getOrDefault(move, List.of());
		if (this.star.times() != this.seen) {
			this.seen = this.star.times();
			this.next = 0;
			// come upon in the middle of a move, what was heard before is not heard now
			while (this.next < cues.size() && cues.get(this.next).at < now.playing.moment() - 0.3F) {
				this.next++;
			}
		}
		while (this.next < cues.size() && now.playing.moment() >= cues.get(this.next).at) {
			this.heard(cues.get(this.next++));
		}
		this.counts++;
		if (this.star.gone()) {
			this.marks();
			// from down there it is the light before it that is seen
			this.puts(ParticleTypes.END_ROD, this.star.where("head"), 2.5, Vec3.ZERO);
			this.puts(ParticleTypes.SOUL_FIRE_FLAME, this.star.where("chest"), 5.0, Vec3.ZERO);
		}
		this.burns(now);
		if (move == StarMove.INTAKE && now.playing.moment() > 0.5F && now.playing.moment() < 2.7F) {
			this.draws();
		}
		if (this.star.doing().spent() && this.star.isAlive()) {
			this.smokes();
		}
		this.feet(now);
		boolean fills = now.full() > 0.5F;
		if (fills != this.filling) {
			this.filling = fills;
			if (move.idle() && this.star.isAlive() && !now.airborne) {
				this.say(this.star.where("head"), fills ? StarSounds.BREATH_IN : StarSounds.BREATH_OUT, 1.0F);
			}
		}
	}

	private RandomSource random() {
		return this.star.getRandom();
	}

	private void puts(final ParticleOptions what, final Vec3 at, final double wide, final Vec3 goes) {
		RandomSource random = this.random();
		this.star.level().addAlwaysVisibleParticle(what, true, at.x + (random.nextDouble() - 0.5) * wide, at.y + (random.nextDouble() - 0.5) * wide, at.z + (random.nextDouble() - 0.5) * wide,
			goes.x, goes.y, goes.z);
	}

	// ── What it burns ──────────────────────────────────────────────

	/** What comes out of its blades, the lines the ends of those leave, and the ground drawn up behind it. */
	private void burns(final Body now) {
		float blows = StarLooks.blows(this.star);
		if (blows < BURNS || !this.star.isAlive()) {
			this.burnt = 0;
			return;
		}
		Vec3 ahead = Vec3.directionFromRotation(0.0F, this.star.getYRot());
		Vec3 back = ahead.scale(-0.35 * blows);
		for (int side = 0; side < 2; side++) {
			if (this.star.broken(side == 0 ? StarPart.LEFT_BLADES : StarPart.RIGHT_BLADES)) {
				continue;
			}
			for (String tip : TIPS) {
				String of = tip + (side == 0 ? "_l" : "_r");
				Vec3 at = this.star.where(of);
				Vec3 end = at.add(at.subtract(this.star.where(tip.substring(0, 6) + "a" + (side == 0 ? "_l" : "_r"))));
				if (this.random().nextFloat() < 0.5F * blows) {
					this.puts(ParticleTypes.SOUL_FIRE_FLAME, at.lerp(end, 0.4 + 0.6 * this.random().nextDouble()), 0.5, back);
				}
				if (now.airborne || blows > 1.0F) {
					this.puts(this.counts % 3 == 0 ? ParticleTypes.END_ROD : this.counts % 3 == 1 ? StarWill.BLUE : StarWill.PALE, end, 0.12, Vec3.ZERO);
				}
			}
		}
		if (now.above < WAKE && this.counts % 3 == 0 && this.star.getDeltaMovement().horizontalDistance() > 0.3) {
			Vec3 at = this.star.position().subtract(ahead.scale(7.0));
			this.star.scuff(at.x, this.star.getY() - this.star.high(), at.z, 9, 4.5, 0.22);
			this.puts(ParticleTypes.CLOUD, new Vec3(at.x, this.star.getY() - this.star.high() + 0.5, at.z), 6.0, back.scale(0.4));
		}
		if (this.burnt++ % (AGAIN * 3) == 0) {
			this.say(this.star.where("chest"), StarSounds.BURNS, this.nears() * (0.9F + 0.12F * Math.min(1.5F, blows)));
		}
	}

	/** How much higher what comes toward whoever hears it is than what goes away from them. */
	private float nears() {
		Player who = this.star.level().getNearestPlayer(this.star, 128.0);
		if (who == null) {
			return 1.0F;
		}
		Vec3 to = who.position().subtract(this.star.position());
		Vec3 goes = this.star.position().subtract(this.star.xo, this.star.yo, this.star.zo).scale(20.0);
		return (float) Math.clamp(1.0 + goes.dot(to.normalize()) / 120.0, 0.78, 1.28);
	}

	/** Everything that shines about it goes in at its breast. */
	private void draws() {
		Vec3 to = this.star.where("heart");
		RandomSource random = this.random();
		for (int i = 0; i < 2; i++) {
			Vec3 off = new Vec3(random.nextGaussian(), Math.abs(random.nextGaussian()) * 0.7, random.nextGaussian()).normalize().scale(7.0 + 7.0 * random.nextDouble());
			this.star.level().addAlwaysVisibleParticle(i == 0 ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME, true, to.x + off.x, to.y + off.y, to.z + off.z, -off.x * 0.055,
				-off.y * 0.055, -off.z * 0.055);
		}
	}

	private void smokes() {
		if (this.counts % 4 == 0) {
			this.puts(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.star.where("heart"), 1.2, new Vec3(0.0, 0.05, 0.0));
			this.puts(ParticleTypes.SOUL_FIRE_FLAME, this.star.where("heart"), 1.4, new Vec3(0.0, 0.03, 0.0));
		}
	}

	/** A ring on the ground where it will come down, and another in that which closes as the time for it comes. */
	private void marks() {
		Vec3 mark = this.star.aimed();
		if (this.counts % 2 != 0 || mark.lengthSqr() < 1.0) {
			return;
		}
		double wide = WIDE * (1.0 - 0.8 * Math.min(1.0, this.star.moveAge(0.0F) / LASTS));
		for (int i = 0; i < 10; i++) {
			double turn = (i + this.counts * 0.06) * Math.PI / 5.0;
			this.puts(ParticleTypes.SOUL_FIRE_FLAME, mark.add(Math.cos(turn) * WIDE, 0.15, Math.sin(turn) * WIDE), 0.1, Vec3.ZERO);
			if (i % 2 == 0) {
				this.puts(ParticleTypes.END_ROD, mark.add(Math.cos(-turn) * wide, 0.2, Math.sin(-turn) * wide), 0.1, Vec3.ZERO);
			}
		}
	}

	/** What goes out along the ground from where the whole of its weight has come down. */
	private void bursts(final Vec3 at, final double hard) {
		Vec3 from = new Vec3(at.x, this.star.getY() - this.star.high() + 0.3, at.z);
		int many = (int) (64 * hard);
		for (int i = 0; i < many; i++) {
			double turn = i * 2.0 * Math.PI / many;
			Vec3 out = new Vec3(Math.cos(turn), 0.0, Math.sin(turn));
			this.puts(ParticleTypes.SOUL_FIRE_FLAME, from.add(out.scale(2.0)), 0.4, out.scale(0.55 * hard).add(0.0, 0.03, 0.0));
			if (i % 2 == 0) {
				this.puts(ParticleTypes.CLOUD, from.add(out.scale(2.5)), 0.4, out.scale(0.7 * hard));
				this.puts(ParticleTypes.END_ROD, from, 2.0, out.scale(0.18 * hard).add(0.0, 0.25 + 0.3 * this.random().nextDouble(), 0.0));
			}
		}
	}

	// ── What is heard of the rest ──────────────────────────────────

	private void heard(final Cue cue) {
		Vec3 at = this.star.where(cue.from);
		if (cue.sound != null) {
			this.say(at, cue.sound, cue.pitch);
		}
		if (cue.sound == StarSounds.LIGHTS) {
			this.rings(at);
		}
		if (cue.sound == StarSounds.LANDS) {
			this.bursts(at, cue.pitch < 1.1F ? 1.0 : 0.6);
		}
		if (cue.shakes > 0.0F) {
			this.star.shaken(cue.shakes);
		}
		if (cue.dust > 0) {
			this.star.scuff(at.x, this.star.getY() - this.star.high(), at.z, cue.dust, 2.0 * this.star.getScale(), 0.2);
		}
	}

	/** A ring of it goes out behind as it lets go. */
	private void rings(final Vec3 at) {
		Vec3 ahead = Vec3.directionFromRotation(0.0F, this.star.getYRot());
		Vec3 aside = new Vec3(ahead.z, 0.0, -ahead.x);
		this.puts(ParticleTypes.SONIC_BOOM, at.subtract(ahead.scale(5.0)), 0.1, Vec3.ZERO);
		for (int i = 0; i < 28; i++) {
			double turn = i * Math.PI / 14.0;
			Vec3 out = aside.scale(Math.cos(turn)).add(0.0, Math.sin(turn), 0.0);
			this.puts(i % 2 == 0 ? ParticleTypes.CLOUD : ParticleTypes.SOUL_FIRE_FLAME, at.subtract(ahead.scale(4.0)).add(out.scale(2.2)), 0.1, out.scale(0.34).subtract(ahead.scale(0.16)));
		}
	}

	private void feet(final Body now) {
		float scale = this.star.getScale();
		for (Leg leg : now.gait.legs) {
			if (leg.struck <= 0.0F || now.airborne) {
				continue;
			}
			Vec3 at = new Vec3(leg.x * scale, leg.y * scale, leg.z * scale);
			this.say(at, StarSounds.STEP, 0.95F + 0.06F * leg.struck);
			this.star.shaken(Math.min(0.2F, 0.03F + leg.struck * 0.07F));
			this.star.scuff(at.x, at.y, at.z, 3 + (int) (leg.struck * 5.0F), 0.6 * scale, 0.06);
		}
	}

	private void say(final Vec3 at, final SoundEvent sound, final float pitch) {
		if (!this.star.isSilent()) {
			this.star.level().playLocalSound(at.x, at.y, at.z, sound, SoundSource.HOSTILE, 1.0F, pitch, false);
		}
	}

	/** The same from where it is settled, for what nobody there can work out for themselves. */
	static void says(final Level level, final Vec3 at, final SoundEvent sound, final float pitch) {
		level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, 1.0F, pitch);
	}
}
