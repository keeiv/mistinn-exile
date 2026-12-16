package life.shizune.mistinn.test;

import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardGround;
import life.shizune.mistinn.board.BoardPawn;
import life.shizune.mistinn.board.BoardRoutes;
import life.shizune.mistinn.board.BoardSkill;
import life.shizune.mistinn.board.BoardSlot;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/**
 * Blows on the salt board: each counts in full however close behind the last, and none moves what it strikes. A
 * hunter's place has always taken every blow whole and stood its ground; the board's own pieces and pawns now do too.
 */
public final class MistinnBoardBlowsTest {
	/** Two blows from a pawn of the other side in one tick both come off a pawn, and it stays where it stood. */
	@GameTest(maxTicks = 20)
	public void everyBlowCountsAndNoneMoves(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BoardPawn struck = pawn(helper, Board.Side.LAMP, new Vec3(2.5, 2.0, 2.5));
		BoardPawn striker = pawn(helper, Board.Side.BELL, new Vec3(3.5, 2.0, 2.5));
		float whole = struck.getHealth();
		struck.hurtServer(level, level.damageSources().mobAttack(striker), 2.0F);
		struck.hurtServer(level, level.damageSources().mobAttack(striker), 2.0F);
		helper.assertTrue(Math.abs(whole - struck.getHealth() - 4.0F) < 1.0E-3F,
			"the second blow in the same tick counts as the first did: " + whole + " to " + struck.getHealth());
		helper.assertTrue(struck.getDeltaMovement().horizontalDistanceSqr() < 1.0E-8, "and neither pushes it back: " + struck.getDeltaMovement());
		helper.succeed();
	}

	/** A hunter's place hits with its kind's weapon as a piece of that kind does: the weapon's own blow, none for bow and gun. */
	@GameTest(maxTicks = 20)
	public void aHuntersPlaceHoldsItsWeapon(final GameTestHelper helper) {
		double[] want = {6.0, 11.0, 0.0, 0.0, 7.0, 4.0};
		BoardSlot.Kind[] kinds = {BoardSlot.Kind.BLADE, BoardSlot.Kind.SHIELD, BoardSlot.Kind.BOW, BoardSlot.Kind.GUN, BoardSlot.Kind.MENDER, BoardSlot.Kind.SCOUT};
		for (int i = 0; i < kinds.length; i++) {
			double got = BoardSkill.weaponBlow(kinds[i]);
			helper.assertTrue(Math.abs(got - want[i]) < 1.0E-6, kinds[i] + "'s weapon adds " + want[i] + " to a blow: " + got);
		}
		helper.succeed();
	}

	/**
	 * A leap from hard by a heart, where nobody may stand, still carries the one leaping out into its court; one from
	 * open ground stops where the open ground does.
	 */
	@GameTest(maxTicks = 20)
	public void aLeapFromBesideAHeartStillLeaps(final GameTestHelper helper) {
		Vec3 beside = new Vec3(2.0, 0.0, BoardGround.HEART_Z + 0.5);
		Vec3 out = BoardSkill.land(beside, new Vec3(1.0, 0.0, 0.0), 6.0);
		helper.assertTrue(out.distanceTo(beside) > 5.0, "a leap from beside the heart goes its whole way out: " + beside + " -> " + out);
		Vec3 into = BoardSkill.land(beside, new Vec3(-1.0, 0.0, 0.0), 6.0);
		helper.assertTrue(into.x >= beside.x - 1.0E-6, "but one aimed at the heart does not go through it: " + beside + " -> " + into);
		Vec3 court = new Vec3(BoardGround.COURT - 3.0, 0.0, BoardGround.HEART_Z + 0.5);
		Vec3 edge = BoardSkill.land(court, new Vec3(1.0, 0.0, 0.0), 12.0);
		helper.assertTrue(edge.distanceTo(court) < 6.0 && BoardRoutes.free(edge), "a leap stops at the edge of the open ground: " + court + " -> " + edge);
		helper.succeed();
	}

	private static BoardPawn pawn(final GameTestHelper helper, final Board.Side side, final Vec3 at) {
		BoardPawn pawn = MistinnEntities.BOARD_PAWN.create(helper.getLevel(), EntitySpawnReason.EVENT);
		Vec3 there = helper.absoluteVec(at);
		pawn.snapTo(there.x, there.y, there.z, 0.0F, 0.0F);
		pawn.become(side, BoardPawn.Kind.FOOT, 2, 1.0);
		helper.getLevel().addFreshEntity(pawn);
		return pawn;
	}
}
