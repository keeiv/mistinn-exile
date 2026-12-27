package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.shore.MistFinch;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Finches: a flock lets a hunter creep by, goes up together from one who runs and from a loud noise, and comes down again further off. */
public final class MistinnFinchTest {
	private static List<MistFinch> flock(final GameTestHelper helper) {
		List<MistFinch> flock = new ArrayList<>();
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.MOSS_BLOCK);
			}
		}
		for (int i = 0; i < 3; i++) {
			flock.add(helper.spawn(MistinnEntities.MIST_FINCH, new Vec3(2.5 + i * 1.5, 2.0, 5.5)));
		}
		return flock;
	}

	/** The country round the test kept awake, as the test itself is: they fly further than a test is wide. */
	private static void awake(final GameTestHelper helper) {
		ChunkPos here = ChunkPos.containing(helper.absolutePos(BlockPos.ZERO));
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				helper.getLevel().setChunkForced(here.x() + x, here.z() + z, true);
			}
		}
	}

	/** With room round it: one that comes down on the plot of another test is cleared away with that. */
	@GameTest(maxTicks = 400, padding = 32)
	public void theyGoUpFromARunner(final GameTestHelper helper) {
		awake(helper);
		List<MistFinch> flock = flock(helper);
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(new Vec3(4.0, 2.0, 1.5));
		hunter.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		hunter.setShiftKeyDown(true);
		hunter.setPose(net.minecraft.world.entity.Pose.CROUCHING);
		List<Vec3> were = flock.stream().map(MistFinch::position).toList();
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(flock.stream().noneMatch(MistFinch::flying), "a hunter crouched four blocks off puts none up");
			hunter.setShiftKeyDown(false);
			hunter.setPose(net.minecraft.world.entity.Pose.STANDING);
			hunter.setSprinting(true);
		});
		helper.runAfterDelay(50, () -> {
			helper.assertTrue(flock.stream().allMatch(MistFinch::flying), "one who runs there puts all of them up");
			hunter.level().getServer().getPlayerList().remove(hunter);
		});
		List<MistFinch> noisy = new ArrayList<>();
		helper.runAfterDelay(60, () -> helper.startSequence().thenWaitUntil(() -> {
			for (int i = 0; i < flock.size(); i++) {
				MistFinch finch = flock.get(i);
				Vec3 off = finch.position().subtract(were.get(i));
				helper.assertTrue(finch.isAlive() && !finch.flying() && off.horizontalDistance() > 12.0,
					"each comes down again further off: " + off + " flying " + finch.flying() + " " + finch.getRemovalReason());
			}
			flock.forEach(MistFinch::discard);
			// others sit down where they were, and a loud noise some way off is enough
			List<MistFinch> more = flock(helper);
			NoiseService.hear(helper.getLevel(), helper.absoluteVec(new Vec3(4.0, 2.0, 1.0)), 20.0);
			noisy.addAll(more);
		}).thenExecuteAfter(15, () -> {
			helper.assertTrue(noisy.stream().allMatch(MistFinch::flying), "a loud noise puts the flock up");
			noisy.forEach(MistFinch::discard);
		}).thenSucceed());
	}
}
