package life.shizune.mistinn.test;

import java.util.List;
import java.util.Map;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.path.ApostleBody;
import life.shizune.mistinn.path.ApostleChoice;
import life.shizune.mistinn.path.ApostleChoice.Answer;
import life.shizune.mistinn.path.ApostleChoice.Situation;
import life.shizune.mistinn.path.ApostleHurt;
import life.shizune.mistinn.path.ApostleMove;
import net.minecraft.util.RandomSource;

/**
 * 3412's body ({@link ApostleBody}, {@link ApostleHurt}), checked on paper: a blow takes the same from the body as
 * from the bar, wherever it falls and whatever has already given out; a blow falls where the hunter's eyes are set;
 * whole, nothing about how they choose is changed; and each wound takes what it should and no more.
 */
final class ApostleBodyChecks {
	private static final int DRAWS = 400;
	private static final Map<Response, Double> STANDS = Map.of(Response.STAY, 1.0);

	private ApostleBodyChecks() {
	}

	static void run() {
		aBlowTakesTheSameFromBodyAndBar();
		aBlowFallsWhereTheEyesAreSet();
		wholeNothingChanges();
		eachWoundTakesItsOwn();
		painkillersHideIt();
	}

	private static Situation ready(final double distance) {
		return new Situation(distance, 3.3, true, PlayerAction.IDLE, 100.0F, 40, 12, 0.0, 0, false, 0.6);
	}

	private static RandomSource dice(final long seed) {
		return RandomSource.create(seed * 0x9E3779B97F4A7C15L + 0x632BE59BD9B4E019L);
	}

	private static void aBlowTakesTheSameFromBodyAndBar() {
		RandomSource random = dice(7);
		Body body = Body.FULL;
		float taken = 0.0F;
		// blow after blow on whatever part, long past the first parts giving out
		while (body.total() > 30.0F) {
			float amount = 5.0F + random.nextFloat() * 30.0F;
			BodyPart part = BodyPart.values()[random.nextInt(BodyPart.values().length)];
			float before = body.total();
			body = ApostleBody.damage(body, part, amount);
			float lost = before - body.total();
			check(Math.abs(lost - Math.min(amount, before)) < 0.05F, "a blow of " + amount + " on the " + part.id + " takes that from the whole: " + lost);
			taken += lost;
		}
		check(Math.abs(Body.FULL.total() - taken - body.total()) < 0.5F, "and nothing is lost or made on the way: " + taken);
		Body one = Body.FULL;
		for (int i = 0; i < 12; i++) {
			one = ApostleBody.damage(one, BodyPart.TORSO, 40.0F);
		}
		check(one.total() <= 0.01F && Math.abs(Body.FULL.total() - 12 * 40.0F) < 0.01F, "every blow on one part ends them when the whole is spent, no sooner or later: "
			+ one.total());
		Body all = ApostleBody.apply(Body.FULL, BodyService.Hit.WHOLE, 60.0F);
		check(Math.abs(all.get(BodyPart.HEAD) - 70.0F) < 0.01F && Math.abs(all.total() - 420.0F) < 0.01F, "fire takes from every part alike: " + all.health());
	}

	private static void aBlowFallsWhereTheEyesAreSet() {
		// a hunter of the same height, eyes 1.62 up: wherever the crosshair rests on the body, from near and from far
		for (double flat : new double[] {2.0, 3.0, 4.0}) {
			check(at(1.62, flat) >= 0.8, "on the head, the head, from " + flat + ": " + at(1.62, flat));
			check(at(1.15, flat) >= 0.45 && at(1.15, flat) < 0.8, "on the chest, the body, from " + flat + ": " + at(1.15, flat));
			check(at(0.7, flat) < 0.45, "on the thigh, a leg, from " + flat + ": " + at(0.7, flat));
			check(at(0.3, flat) < 0.45, "on the shin, a leg, from " + flat + ": " + at(0.3, flat));
		}
		check(ApostleBody.aimed(1.62, 2.5, 89.0F, 1.8) >= 0.02 && ApostleBody.aimed(1.62, 2.5, -89.0F, 1.8) <= 0.98, "and never off the body altogether");
	}

	/** Where a blow falls with the crosshair resting {@code high} up the body, {@code flat} off. */
	private static double at(final double high, final double flat) {
		return ApostleBody.aimed(1.62, flat, (float) Math.toDegrees(Math.atan2(1.62 - high, flat)), 1.8);
	}

