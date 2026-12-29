package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.hunt.BeastTracks;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.hunt.HuntSpawns;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The tracks great beasts leave: where they are left, which way they point, and that one that has just come is found by them. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnTracksTest {
	private static GreatBeast beast(final GameTestHelper helper, final String kind) {
		GreatBeast beast = (GreatBeast) HuntKinds.byId(kind).type().create(helper.getLevel(), EntitySpawnReason.COMMAND);
		beast.setNoAi(true);
		beast.snapTo(helper.absoluteVec(new Vec3(4.5, 2.0, -4.5)));
		helper.getLevel().addFreshEntity(beast);
		return beast;
	}

	private static void floor(final GameTestHelper helper, final Block block) {
		// the walls the test stands in are in its way
		BlockPos.betweenClosed(-2, 2, -8, 11, 4, 28).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
		BlockPos.betweenClosed(-2, 1, -8, 11, 1, 28).forEach(pos -> helper.setBlock(pos, block));
	}

	/** Walks it south for so many steps, on its feet or off them. */
	private static void walk(final GameTestHelper helper, final GreatBeast beast, final int steps, final boolean grounded) {
		for (int i = 0; i < steps; i++) {
			beast.setPos(beast.position().add(0.0, 0.0, 0.25));
			beast.setOnGround(grounded);
			beast.ailments().tracks().walks(helper.getLevel());
		}
	}

	/** On turf it leaves one a stride, left and right, the way it goes; over stone, and in the air, none. */
	@GameTest(maxTicks = 100, padding = 12)
	public void itLeavesThemInTurf(final GameTestHelper helper) {
		GreatBeast beast = beast(helper, "stormhide");
		floor(helper, Blocks.STONE);
		walk(helper, beast, 40, true);
		int stone = BeastTracks.of(beast).size();
		beast.setPos(helper.absoluteVec(new Vec3(4.5, 2.0, -4.5)));
		floor(helper, Blocks.GRASS_BLOCK);
		beast.ailments().tracks().walks(helper.getLevel());
		walk(helper, beast, 40, false);
		int air = BeastTracks.of(beast).size();
		beast.setPos(helper.absoluteVec(new Vec3(4.5, 2.0, -4.5)));
		beast.ailments().tracks().walks(helper.getLevel());
		walk(helper, beast, 100, true);
		List<BeastTracks.Print> prints = BeastTracks.of(beast);
		beast.discard();
		helper.assertTrue(stone == 0 && air == 0, "none in stone, and none from the air: " + stone + ", " + air);
		helper.assertTrue(prints.size() >= 8 && prints.size() <= 18, "one a stride over 25 blocks: " + prints.size());
		for (int i = 1; i < prints.size(); i++) {
			Vec3 way = prints.get(i).at.subtract(prints.get(i - 1).at);
			helper.assertTrue(way.z > 0.5 && Math.abs(way.x) > 0.3 && way.x * (i % 2 == 0 ? 1 : -1) * (prints.get(1).at.x - prints.get(0).at.x) < 0.0, "left, right, and on: " + way);
			helper.assertTrue(Math.abs(prints.get(i).yaw % 360.0F) < 1.0F, "it points the way it went: " + prints.get(i).yaw);
		}
		helper.succeed();
	}

	/** Dug up, a print is gone. */
	@GameTest(maxTicks = 100, padding = 12)
	public void dugUpTheyAreGone(final GameTestHelper helper) {
		GreatBeast beast = beast(helper, "dunecoil");
		floor(helper, Blocks.SAND);
		walk(helper, beast, 60, true);
		int before = BeastTracks.of(beast).size();
		helper.assertTrue(before > 5, "it drags itself over the sand: " + before);
		floor(helper, Blocks.STONE);
		helper.runAfterDelay(45, () -> {
			int after = BeastTracks.of(beast).size();
			beast.discard();
			helper.assertTrue(after == 0, "nothing of it is left: " + after);
			helper.succeed();
		});
	}

	/** One that comes to a hunter has been past them already: its trail runs near where they stand, and leads to it, the newer the nearer. */
	@GameTest(maxTicks = 200, padding = 80, skyAccess = true)
	public void oneThatComesIsFoundByThem(final GameTestHelper helper) {
		BlockPos.betweenClosed(-66, 1, -66, 66, 1, 66).forEach(pos -> helper.setBlock(pos, Blocks.GRASS_BLOCK));
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(helper.absoluteVec(new Vec3(0.5, 2.0, 0.5)));
		GreatBeast beast = HuntSpawns.called(helper.getLevel(), hunter, HuntKinds.byId("stormhide").type(), 0);
		hunter.level().getServer().getPlayerList().remove(hunter);
		helper.assertTrue(beast != null, "there is room for one");
		List<BeastTracks.Print> prints = BeastTracks.of(beast);
		Vec3 at = beast.position();
		beast.discard();
		double nearest = prints.stream().mapToDouble(print -> print.at.distanceTo(hunter.position())).min().orElse(99.0);
		helper.assertTrue(prints.size() > 20 && nearest < 18.0, prints.size() + " of them, the nearest " + nearest + " off");
		helper.assertTrue(prints.getLast().at.distanceTo(at) < 6.0, "the last of them at its feet");
		for (int i = 1; i < prints.size(); i++) {
			helper.assertTrue(prints.get(i).worn() <= prints.get(i - 1).worn(), "newer the nearer");
		}
		helper.succeed();
	}
}
