package life.shizune.mistinn.test;

import java.util.List;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.ThornChecks;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.thorn.ThornMove;
import life.shizune.mistinn.thorn.Thorncrown;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** How a thorncrown that was sent for ends: it goes down in its own time, whatever it was about, and lies there long enough to be stood over. */
public final class MistinnThornEndTest {
	private static final int STRUCK = 60;
	private static final int LIES = 600;

	private static void ends(final GameTestHelper helper, final int nth, final ThornMove was, final Set<ThornMove> after) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = new BlockPos(-800 + 160 * nth, 200, -23000);
		MockHunter.force(level, middle, 48, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-40, -1, -40), middle.offset(40, -1, 40))) {
			level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
		}
		ServerPlayer hunter = MockHunter.in(level, GameType.SURVIVAL);
		hunter.teleportTo(level, middle.getX() + 0.5, middle.getY(), middle.getZ() + 24.5, Set.of(), 180.0F, 0.0F, true);
		Thorncrown crown = HuntEntities.THORNCROWN.create(level, EntitySpawnReason.COMMAND);
		crown.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		crown.commission(List.of(hunter));
		level.addFreshEntity(crown);
		int[] at = {0};
		StringBuilder told = new StringBuilder();
		ThornMove[] last = {null};
		helper.onEachTick(() -> {
			at[0]++;
			hunter.setHealth(hunter.getMaxHealth());
			if (at[0] == STRUCK - 5) {
				ThornChecks.show(crown, was);
			}
			if (at[0] == STRUCK) {
				crown.hurtServer(level, crown.damageSources().playerAttack(hunter), 100000.0F);
				helper.assertTrue(crown.isDeadOrDying(), "it is not dead");
			}
			if (at[0] >= STRUCK && crown.doing() != last[0]) {
				last[0] = crown.doing();
				told.append(' ').append(at[0] - STRUCK).append(' ').append(last[0]);
			}
			if (at[0] > STRUCK && crown.isRemoved()) {
				int lay = at[0] - STRUCK;
				Mistinn.LOGGER.info("[thorn end] from {}: gone after {} ticks,{}", was, lay, told);
				level.getServer().getPlayerList().remove(hunter);
				MockHunter.force(level, middle, 48, false);
				helper.assertTrue(after.contains(last[0]), "it is not lying down at the end of it: " + told);
				helper.assertTrue(lay >= LIES, "it lies there for no more than " + lay);
				helper.succeed();
			}
		});
	}

	@GameTest(maxTicks = 1200)
	public void itGoesDownFromItsFeet(final GameTestHelper helper) {
		ends(helper, 0, ThornMove.NONE, Set.of(ThornMove.DIES));
	}

	@GameTest(maxTicks = 1200)
	public void itStaysDownIfItWasDown(final GameTestHelper helper) {
		ends(helper, 1, ThornMove.DOWN_LEFT, Set.of(ThornMove.DOWN_LEFT, ThornMove.DOWN_RIGHT));
	}

	@GameTest(maxTicks = 1200)
	public void itGoesDownInTheMiddleOfALeap(final GameTestHelper helper) {
		ends(helper, 2, ThornMove.POUNCE, Set.of(ThornMove.DIES));
	}

	/** One that leaps from somewhere high comes down on the ground there is, when its paws do, and does not hang in the air until the move is over. */
	@GameTest(maxTicks = 200)
	public void itComesDownWhereTheGroundIs(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = new BlockPos(-800, 200, -23400);
		MockHunter.force(level, middle, 48, true);
		int ledge = 7;
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-14, -1, -24), middle.offset(14, -1, 40))) {
			level.setBlock(each.getZ() < middle.getZ() + 6 ? each.above(ledge) : each, Blocks.BEDROCK.defaultBlockState(), 2);
		}
		Thorncrown crown = HuntEntities.THORNCROWN.create(level, EntitySpawnReason.COMMAND);
		crown.snapTo(middle.getX() + 0.5, middle.getY() + ledge, middle.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(crown);
		int[] at = {0};
		double[] most = {0.0};
		helper.onEachTick(() -> {
			if (++at[0] == 20) {
				ThornChecks.show(crown, ThornMove.POUNCE);
			}
			if (at[0] <= 20 || crown.doing() != ThornMove.POUNCE) {
				return;
			}
			most[0] = Math.max(most[0], crown.getY() - middle.getY() - ledge);
			if (crown.moment() > 1.9F) {
				boolean off = crown.getZ() > middle.getZ() + 8.0;
				float high = crown.high();
				double up = crown.getY() - middle.getY();
				crown.discard();
				MockHunter.force(level, middle, 48, false);
				helper.assertTrue(off, "it has leapt off the ledge");
				helper.assertTrue(most[0] > 3.0, "it has leapt no higher than " + most[0]);
				helper.assertTrue(high < 0.4F && up < 0.5, "it hangs " + high + " over the ground, " + up + " over where that is");
				helper.succeed();
			}
		});
	}
}
