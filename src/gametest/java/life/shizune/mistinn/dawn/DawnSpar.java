package life.shizune.mistinn.dawn;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.wits.Coming;
import life.shizune.mistinn.wits.Guess;
import life.shizune.mistinn.wits.Path;
import life.shizune.mistinn.wits.Quarry;
import life.shizune.mistinn.wits.Strike;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A dawnmane that thinks for itself against a hunter who always fights the same way, and all there is to tell of how that went. */
public final class DawnSpar {
	/** How a hunter fights. */
	public enum Style {
		/** Rolls to their left as every blow falls, and cuts at it in between. */
		LEFT,
		/** Rolls the moment they see it move. */
		EARLY,
		/** Stands behind a guard. */
		GUARD,
		/** Keeps twenty blocks off, and round it goes. */
		FAR,
		/** Cuts at whatever is near, and rolls only of every third blow. */
		GREEDY,
		/** Lives at its hind legs. */
		BEHIND,
		/** Stays where they are, off the ground or in the water. */
		STAYS
	}

	/** All that it thinks with. */
	public static final List<String> THINKS = List.of("dawn/DawnMind", "dawn/DawnThought", "dawn/DawnThought$Option", "dawn/DawnSight", "dawn/DawnIntent", "dawn/DawnPloys", "dawn/DawnSteps",
		"dawn/DawnRepertoire",
		"dawn/DawnWill", "dawn/DawnAlone", "dawn/DawnPack", "dawn/DawnPrints", "dawn/DawnPrint", "dawn/DawnShade", "dawn/DawnTracks", "dawn/DawnKnows", "dawn/DawnWounds", "dawn/DawnEmbers",
		"dawn/DawnBlows", "dawn/Dawnmane", "wits/Coming", "wits/Guess", "wits/Lie", "wits/Quarry", "wits/Rehearsal", "wits/Sweep", "wits/Way");

	/** Something it settled on: when, what, and what came of it. */
	public static final class Choice {
		public final int at;
		public final DawnMove move;
		public final String told;
		public int hits;
		/** The blow as it was thought of, and where in that the hunter really went, tick by tick, and whether they were rolling. */
		private Coming blow;
		private Vec3 from = Vec3.ZERO;
		private float yaw;
		private final List<double[]> went = new ArrayList<>();

		Choice(final int at, final DawnMove move, final String told) {
			this.at = at;
			this.move = move;
			this.told = told;
		}
	}

	private static final int ROLLS = 12;
	private static final double ROLLED = 4.6;
	private static final float LEAD = 0.18F;
	private static final float EARLY_AT = 0.35F;
	private static final double CUTS = 3.5;
	private static final int DAZED = 16;

	public final Dawnmane dawn;
	public final ServerPlayer hunter;
	public final Style style;
	public final float harm;
	public final List<Choice> choices = new ArrayList<>();
	public final List<String> wrong = new ArrayList<>();
	private final Vec3 middle;
	private int tick;
	private int rolling;
	private Vec3 rolls = Vec3.ZERO;
	private int doing = -1;
	private int counted = -1;
	private int answered;
	private int blows;
	private int idle;
	private int longest;
	private int busy;
	private int struck;
	private long struckAt = -1000;
	private int cutsAgain;
	private int within;
	private int prints;
	private float light;
	private int alight;
	private double closed;
	private double went;
	private Vec3 was;
	private int falls;
	private double highest;
	private double farthest;
	/** How near each thing it did came to somebody who stayed where they were. */
	private final Map<Integer, String> near = new TreeMap<>();
	private final Map<DawnMove, Integer> began = new EnumMap<>(DawnMove.class);

