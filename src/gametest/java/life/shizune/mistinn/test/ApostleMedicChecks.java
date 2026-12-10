package life.shizune.mistinn.test;

import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.path.ApostleBody;
import life.shizune.mistinn.path.ApostleChoice.Situation;
import life.shizune.mistinn.path.ApostleHurt;
import life.shizune.mistinn.path.ApostleKit;
import life.shizune.mistinn.path.ApostleMedic;
import life.shizune.mistinn.path.ApostleMedic.Ledger;
import life.shizune.mistinn.path.ApostleMedic.Need;
import life.shizune.mistinn.path.ApostleMedic.Way;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.Floored;
import net.minecraft.util.RandomSource;

/**
 * How 3412 tends their wounds ({@link ApostleMedic}), checked on paper: nothing is wanted for a whole body; pills
 * come first and are not taken twice; the kit goes to the part whose loss costs most; the last needle is kept; the
 * time for it is found, made, or done without; and however the fight goes, what the needle and the kit give back
 * comes to an end.
 */
final class ApostleMedicChecks {
	private static final float WHOLE = BodyPart.MAX * BodyPart.values().length;

	private ApostleMedicChecks() {
	}

	static void run() {
		nothingIsWantedWhole();
		pillsFirstAndNotTwice();
		theKitGoesWhereItCountsMost();
		theLastNeedleIsKept();
		theTimeIsFoundMadeOrDoneWithout();
		whatIsGivenBackComesToAnEnd();
		theyAreQuickerThanAnyHunter();
		aFloorIsOverLyingAndUp();
		whatIsSeenAndHeardOfIt();
		whatIsSeenOfTheOnePutDown();
	}

	private static Ledger spar() {
		return new Ledger(2, 2, WHOLE * 0.4F);
	}

	private static Situation seen(final double distance, final boolean ready) {
		return new Situation(distance, 3.3, true, PlayerAction.IDLE, 100.0F, ready ? 40 : 2, 12, 0.0, 0, false, 0.6);
	}

	private static void nothingIsWantedWhole() {
		check(ApostleMedic.want(Body.FULL, 0L, 0, false, spar()) == null, "a whole body wants nothing");
		check(ApostleMedic.want(Body.FULL, 0L, 0, false, new Ledger(9, 9, WHOLE)) == null, "however much they carry");
		Body grazed = Body.FULL.with(BodyPart.TORSO, 60.0F).with(BodyPart.LEFT_LEG, 55.0F);
		check(ApostleMedic.want(grazed, 0L, 1, false, spar()) == null, "nor does one only grazed, with one small wound bleeding");
	}

	private static void pillsFirstAndNotTwice() {
		Body leg = Body.FULL.with(BodyPart.LEFT_LEG, 0.0F);
		check(ApostleMedic.want(leg, 0L, 0, false, spar()) == Need.PILLS, "a leg gone: pills first");
		check(ApostleMedic.want(leg, 1500L, 0, false, spar()) == Need.SURGERY, "numbed already, the kit, and no more pills");
		check(ApostleMedic.want(leg, 1500L, 0, false, new Ledger(0, 2, 0.0F)) == null, "and with nothing left to give, nothing");
		Ledger taken = spar();
		taken.swallow();
		taken.swallow();
		taken.swallow();
		check(taken.pills() == 0, "two pills carried are two taken, and no more: " + taken.pills());
		check(ApostleMedic.want(leg, 0L, 0, false, taken) == Need.SURGERY, "the pills gone, the leg is felt and the kit is what is left");
		check(ApostleMedic.want(leg, 0L, 0, false, new Ledger(0, 0, 0.0F)) == null, "and with neither, they go on on it as it is");
	}

	private static void theKitGoesWhereItCountsMost() {
		Body both = Body.FULL.with(BodyPart.TORSO, 0.0F).with(BodyPart.RIGHT_ARM, 0.0F).with(BodyPart.LEFT_LEG, 0.0F);
		Ledger ledger = spar();
		check(ApostleMedic.worst(both, ledger) == BodyPart.RIGHT_ARM, "the arm that holds the weapon before anything");
		check(ApostleMedic.worst(both.with(BodyPart.RIGHT_ARM, 24.0F), ledger) == BodyPart.LEFT_LEG, "then a leg");
		check(ApostleMedic.worst(Body.FULL.with(BodyPart.TORSO, 0.0F), ledger) == BodyPart.TORSO, "the chest when it is all there is");
		check(ApostleMedic.want(Body.FULL, 0L, 0, true, ledger) == Need.SURGERY, "and a strap that is killing its limb comes off before anything");
	}

