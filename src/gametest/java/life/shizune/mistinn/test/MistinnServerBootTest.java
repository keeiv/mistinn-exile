package life.shizune.mistinn.test;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.enemy.StalkGoal;
import life.shizune.mistinn.gear.Flashbang;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.world.SaltWorks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.levelgen.placement.OffsetPlacement;

/**
 * A dedicated server with the mod on it, no client anywhere: it starts (nothing the server loads reaches for the
 * client's classes), the mod's items are there, a creature that comes into the world takes on the mod's behaviour,
 * and the server keeps ticking with every one of the mod's systems running for two seconds.
 */
public final class MistinnServerBootTest {
	/** The ground and the boiler house eaves must fit the feature's three-by-three generation area. */
	@GameTest(maxTicks = 20)
	public void saltWorksFit(final GameTestHelper helper) {
		var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
		var works = registry.get(ResourceKey.create(Registries.PLACED_FEATURE, Mistinn.id("salt_works"))).orElseThrow().value();
		// coordinates are relative to the north-west corner of the middle chunk
		var position = works.placement().get(1);
		helper.assertTrue(position instanceof OffsetPlacement, "the salt works need room south of the yard before sampling height");
		OffsetPlacement offset = (OffsetPlacement) position;
		int clearing = SaltWorks.YARD + 3;
		int eaves = SaltWorks.YARD + 12;
		helper.assertTrue(offset.x().minInclusive() - clearing >= -16 && offset.x().maxInclusive() + clearing <= 31, "the clearing fits east to west");
		helper.assertTrue(offset.z().minInclusive() - clearing >= -16 && offset.z().maxInclusive() + eaves + 1 <= 31,
			"the southern roof and the neighbour its stairs read must stay inside the last chunk");
		helper.succeed();
	}

	/** The mod is on the server, and its creatures behave as the mod has them. */
	@GameTest(maxTicks = 100)
	public void boots(final GameTestHelper helper) {
		helper.assertTrue(BuiltInRegistries.ITEM.getKey(MistinnItems.FLASHBANG).equals(Mistinn.id("flashbang")),
			"the mod's items are registered on the server");
		Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 2, 1));
		helper.assertTrue(zombie.getGoalSelector().getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof StalkGoal),
			"a zombie coming into the world stalks as the mod has it");
		helper.assertTrue(zombie.getGoalSelector().getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof Flashbang.ThrowGoal),
			"and knows how to throw a flashbang");
		// two seconds of the mod's tick handlers on a server with no client
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(zombie.isAlive(), "the server ticked on, the zombie still standing");
			helper.succeed();
		});
	}
}
