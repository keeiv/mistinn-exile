package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.enemy.WindupService;
import life.shizune.mistinn.field.BarricadeBlock;
import life.shizune.mistinn.registry.FieldBlocks;
import life.shizune.mistinn.stamina.RollService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What is set up in the open, and what comes against it. */
public final class MistinnFieldTest {
	private static void floor(final GameTestHelper helper) {
		BlockPos.betweenClosed(0, 1, 0, 7, 1, 7).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
	}

	private static ServerPlayer hunter(final GameTestHelper helper, final Vec3 where) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(helper.absoluteVec(where));
		return hunter;
	}

	private static void leave(final ServerPlayer hunter) {
		hunter.level().getServer().getPlayerList().remove(hunter);
	}

	private static BlockState across(final Direction.Axis beam) {
		return FieldBlocks.BARRICADE.defaultBlockState().setValue(BarricadeBlock.AXIS, beam);
	}

	/** A charge that ends on the points ends the barricade too, and leaves the beast badly hurt and dazed. */
	@GameTest(maxTicks = 60)
	public void aChargeEndsOnThePoints(final GameTestHelper helper) {
		floor(helper);
		BlockPos.betweenClosed(6, 2, 1, 6, 2, 5).forEach(pos -> helper.setBlock(pos, across(Direction.Axis.Z)));
		ServerPlayer hunter = hunter(helper, new Vec3(5.2, 2.0, 3.5));
		Mob ravager = helper.spawnWithNoFreeWill(EntityTypes.RAVAGER, new Vec3(3.2, 2.0, 3.5));
		WindupService.intercept(ravager, helper.getLevel(), hunter);
		helper.runAfterDelay(6, () -> RollService.request(hunter, 0.0F));
		helper.runAfterDelay(30, () -> {
			StaggerService.Stagger stagger = ravager.getAttached(StaggerService.STAGGER);
			float lost = ravager.getMaxHealth() - ravager.getHealth();
			long left = BlockPos.betweenClosedStream(6, 2, 1, 6, 2, 5).filter(pos -> helper.getBlockState(pos).is(FieldBlocks.BARRICADE)).count();
			ravager.discard();
			leave(hunter);
			helper.assertTrue(stagger != null && stagger.way() == StaggerService.Way.DAZED, "it stands there dazed: " + stagger);
			helper.assertTrue(lost > BarricadeBlock.CHARGED * 0.6F, "and badly hurt: " + lost);
			helper.assertTrue(left == 4, "the barricade it hit is gone, and only that one: " + left);
			helper.succeed();
		});
	}

	/** Pushed into the points a body is hurt; with a gap beside them, one that can choose walks round. */
	@GameTest(maxTicks = 240)
	public void theyGoRound(final GameTestHelper helper) {
		floor(helper);
		BlockPos.betweenClosed(3, 2, 0, 3, 2, 5).forEach(pos -> helper.setBlock(pos, across(Direction.Axis.Z)));
		Mob pushed = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(2.2, 2.0, 1.5));
		pushed.setNoAi(false);
		helper.onEachTick(() -> {
			if (helper.getTick() < 12 && !pushed.isRemoved()) {
				pushed.setDeltaMovement(0.25, pushed.getDeltaMovement().y, 0.0);
			}
		});
		helper.runAfterDelay(14, () -> {
			float lost = pushed.getMaxHealth() - pushed.getHealth();
			pushed.discard();
			helper.assertTrue(lost > 1.0F, "the points hurt what is pushed into them: " + lost);
			ServerPlayer hunter = hunter(helper, new Vec3(5.5, 2.0, 2.5));
			Mob husk = helper.spawn(EntityTypes.HUSK, new BlockPos(1, 2, 2));
			husk.setTarget(hunter);
			helper.succeedWhen(() -> {
				husk.setTarget(hunter);
				helper.assertTrue(husk.distanceTo(hunter) < 2.2, "it finds its way: " + helper.relativeVec(husk.position()));
				float hurt = husk.getMaxHealth() - husk.getHealth();
				husk.discard();
				leave(hunter);
				helper.assertTrue(hurt < 3.0F, "round the points with a scratch at most, and not through them: " + hurt);
			});
		});
	}

	/** Nothing under it, it falls. */
	@GameTest(maxTicks = 20)
	public void itStandsOnTheGround(final GameTestHelper helper) {
		floor(helper);
		BlockPos at = new BlockPos(3, 2, 3);
		helper.setBlock(at, across(Direction.Axis.X));
		helper.setBlock(at.below(), Blocks.AIR);
		helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.AIR, at));
	}
}
