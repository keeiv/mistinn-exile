package life.shizune.mistinn.star;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.wits.Coming;
import life.shizune.mistinn.wits.Guess;
import life.shizune.mistinn.wits.Quarry;
import life.shizune.mistinn.wits.Strike;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A starwake that thinks for itself against a hunter who always fights the same way, and all there is to tell of how that went. */
public final class StarSpar {
	/** How a hunter fights. */
	public enum Style {
		/** Rolls to their left as every blow falls, and not before, and cuts at it in between. */
		PATIENT,
		/** Rolls the moment they see it move, whatever that was, and does nothing more about it. */
		EARLY,
		/** Rolls the moment they see it move, but for when the light on it goes out: then they wait for that to come back, and roll as it does. */
		WATCHES,
		/** Keeps at it with something heavy: runs in on it as it draws breath, and stands and strikes it as it comes by. */
		MEETS,
		/** Is in the middle of a roll just as the light on it comes back, and rolls again as soon as anybody can. */
		TUMBLES,
		/** Runs straight off from it as soon as it moves. */
		RUNS,
		/** Stands behind a guard. */
		GUARD,
		/** Keeps twenty blocks off, and round it goes. */
		FAR,
		/** Cuts at whatever is near, and rolls only of every third blow. */
		GREEDY,
		/** Stays where they are. */
		STAYS
	}

	/** All that it thinks with. */
	public static final List<String> THINKS = List.of("star/StarMind", "star/StarThought", "star/StarThought$Option", "star/StarSight", "star/StarIntent", "star/StarSteps", "star/StarRepertoire",
		"star/StarWill", "star/StarKnows", "star/StarBlows", "star/StarPilot", "star/StarWounds", "star/StarThought$Found", "star/Starwake");

	/** Something it settled on: when, what, and how often that struck them. */
	private static final class Choice {
		private final int at;
		private final StarMove move;
		private final String told;
		private int hits;

		Choice(final int at, final StarMove move, final String told) {
			this.at = at;
			this.move = move;
			this.told = told;
		}
	}

	private static final int ROLLS = 12;
	private static final double ROLLED = 4.6;
	private static final float LEAD = 0.18F;
	private static final float EARLY_AT = 0.35F;
	private static final int DAZED = 16;
	/** No roll before this long after the last has begun, in ticks. */
	private static final int AGAIN = 15;
	/** How far a blade comes from the eyes of whoever swings it. */
	private static final double REACH = 3.6;
	/** How far from where it began they go after it. */
	private static final double LEASH = 36.0;

	public final Starwake star;
	public final ServerPlayer hunter;
	public final Style style;
	private final float harm;
	private final Vec3 middle;
	private final List<Choice> choices = new ArrayList<>();
	public final List<String> wrong = new ArrayList<>();
	private final Map<StarMove, Integer> began = new EnumMap<>(StarMove.class);
	private int tick;
	private int rolling;
	private int rolledAt = -AGAIN;
	private Vec3 rolls = Vec3.ZERO;
	private int doing = -1;
	private int counted = -1;
	private int answered;
	/** When what it is doing gets to where the hunter stood as it began, in seconds. */
	private float comes;
	private int blows;
	private int idle;
	private int longest;
	private int busy;
	private int struck;
	private long struckAt = -1000;
	private int cutsAgain;
	private int cuts;
	/** For how many ticks it was in the air, how long at the most in one go, and how often it went up. */
	private int aloft;
	private int flight;
	private int flown;
	private int flights;
	/** For how many ticks a blade would have come to it, and for how long in one go at the most it would not. */
	private int near;
	private int off;
	private int farOff;
	private int farOffBy;
	private Vec3 mark = Vec3.ZERO;
	private int marked;
	private int noticed;
	private final StringBuilder track = new StringBuilder();

	public StarSpar(final Starwake star, final ServerPlayer hunter, final Style style, final float harm) {
		this.star = star;
		this.hunter = hunter;
		this.style = style;
		this.harm = harm;
		this.middle = star.position();
		StarKnows.BLOWS.learn().join();
		star.will().mind().tells((sight, chosen, intent) -> {
			Coming blow = chosen.blow();
			if (blow != null && !Guess.leaves(blow, sight.stand(), sight::inside)) {
				this.wrong.add(this.tick + ": there is no way out of " + chosen);
			}
			this.comes = blow == null ? 0.0F : blow.comes(Guess.way(Response.STAY, sight.stand(), blow.first(), true));
			this.choices.add(new Choice(this.tick, chosen.move, intent + " " + chosen + String.format(Locale.ROOT, " near %.1f round %.0f gas %d comes %.2f", sight.near(), sight.round(),
				star.gas(), this.comes)));
		});
	}

