package life.shizune.mistinn.dragon;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.ParryService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A white dragon that thinks for itself against a hunter who does not: one who always fights the same way, blow for blow,
 * so that whatever changes from one fight to the next is of the dragon's making. What it settles on, what comes of it and
 * how much there was to mind at once is written down.
 */
public final class DragonSpar {
	/** How a hunter fights. */
	public enum Style {
		/** Rolls to their left as every blow falls, and stays by its breast. */
		LEFT,
		/** Rolls to their left the moment they see it move, long before anything falls. */
		EARLY_LEFT,
		/** The same, to their right. */
		EARLY_RIGHT,
		/** Stands their ground behind a guard. */
		GUARD,
		/** Keeps twenty blocks off, and round it goes. */
		FAR,
		/** Cuts at whatever is near, and rolls only of every third blow. */
		GREEDY
	}

	/** Something it settled on: when, at what distance, and what came of it. */
	public static final class Choice {
		public final int at;
		public final DragonMove move;
		public final String told;
		public final double far;
		/** Where it was aimed, from where the hunter stood, along the way they roll. */
		public final double toward;
		public int hits;

		Choice(final int at, final DragonMove move, final String told, final double far, final double toward) {
			this.at = at;
			this.move = move;
			this.told = told;
			this.far = far;
			this.toward = toward;
		}
	}

	/** All that it thinks with. */
	public static final List<String> THINKS = List.of("dragon/DragonMind", "dragon/DragonThought", "dragon/DragonGuess", "dragon/DragonHeat", "dragon/DragonComing", "dragon/DragonSight",
		"dragon/DragonIntent", "dragon/DragonPloys", "dragon/DragonLikes", "dragon/DragonVolley", "dragon/DragonSteps", "dragon/DragonRepertoire", "dragon/DragonQuarry", "dragon/DragonPeril",
		"dragon/DragonDeeds", "dragon/DragonTurns", "dragon/DragonWill", "dragon/DragonReach", "dragon/WhiteDragon", "boss/Study", "boss/PlayerModel", "boss/Lesson", "boss/Habits");

	private static final List<BlockPos> CLEAR = new CopyOnWriteArrayList<>();
	private static final int ROLLS = 12;
	/** How far a blade goes, and how long somebody who has been struck does not cut, in ticks. */
	private static final double CUTS = 3.5;
	private static final int DAZED = 16;
	/** The breath a cut of a longsword takes. */
	private static final float CUT = 11.0F;
	private static final double ROLLED = 4.6;
	/** How long before a blow falls a hunter who sees it coming rolls, in seconds. */
	private static final float LEAD = 0.18F;
	/** How long after it begins one who does not wait for the blow rolls. */
	private static final float EARLY = 0.35F;

	public final WhiteDragon dragon;
	public final ServerPlayer hunter;
	public final Style style;
	public final List<Choice> choices = new ArrayList<>();
	public final List<String> wrong = new ArrayList<>();
	/** All there was to see on every tick of it, and who else came into it. */
	public final List<String> seen = new ArrayList<>();
	public final List<String> strangers = new ArrayList<>();
	private final Map<DragonMove, Integer> hits = new EnumMap<>(DragonMove.class);
	private final Vec3 middle;
	private int tick;
	private int rolling;
	private Vec3 rolls = Vec3.ZERO;
	private int doing = -1;
	private int answered;
	private int blows;
	private int swings;
	private int units;
	private int most;
	private int open;
	private final boolean[] opens = new boolean[200];
	private double least = 1.0;
	private int idle;
	private int longest;
	private int struck;
	private long struckAt = -1000;
	private final List<Long> thinks = new ArrayList<>();
	private double heads;
	private final Set<Integer> sent = new HashSet<>();
	private int up;
	private int busy;
	private int highest;
	/** Ticks on which the hunter could have cut at it, and how a cut told there, all of them together. */
	private int within;
	private int strikesAgain;
	private float harm;
	private int every;
	private int cutsAgain;
	private int breathes;
	private float breath = StaminaService.MAX;
	private double tells;

