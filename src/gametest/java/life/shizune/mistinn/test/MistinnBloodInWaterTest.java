package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.BloodInWater;
import life.shizune.mistinn.enemy.NoiseService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A hunter bleeding in the water: what swims has the scent from further off, what stands on land from less far. */
public final class MistinnBloodInWaterTest {
	/** What the scent is given here: through the water it reaches the drowned three blocks off, over it nobody. */
	private static final double FAINT = 2.0;
	/** And so strong that it reaches over the water as well. */
	private static final double STRONG = 6.5;

	@GameTest(maxTicks = 60)
	public void whatSwimsSmellsItFurther(final GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
				helper.setBlock(new BlockPos(x, 2, z), x < 5 ? Blocks.WATER : Blocks.STONE);
				helper.setBlock(new BlockPos(x, 3, z), x == 5 ? Blocks.STONE : Blocks.AIR);
			}
		}
		// kept from flowing off the side
		for (int i = 0; i < 8; i++) {
			helper.setBlock(new BlockPos(0, 2, i), Blocks.STONE);
			helper.setBlock(new BlockPos(i, 2, 0), Blocks.STONE);
			helper.setBlock(new BlockPos(i, 2, 7), Blocks.STONE);
		}
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(new Vec3(3.5, 2.0, 1.5));
		hunter.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		Mob swims = still(helper, EntityTypes.DROWNED, new Vec3(3.5, 2.0, 4.6));
		Mob stands = still(helper, EntityTypes.HUSK, new Vec3(6.6, 3.0, 1.5));
		helper.runAfterDelay(5, () -> {
			hunter.doTick();
			helper.assertTrue(hunter.isInWater() && swims.isInWater() && !stands.isInWater(), "two are in the water and one is not");
			// whatever carried over from the tests round about
			for (Mob mob : new Mob[] {swims, stands}) {
				NoiseService.forget(mob);
				mob.setTarget(null);
			}
			helper.assertTrue(BloodInWater.smell(hunter, FAINT), "the water takes the scent");
			helper.assertTrue(NoiseService.heard(swims) != null, "what is in the water has it");
			helper.assertTrue(NoiseService.heard(stands) == null, "what is on land has not");
			BloodInWater.smell(hunter, STRONG);
			helper.assertTrue(NoiseService.heard(stands) != null, "unless there is a great deal of it");
			Vec3 dry = helper.absoluteVec(new Vec3(7.5, 3.0, 4.5));
			hunter.snapTo(dry.x, dry.y, dry.z, 0.0F, 0.0F);
			hunter.doTick();
			helper.assertFalse(BloodInWater.smell(hunter, FAINT), "on land it is a scent like any other");
			hunter.level().getServer().getPlayerList().remove(hunter);
			helper.succeed();
		});
	}

	private static Mob still(final GameTestHelper helper, final EntityType<? extends Mob> type, final Vec3 at) {
		Mob mob = helper.spawn(type, at);
		mob.setSpeed(0.0F);
		mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
		mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE).setBaseValue(0.0);
		return mob;
	}
}
