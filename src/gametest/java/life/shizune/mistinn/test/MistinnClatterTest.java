package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.NoiseService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/** What a hunter does to the world is heard as well: a hard landing. */
public final class MistinnClatterTest {
	private static ServerPlayer hunter(final GameTestHelper helper, final Vec3 where) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(where);
		hunter.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		return hunter;
	}

	/** One that listens, a few blocks off. */
	private static Mob listener(final GameTestHelper helper, final Vec3 where) {
		// one with its will taken listens to nothing
		return helper.spawn(EntityTypes.ZOMBIE, where);
	}

	private static void floor(final GameTestHelper helper) {
		BlockPos.betweenClosed(0, 1, 0, 7, 1, 7).forEach(pos -> helper.setBlock(pos, Blocks.DIRT));
	}

	private static void gone(final ServerPlayer hunter) {
		hunter.level().getServer().getPlayerList().remove(hunter);
	}

	/** A step down is not heard, a long drop is, and from further still the longer it was. */
	@GameTest(maxTicks = 20)
	public void aHardLandingIsHeard(final GameTestHelper helper) {
		floor(helper);
		ServerPlayer hunter = hunter(helper, new Vec3(1.5, 2.0, 1.5));
		Mob near = listener(helper, new Vec3(6.5, 2.0, 1.5));
		land(hunter, 2.0);
		helper.assertTrue(NoiseService.heard(near) == null, "a step down is not heard");
		land(hunter, 9.0);
		helper.assertTrue(NoiseService.heard(near) != null, "a long drop is");
		gone(hunter);
		helper.succeed();
	}

	private static void land(final ServerPlayer hunter, final double fell) {
		hunter.fallDistance = fell;
		hunter.level().gameEvent(GameEvent.HIT_GROUND, hunter.position(), GameEvent.Context.of(hunter, hunter.getBlockStateOn()));
		hunter.resetFallDistance();
	}
}