	public DragonSpar(final WhiteDragon dragon, final ServerPlayer hunter, final Style style) {
		this.dragon = dragon;
		this.hunter = hunter;
		this.style = style;
		this.middle = dragon.position();
		dragon.will().mind.tells((thought, chosen, intent) -> {
			this.again(thought);
			DragonSight sight = thought.sight();
			double gone = (chosen.stride - 1.0F) * chosen.move.clip.at(Channel.GO_AHEAD, chosen.move.clip.length);
			Vec3 at = sight.world(chosen.x, chosen.z + gone);
			Vec3 from = sight.world(sight.stand().x(), sight.stand().z());
			Vec3 faces = sight.world(sight.stand().x() - sight.stand().awayX(), sight.stand().z() - sight.stand().awayZ());
			double toward = DragonReach.of(chosen.move).size() <= 1 ? 0.0 : at.subtract(from).dot(this.side(faces, from));
			this.choices.add(new Choice(this.tick, chosen.move, String.format(Locale.ROOT, "%s %s near %.1f round %.0f | %s", intent, chosen, sight.near(), sight.round(),
				thought.options().stream().filter(each -> each != chosen).limit(5).map(DragonThought.Option::toString).toList()), sight.near(), toward));
		});
	}

	/**
	 * What it would do about somebody who stands where this hunter does, had they always answered this way: how far to their left of them it means it, and
	 * what it is. Nothing is done about it, and nothing is remembered of it.
	 */
	public Meant would(final Response always, final int early) {
		WhiteDragon dragon = this.dragon;
		ServerPlayer hunter = this.hunter;
		DragonQuarry foe = new DragonQuarry(hunter, DragonQuarry.SIGHT);
		long now = dragon.level().getGameTime();
		for (int i = 40; i >= 0; i--) {
			foe.watch(now - i, DragonQuarry.nearest(dragon, hunter.position()));
		}
		for (DragonMove move : DragonMove.values()) {
			float[] when = DragonStrikes.when(move);
			if (when == null) {
				continue;
			}
			for (int i = 0; i < 6; i++) {
				String family = DragonRepertoire.family(move);
				int windup = Math.round(when[0] * 20.0F);
				if (always.roll()) {
					foe.model().learnRoll(family, early, windup - early);
				}
				foe.model().at(4.0, false);
				foe.model().learn(family, always);
			}
		}
		DragonSight sight = DragonSight.of(dragon, foe, dragon.will().field(), now);
		DragonThought thought = dragon.will().mind.about(sight);
		while (!thought.on()) {
			// it takes as long as it takes
			continue;
		}
		DragonThought.Option best = thought.best(-9.0);
		double gone = (best.stride - 1.0F) * best.move.clip.at(Channel.GO_AHEAD, best.move.clip.length);
		double leftX = -sight.stand().awayZ();
		double leftZ = sight.stand().awayX();
		double left = (best.x - sight.stand().x()) * leftX + (best.z + gone - sight.stand().z()) * leftZ;
		return new Meant(best.move, left, thought.options().stream().limit(4).map(DragonThought.Option::toString).toList().toString());
	}

	/** What it would do: the move, how far to their left of them it is meant, and the best few it had to choose from. */
	public record Meant(DragonMove move, double left, String told) {
	}

	/** Has it think the same thing through twice more: both have to come to the same, and in no more time than a tick can spare. */
	private void again(final DragonThought thought) {
		thought.options().stream().filter(each -> each.move.staged()).forEach(each -> this.wrong.add(this.tick + ": it thinks of doing what is only for a scene: " + each));
		String[] came = new String[2];
		for (int i = 0; i < came.length; i++) {
			DragonThought anew = thought.anew();
			boolean done = false;
			while (!done) {
				long from = System.nanoTime();
				done = anew.on();
				this.thinks.add(System.nanoTime() - from);
			}
			came[i] = anew.options().toString();
		}
		DragonThought.Option chosen = thought.best(-9.0);
		DragonComing blow = chosen == null ? null : DragonComing.of(chosen.move, chosen.x, chosen.z, chosen.stride, chosen.lane, this.dragon.fed());
		if (blow != null && !DragonGuess.leaves(blow, thought.sight().stand(), thought.sight()::inside)) {
			this.wrong.add(this.tick + ": there is no way out of " + chosen);
		}
		if (!came[0].equals(came[1])) {
			this.wrong.add(this.tick + ": thought through again it is not the same: " + came[0] + " and " + came[1]);
		}
	}

