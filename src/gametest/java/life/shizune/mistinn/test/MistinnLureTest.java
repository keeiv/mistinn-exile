package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.tool.ThrowService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A bell lure thrown from round a corner takes a chase with it; thrown in plain sight it does not. */
public final class MistinnLureTest {
	@GameTest(maxTicks = 40)
	public void aLostChaseGoesToTheBell(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
		Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, 7, 2, 1);
		BlockPos bell = helper.absolutePos(new BlockPos(7, 2, 6));
		zombie.setTarget(hunter);
		ThrowService.land(helper.getLevel(), ThrowService.Kind.BELL_LURE, Vec3.atBottomCenterOf(bell), bell, null, hunter);
		helper.assertTrue(zombie.getTarget() == hunter, "it sees the hunter, and no bell turns it");

		for (int y = 2; y <= 5; y++) {
			for (int z = 0; z <= 4; z++) {
				helper.setBlock(new BlockPos(4, y, z), Blocks.STONE);
			}
		}
		ThrowService.land(helper.getLevel(), ThrowService.Kind.BELL_LURE, Vec3.atBottomCenterOf(bell), bell, null, hunter);
		helper.assertTrue(zombie.getTarget() == null, "with a wall between, it lets the hunter go");
		NoiseService.Heard heard = NoiseService.heard(zombie);
		helper.assertTrue(heard != null && heard.at().distanceTo(Vec3.atCenterOf(bell)) < 3.0, "and goes to look at the bell: " + heard);
		zombie.discard();
		helper.succeed();
	}
}
