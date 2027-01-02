package life.shizune.mistinn.rouge;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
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
import net.minecraft.world.phys.Vec3;

/** A rougeveil that thinks for itself against a hunter who always fights the same way, and all there is to tell of how that went. */
public final class RougeSpar {
	/** How a hunter fights. */
	public enum Style {
		/** Rolls to their left as every blow falls, and not before, and cuts at it in between. */
		PATIENT,
		/** Rolls the moment they see it move, whatever that was, and does nothing more about it. */
		EARLY,
		/** Rolls as soon as they see it move, sees that it has thought better of it, and answers that as well as anybody could. */
		QUICK,
		/** Takes a step aside as if to get out of the way, and cuts at it in the moment that it thinks better of what it was doing. */
		SEER,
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
	public static final List<String> THINKS = List.of("rouge/RougeMind", "rouge/RougeThought", "rouge/RougeThought$Option", "rouge/RougeSight", "rouge/RougeIntent", "rouge/RougeSteps",
		"rouge/RougeRepertoire", "rouge/RougeFork", "rouge/RougeFork$Gone",
		"rouge/RougeWill", "rouge/RougeAlone", "rouge/RougeHollows", "rouge/RougeHollow", "rouge/RougeFlowers", "rouge/RougeTails", "rouge/RougeKnows", "rouge/RougeWounds",
		"rouge/RougeBlows", "rouge/Rougeveil");

	/** Something it settled on: when, what, whether it went over to it from something else, and how often that struck them. */
	private static final class Choice {
		private final int at;
		private final RougeMove move;
		private final boolean turned;
		private final String told;
		private int hits;

		Choice(final int at, final RougeMove move, final boolean turned, final String told) {
			this.at = at;
			this.move = move;
			this.turned = turned;
			this.told = told;
		}
	}

	private static final int ROLLS = 12;
	private static final double ROLLED = 4.6;
	private static final float LEAD = 0.18F;
	private static final float EARLY_AT = 0.35F;
	private static final double CUTS = 3.6;
	private static final int DAZED = 16;
	/** No roll before this long after the last has begun, in ticks. */
	private static final int AGAIN = 15;

	public final Rougeveil rouge;
	public final ServerPlayer hunter;
	public final Style style;
	private final float harm;
	private final Vec3 middle;
	private final List<Choice> choices = new ArrayList<>();
	public final List<String> wrong = new ArrayList<>();
	private final Map<RougeMove, Integer> began = new EnumMap<>(RougeMove.class);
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
	private int flowered;
	private long struckAt = -1000;
	private int cutsAgain;
	private int opened;
	private int hollows;
	private int most;
	private long slowest;
	private int dark;
	/** The least time there ever was between its flower lighting and the first of a blow, in seconds. */
	private float notice = 9.0F;
	private boolean lit;
	private int litAt;

	public RougeSpar(final Rougeveil rouge, final ServerPlayer hunter, final Style style, final float harm) {
		this.rouge = rouge;
		this.hunter = hunter;
		this.style = style;
		this.harm = harm;
		this.middle = rouge.position();
		RougeKnows.BLOWS.learn().join();
		rouge.will().mind().tells((sight, chosen, turned, intent) -> {
			Coming blow = chosen.blow();
			if (blow != null && !Guess.leaves(blow, sight.stand(), sight::inside)) {
				this.wrong.add(this.tick + ": there is no way out of " + chosen);
			}
			this.comes = blow == null ? 0.0F : blow.comes(Guess.way(life.shizune.mistinn.boss.Response.STAY, sight.stand(), blow.first(), true));
			this.choices.add(new Choice(this.tick, chosen.move, turned, intent + (turned ? " OVER TO " : " ") + chosen
				+ String.format(Locale.ROOT, " near %.1f round %.0f", sight.near(), sight.round())));
		});
	}

