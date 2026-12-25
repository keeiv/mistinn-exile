package life.shizune.mistinn.test;

import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.hunt.Hirari;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skytow.FoxTail;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.tier.Tier;
import life.shizune.mistinn.tier.Tiers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** 狐尾: four bugs for good, where a case has two, and five falls from the sky to come by one. */
public final class MistinnFoxTailTest {
	private static void wear(final ServerPlayer hunter, final ItemStack belt) {
		GridService.set(hunter, GridService.get(hunter).withBelt(belt));
		SkytowService.keepNow(hunter);
	}

	@GameTest
	public void fourOfThemLiveInIt(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		ItemStack tail = new ItemStack(MistinnItems.FOX_TAIL);
		helper.assertTrue(GridInventory.fitsBelt(tail), "it goes where the case goes");
		helper.assertTrue(Tiers.of(tail) == Tier.VII, "and nothing is above it: " + Tiers.of(tail));
		wear(hunter, tail);
		helper.assertTrue(Skytow.of(hunter).ready() == 4, "four at home: " + Skytow.of(hunter));
		GridService.showCase(hunter, GridService.get(hunter));
		helper.assertTrue(hunter.getAttachedOrElse(MistinnAttachments.WORN_CASE, -1) == FoxTail.WORN, "and seen by whoever looks");
		life.shizune.mistinn.skytow.WildBugs.coax(hunter, BlockPos.containing(hunter.position()));
		helper.assertTrue(Skytow.of(hunter).ready() == 5, "a wild one still comes on top: " + Skytow.of(hunter));
		SkytowService.keepNow(hunter);
		helper.assertTrue(Skytow.of(hunter).held() == 5, "and stays its while: " + Skytow.of(hunter));
		helper.succeed();
	}

	@GameTest
	public void changingForACaseBringsNoneHome(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		wear(hunter, new ItemStack(MistinnItems.FOX_TAIL));
		Skytow bugs = Skytow.of(hunter);
		for (int i = 0; i < 4; i++) {
			bugs = bugs.spend(SkytowService.BACK_TICKS);
		}
		hunter.setAttached(Skytow.BUGS, bugs);
		for (int i = 0; i < 4; i++) {
			wear(hunter, new ItemStack(MistinnItems.SKYTOW_CASE));
		}
		helper.assertTrue(Skytow.of(hunter).held() == 2 && Skytow.of(hunter).ready() == 0, "all of them are still out: " + Skytow.of(hunter));
		wear(hunter, new ItemStack(MistinnItems.FOX_TAIL));
		helper.assertTrue(Skytow.of(hunter).ready() == 0, "and none came back for the change: " + Skytow.of(hunter));
		helper.succeed();
	}

	@GameTest(maxTicks = 300)
	public void onTheFifthFall(final GameTestHelper helper) {
		ServerPlayer[] hunter = {MockHunter.in(helper, GameType.SURVIVAL)};
		int[] falls = {0, 0};
		helper.onEachTick(() -> {
			ServerPlayer now = hunter[0];
			if (!now.isAlive()) {
				falls[0]++;
				hunter[0] = helper.getLevel().getServer().getPlayerList().respawn(now, false, Entity.RemovalReason.KILLED);
				// a hunter who is not really there wakes in the server's own mode
				hunter[0].setGameMode(GameType.SURVIVAL);
				boolean tail = FoxTail.is(GridService.get(hunter[0]).belt());
				helper.assertTrue(tail == (falls[0] == Hirari.FALLS), "there on the fifth and not before: " + falls[0] + " " + tail);
				falls[1] = 0;
				if (tail) {
					helper.assertTrue(Carried.count(hunter[0], MistinnItems.FOX_TAIL) == 0, "one of them, on the belt");
					helper.succeed();
				}
			} else if (falls[1]++ == 2) {
				now.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
				Hirari.fling(now);
			} else if (falls[1] > 2) {
				now.setOnGround(falls[1] > 26);
			}
		});
	}
}
