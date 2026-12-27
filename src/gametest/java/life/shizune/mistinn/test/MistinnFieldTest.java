package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.enemy.WindupService;
import life.shizune.mistinn.field.BarricadeBlock;
import life.shizune.mistinn.field.BellLineBlock;
import life.shizune.mistinn.field.SandbagsBlock;
import life.shizune.mistinn.naval.FlintlockItem;
import life.shizune.mistinn.registry.FieldBlocks;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.sound.Surfaces;
import life.shizune.mistinn.stamina.RollService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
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

	private static long ringing(final GameTestHelper helper) {
		return BlockPos.betweenClosedStream(0, 2, 0, 7, 2, 7).map(helper::getBlockState).filter(state -> state.is(FieldBlocks.BELL_LINE) && state.getValue(BellLineBlock.RINGING)).count();
	}

	/** A line of bells between two pegs: something walking over one of them rings them all, and a lamp beside it lights until they are still. */
	@GameTest(maxTicks = 120)
	public void theWholeLineRings(final GameTestHelper helper) {
		floor(helper);
		BlockPos.betweenClosed(1, 2, 3, 6, 2, 3).forEach(pos -> helper.setBlock(pos, FieldBlocks.BELL_LINE));
		// each settles its own ends by what is set down beside it
		BlockState first = helper.getBlockState(new BlockPos(1, 2, 3));
		BlockState middle = helper.getBlockState(new BlockPos(3, 2, 3));
		BlockState last = helper.getBlockState(new BlockPos(6, 2, 3));
		helper.assertTrue(first.getValue(BellLineBlock.START) && !first.getValue(BellLineBlock.END), "pegged where it starts: " + first);
		helper.assertTrue(!middle.getValue(BellLineBlock.START) && !middle.getValue(BellLineBlock.END), "and nowhere between: " + middle);
		helper.assertTrue(!last.getValue(BellLineBlock.START) && last.getValue(BellLineBlock.END), "and where it ends: " + last);
		helper.setBlock(new BlockPos(6, 2, 4), Blocks.REDSTONE_LAMP);
		Mob husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(2.5, 2.0, 2.2));
		husk.setNoAi(false);
		int[] walked = {0};
		helper.onEachTick(() -> {
			if (walked[0]++ < 14) {
				husk.setDeltaMovement(0.0, husk.getDeltaMovement().y, 0.14);
			}
		});
		helper.startSequence().thenWaitUntil(() -> {
			helper.assertTrue(ringing(helper) == 6, "all six ring: " + ringing(helper));
			helper.assertBlockProperty(new BlockPos(6, 2, 4), RedstoneLampBlock.LIT, true);
		}).thenExecute(husk::discard).thenWaitUntil(() -> {
			helper.assertTrue(ringing(helper) == 0, "and are still again: " + ringing(helper));
			helper.assertBlockProperty(new BlockPos(6, 2, 4), RedstoneLampBlock.LIT, false);
		}).thenSucceed();
	}

	/** A hunter who steps over it crouched is not heard; one who walks through it is, and so is an arrow. */
	@GameTest(maxTicks = 160)
	public void steppedOverItIsStill(final GameTestHelper helper) {
		floor(helper);
		BlockPos.betweenClosed(1, 2, 3, 6, 2, 3).forEach(pos -> helper.setBlock(pos, FieldBlocks.BELL_LINE));
		ServerPlayer hunter = hunter(helper, new Vec3(2.5, 2.0, 1.5));
		BellLineBlock line = (BellLineBlock) FieldBlocks.BELL_LINE;
		BlockPos at = new BlockPos(2, 2, 3);
		hunter.setShiftKeyDown(true);
		pass(helper, hunter, at);
		helper.assertTrue(ringing(helper) == 0, "crouched, over it without a sound");
		hunter.setShiftKeyDown(false);
		pass(helper, hunter, at);
		helper.assertTrue(ringing(helper) == 6, "upright, through it: " + ringing(helper));
		helper.runAfterDelay(BellLineBlock.RINGS + 2, () -> {
			helper.assertTrue(ringing(helper) == 0, "it is still again");
			Mob husk = helper.spawn(EntityTypes.HUSK, new BlockPos(6, 2, 6));
			line.ring(helper.getLevel(), helper.absolutePos(at), husk);
			helper.assertTrue(NoiseService.heard(husk) == null, "one of their own on it brings nobody");
			line.ring(helper.getLevel(), helper.absolutePos(at), null);
			helper.assertTrue(NoiseService.heard(husk) != null, "anything else is worth a look");
			husk.discard();
			leave(hunter);
			helper.succeed();
		});
	}

	/** An arrow rings it as it comes down through it, and not again for lying there; with the ground gone from under it the line falls. */
	@GameTest(maxTicks = 160)
	public void anArrowRingsItOnce(final GameTestHelper helper) {
		floor(helper);
		BlockPos.betweenClosed(1, 2, 3, 6, 2, 3).forEach(pos -> helper.setBlock(pos, FieldBlocks.BELL_LINE));
		Arrow arrow = helper.spawn(EntityTypes.ARROW, new Vec3(2.5, 4.5, 3.5));
		arrow.setDeltaMovement(0.0, -1.0, 0.0);
		int[] rung = {0};
		boolean[] rings = {false};
		helper.onEachTick(() -> {
			boolean now = ringing(helper) > 0;
			if (now && !rings[0]) {
				rung[0]++;
			}
			rings[0] = now;
		});
		helper.runAfterDelay(110, () -> {
			helper.assertTrue(arrow.isAlive() && arrow.position().y < helper.absoluteVec(new Vec3(0.0, 2.4, 0.0)).y, "the arrow lies under the line: " + helper.relativeVec(arrow.position()));
			helper.assertTrue(rung[0] == 1, "and rang it once: " + rung[0]);
			helper.setBlock(new BlockPos(4, 1, 3), Blocks.AIR);
			helper.assertBlockNotPresent(FieldBlocks.BELL_LINE, new BlockPos(4, 2, 3));
			helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 3)).getValue(BellLineBlock.END), "the line beside the gap is pegged down");
			arrow.discard();
			helper.succeed();
		});
	}

	/** The hunter comes through the block at a walk, as the game would tell it. */
	private static void pass(final GameTestHelper helper, final ServerPlayer hunter, final BlockPos at) {
		hunter.setKnownMovement(new Vec3(0.0, 0.0, 0.2));
		hunter.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(at)));
		helper.getBlockState(at).entityInside(helper.getLevel(), helper.absolutePos(at), hunter, InsideBlockEffectApplier.NOOP, true);
	}

	/** A creeper's blast against a wall of sandbags leaves it standing, and stone beside it gone. */
	@GameTest(maxTicks = 20)
	public void theBagsTakeTheBlast(final GameTestHelper helper) {
		floor(helper);
		BlockPos.betweenClosed(2, 2, 5, 3, 3, 5).forEach(pos -> helper.setBlock(pos, sandbags(SlabType.DOUBLE)));
		BlockPos.betweenClosed(4, 2, 5, 5, 3, 5).forEach(pos -> helper.setBlock(pos, Blocks.STONE_BRICKS));
		Vec3 at = helper.absoluteVec(new Vec3(4.0, 2.5, 3.9));
		helper.getLevel().explode(null, at.x, at.y, at.z, 3.0F, Level.ExplosionInteraction.TNT);
		long bags = BlockPos.betweenClosedStream(2, 2, 5, 3, 3, 5).filter(pos -> helper.getBlockState(pos).is(FieldBlocks.SANDBAGS)).count();
		long bricks = BlockPos.betweenClosedStream(4, 2, 5, 5, 3, 5).filter(pos -> helper.getBlockState(pos).is(Blocks.STONE_BRICKS)).count();
		helper.assertTrue(bags == 4, "every bag stands: " + bags);
		helper.assertTrue(bricks < 4, "where bricks do not: " + bricks);
		helper.succeed();
	}

	private static BlockState sandbags(final SlabType type) {
		return FieldBlocks.SANDBAGS.defaultBlockState().setValue(SlabBlock.TYPE, type);
	}

	/** A gun rests on bags of the height of the chest, standing or crouched behind them, and on nothing lower, higher or behind the hunter. */
	@GameTest(maxTicks = 20)
	public void aGunRestsOnThem(final GameTestHelper helper) {
		floor(helper);
		ServerPlayer hunter = hunter(helper, new Vec3(3.5, 2.0, 2.65));
		hunter.setYRot(0.0F);
		FlintlockItem musket = (FlintlockItem) MistinnItems.FLINTLOCK;
		BlockPos low = new BlockPos(3, 2, 3);
		int free = musket.steadyAfter(hunter);
		helper.setBlock(low, sandbags(SlabType.BOTTOM));
		helper.assertTrue(!SandbagsBlock.rests(hunter), "half a block is too low");
		helper.setBlock(low, sandbags(SlabType.DOUBLE));
		helper.assertTrue(SandbagsBlock.rests(hunter), "a whole one is right");
		int rested = musket.steadyAfter(hunter);
		helper.assertTrue(rested < free * 0.75, "and steady sooner: " + rested + " against " + free);
		helper.setBlock(low.above(), sandbags(SlabType.BOTTOM));
		helper.assertTrue(SandbagsBlock.rests(hunter), "one and a half is as high as it goes");
		helper.setBlock(low.above(), sandbags(SlabType.DOUBLE));
		helper.assertTrue(!SandbagsBlock.rests(hunter), "two is over the head");
		helper.setBlock(low.above(), Blocks.AIR);
		hunter.setYRot(180.0F);
		helper.assertTrue(!SandbagsBlock.rests(hunter), "nor do they help behind the back");
		helper.assertTrue(helper.getBlockState(low).getLightDampening() == 15 && sandbags(SlabType.BOTTOM).getLightDampening() < 15, "no light through a full block of them");
		float stone = Surfaces.damping(Blocks.STONE.defaultBlockState(), helper.getLevel(), helper.absolutePos(low));
		float bags = Surfaces.damping(helper.getBlockState(low), helper.getLevel(), helper.absolutePos(low));
		helper.assertTrue(bags > stone, "less is heard through them than through stone: " + bags + " against " + stone);
		leave(hunter);
		helper.succeed();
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