	public void begins() {
		this.hunter.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100000, 2, false, false));
	}

	/** One tick of the hunter. */
	public void goes(final ServerLevel level) {
		this.tick++;
		Quarry seen = this.rouge.will().mind().of(this.hunter);
		if (seen != null && seen.struckAt() != this.struckAt) {
			this.struckAt = seen.struckAt();
			this.struck++;
			this.flowered += this.rouge.doing().strikes() ? 0 : 1;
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
		Vec3 near = Quarry.nearest(this.rouge, at);
		Vec3 to = near.subtract(at).multiply(1.0, 0.0, 1.0);
		double far = to.length();
		this.cuts(level, far);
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
		} else if (this.style == Style.RUNS && !this.rouge.doing().idle() && this.rouge.moment() > EARLY_AT) {
			step = way.scale(-0.27);
		} else if (this.style == Style.SEER && this.rouge.doing().fork() > 0.0F && !this.rouge.will().mind().turned() && this.rouge.moment() > EARLY_AT
			&& this.rouge.moment() < this.rouge.doing().fork()) {
			step = new Vec3(way.z, 0.0, -way.x).scale(0.27);
		} else {
			double wants = this.style == Style.FAR ? 20.0 : 2.0;
			if (Math.abs(far - wants) > 1.0) {
				step = way.scale(Math.signum(far - wants) * 0.2);
			}
			if (this.style == Style.FAR) {
				step = step.add(new Vec3(way.z, 0.0, -way.x).scale(0.14));
			}
		}
		Vec3 next = at.add(step);
		if (next.subtract(this.middle).horizontalDistance() > 37.0) {
			next = this.middle.add(next.subtract(this.middle).multiply(1.0, 0.0, 1.0).normalize().scale(37.0));
		}
		this.faces(new Vec3(next.x, this.middle.y, next.z), near);
	}

	/** The way in to the middle of it for somebody who is under it already. */
	private Vec3 in() {
		double[] at = RougeSight.local(this.rouge.position(), this.rouge.getYRot(), this.hunter.position());
		double[] off = RougeSight.off(at[0], at[1]);
		return RougeSight.world(Vec3.ZERO, this.rouge.getYRot(), -off[0], -off[1]);
	}

	private void faces(final Vec3 at, final Vec3 what) {
		Vec3 off = what.subtract(at);
		this.hunter.snapTo(at.x, at.y, at.z, (float) (Mth.atan2(-off.x, off.z) * Mth.RAD_TO_DEG), 0.0F);
		this.hunter.setDeltaMovement(Vec3.ZERO);
		this.hunter.setOnGround(true);
	}

	private void cuts(final ServerLevel level, final double far) {
		if (this.rolling > 0 || this.tick < this.cutsAgain || far > CUTS || this.harm <= 0.0F || this.style == Style.GUARD || this.style == Style.SEER && !this.rouge.will().mind().caught()) {
			return;
		}
		this.cutsAgain = this.tick + 14;
		this.hunter.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
		this.rouge.damageCooldownTime = 0;
		this.rouge.hurtServer(level, this.rouge.damageSources().playerAttack(this.hunter), this.harm);
	}

	/** The hunter does about its blows whatever it is that they always do. */
	private void answers(final Vec3 near, final Vec3 at) {
		if (this.rouge.times() != this.doing) {
			this.doing = this.rouge.times();
			this.answered = 0;
		}
		RougeMove move = this.rouge.doing();
		List<Strike.Swing> all = move.swings();
		boolean over = this.rouge.will().mind().turned();
		if (this.style == Style.RUNS || this.style == Style.EARLY && over) {
			// whoever goes by the first look of a thing has gone by that, and takes it that this was all
			return;
		}
		boolean early = this.style == Style.EARLY || (this.style == Style.QUICK || this.style == Style.SEER) && !over;
		if (move == RougeMove.SHAM && this.answered == 0 && this.rouge.moment() >= EARLY_AT && (this.style == Style.EARLY || this.style == Style.QUICK)) {
			this.rolls(near, at);
			return;
		}
		if (this.answered >= (early ? Math.min(1, all.size()) : all.size()) || this.rouge.moment() < (early ? EARLY_AT : (this.answered == 0 ? this.comes : all.get(this.answered).from()) - LEAD)) {
			return;
		}
		if (this.style == Style.SEER && !over && move.fork() > 0.0F && this.rouge.moment() < move.fork() + 0.1F) {
			return;
		}
		this.rolls(near, at);
	}

	private void rolls(final Vec3 near, final Vec3 at) {
		this.answered++;
		this.blows++;
		if (this.rolling > 0 || this.tick - this.rolledAt < AGAIN) {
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
		RougeMove now = this.rouge.doing();
		boolean waits = now.idle();
		this.busy += waits ? 0 : 1;
		this.idle = waits ? this.idle + 1 : 0;
		this.longest = Math.max(this.longest, this.idle);
		this.opened += this.rouge.open() ? 1 : 0;
		this.hollows = Math.max(this.hollows, this.rouge.will().hollows().count());
		this.most = Math.max(this.most, this.rouge.lit());
		boolean lit = this.rouge.means();
		if (this.rouge.times() != this.counted) {
			this.counted = this.rouge.times();
			this.began.merge(now, 1, Integer::sum);
			this.lit = false;
		}
		if (lit && !this.lit && now.strikes()) {
			this.notice = Math.min(this.notice, now.when()[0] - Math.max(0.0F, this.rouge.moment() - 0.05F));
		}
		this.lit = lit;
		float[] when = now.strikes() ? now.when() : null;
		this.dark += when != null && !lit && this.rouge.moment() > when[0] && this.rouge.moment() < when[1] ? 1 : 0;
		if (Double.isNaN(this.rouge.where("head").x)) {
			this.wrong.add(this.tick + ": it is nowhere");
		}
	}

	/** What there is to say of it all. */
	public String told() {
		StringBuilder all = new StringBuilder(String.format(Locale.ROOT, "%s: %d ticks, %d chosen, struck %d (%d by flowers), "
				+ "idle longest %d, busy %.2f, health left %.2f, went over %d and told %d, seen through %d, "
				+ "tails %d, open %.2f, others %d, notice %.2f, dark %d, kinds %d, oftenest %.2f%n ",
			this.style, this.tick, this.choices.size(), this.struck, this.flowered, this.longest, this.busy(), this.rouge.getHealth() / this.rouge.getMaxHealth(), this.turned(), this.fooled(),
			this.found(), this.most, this.opened / (double) this.tick, this.hollows, this.notice, this.dark, this.kinds(), this.oftenest()));
		Map<String, int[]> times = new java.util.TreeMap<>();
		this.choices.forEach(each -> {
			int[] sum = times.computeIfAbsent(each.move.family().substring(10) + (each.turned ? "*" : ""), key -> new int[2]);
			sum[0]++;
			sum[1] += each.hits > 0 ? 1 : 0;
		});
		times.forEach((name, sum) -> all.append(String.format(Locale.ROOT, " %s %d/%d", name, sum[1], sum[0])));
		all.append(System.lineSeparator()).append("  began ").append(this.began);
		for (Choice each : this.choices) {
			all.append(String.format(Locale.ROOT, "%n  %5d%s %s", each.at, each.hits > 0 ? " HIT " + each.hits : "", each.told));
		}
		return all.toString();
	}

	public double busy() {
		return this.busy / (double) this.tick;
	}

	public int longest() {
		return this.longest;
	}

	public int struck() {
		return this.struck;
	}

	/** How often it went over to something else, and how often that struck them. */
	public int turned() {
		return (int) this.choices.stream().filter(each -> each.turned).count();
	}

	public int fooled() {
		return (int) this.choices.stream().filter(each -> each.turned && each.hits > 0).count();
	}

	/** How often it was seen through. */
	public int found() {
		return this.rouge.wounds().found();
	}

	public double opened() {
		return this.opened / (double) this.tick;
	}

	/** How long there was at the least between its flower lighting and the blow, in seconds; and for how many ticks it ever struck with that dark. */
	public float notice() {
		return this.notice;
	}

	public int dark() {
		return this.dark;
	}

	public int chosen() {
		return this.choices.size();
	}

	/** All it settled on, in order: the same fight fought twice is told the same way. */
	public List<String> tale() {
		return this.choices.stream().map(each -> each.at + " " + each.told).toList();
	}

	public int kinds() {
		return (int) this.choices.stream().map(each -> each.move.family()).distinct().count();
	}

	/** What share of all it did the commonest of them was. */
	public double oftenest() {
		Map<String, Integer> sums = new HashMap<>();
		this.choices.forEach(each -> sums.merge(each.move.family(), 1, Integer::sum));
		return sums.values().stream().mapToInt(Integer::intValue).max().orElse(0) / (double) Math.max(1, this.choices.size());
	}

	public void ends(final ServerLevel level) {
		this.rouge.will().hollows().scatter();
		this.rouge.discard();
		level.getServer().getPlayerList().remove(this.hunter);
	}
}