	private static void theLastNeedleIsKept() {
		Body half = BodyService.mend(ApostleBody.apply(Body.FULL, BodyService.Hit.WHOLE, WHOLE * 0.5F), 0.0F);
		check(ApostleMedic.want(half, 1500L, 0, false, new Ledger(2, 2, WHOLE)) == Need.INJECT, "at half, with two needles, one is used");
		check(ApostleMedic.want(half, 1500L, 0, false, new Ledger(1, 1, WHOLE)) == null, "with one, it is kept");
		Body low = ApostleBody.apply(Body.FULL, BodyService.Hit.WHOLE, WHOLE * 0.75F);
		check(ApostleMedic.want(low, 1500L, 0, false, new Ledger(1, 1, WHOLE)) == Need.INJECT, "until it is badly needed");
		check(ApostleMedic.want(low, 1500L, 0, false, new Ledger(0, 2, WHOLE)) == null, "and none is none");
	}

	private static void theTimeIsFoundMadeOrDoneWithout() {
		int pills = ApostleMove.PILLS.length;
		int kit = ApostleMove.SURGERY.length;
		check(ApostleMedic.way(pills, seen(12.0, true), ApostleHurt.WHOLE, true, 0.0, 0) == Way.NOW, "a hunter far off is time enough for pills");
		check(ApostleMedic.way(kit, seen(6.0, true), ApostleHurt.WHOLE, true, 0.0, 0) == Way.POUNCE, "not for the kit: across the gap and onto them");
		check(ApostleMedic.way(kit, seen(2.5, true), ApostleHurt.WHOLE, true, 0.0, 0) == Way.BARGE, "from close, the shoulder");
		ApostleHurt oneLeg = ApostleHurt.of(Body.FULL.with(BodyPart.LEFT_LEG, 0.0F), false);
		check(ApostleMedic.way(kit, seen(6.0, true), oneLeg, true, 0.0, 0) == Way.BACK_OFF, "on one leg nothing is crossed: a step back");
		check(ApostleMedic.way(kit, seen(6.0, true), ApostleHurt.WHOLE, false, 0.0, 0) == Way.BACK_OFF, "nor so soon after the last try");
		check(ApostleMedic.way(kit, seen(6.0, true), ApostleHurt.WHOLE, false, 0.0, 2) == Way.WAIT, "and after two steps back for nothing, the fight goes on");
		Situation tending = new Situation(4.0, 3.3, true, PlayerAction.TREAT, 100.0F, 40, 12, 0.0, 0, false, 0.6);
		check(ApostleMedic.way(pills, tending, ApostleHurt.WHOLE, true, 0.0, 0) == Way.NOW, "a hunter whose own hands are full is time enough");
		Situation near = seen(7.8, true);
		check(ApostleMedic.way(pills, near, ApostleHurt.WHOLE, false, 0.0, 0) == Way.NOW && ApostleMedic.way(pills, near, ApostleHurt.WHOLE, false, 1.0, 0) != Way.NOW,
			"struck at it before, they want more room than they did");
	}

	private static void whatIsGivenBackComesToAnEnd() {
		for (float share : new float[] {0.4F, 0.6F}) {
			Ledger ledger = new Ledger(share > 0.5F ? 3 : 2, share > 0.5F ? 3 : 2, WHOLE * share);
			RandomSource random = RandomSource.create(41L);
			Body body = Body.FULL;
			float given = 0.0F;
			int mends = 0;
			// the worst fight for it: every part broken again the moment it is brought back, for as long as anything is given
			for (int round = 0; round < 10000; round++) {
				body = ApostleBody.damage(body, BodyPart.values()[random.nextInt(6)], Math.min(body.total() - 6.0F, 20.0F + random.nextFloat() * 60.0F));
				Need need = ApostleMedic.want(body, 1500L, 0, false, ledger);
				if (need == Need.SURGERY) {
					BodyPart part = ApostleMedic.worst(body, ledger);
					float back = ledger.revive(part);
					check(back >= Ledger.LEAST, "a revival is worth the kit or is not made: " + back);
					body = body.with(part, back);
					given += back;
					mends++;
				} else if (need == Need.INJECT) {
					float dose = ledger.inject();
					body = BodyService.mend(body, dose);
					given += dose;
					mends++;
				}
				if (body.total() < 12.0F) {
					// stood back up to be knocked down again: the worst a fight could do
					body = Body.FULL;
				}
			}
			check(given <= WHOLE * share + 0.01F, "never more than the fight allows: " + given + " of " + WHOLE * share);
			check(mends <= 24, "and in no more than a handful of mendings: " + mends);
			check(ApostleMedic.want(Body.FULL.with(BodyPart.RIGHT_ARM, 0.0F), 1500L, 0, false, ledger) == null, "after which the kit and the needle are done");
		}
		Ledger ledger = new Ledger(0, 2, WHOLE);
		float first = ledger.revive(BodyPart.LEFT_LEG);
		float second = ledger.revive(BodyPart.LEFT_LEG);
		float third = ledger.revive(BodyPart.LEFT_LEG);
		check(first == 24.0F && second < first && third < second && ledger.revive(BodyPart.LEFT_LEG) == 0.0F,
			"the same part comes back weaker each time, and then not at all: " + first + " " + second + " " + third);
	}

