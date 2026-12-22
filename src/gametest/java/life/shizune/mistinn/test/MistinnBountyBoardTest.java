package life.shizune.mistinn.test;

import life.shizune.mistinn.bounty.BountyService;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.hunt.HuntSpawns;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/**
 * Two bounties, one after the other. The first is withdrawn while its creature lies unloaded: come back, it leaves, and the
 * bounty standing now is not touched by it. The second falls: whoever struck it is paid, and one who only watched is not.
 */
public final class MistinnBountyBoardTest {
	@GameTest(maxTicks = 200)
	public void oneBoardOneBounty(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer hunter = MockHunter.in(helper, GameType.CREATIVE);
		ServerPlayer watcher = MockHunter.in(helper, GameType.SPECTATOR);
		BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
		hunter.snapTo(at.getX() + 1.0, at.getY(), at.getZ());
		watcher.snapTo(at.getX() - 1.0, at.getY(), at.getZ());
		BountyService.post(level, at);
		helper.runAfterDelay(30, () -> {
			Mob first = creature(helper);
			TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
			first.saveWithoutId(out);
			first.discard();
			BountyService.age(level.getServer(), BountyService.LASTS + 20);
			helper.runAfterDelay(30, () -> {
				helper.assertTrue(BountyService.board(level.getServer()).bounty().isEmpty(), "the first is withdrawn");
				BountyService.post(level, at);
				helper.runAfterDelay(30, () -> {
					Mob second = creature(helper);
					Mob back = (Mob) first.getType().create(level, EntitySpawnReason.COMMAND);
					back.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult()));
					level.addFreshEntity(back);
					boolean stayed = !back.isRemoved();
					if (stayed) {
						back.hurtServer(level, level.damageSources().playerAttack(hunter), 10000.0F);
					}
					boolean stands = BountyService.board(level.getServer()).bounty().isPresent();
					int paid = SaltService.get(hunter);
					int watched = SaltService.get(watcher);
					second.hurtServer(level, level.damageSources().playerAttack(hunter), 10000.0F);
					paid = SaltService.get(hunter) - paid;
					watched = SaltService.get(watcher) - watched;
					level.getServer().getPlayerList().remove(hunter);
					level.getServer().getPlayerList().remove(watcher);
					helper.assertTrue(stands, "the bounty standing now is not taken down by one left over");
					helper.assertFalse(stayed, "one left over from a bounty withdrawn does not stay");
					helper.assertTrue(paid >= BountyService.REWARD, "the hunter who brought it down is paid: " + paid);
					helper.assertTrue(watched == 0, "one who only watched is not: " + watched);
					helper.assertTrue(BountyService.board(level.getServer()).bounty().isEmpty(), "and the board is clear");
					helper.succeed();
				});
			});
		});
	}

	/** A beast that came to a hunter, and has lain unloaded for days since, has wandered off; one from an hour ago has not. */
	@GameTest(maxTicks = 20)
	public void beastWandersOff(final GameTestHelper helper) {
		helper.assertTrue(comesBack(helper, HuntSpawns.STAYS / 60L), "one left an hour ago is still there");
		helper.assertFalse(comesBack(helper, HuntSpawns.STAYS + 10L), "one left for days has gone");
		helper.succeed();
	}

	private static boolean comesBack(final GameTestHelper helper, final long ago) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
		Mob beast = HuntKinds.byId("rockjaw").type().create(level, EntitySpawnReason.COMMAND);
		beast.snapTo(at.getX(), at.getY(), at.getZ());
		beast.setAttached(HuntSpawns.ABOUT, level.getGameTime() - ago);
		level.addFreshEntity(beast);
		boolean stays = !beast.isRemoved();
		beast.discard();
		return stays;
	}

	private static Mob creature(final GameTestHelper helper) {
		Mob out = (Mob) BountyService.board(helper.getLevel().getServer()).bounty().flatMap(BountyService.Bounty::creature).map(helper.getLevel()::getEntity).orElse(null);
		helper.assertTrue(out != null, "near enough, the bounty is out");
		return out;
	}
}
