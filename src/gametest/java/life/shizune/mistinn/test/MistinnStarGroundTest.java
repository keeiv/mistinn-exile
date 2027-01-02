package life.shizune.mistinn.test;

import life.shizune.mistinn.star.StarHand;
import life.shizune.mistinn.star.StarSpar;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The starwake where the ground is not flat: what it goes along over it goes along over, and nobody is out of its reach for where they stand. */
public final class MistinnStarGroundTest {
	private static final int LASTS = 1600;
	private static final int WATER = 40;

	private static void lake(final ServerLevel level, final BlockPos middle, final int deep) {
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-WATER, -deep, 10), middle.offset(WATER, -1, 70))) {
			boolean edge = each.getY() == middle.getY() - deep || each.getZ() == middle.getZ() + 10 || each.getZ() == middle.getZ() + 70 || Math.abs(each.getX() - middle.getX()) == WATER;
			level.setBlock(each, edge ? Blocks.BEDROCK.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
		}
	}

	/** Out in the water, on top of it. */
	@GameTest(maxTicks = 2500)
	public void theOneInTheLake(final GameTestHelper helper) {
		BlockPos middle = MistinnStarTest.ground(helper.getLevel(), 18);
		lake(helper.getLevel(), middle, 9);
		MistinnStarTest.spar(helper, middle, new Vec3(0.0, -1.6, 34.0), StarSpar.Style.STAYS, 1.0F, 0.0F, LASTS, spar -> {
			helper.assertTrue(spar.wrong.isEmpty(), "" + spar.wrong);
			helper.assertTrue(spar.struck() >= 4, "out there it lands " + spar.struck() + " blows");
			helper.succeed();
		});
	}

	/** And at the bottom of it: what comes down after them comes down through the top of that. */
	@GameTest(maxTicks = 2500)
	public void theOneAtTheBottomOfTheLake(final GameTestHelper helper) {
		BlockPos middle = MistinnStarTest.ground(helper.getLevel(), 19);
		lake(helper.getLevel(), middle, 13);
		MistinnStarTest.spar(helper, middle, new Vec3(0.0, -11.9, 34.0), StarSpar.Style.STAYS, 1.0F, 0.0F, LASTS, spar -> {
			helper.assertTrue(spar.wrong.isEmpty(), "" + spar.wrong);
			helper.assertTrue(spar.struck() >= 2, "down there it lands " + spar.struck() + " blows");
			helper.assertTrue(Math.abs(spar.star.getY() - middle.getY()) < 20.0, "it never came up again: " + spar.star.position());
			helper.succeed();
		});
	}

	/** Steps of four all over the place, and a slope on the one side: it does not run into them, nor stand about for them. */
	@GameTest(maxTicks = 2500)
	public void theOneAmongTheLedges(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = MistinnStarTest.ground(level, 20);
		for (int i = 0; i < 9; i++) {
			BlockPos at = middle.offset((i % 3 - 1) * 46 + 9, 0, (i / 3 - 1) * 46 + 52);
			for (BlockPos each : BlockPos.betweenClosed(at.offset(-4, 0, -4), at.offset(4, 3, 4))) {
				level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
			}
		}
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-88, 0, -88), middle.offset(-30, 14, 88))) {
			if (each.getY() - middle.getY() < (-30 - (each.getX() - middle.getX())) / 4) {
				level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
			}
		}
		MistinnStarTest.spar(helper, middle, new Vec3(0.0, 0.0, 26.0), StarSpar.Style.STAYS, 1.0F, 0.0F, LASTS, spar -> {
			helper.assertTrue(spar.wrong.isEmpty(), "" + spar.wrong);
			helper.assertTrue(spar.struck() >= 8 && spar.longest() < 300, "it lands " + spar.struck() + " blows, and does nothing for " + spar.longest());
			helper.assertTrue(spar.crashes() <= 1, "it runs into things " + spar.crashes() + " times");
			helper.succeed();
		});
	}

	/** In a wood there is no flying: it stays on its feet and is no less at it for that. */
	@GameTest(maxTicks = 2500)
	public void theOneInTheWood(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = MistinnStarTest.ground(level, 21);
		BlockState trunk = Blocks.OAK_LOG.defaultBlockState();
		for (int x = -60; x <= 60; x += 11) {
			for (int z = -60; z <= 60; z += 11) {
				BlockPos at = middle.offset(x + (z / 11 & 1) * 5, 0, z + 5);
				if (Math.abs(at.getX() - middle.getX()) < 5 && at.getZ() - middle.getZ() > -8 && at.getZ() - middle.getZ() < 30) {
					continue;
				}
				for (int y = 0; y < 7; y++) {
					level.setBlock(at.above(y), trunk, 2);
				}
			}
		}
		MistinnStarTest.spar(helper, middle, new Vec3(0.0, 0.0, 22.0), StarSpar.Style.STAYS, 1.0F, 0.0F, LASTS, spar -> {
			helper.assertTrue(spar.wrong.isEmpty(), "" + spar.wrong);
			helper.assertTrue(spar.struck() >= 6 && spar.longest() < 300, "it lands " + spar.struck() + " blows, and does nothing for " + spar.longest());
			helper.assertTrue(spar.crashes() <= 1, "it runs into things " + spar.crashes() + " times");
			helper.succeed();
		});
	}

	/** A roof is a shelter, and a wall is something to run into: whoever stands under the one is not come at through it, and it does not go up in there either. */
	@GameTest(maxTicks = 2500)
	public void theOneUnderARoof(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = MistinnStarTest.ground(level, 24);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-6, 0, 20), middle.offset(6, 4, 32))) {
			boolean post = Math.abs(each.getX() - middle.getX()) == 6 && (each.getZ() - middle.getZ() == 20 || each.getZ() - middle.getZ() == 32);
			if (each.getY() == middle.getY() + 4 || post || each.getZ() - middle.getZ() == 32) {
				level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
			}
		}
		MistinnStarTest.spar(helper, middle, new Vec3(0.0, 0.0, 26.0), StarSpar.Style.STAYS, 0.9F, 0.0F, LASTS, spar -> {
			helper.assertTrue(spar.wrong.isEmpty(), "" + spar.wrong);
			helper.assertTrue(spar.crashes() <= 2, "it runs into it " + spar.crashes() + " times");
			helper.succeed();
		});
	}

	/** Two of them: it minds the one and the other, and neither is forgotten for long. */
	@GameTest(maxTicks = 2500)
	public void theTwoOfThem(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = MistinnStarTest.ground(level, 25);
		ServerPlayer[] other = {null};
		int[] meant = {0, 0};
		StarSpar[] met = {null};
		MistinnStarTest.spar(helper, middle, new Vec3(0.0, 0.0, 26.0), StarSpar.Style.PATIENT, 1.0F, 3.0F, LASTS, spar -> {
			helper.assertTrue(meant[0] >= 3 && meant[1] >= 2, "it minds the one " + meant[0] + " times and the other " + meant[1]);
			level.getServer().getPlayerList().remove(other[0]);
			helper.succeed();
		}, spar -> {
			if (met[0] == null) {
				met[0] = spar;
				other[0] = MockHunter.in(level, GameType.SURVIVAL);
				StarHand.hears(spar.star, who -> meant[who == other[0] ? 1 : 0]++);
			}
			// the other keeps across from the first, and looks on
			Vec3 across = spar.star.position().scale(2.0).subtract(spar.hunter.position());
			other[0].setHealth(other[0].getMaxHealth());
			other[0].teleportTo(across.x, middle.getY(), across.z);
			other[0].setDeltaMovement(Vec3.ZERO);
		});
	}
}