	public DawnSpar(final Dawnmane dawn, final ServerPlayer hunter, final Style style, final float harm) {
		this.dawn = dawn;
		this.hunter = hunter;
		this.style = style;
		this.harm = harm;
		this.middle = dawn.position();
		DawnKnows.BLOWS.learn().join();
		dawn.will().mind().tells((thought, chosen, intent) -> {
			DawnSight sight = thought.sight();
			Coming blow = chosen.blow();
			if (blow != null && !Guess.leaves(blow, sight.stand(), sight::inside)) {
				this.wrong.add(this.tick + ": there is no way out of " + chosen);
			}
			Choice choice = new Choice(this.tick, chosen.move, String.format(Locale.ROOT, "%s %s near %.1f round %.0f | %s", intent, chosen, sight.near(), sight.round(),
				thought.options().stream().filter(each -> each != chosen).limit(4).map(DawnThought.Option::toString).toList()));
			choice.blow = blow;
			choice.from = dawn.position();
			choice.yaw = dawn.getYRot();
			this.choices.add(choice);
		});
	}

	public void begins() {
		this.hunter.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100000, 2, false, false));
	}

	/** What the last blow it thought of should have done to somebody who went as they really did. */
	private static String should(final Choice each) {
		if (each.blow == null || each.went.isEmpty()) {
			return "";
		}
		float harm = each.blow.harm(new Path() {
			@Override
			public void at(final float time, final double[] into) {
				double[] at = each.went.get(Math.clamp((int) (time * 20.0F), 0, each.went.size() - 1));
				into[0] = at[0];
				into[1] = 0.0;
				into[2] = at[1];
			}

			@Override
			public boolean spared(final float time) {
				return each.went.get(Math.clamp((int) (time * 20.0F), 0, each.went.size() - 1))[2] > 0.0;
			}
		}, 0.0);
		double[] at = each.went.get(Math.min(each.went.size() - 1, (int) (each.blow.first() * 20.0F)));
		return String.format(Locale.ROOT, " should %.0f, at %.1f %.1f%s", harm, at[0], at[1], at[2] > 0.0 ? " rolling" : "");
	}

	/** One tick of the hunter. */
	public void goes(final ServerLevel level) {
		this.tick++;
		Quarry seen = this.dawn.will().mind().of(this.hunter);
		if (seen != null && seen.struckAt() != this.struckAt) {
			this.struckAt = seen.struckAt();
			this.struck++;
			this.cutsAgain = this.tick + DAZED;
			if (!this.choices.isEmpty()) {
				this.choices.getLast().hits++;
			}
		}
		if (!this.choices.isEmpty()) {
			Choice last = this.choices.getLast();
			double[] at = DawnSight.local(last.from, last.yaw, this.hunter.position());
			last.went.add(new double[] {at[0], at[1], RollService.rolling(this.hunter) ? 1.0 : 0.0});
		}
		BodyService.restoreAll(this.hunter);
		WoundService.clearAll(this.hunter);
		this.hunter.getRandom().setSeed(this.tick);
		this.hunter.setHealth(this.hunter.getMaxHealth());
		StaminaService.restore(this.hunter, 100.0F);
		this.counts();
		Vec3 at = this.hunter.position();
		Vec3 near = Quarry.nearest(this.dawn, at);
		Vec3 to = near.subtract(at).multiply(1.0, 0.0, 1.0);
		double far = to.length();
		this.cuts(level, far);
		if (this.style == Style.STAYS) {
			Vec3 faces = this.dawn.position().subtract(at);
			this.hunter.snapTo(at.x, at.y, at.z, (float) (Mth.atan2(-faces.x, faces.z) * Mth.RAD_TO_DEG), 0.0F);
			this.hunter.setDeltaMovement(Vec3.ZERO);
			return;
		}
		this.answers(near, at);
		Vec3 step = Vec3.ZERO;
		if (this.rolling > 0) {
			this.rolling--;
			step = this.rolls.scale(ROLLED / ROLLS);
		} else if (this.style == Style.BEHIND) {
			Vec3 rump = DawnSight.world(this.dawn.position(), this.dawn.getYRot(), 3.4, -5.5).subtract(at).multiply(1.0, 0.0, 1.0);
			step = rump.length() < 0.6 ? Vec3.ZERO : rump.normalize().scale(0.26);
		} else {
			double wants = this.style == Style.FAR ? 20.0 : 2.0;
			Vec3 way = far < 0.01 ? this.in() : to.scale(1.0 / far);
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
		Vec3 faces = near.subtract(next);
		this.hunter.snapTo(next.x, this.middle.y, next.z, (float) (Mth.atan2(-faces.x, faces.z) * Mth.RAD_TO_DEG), 0.0F);
		this.hunter.setOnGround(true);
	}

	/** The way in to the middle of it for somebody who is under it already. */
	private Vec3 in() {
		double[] at = DawnSight.local(this.dawn.position(), this.dawn.getYRot(), this.hunter.position());
		double[] off = DawnSight.off(at[0], at[1]);
		return DawnSight.world(Vec3.ZERO, this.dawn.getYRot(), -off[0], -off[1]);
	}

	private void cuts(final ServerLevel level, final double far) {
		if (this.rolling > 0 || this.tick < this.cutsAgain || far > CUTS || this.dawn.high() > 3.0F) {
			return;
		}
		this.within++;
		if (this.harm > 0.0F && this.style != Style.GUARD) {
			this.cutsAgain = this.tick + 14;
			this.hunter.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
			this.dawn.damageCooldownTime = 0;
			this.dawn.hurtServer(level, this.dawn.damageSources().playerAttack(this.hunter), this.harm);
		}
	}

	/** The hunter does about its blows whatever it is that they always do. */
	private void answers(final Vec3 near, final Vec3 at) {
		if (this.dawn.times() != this.doing) {
			this.doing = this.dawn.times();
			this.answered = 0;
		}
		List<Strike.Swing> all = this.dawn.doing().swings();
		boolean early = this.style == Style.EARLY;
		if (this.answered >= (early ? Math.min(1, all.size()) : all.size()) || this.dawn.moment() < (early ? EARLY_AT : all.get(this.answered).from() - LEAD)) {
			return;
		}
		this.answered++;
		this.blows++;
		if (this.rolling > 0) {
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
			RollService.request(this.hunter, (float) (Mth.atan2(-this.rolls.x, this.rolls.z) * Mth.RAD_TO_DEG));
		}
	}

	private void counts() {
		DawnMove now = this.dawn.doing();
		if (this.style == Style.STAYS && now.when() != null) {
			double least = 99.0;
			String what = "";
			for (Strike.Swing swing : now.swings()) {
				for (Strike.Hard hard : swing.with()) {
					Vec3 at = this.dawn.where(this.dawn.body().pose.bones.find(hard.bone()), new Vector3f(hard.x(), hard.y(), hard.z()));
					double far = Math.sqrt(this.hunter.getBoundingBox().distanceToSqr(at)) - hard.thick();
					if (far < least && this.dawn.moment() >= swing.from() && this.dawn.moment() <= swing.to()) {
						least = far;
						double[] off = DawnSight.local(at, this.dawn.getYRot(), this.hunter.position());
						what = String.format(Locale.ROOT, "%s %s %.1f off at %.2f, %.1f high: they are %.1f %.1f %.1f from it", now, hard.bone(), far, this.dawn.moment(), this.dawn.high(), off[0],
							this.hunter.getY() - at.y, off[1]);
					}
				}
			}
			if (least < 99.0) {
				this.near.merge(this.dawn.times(), what, (one, two) -> off(one) < off(two) ? one : two);
			}
		}
		boolean waits = now.idle();
		this.busy += waits ? 0 : 1;
		this.idle = waits ? this.idle + 1 : 0;
		this.longest = Math.max(this.longest, this.idle);
		this.prints = Math.max(this.prints, this.dawn.prints().count());
		this.light = Math.max(this.light, this.dawn.light());
		this.alight += this.dawn.burning() ? 1 : 0;
		double ring = this.dawn.prints().count() == 0 ? 0.0 : DawnPrints.closed(this.hunter.position(), this.dawn.prints().round(this.hunter.position()));
		this.closed = Math.max(this.closed, ring);
		this.went += this.was == null ? 0.0 : this.dawn.position().subtract(this.was).horizontalDistance();
		this.was = this.dawn.position();
		this.highest = Math.max(this.highest, this.dawn.getY() - this.middle.y);
		this.farthest = Math.max(this.farthest, this.dawn.position().subtract(this.middle).horizontalDistance());
		if (this.dawn.times() != this.counted) {
			this.counted = this.dawn.times();
			this.began.merge(now, 1, Integer::sum);
			this.falls += now == DawnMove.FALL_LEFT || now == DawnMove.FALL_RIGHT ? 1 : 0;
		}
		if (Double.isNaN(this.dawn.where("head").x)) {
			this.wrong.add(this.tick + ": it is nowhere");
		}
	}

	private static double off(final String told) {
		return Double.parseDouble(told.split(" ")[2]);
	}

	/** What there is to say of it all. */
	public String told() {
		StringBuilder all = new StringBuilder();
		Map<String, int[]> times = new TreeMap<>();
		this.choices.forEach(each -> {
			int[] sum = times.computeIfAbsent(each.move.family().substring(9), key -> new int[2]);
			sum[0]++;
			sum[1] += each.hits > 0 ? 1 : 0;
		});
		all.append(String.format(Locale.ROOT, "%s: %d ticks, %d chosen, struck %d, idle longest %d, busy %.2f, within reach %.2f, health left %.2f, "
				+ "prints %d, light %.1f, alight %.2f, ring %.2f, falls %d, high %.1f, strayed %.1f, went %.0f%n",
			this.style, this.tick, this.choices.size(), this.struck, this.longest, this.busy(), this.within / (double) this.tick,
			this.dawn.getHealth() / this.dawn.getMaxHealth(), this.prints, this.light, this.alight / (double) this.tick, this.closed,
			this.falls, this.highest, this.farthest, this.went));
		times.forEach((name, sum) -> all.append(String.format(Locale.ROOT, " %s %d/%d", name, sum[1], sum[0])));
		all.append(System.lineSeparator()).append("  began ").append(this.began).append(System.lineSeparator());
		this.near.values().forEach(each -> all.append("  ").append(each).append(System.lineSeparator()));
		for (Choice each : this.choices) {
			all.append(String.format(Locale.ROOT, "  %5d%s%s %s%n", each.at, each.hits > 0 ? " HIT " + each.hits : "", should(each), each.told));
		}
		return all.toString();
	}

	public double busy() {
		return this.busy / (double) this.tick;
	}

	/** How much of the time they could have been cutting at it. */
	public double within() {
		return this.within / (double) this.tick;
	}

	public int longest() {
		return this.longest;
	}

	public int struck() {
		return this.struck;
	}

	public double highest() {
		return this.highest;
	}

	public int prints() {
		return this.prints;
	}

	public double closed() {
		return this.closed;
	}

	public double alight() {
		return this.alight / (double) this.tick;
	}

	/** All it settled on, in order, as one line: the same fight fought twice is told the same way. */
	public List<String> tale() {
		return this.choices.stream().map(each -> each.at + " " + each.told).toList();
	}

	/** How often it did this, to whichever side. */
	public long times(final DawnMove move) {
		return this.choices.stream().filter(each -> each.move == move || each.move == move.other()).count();
	}

	/** How many different things it did. */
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
		this.dawn.discard();
		level.getServer().getPlayerList().remove(this.hunter);
	}

	/** Whether there is anything in a class that chance could come of. */
	public static boolean throwsDice(final String name) {
		try (InputStream in = DawnSpar.class.getResourceAsStream("/life/shizune/mistinn/" + name + ".class")) {
			String all = new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
			return all.contains("Random") || all.contains("random") || all.contains("shuffle");
		} catch (IOException gone) {
			throw new UncheckedIOException(gone);
		}
	}
}