	private static void theyAreQuickerThanAnyHunter() {
		check(ApostleMove.PILLS.treated() * 2 <= life.shizune.mistinn.medical.PainkillerItem.USE_TICKS + 2, "pills in half a hunter's time or less: " + ApostleMove.PILLS.treated());
		check(ApostleMove.INJECT.treated() * 2 <= life.shizune.mistinn.medical.InjectorItem.USE_TICKS, "the needle too: " + ApostleMove.INJECT.treated());
		check(ApostleMove.STRAP.treated() * 2 <= life.shizune.mistinn.medical.TourniquetItem.USE_TICKS, "and the strap: " + ApostleMove.STRAP.treated());
		check(ApostleMove.SURGERY.treated() * 2 <= life.shizune.mistinn.medical.SurgeryKitItem.USE_TICKS, "and the kit: " + ApostleMove.SURGERY.treated());
		for (ApostleMove move : ApostleMove.values()) {
			check(!move.treats() || move.hits.isEmpty() && move.immuneFrom < 0, move.id + " is done with empty hands and nothing to hide behind");
		}
	}

	private static void aFloorIsOverLyingAndUp() {
		check(Floored.lying(0.0F, 60) == 0.0F && Floored.lying(Floored.FALL_TICKS, 60) == 1.0F, "over in a moment");
		check(Floored.lying(30.0F, 60) == 1.0F, "lying while it lasts");
		check(Floored.lying(60.0F - Floored.RISE_TICKS / 2.0F, 60) == 0.5F && Floored.lying(60.0F, 60) == 0.0F, "and up again at the end of it");
	}

	private static void whatIsSeenAndHeardOfIt() {
		for (ApostleMove move : ApostleMove.values()) {
			if (move.treats()) {
				check(ApostleKit.held(move) != null, move.id + " is done with the thing itself in the free hand");
				check(ApostleKit.OUT < move.treated(), move.id + " has it out before it is used");
				check(ApostleKit.heard(move, move.treated()) != null, move.id + " is heard as it takes hold");
			} else {
				check(ApostleKit.held(move) == null, move.id + " fills no hand");
			}
			if (move.treats() || move.floors() || move == ApostleMove.TREAT_BROKEN) {
				Clip clip = Clip.find("apostle/" + move.id);
				check(clip != null, move.id + " has its clip");
					check(clip.number("length", 0.0F) == move.length, move.id + " is as long drawn as it is done: " + clip.number("length", 0.0F));
				// tending themself, they do it differently on a hunter they brought down, and beside one they knocked over
				for (String where : move.floors() ? new String[0] : move.treats() ? new String[] {"_on", "_by"} : new String[] {"_on"}) {
					Clip there = Clip.find("apostle/" + move.id + where);
					check(there != null && there.number("length", 0.0F) == move.length, move.id + where + " has its clip, as long as it is done");
					check(there.flag("planted"), move.id + where + " stands on its own feet");
				}
			}
		}
	}

	private static void whatIsSeenOfTheOnePutDown() {
		for (String how : new String[] {"floored/pinned", "floored/felled"}) {
			Clip fall = Clip.find(how + "_fall");
			Clip held = Clip.find(how + "_held");
			Clip rise = Clip.find(how + "_rise");
			check(fall != null && held != null && rise != null, how + " has its going over, its lying and its getting up");
			check(fall.number("length", 0.0F) >= Floored.FALL_TICKS, how + " goes over for as long as the fall is: " + fall.number("length", 0.0F));
			check(rise.number("length", 0.0F) == Floored.RISE_TICKS, how + " gets up in the time there is for it: " + rise.number("length", 0.0F));
			// cut from the tick the blow lands: still on their feet, already struck
			check(Math.abs(fall.at("root.pitch", 0.0F)) < 20.0F && Math.abs(fall.at("root.pitch", 1.0F) + 90.0F) < 1.0F, how + " begins on their feet and ends on their back");
			check(Math.abs(rise.at("root.pitch", 0.0F) + 90.0F) < 1.0F && Math.abs(rise.at("root.pitch", 1.0F)) < 8.0F, how + " gets up from their back onto their feet");
			for (String track : new String[] {"root.pitch", "root.y", "root.z", "limbs.head_x", "limbs.right_arm_x", "limbs.left_arm_x", "limbs.right_leg_x", "limbs.left_leg_x"}) {
				check(Math.abs(held.at(track, 0.0F) - held.at(track, 1.0F)) < 0.01F, how + " lies in a loop without a seam: " + track);
				float step = track.startsWith("root.") && !track.equals("root.pitch") ? 0.03F : 3.0F;
				check(Math.abs(fall.at(track, 1.0F) - held.at(track, 0.0F)) < step, how + " lies as the fall left them: " + track + " " + fall.at(track, 1.0F) + " to "
					+ held.at(track, 0.0F));
			}
		}
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
	}
}