	private static void wholeNothingChanges() {
		check(ApostleHurt.of(Body.FULL, false) == ApostleHurt.WHOLE, "a whole body takes nothing from the fight");
		Body grazed = Body.FULL.with(BodyPart.LEFT_LEG, 50.0F).with(BodyPart.RIGHT_ARM, 40.0F);
		check(ApostleHurt.of(grazed, false) == ApostleHurt.WHOLE, "nor does one only grazed");
		for (ApostleMove move : ApostleMove.values()) {
			check(ApostleHurt.WHOLE.allows(move), move.id + " can be made whole");
		}
		for (long seed = 0; seed < DRAWS; seed++) {
			Situation s = ready(1.5 + seed % 9);
			check(ApostleChoice.answer(s, 0.8, seed % 3 == 0, dice(seed)) == ApostleChoice.answer(s, 0.8, seed % 3 == 0, ApostleHurt.WHOLE, dice(seed)),
				"whole, a swing is answered as it always was");
			check(ApostleChoice.blow(s, any -> STANDS, any -> 0.5, List.of(), true, dice(seed))
				== ApostleChoice.blow(s, any -> STANDS, any -> 0.5, List.of(), true, ApostleHurt.WHOLE, dice(seed)), "and a blow is picked as it always was");
		}
	}

	private static void eachWoundTakesItsOwn() {
		ApostleHurt leg = ApostleHurt.of(Body.FULL.with(BodyPart.LEFT_LEG, 0.0F), false);
		check(Math.abs(leg.pace() - 0.75) < 1.0E-6 && !leg.springs() && leg.power() == 1.0F && leg.bothHands(), "a leg gone: slower, no leap, the arms as they were");
		ApostleHurt legs = ApostleHurt.of(Body.FULL.with(BodyPart.LEFT_LEG, 0.0F).with(BodyPart.RIGHT_LEG, 0.0F), false);
		check(Math.abs(legs.pace() - 0.5) < 1.0E-6 && legs.roll() <= 0.15, "both gone: half the pace and no roll worth making");
		ApostleHurt sword = ApostleHurt.of(Body.FULL.with(BodyPart.RIGHT_ARM, 0.0F), false);
		check(Math.abs(sword.power() - 0.75F) < 1.0E-6 && !sword.bothHands() && sword.pace() == 1.0 && sword.springs(), "the sword arm gone: lighter blows, one hand");
		ApostleHurt off = ApostleHurt.of(Body.FULL.with(BodyPart.LEFT_ARM, 0.0F), false);
		check(off.guard() < sword.guard() && off.power() > sword.power(), "the other arm gone costs the guard more and the blow less");
		ApostleHurt head = ApostleHurt.of(Body.FULL.with(BodyPart.HEAD, 0.0F), false);
		check(head.late() == 3 && head.pace() == 1.0, "the head struck: everything seen later");
		ApostleHurt chest = ApostleHurt.of(Body.FULL.with(BodyPart.TORSO, 0.0F), false);
		check(Math.abs(chest.breath() - 1.5) < 1.0E-6, "the chest struck: longer over each breath");
		ApostleHurt bad = ApostleHurt.of(Body.FULL.with(BodyPart.LEFT_LEG, 20.0F), false);
		check(bad.pace() < 1.0 && bad.pace() > leg.pace() && bad.springs(), "a leg badly hurt costs less than one gone: " + bad.pace());
		for (long seed = 0; seed < DRAWS; seed++) {
			ApostleMove far = ApostleChoice.blow(ready(8.0), any -> STANDS, any -> 0.5, List.of(), true, leg, dice(seed));
			check(far != ApostleMove.LEAP_CLEAVE && far != ApostleMove.SPEAR_LUNGE, "on one leg nothing is crossed in a bound: " + far);
			ApostleMove near = ApostleChoice.blow(ready(3.4), any -> STANDS, any -> 0.5, List.of(), true, sword, dice(seed));
			check(near != null && (near.style == null || !ApostleHurt.twoHanded(near.style)), "with one arm nothing that takes two is picked up: " + near);
		}
		int rolls = 0;
		int hurtRolls = 0;
		for (long seed = 0; seed < DRAWS; seed++) {
			rolls += ApostleChoice.answer(ready(2.5), 0.8, false, dice(seed)) == Answer.ROLL ? 1 : 0;
			hurtRolls += ApostleChoice.answer(ready(2.5), 0.8, false, leg, dice(seed)) == Answer.ROLL ? 1 : 0;
		}
		check(hurtRolls < rolls, "and a roll is made less often on a leg that has gone: " + hurtRolls + " against " + rolls);
	}

	private static void painkillersHideIt() {
		Body ruined = Body.FULL.with(BodyPart.LEFT_LEG, 0.0F).with(BodyPart.RIGHT_ARM, 0.0F).with(BodyPart.HEAD, 10.0F);
		check(ApostleHurt.of(ruined, true) == ApostleHurt.WHOLE, "numbed, none of it is felt");
		check(ApostleHurt.of(ruined, false) != ApostleHurt.WHOLE, "and all of it is, once that wears off");
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
	}
}
