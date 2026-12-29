package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.dragon.DragonTrial;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;

/** What the white dragon goes by when it chooses, and what it must never do however it chooses. */
public final class MistinnDragonMindTest {
	/** The bones go where it thought they would: what it plans with is what a hunter meets. */
	@GameTest(maxTicks = 300)
	public void theBonesGoWhereItThought(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = new BlockPos(-800, 100, -8000);
		MockHunter.force(level, middle, 64, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-34, -1, -34), middle.offset(34, -1, 34))) {
			level.setBlock(each, Blocks.STONE.defaultBlockState(), 2);
		}
		List<DragonTrial> trials = new ArrayList<>();
		for (Object way : DragonTrial.ways(3)) {
			WhiteDragon dragon = DragonEntities.WHITE_DRAGON.create(level, EntitySpawnReason.COMMAND);
			dragon.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, trials.size() * 23.0F, 0.0F);
			level.addFreshEntity(dragon);
			trials.add(DragonTrial.of(dragon, way));
		}
		helper.runAfterDelay(2, () -> trials.forEach(trial -> trial.waits(level)));
		helper.runAfterDelay(50, () -> trials.forEach(DragonTrial::begins));
		helper.onEachTick(() -> trials.forEach(DragonTrial::sees));
		helper.runAfterDelay(170, () -> {
			trials.sort(Comparator.comparingDouble(DragonTrial::worst).reversed());
			trials.forEach(trial -> Mistinn.LOGGER.info("[dragon] {}", trial));
			trials.forEach(DragonTrial::ends);
			MockHunter.force(level, middle, 64, false);
			helper.assertTrue(trials.size() > 30, "there is something to compare: " + trials.size());
			helper.assertTrue(trials.getFirst().worst() < 0.3F, "it is wrong about itself: " + trials.getFirst());
			helper.succeed();
		});
	}
}
