package life.shizune.mistinn.test;

import java.util.Locale;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.rouge.RougeHand;
import life.shizune.mistinn.rouge.RougeSpar;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The rougeveil where the ground is not flat, and where there is more than one of them to mind. */
public final class MistinnRougeGroundTest {
	private static final int LASTS = 1600;

	/** Whoever has gone up something is not out of its reach for that. */
	@GameTest(maxTicks = 2500)
	public void theOneOnATower(final GameTestHelper helper) {
		BlockPos middle = MistinnRougeTest.ground(helper.getLevel(), 14);
		for (int y = 0; y < 11; y++) {
			helper.getLevel().setBlock(middle.offset(0, y, 20), Blocks.BEDROCK.defaultBlockState(), 2);
		}
		MistinnRougeTest.spar(helper, middle, new Vec3(0.0, 11.0, 20.0), RougeSpar.Style.STAYS, 0.7F, 0.0F, 0, LASTS, spar -> {
			helper.assertTrue(spar.wrong.isEmpty(), "" + spar.wrong);
			helper.assertTrue(spar.struck() >= 4, "it lands no more than " + spar.struck() + " blows on somebody up there");
			helper.succeed();
		});
	}

	/** Nor for being out in the water. */
	@GameTest(maxTicks = 2500)
	public void theOneInTheLake(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = MistinnRougeTest.ground(level, 15);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-40, -9, 14), middle.offset(40, -1, 54))) {
			boolean edge = each.getY() == middle.getY() - 9 || each.getZ() == middle.getZ() + 14 || each.getZ() == middle.getZ() + 54 || Math.abs(each.getX() - middle.getX()) == 40;
			level.setBlock(each, edge ? Blocks.BEDROCK.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
		}
		MistinnRougeTest.spar(helper, middle, new Vec3(0.0, -1.6, 34.0), RougeSpar.Style.STAYS, 0.7F, 0.0F, 0, LASTS, spar -> {
			helper.assertTrue(spar.wrong.isEmpty(), "" + spar.wrong);
			helper.assertTrue(spar.struck() >= 4, "out there it lands " + spar.struck() + " blows");
			helper.succeed();
		});
	}

	/** One of them rolls at the first look of everything and the other stands a little way off and looks on: it shows the one a thing and goes for the other. */
	@GameTest(maxTicks = 2500)
	public void theOneWhoLooksOn(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = MistinnRougeTest.ground(level, 16);
		RougeSpar[] met = {null};
		ServerPlayer[] who = {null, null};
		int[] sums = new int[4];
		int[] at = {-20};
		helper.onEachTick(() -> {
			if (at[0] >= LASTS || who[0] == null && !MistinnDawnmaneTest.ready(level, middle)) {
				return;
			}
			if (who[0] == null) {
				who[0] = MockHunter.in(level, GameType.SURVIVAL);
				who[1] = MockHunter.in(level, GameType.SURVIVAL);
			}
			at[0]++;
			if (at[0] < 0) {
				MistinnRougeTest.stands(level, who[0], middle, new Vec3(0.0, 0.0, 20.0));
				MistinnRougeTest.stands(level, who[1], middle, new Vec3(7.0, 0.0, 22.0));
				return;
			}
			if (met[0] == null) {
				met[0] = MistinnRougeTest.meet(level, middle, who[0], RougeSpar.Style.EARLY, 1.0F, 0.0F, 0);
				ServerPlayer[] last = {null};
				RougeHand.hears(met[0].rouge, (foe, turned) -> {
					sums[0] += turned ? 1 : 0;
					sums[1] += turned && foe != last[0] ? 1 : 0;
					sums[foe == who[0] ? 2 : 3]++;
					last[0] = foe;
				});
			}
			if (at[0] == 70) {
				met[0].begins();
			}
			met[0].goes(level);
			who[1].setHealth(who[1].getMaxHealth());
			Vec3 beside = who[0].position().add(7.0, 0.0, 2.0);
			if (at[0] % 200 == 0) {
				who[1].teleportTo(beside.x, middle.getY(), beside.z);
			}
			who[1].setDeltaMovement(Vec3.ZERO);
			if (at[0] >= LASTS) {
				Mistinn.LOGGER.info(String.format(Locale.ROOT, "[rouge company] went over %d, %d of them to somebody else; meant for the one %d, for the other %d",
					sums[0], sums[1], sums[2], sums[3]));
				met[0].ends(level);
				level.getServer().getPlayerList().remove(who[1]);
				helper.assertTrue(sums[1] >= 1, "it never shows one of them a thing and goes for the other: " + sums[0] + " times it went over to anything");
				helper.assertTrue(sums[2] >= 2 && sums[3] >= 2, "it minds one of them only: " + sums[2] + " and " + sums[3]);
				helper.succeed();
			}
		});
	}
}