	public void begins() {
		this.hunter.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100000, 2, false, false));
	}

	/** One tick of the hunter. */
	public void goes(final ServerLevel level) {
		this.tick++;
		Quarry seen = this.star.will().mind().of(this.hunter);
		if (seen != null && seen.struckAt() != this.struckAt) {
			this.struckAt = seen.struckAt();
			this.struck++;
			this.cutsAgain = this.tick + DAZED;
			if (!this.choices.isEmpty()) {
				this.choices.getLast().hits++;
			}
		}
		BodyService.restoreAll(this.hunter);
		WoundService.clearAll(this.hunter);
		this.hunter.getRandom().setSeed(this.tick);
		this.hunter.setHealth(this.hunter.getMaxHealth());
		StaminaService.restore(this.hunter, 100.0F);
		this.counts();
		Vec3 at = this.hunter.position();
		Vec3 near = Quarry.nearest(this.star, at);
		Vec3 to = near.subtract(at).multiply(1.0, 0.0, 1.0);
		double far = to.length();
		this.cuts(level);
		if (this.style == Style.STAYS) {
			this.faces(at, near);
			return;
		}
		this.answers(near, at);
		Vec3 step = Vec3.ZERO;
		Vec3 way = far < 0.01 ? this.in() : to.scale(1.0 / far);
		if (this.rolling > 0) {
			this.rolling--;
			step = this.rolls.scale(ROLLED / ROLLS);
		} else if (this.style == Style.RUNS && !this.star.doing().idle() && this.star.moment() > EARLY_AT) {
			step = way.scale(-0.27);
		} else {
			boolean draws = this.style == Style.MEETS && this.star.doing() == StarMove.INTAKE;
			double wants = this.style == Style.FAR ? 20.0 : draws ? 1.0 : 2.0;
			if (Math.abs(far - wants) > 1.0) {
				step = way.scale(Math.signum(far - wants) * (draws ? 0.28 : 0.2));
			}
			if (this.style == Style.FAR) {
				step = step.add(new Vec3(way.z, 0.0, -way.x).scale(0.14));
			}
		}
		Vec3 next = at.add(step);
		if (next.subtract(this.middle).horizontalDistance() > LEASH) {
			next = this.middle.add(next.subtract(this.middle).multiply(1.0, 0.0, 1.0).normalize().scale(LEASH));
		}
		this.faces(new Vec3(next.x, this.middle.y, next.z), near);
	}

	/** The way in to the middle of it for somebody who is under it already. */
	private Vec3 in() {
		double[] at = StarSight.local(this.star.position(), this.star.getYRot(), this.hunter.position());
		double[] off = StarSight.off(at[0], at[1]);
		return StarSight.world(Vec3.ZERO, this.star.getYRot(), -off[0], -off[1]);
	}

	private void faces(final Vec3 at, final Vec3 what) {
		Vec3 off = what.subtract(at);
		this.hunter.snapTo(at.x, at.y, at.z, (float) (Mth.atan2(-off.x, off.z) * Mth.RAD_TO_DEG), 0.0F);
		this.hunter.setDeltaMovement(Vec3.ZERO);
		this.hunter.setOnGround(true);
	}

	/** How far what is nearest of it is from the eyes of the hunter. */
	private double far() {
		Vec3 eyes = this.hunter.getEyePosition();
		double least = Double.MAX_VALUE;
		for (AABB part : this.star.spread()) {
			least = Math.min(least, part.distanceToSqr(eyes));
		}
		return Math.sqrt(least);
	}

	private void cuts(final ServerLevel level) {
		if (this.rolling > 0 || this.tick < this.cutsAgain || this.star.gone() || this.far() > REACH || this.harm <= 0.0F || this.style == Style.GUARD) {
			return;
		}
		this.cuts++;
		this.cutsAgain = this.tick + 14;
		this.hunter.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
		this.star.damageCooldownTime = 0;
		this.star.hurtServer(level, this.star.damageSources().playerAttack(this.hunter), this.harm);
	}

	/** The hunter does about its blows whatever it is that they always do. */
	private void answers(final Vec3 near, final Vec3 at) {
		if (this.star.times() != this.doing) {
			this.doing = this.star.times();
			this.answered = 0;
		}
		StarMove move = this.star.doing();
		List<Strike.Swing> all = move.swings();
		if (this.style == Style.RUNS || all.isEmpty() || this.style == Style.MEETS && this.star.wounds().meets()) {
			return;
		}
		boolean early = this.style == Style.EARLY || (this.style == Style.WATCHES || this.style == Style.TUMBLES) && move.lights() <= 0.0F;
		if ((this.style == Style.WATCHES || this.style == Style.TUMBLES) && move.later() != move && this.star.moment() < EARLY_AT + 0.15F) {
			// it is not told apart any sooner from what it may be
			return;
		}
		float when = this.style == Style.TUMBLES && move.lights() > 0.0F ? move.lights() - 0.1F : early ? EARLY_AT : this.style == Style.WATCHES && move.lights() > 0.0F ? move.lights() + EARLY_AT
			: (this.answered == 0 ? move == StarMove.COMET ? StarWill.STRIKES : this.comes : all.get(Math.min(this.answered, all.size() - 1)).from()) - LEAD;
		if (this.style == Style.TUMBLES && move.lights() > 0.0F && this.answered == 1 && this.tick - this.rolledAt >= RollService.COOLDOWN) {
			// and does the best there is left to do about that
			this.rolls(near, at);
			return;
		}
		if (this.answered >= (early ? 1 : all.size()) || this.star.moment() < when) {
			return;
		}
		this.rolls(near, at);
	}

	private void rolls(final Vec3 near, final Vec3 at) {
		this.answered++;
		this.blows++;
		if (this.rolling > 0 || this.tick - this.rolledAt < (this.style == Style.TUMBLES ? RollService.COOLDOWN : AGAIN)) {
			return;
		}
		if (this.style == Style.GUARD) {
			ParryService.forget(this.hunter);
			ParryService.raise(this.hunter);
		} else if (this.style != Style.GREEDY || this.blows % 3 == 0) {
			Vec3 off = near.subtract(at).multiply(1.0, 0.0, 1.0);
			Vec3 to = off.length() < 0.01 ? this.in() : off.normalize();
			this.rolls = new Vec3(to.z, 0.0, -to.x);
			this.rolling = ROLLS;
			this.rolledAt = this.tick;
			RollService.request(this.hunter, (float) (Mth.atan2(-this.rolls.x, this.rolls.z) * Mth.RAD_TO_DEG));
		}
	}

	private void counts() {
		StarMove now = this.star.doing();
		boolean waits = now.idle() && !this.star.aloft();
		this.busy += waits ? 0 : 1;
		this.idle = waits ? this.idle + 1 : 0;
		this.longest = Math.max(this.longest, this.idle);
		if (this.star.times() != this.counted) {
			this.counted = this.star.times();
			this.began.merge(now, 1, Integer::sum);
		}
		if (now == StarMove.GONE) {
			this.marked = this.star.aimed().equals(this.mark) ? this.marked : this.tick;
			this.mark = this.star.aimed();
		} else if (now == StarMove.COMET && this.noticed == 0 && this.star.moment() >= StarWill.STRIKES) {
			this.noticed = this.tick - this.marked;
		}
		boolean up = this.star.high() > 0.8F;
		this.aloft += up ? 1 : 0;
		this.flights += up && this.flight == 0 ? 1 : 0;
		this.flight = up ? this.flight + 1 : 0;
		this.flown = Math.max(this.flown, this.flight);
		boolean reached = !this.star.gone() && this.far() <= REACH;
		this.near += reached ? 1 : 0;
		this.off = reached ? 0 : this.off + 1;
		if (this.off > this.farOff) {
			this.farOff = this.off;
			this.farOffBy = this.tick;
		}
		if (this.star.aloft() && this.tick % 4 == 0) {
			double[] at = StarSight.local(this.star.position(), this.star.getYRot(), this.hunter.position());
			this.track.append(String.format(Locale.ROOT, "%d:%s %.0f,%.0f v%.0f h%.1f  ", this.tick, now, at[0], at[1], this.star.getDeltaMovement().horizontalDistance() * 20.0, this.star.high()));
		}
		if (Double.isNaN(this.star.where("head").x)) {
			this.wrong.add(this.tick + ": it is nowhere");
		}
	}

	/** What there is to say of it all. */
	public String told() {
		StringBuilder all = new StringBuilder(String.format(Locale.ROOT,
			"%s: %d ticks, %d chosen, struck %d, idle longest %d, busy %.2f, health left %.2f, aloft %.2f (longest %d, %d flights), within reach %.2f (off %d at most, by %d), "
				+ "%d cuts, brought down %d, late %d of %d, kinds %d, oftenest %.2f%n ",
			this.style, this.tick, this.choices.size(), this.struck, this.longest, this.busy(), this.star.getHealth() / this.star.getMaxHealth(), this.aloft(), this.flown, this.flights,
				this.within(), this.farOff, this.farOffBy,
			this.cuts, this.star.wounds().downs(), this.late(), this.timed(), this.kinds(), this.oftenest()));
		Map<String, int[]> times = new java.util.TreeMap<>();
		this.choices.forEach(each -> {
			int[] sum = times.computeIfAbsent(each.move.side(true).name(), key -> new int[2]);
			sum[0]++;
			sum[1] += each.hits > 0 ? 1 : 0;
		});
		times.forEach((name, sum) -> all.append(String.format(Locale.ROOT, " %s %d/%d", name, sum[1], sum[0])));
		all.append(System.lineSeparator()).append("  began ").append(this.began);
		for (Choice each : this.choices) {
			all.append(String.format(Locale.ROOT, "%n  %5d%s %s", each.at, each.hits > 0 ? " HIT " + each.hits : "", each.told));
		}
		return all.append(System.lineSeparator()).append("  track ").append(this.track).toString();
	}

	public double busy() {
		return this.busy / (double) this.tick;
	}

	public int longest() {
		return this.longest;
	}

	/** How often a wall or a tree brought it up short, or it was brought down. */
	public int crashes() {
		return this.did(StarMove.STAGGER) + this.did(StarMove.SHOT_LEFT) + this.did(StarMove.SHOT_RIGHT) + this.did(StarMove.FALL_LEFT) + this.did(StarMove.FALL_RIGHT);
	}

	public int struck() {
		return this.struck;
	}

	/** What share of the time it was in the air, and for how long at the most, in ticks. */
	public double aloft() {
		return this.aloft / (double) this.tick;
	}

	public int flown() {
		return this.flown;
	}

	public int flights() {
		return this.flights;
	}

	/** What share of the time a blade would have come to it, and for how long in one go it would not, in ticks. */
	public double within() {
		return this.near / (double) this.tick;
	}

	public int farOff() {
		return this.farOff;
	}

	/** How often it did the later of two things that begin alike, and how often either. */
	public int late() {
		return (int) this.choices.stream().filter(each -> each.move.lights() > 0.0F).count();
	}

	public int timed() {
		return (int) this.choices.stream().filter(each -> each.move.lights() > 0.0F || each.move.later() != each.move).count();
	}

	/** How often the later of them struck. */
	public int lateHits() {
		return (int) this.choices.stream().filter(each -> each.move.lights() > 0.0F && each.hits > 0).count();
	}

	/** How often it began on this. */
	public int did(final StarMove move) {
		return this.began.getOrDefault(move, 0);
	}

	/** How long there was between its having settled where it comes down out of the sky and its being there, in ticks. */
	public int noticed() {
		return this.noticed;
	}

	public int chosen() {
		return this.choices.size();
	}

	/** All it settled on, in order: the same fight fought twice is told the same way. */
	public List<String> tale() {
		return this.choices.stream().map(each -> each.at + " " + each.told).toList();
	}

	public int kinds() {
		return (int) this.choices.stream().map(each -> each.move.side(true)).distinct().count();
	}

	/** What share of all it did the commonest of them was. */
	public double oftenest() {
		Map<StarMove, Integer> sums = new HashMap<>();
		this.choices.forEach(each -> sums.merge(each.move.side(true), 1, Integer::sum));
		return sums.values().stream().mapToInt(Integer::intValue).max().orElse(0) / (double) Math.max(1, this.choices.size());
	}

	public void ends(final ServerLevel level) {
		this.star.discard();
		level.getServer().getPlayerList().remove(this.hunter);
	}
}
