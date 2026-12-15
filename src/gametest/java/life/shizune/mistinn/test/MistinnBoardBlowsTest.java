package life.shizune.mistinn.test;

import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardPawn;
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

	private static BoardPawn pawn(final GameTestHelper helper, final Board.Side side, final Vec3 at) {
		BoardPawn pawn = MistinnEntities.BOARD_PAWN.create(helper.getLevel(), EntitySpawnReason.EVENT);
		Vec3 there = helper.absoluteVec(at);
		pawn.snapTo(there.x, there.y, there.z, 0.0F, 0.0F);
		pawn.become(side, BoardPawn.Kind.FOOT, 2, 1.0);
		helper.getLevel().addFreshEntity(pawn);
		return pawn;
	}
}