	/** The way to the hunter's left as they face it. */
	private Vec3 side(final Vec3 faces, final Vec3 at) {
		Vec3 off = faces.subtract(at).multiply(1.0, 0.0, 1.0);
		Vec3 to = off.length() < 0.01 ? this.in() : off.normalize();
		Vec3 left = new Vec3(to.z, 0.0, -to.x);
		return this.style == Style.EARLY_RIGHT ? left.scale(-1.0) : left;
	}

	/** The way in to the middle of it for somebody who is under it already. */
	private Vec3 in() {
		double[] at = DragonSight.local(this.dragon.position(), this.dragon.getYRot(), this.hunter.position());
		double[] off = DragonSight.off(at[0], at[1]);
		return SaltFire.from(Vec3.ZERO, this.dragon.getYRot(), -off[0], -off[1]);
	}

	/** Has it fight. */
	public void begins(final int ahead) {
		DragonHeat.learn().join();
		this.dragon.rouse(3, ahead, 1.0F);
		this.hunter.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100000, 2, false, false));
	}

	/** Nothing that lives about there comes into being on a ground that is fought on, from before the fight until the world is shut. */
	public static synchronized void keepsClear(final BlockPos middle) {
		if (CLEAR.isEmpty()) {
			ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
				if (entity instanceof Mob && !(entity instanceof WhiteDragon) && !(entity instanceof BareFlame) && !(entity instanceof DragonAlly)
					&& CLEAR.stream().anyMatch(each -> each.closerThan(entity.blockPosition(), 96.0))) {
					Mistinn.LOGGER.info("[spar] {} is not let on to the ground", entity.getType());
					entity.discard();
				}
			});
		}
		CLEAR.add(middle.immutable());
	}

	/** Nobody else comes into it: what lives wild about there, or was left there the last time, is put out before it can take a hand. */
	private void alone(final ServerLevel level) {
		for (LivingEntity each : level.getEntitiesOfClass(LivingEntity.class, new AABB(this.middle, this.middle).inflate(64.0), one -> one != this.dragon && !(one instanceof Player)
			&& !(one instanceof BareFlame) && !(one instanceof DragonAlly))) {
			Mistinn.LOGGER.info("[spar] {} is put out of it on tick {}", each.getType(), this.tick);
			this.strangers.add(each.getType() + " on " + this.tick + " at " + each.position().subtract(this.middle));
			each.discard();
		}
	}

	/** One tick of the hunter. */
	public void goes(final ServerLevel level) {
		this.tick++;
		this.alone(level);
		DragonQuarry seen = this.dragon.will().mind.of(this.hunter);
		if (seen != null && seen.struck() != this.struckAt) {
			this.struckAt = seen.struck();
			this.struck++;
			this.strikesAgain = this.tick + DAZED;
			Choice last = this.choices.isEmpty() ? null : this.choices.getLast();
			if (last != null) {
				last.hits++;
				this.hits.merge(last.move, 1, Integer::sum);
			}
		}
		BodyService.restoreAll(this.hunter);
		WoundService.clearAll(this.hunter);
		// where a blow lands on them and whether it opens are rolled for, by their own body: the same rolls every time, so that all that is left is the dragon
		this.hunter.getRandom().setSeed(this.tick);
		this.hunter.setHealth(this.hunter.getMaxHealth());
		StaminaService.restore(this.hunter, 100.0F);
		Vec3 at = this.hunter.position();
		Vec3 near = DragonQuarry.nearest(this.dragon, at);
		Vec3 to = near.subtract(at).multiply(1.0, 0.0, 1.0);
		double far = to.length();
		this.answers(level, near, at);
		Vec3 step = Vec3.ZERO;
		if (this.rolling > 0) {
			this.rolling--;
			step = this.rolls.scale(ROLLED / ROLLS);
		} else {
			double wants = this.style == Style.FAR ? 20.0 : 2.0;
			Vec3 way = far < 0.01 ? this.in() : to.scale(1.0 / far);
			if (Math.abs(far - wants) > 1.0) {
				step = way.scale(Math.signum(far - wants) * 0.2);
			}
			if (this.style == Style.FAR) {
				step = step.add(new Vec3(way.z, 0.0, -way.x).scale(0.14));
			}
			if (this.style == Style.GREEDY && far < 3.2 && this.tick % 14 == 0) {
				this.hunter.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
			}
		}
		Vec3 next = at.add(step);
		if (next.subtract(this.middle).horizontalDistance() > 37.0) {
			next = this.middle.add(next.subtract(this.middle).multiply(1.0, 0.0, 1.0).normalize().scale(37.0));
		}
		Vec3 faces = near.subtract(next);
		this.hunter.snapTo(next.x, this.middle.y, next.z, (float) (Mth.atan2(-faces.x, faces.z) * Mth.RAD_TO_DEG), 0.0F);
		this.hunter.setOnGround(true);
		this.reaches();
		this.counts();
		this.sees();
	}

	/** The hunter does about its blows whatever it is that they always do. */
	private void answers(final ServerLevel level, final Vec3 near, final Vec3 at) {
		if (this.dragon.times() != this.doing) {
			this.doing = this.dragon.times();
			this.answered = 0;
		}
		List<DragonStrikes.Swing> all = DragonStrikes.swings(this.dragon.doing());
		boolean lamp = false;
		for (GhostFire fire : level.getEntitiesOfClass(GhostFire.class, this.hunter.getBoundingBox().inflate(4.0), each -> each.state() == GhostFire.State.SENT)) {
			lamp |= fire.isAlive();
		}
		boolean early = this.style == Style.EARLY_LEFT || this.style == Style.EARLY_RIGHT;
		boolean blow = this.answered < (early ? Math.min(1, all.size()) : all.size()) && this.dragon.moment() >= (early ? EARLY : all.get(this.answered).from() - LEAD);
		if (blow) {
			this.answered++;
			this.blows++;
		}
		if (!blow && !lamp || this.rolling > 0) {
			return;
		}
		if (this.style == Style.GUARD) {
			ParryService.forget(this.hunter);
			ParryService.raise(this.hunter);
		} else if (this.style != Style.GREEDY || this.blows % 3 == 0) {
			this.rolls = this.side(near, at);
			this.rolling = ROLLS;
			RollService.request(this.hunter, (float) (Mth.atan2(-this.rolls.x, this.rolls.z) * Mth.RAD_TO_DEG));
		}
	}

	/** Whether they could be cutting at it now: on their feet, not just struck, and some of it no further off than a blade goes. */
	private void reaches() {
		if (this.tick >= this.breathes) {
			this.breath = Math.min(StaminaService.MAX, this.breath + StaminaService.REGEN);
		}
		if (this.rolling > 0 || this.tick < this.strikesAgain) {
			return;
		}
		Vec3 eye = this.hunter.getEyePosition();
		double least = CUTS;
		DragonQuarter at = null;
		for (DragonOmen.Spot spot : DragonOmen.spots(this.dragon)) {
			double far = Math.sqrt(spot.box().distanceToSqr(eye));
			if (far < least) {
				least = far;
				at = spot.quarter();
			}
		}
		if (at != null) {
			this.within++;
			this.tells += at.tells;
			this.cuts(at);
		}
	}

	/** One blow of theirs for real, as often as their arms and their breath let them, if this is a fight to the end. */
	private void cuts(final DragonQuarter at) {
		if (this.harm <= 0.0F || this.tick < this.cutsAgain || this.breath < CUT) {
			return;
		}
		this.cutsAgain = this.tick + this.every;
		this.breath -= CUT;
		this.breathes = this.tick + StaminaService.REGEN_DELAY;
		this.dragon.damageCooldownTime = 0;
		this.dragon.struckAt((ServerLevel) this.dragon.level(), this.dragon.damageSources().playerAttack(this.hunter), at, this.harm);
	}

	/** From here on they cut at it in earnest: this hard, and once in so many ticks at the most. */
	public void inEarnest(final float hard, final int apart) {
		this.harm = hard;
		this.every = apart;
	}

	/** How long it has gone on, in ticks, and how far it has come. */
	public int lasted() {
		return this.tick;
	}

	private void sees() {
		Vec3 at = this.dragon.position().subtract(this.middle);
		Vec3 theirs = this.hunter.position().subtract(this.middle);
		StringBuilder fires = new StringBuilder();
		for (GhostFire each : this.dragon.fires().about()) {
			Vec3 there = each.position().subtract(this.middle);
			fires.append(String.format(Locale.ROOT, " %s %s(%.4f %.4f %.4f)", each.state(), each.lamp(), there.x, there.y, there.z));
		}
		this.seen.add(String.format(Locale.ROOT, "%s %.3f at %.5f %.5f %.5f yaw %.4f health %.3f | hunter %.5f %.5f %.5f struck %d rolling %d swings %d | laid %d%s", this.dragon.doing(),
			this.dragon.moment(), at.x, at.y, at.z, this.dragon.getYRot(), this.dragon.getHealth(), theirs.x, theirs.y, theirs.z, this.struck, this.rolling, this.swings,
			this.dragon.will().peril.laid(), fires));
	}

	/** Where this fight and another first came apart, and what was seen of either there. */
	public String apart(final DragonSpar other) {
		int most = Math.min(this.seen.size(), other.seen.size());
		for (int i = 0; i < most; i++) {
			if (!this.seen.get(i).equals(other.seen.get(i))) {
				return "first apart on " + i + ": [" + this.seen.get(i) + "] and [" + other.seen.get(i) + "]; before that [" + (i == 0 ? "" : this.seen.get(i - 1))
					+ "]; strangers " + this.strangers + " and "
					+ other.strangers;
			}
		}
		return "never apart in what is seen; strangers " + this.strangers + " and " + other.strangers;
	}

	private void counts() {
		int now = this.dragon.will().peril.units();
		this.units += now;
		this.most = Math.max(this.most, now);
		if (now > DragonPeril.MOST) {
			this.wrong.add(this.tick + ": " + now + " things to mind at once, doing " + this.dragon.doing());
		}
		if (this.dragon.position().subtract(this.middle).horizontalDistance() > 36.0 && !this.dragon.aloft()) {
			this.wrong.add(this.tick + ": it has gone off the ground, " + this.dragon.doing());
		}
		Vec3 head = this.dragon.where("head");
		if (this.dragon.getY() - this.middle.y > 2.5) {
			this.up++;
			this.highest = Math.max(this.highest, this.up);
		} else {
			this.up = 0;
		}
		boolean reach = !this.dragon.aloft() && this.low();
		this.heads += this.dragon.where("jaw").y - this.middle.y;
		int slot = this.tick % this.opens.length;
		if (this.opens[slot]) {
			this.open--;
		}
		this.opens[slot] = reach;
		if (reach) {
			this.open++;
		}
		if (this.tick > this.opens.length && !this.dragon.aloft()) {
			this.least = Math.min(this.least, this.open / (double) this.opens.length);
		}
		for (GhostFire fire : this.dragon.level().getEntitiesOfClass(GhostFire.class, this.dragon.getBoundingBox().inflate(60.0), each -> each.state() == GhostFire.State.SENT)) {
			this.sent.add(fire.getId());
		}
		this.busy += this.dragon.doing() == DragonMove.NONE || this.dragon.doing().idle() ? 0 : 1;
		this.idle = this.dragon.doing() == DragonMove.NONE || this.dragon.doing().idle() ? this.idle + 1 : 0;
		this.longest = Math.max(this.longest, this.idle);
		if (Double.isNaN(head.x)) {
			this.wrong.add(this.tick + ": it is nowhere");
		}
	}

	/** Whether somebody on their feet could get a blade to its head now, wherever they stood. */
	private boolean low() {
		return this.dragon.where("jaw").y - this.middle.y < 4.6 || this.dragon.where("head").y - this.middle.y < 4.6;
	}

	/** What there is to say of it all. */
	public String told() {
		StringBuilder all = new StringBuilder();
		Map<DragonMove, Integer> times = new EnumMap<>(DragonMove.class);
		this.thinks.sort(Long::compare);
		if (!this.thinks.isEmpty()) {
			all.append(String.format(Locale.ROOT, "thinks %.2f ms a tick, %.2f at the ninety-ninth, over %.1f ticks; ", this.thinks.get(this.thinks.size() / 2) / 1.0E6,
				this.thinks.get(this.thinks.size() * 99 / 100) / 1.0E6, this.thinks.size() / 2.0 / this.choices.size()));
		}
		this.choices.forEach(each -> times.merge(each.move, 1, Integer::sum));
		all.append(String.format(Locale.ROOT, "%s: %d ticks, %d chosen, struck %d, most at once %d, on the whole %.2f, open least %.2f, jaw at %.1f, ", this.style, this.tick, this.choices.size(),
			this.struck, this.most, this.units / (double) this.tick, this.least, this.heads / this.tick));
		long threats = this.choices.stream().filter(each -> DragonPeril.last(each.move) > 0.0F || DragonPloys.sends(each.move) || each.move == DragonMove.SHAKE).count();
		all.append(String.format(Locale.ROOT, "within reach %.2f, telling %.2f, ", this.within / (double) this.tick, this.tells / Math.max(1, this.within)));
		all.append(String.format(Locale.ROOT, "up longest %d, idle longest %d, busy %.2f, threats a minute %.1f, lamps a minute %.1f%n", this.highest, this.longest, this.busy / (double) this.tick,
			threats * 1200.0 / this.tick, this.sent.size() * 1200.0 / this.tick));
		all.append("  ").append(times).append(System.lineSeparator()).append("  hits ").append(this.hits).append(System.lineSeparator());
		for (Choice each : this.choices) {
			all.append(String.format(Locale.ROOT, "  %5d %s aside %.1f%s%n", each.at, each.told, each.toward, each.hits > 0 ? " HIT " + each.hits : ""));
		}
		return all.toString();
	}

	/** How long it kept off the ground at the longest, in ticks. */
	public int highest() {
		return this.highest;
	}

	/** How much of the time it was at something. */
	public double busy() {
		return this.busy / (double) this.tick;
	}

	/** How much of the time they could have been cutting at it. */
	public double reached() {
		return this.within / (double) Math.max(1, this.tick);
	}

	/** How many different things it did, whichever side it did them to. */
	public int kinds() {
		return (int) this.choices.stream().map(each -> DragonRepertoire.family(each.move)).distinct().count();
	}

	/** What share of all it did the commonest of them was. */
	public double oftenest() {
		Map<String, Integer> times = new HashMap<>();
		this.choices.forEach(each -> times.merge(DragonRepertoire.family(each.move), 1, Integer::sum));
		return times.values().stream().mapToInt(Integer::intValue).max().orElse(0) / (double) Math.max(1, this.choices.size());
	}

	/** What a tick's thinking came to, all but the slowest in a hundred, in milliseconds. */
	public double slowest() {
		return this.thinks.isEmpty() ? 0.0 : this.thinks.get(this.thinks.size() * 99 / 100) / 1.0E6;
	}

	/** What share of all that it struck with was one of these. */
	public double share(final DragonMove... of) {
		List<String> these = Arrays.stream(of).map(DragonRepertoire::family).toList();
		long struck = this.choices.stream().filter(each -> DragonStrikes.when(each.move) != null).count();
		return this.choices.stream().filter(each -> these.contains(DragonRepertoire.family(each.move))).count() / (double) Math.max(1, struck);
	}

	/** Clears the ground: the next fight on it is to find it as this one did. */
	public void ends(final ServerLevel level) {
		level.getEntitiesOfClass(GhostFire.class, this.dragon.getBoundingBox().inflate(90.0)).forEach(GhostFire::discard);
		this.dragon.discard();
		level.getServer().getPlayerList().remove(this.hunter);
	}

	/** Whether there is anything in a class, or in those within it, that chance could come of. */
	public static boolean throwsDice(final String name) {
		try (InputStream in = DragonSpar.class.getResourceAsStream("/life/shizune/mistinn/" + name + ".class")) {
			String all = new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
			return all.contains("Random") || all.contains("random") || all.contains("shuffle");
		} catch (IOException gone) {
			throw new UncheckedIOException(gone);
		}
	}

	public int struck() {
		return this.struck;
	}

	/** The longest it did nothing but walk and look, in ticks. */
	public int longest() {
		return this.longest;
	}

	/** The least of any ten seconds on the ground that its head or breast could be got at. */
	public double least() {
		return this.least;
	}
}
