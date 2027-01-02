package life.shizune.mistinn.test;

import java.util.List;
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

	/** Nor for standing on a hillside that it cannot climb, with nowhere up there for it to come to: whoever is no higher than its breast it strikes from where it is. */
	@GameTest(maxTicks = 2500)
	public void theOneOnAHillside(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = MistinnRougeTest.ground(level, 34);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-40, 0, 18), middle.offset(40, 24, 40))) {
			int over = each.getY() - middle.getY();
			int in = each.getZ() - middle.getZ() - 18;
			if (over < (in < 4 ? 4 : 4 + (in - 3) * 2)) {
				level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
			}
		}
		MistinnRougeTest.spar(helper, middle, new Vec3(0.0, 4.0, 19.5), RougeSpar.Style.STAYS, 0.7F, 0.0F, 0, LASTS, spar -> {
			helper.assertTrue(spar.wrong.isEmpty(), "" + spar.wrong);
			helper.assertTrue(spar.struck() >= 8 && spar.kinds() >= 5, "it lands " + spar.struck() + " blows on somebody up there, and knows " + spar.kinds() + " things to do");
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

	/** Nor for having gone down to the bottom of it. */
	@GameTest(maxTicks = 2500)
	public void theOneAtTheBottomOfTheLake(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = MistinnRougeTest.ground(level, 35);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-40, -13, 14), middle.offset(40, -1, 54))) {
			boolean edge = each.getY() == middle.getY() - 13 || each.getZ() == middle.getZ() + 14 || each.getZ() == middle.getZ() + 54 || Math.abs(each.getX() - middle.getX()) == 40;
			level.setBlock(each, edge ? Blocks.BEDROCK.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
		}
		MistinnRougeTest.spar(helper, middle, new Vec3(0.0, -11.9, 34.0), RougeSpar.Style.STAYS, 0.7F, 0.0F, 0, LASTS, spar -> {
			helper.assertTrue(spar.wrong.isEmpty(), "" + spar.wrong);
			helper.assertTrue(spar.struck() >= 6, "down there it lands " + spar.struck() + " blows");
			helper.succeed();
		});
	}

	/** One who rolls at the first look of everything, and another who stands by and looks on, this far beside them; and whom it went for, and how often it began that on the other. */
	private static final class Two {
		private final BlockPos middle;
		private final Vec3 beside;
		private ServerPlayer one;
		private ServerPlayer other;
		private RougeSpar spar;
		private ServerPlayer last;
		private int turned;
		private int crossed;
		private int forOne;
		private int forOther;

		private Two(final BlockPos middle, final Vec3 beside) {
			this.middle = middle;
			this.beside = beside;
		}

		private void comes(final ServerLevel level) {
			this.one = MockHunter.in(level, GameType.SURVIVAL);
			this.other = MockHunter.in(level, GameType.SURVIVAL);
		}

		private void waits(final ServerLevel level) {
			MistinnRougeTest.stands(level, this.one, this.middle, new Vec3(0.0, 0.0, 20.0));
			MistinnRougeTest.stands(level, this.other, this.middle, new Vec3(0.0, 0.0, 20.0).add(this.beside));
		}

		private void meets(final ServerLevel level) {
			this.spar = MistinnRougeTest.meet(level, this.middle, this.one, RougeSpar.Style.EARLY, 1.0F, 0.0F, 0);
			RougeHand.hears(this.spar.rouge, (foe, over) -> {
				this.turned += over ? 1 : 0;
				this.crossed += over && foe != this.last ? 1 : 0;
				this.forOne += foe == this.one ? 1 : 0;
				this.forOther += foe == this.other ? 1 : 0;
				this.last = foe;
			});
		}

		private void goes(final ServerLevel level, final int at) {
			this.spar.goes(level);
			this.other.setHealth(this.other.getMaxHealth());
			this.other.setDeltaMovement(Vec3.ZERO);
			if (at % 200 == 0) {
				Vec3 there = this.one.position().add(this.beside);
				this.other.teleportTo(there.x, this.middle.getY(), there.z);
			}
		}
	}

	/** It shows the one a thing and goes for the other, who took it that this was none of theirs. */
	@GameTest(maxTicks = 2500)
	public void theOneWhoLooksOn(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<Two> all = List.of(new Two(MistinnRougeTest.ground(level, 16), new Vec3(7.0, 0.0, 2.0)), new Two(MistinnRougeTest.ground(level, 18), new Vec3(-7.0, 0.0, 1.0)),
			new Two(MistinnRougeTest.ground(level, 19), new Vec3(5.0, 0.0, 4.0)));
		int[] at = {-20};
		helper.onEachTick(() -> {
			if (at[0] >= LASTS || at[0] == -20 && !all.stream().allMatch(each -> MistinnDawnmaneTest.ready(level, each.middle))) {
				return;
			}
			if (at[0]++ == -20) {
				all.forEach(each -> each.comes(level));
			}
			if (at[0] < 0) {
				all.forEach(each -> each.waits(level));
				return;
			}
			if (at[0] == 0) {
				all.forEach(each -> each.meets(level));
			}
			if (at[0] == 70) {
				all.forEach(each -> each.spar.begins());
			}
			all.forEach(each -> each.goes(level, at[0]));
			if (at[0] < LASTS) {
				return;
			}
			StringBuilder told = new StringBuilder();
			for (Two each : all) {
				told.append(String.format(Locale.ROOT, " went over %d, %d of them to the other; meant for the one %d, for the other %d;", each.turned, each.crossed, each.forOne, each.forOther));
				each.spar.ends(level);
				level.getServer().getPlayerList().remove(each.other);
			}
			Mistinn.LOGGER.info("[rouge company]{}", told);
			helper.assertTrue(all.stream().mapToInt(each -> each.crossed).sum() >= 1, "it never shows one of them a thing and goes for the other:" + told);
			helper.assertTrue(all.stream().mapToInt(each -> each.forOther).sum() >= 4, "it minds one of them only:" + told);
			helper.succeed();
		});
	}
}
