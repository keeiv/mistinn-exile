package life.shizune.mistinn.test;

import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.registry.GearBlocks;
import life.shizune.mistinn.trap.CaskBlock;
import life.shizune.mistinn.trap.CaskBlockEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A breaching cask goes off three seconds after it is struck, or at once if it is shot or run into; and what it does then. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnCaskTest {
	private static final BlockPos CASK = new BlockPos(2, 2, 2);

	private static GreatBeast beast(final GameTestHelper helper, final Vec3 where) {
		BlockPos.betweenClosed(0, 1, 0, 7, 1, 7).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
		GreatBeast beast = HuntKinds.byId("stormhide").type().create(helper.getLevel(), EntitySpawnReason.COMMAND);
		beast.snapTo(helper.absoluteVec(where));
		beast.setSize(1.0F);
		beast.setNoAi(true);
		helper.getLevel().addFreshEntity(beast);
		return beast;
	}

	private static ServerPlayer hunter(final GameTestHelper helper, final Vec3 where) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(helper.absoluteVec(where));
		return hunter;
	}

	private static void strike(final GameTestHelper helper, final ServerPlayer hunter) {
		helper.getBlockState(CASK).attack(helper.getLevel(), helper.absolutePos(CASK), hunter);
	}

	/** Struck, it burns down and goes off; the one beside it follows, and neither is spared for the other. No block is lost. */
	@GameTest(maxTicks = 120)
	public void struckItGoesOffInThreeSeconds(final GameTestHelper helper) {
		GreatBeast beast = beast(helper, new Vec3(4.5, 2.0, 4.5));
		ServerPlayer hunter = hunter(helper, new Vec3(-4.0, 2.0, -4.0));
		helper.setBlock(CASK, GearBlocks.BREACHING_CASK);
		float[] life = {beast.getHealth(), 0.0F, 0.0F};
		strike(helper, hunter);
		helper.assertTrue(helper.getBlockState(CASK).getValue(CaskBlock.LIT), "its fuse burns");
		helper.runAfterDelay(CaskBlockEntity.FUSE - 5, () -> {
			helper.assertTrue(helper.getBlockState(CASK).is(GearBlocks.BREACHING_CASK) && beast.getHealth() == life[0], "not yet");
			helper.setBlock(CASK.east(), GearBlocks.BREACHING_CASK);
		});
		helper.onEachTick(() -> {
			if (life[1] == 0.0F && beast.getHealth() < life[0]) {
				life[1] = beast.getHealth();
			}
		});
		helper.runAfterDelay(CaskBlockEntity.FUSE + CaskBlockEntity.CATCHES + 6, () -> {
			life[2] = beast.getHealth();
			boolean owed = !helper.getBlockState(CASK).is(GearBlocks.BREACHING_CASK) && !helper.getBlockState(CASK.east()).is(GearBlocks.BREACHING_CASK);
			boolean whole = helper.getBlockState(CASK.below()).is(Blocks.STONE);
			beast.discard();
			hunter.level().getServer().getPlayerList().remove(hunter);
			float once = life[0] - life[1];
			helper.assertTrue(once > 20.0F && once < 40.0F, "about a twelfth of it: " + once + " of " + life[0]);
			helper.assertTrue(Math.abs(life[1] - life[2] - once) < 4.0F, "and the second as much again: " + (life[1] - life[2]));
			helper.assertTrue(owed && whole, "both are spent, and the ground is as it was: " + owed + ", " + whole);
			helper.succeed();
		});
	}

	/** An arrow sets it off where it stands, and whoever is by is hurt: a hunter too, though not to death. */
	@GameTest(maxTicks = 120)
	public void shotItGoesOffAtOnce(final GameTestHelper helper) {
		BlockPos.betweenClosed(0, 1, 0, 7, 1, 7).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
		ServerPlayer hunter = hunter(helper, new Vec3(4.5, 2.0, 2.5));
		helper.setBlock(CASK, GearBlocks.BREACHING_CASK);
		// one just come into the world is not hurt for a while
		helper.runAfterDelay(70, () -> {
			float before = hunter.getHealth();
			Arrow arrow = EntityTypes.ARROW.create(helper.getLevel(), EntitySpawnReason.COMMAND);
			arrow.snapTo(helper.absoluteVec(new Vec3(2.5, 2.6, 5.5)));
			arrow.shoot(0.0, 0.0, -1.0, 1.6F, 0.0F);
			helper.getLevel().addFreshEntity(arrow);
			helper.runAfterDelay(6, () -> {
				float hurt = before - hunter.getHealth();
				hunter.level().getServer().getPlayerList().remove(hunter);
				helper.assertTrue(helper.getBlockState(CASK).isAir(), "gone at once");
				helper.assertTrue(hurt > 2.0F && before - hurt > 0.0F, "and it hurts, but does not kill: " + hurt);
				helper.succeed();
			});
		});
	}

	/** A great beast at a run sets it off; one that only stands by it does not. */
	@GameTest(maxTicks = 60)
	public void aBeastRunsIntoIt(final GameTestHelper helper) {
		GreatBeast beast = beast(helper, new Vec3(3.5, 2.0, 3.5));
		helper.setBlock(CASK, GearBlocks.BREACHING_CASK);
		helper.runAfterDelay(10, () -> helper.assertTrue(helper.getBlockState(CASK).is(GearBlocks.BREACHING_CASK), "it stands beside it"));
		helper.onEachTick(() -> {
			if (helper.getTick() > 12) {
				beast.setDeltaMovement(-0.4, 0.0, 0.0);
			}
		});
		helper.runAfterDelay(20, () -> {
			beast.discard();
			helper.assertTrue(helper.getBlockState(CASK).isAir(), "it ran into it");
			helper.succeed();
		});
	}

	/** Not yet lit, it is taken up again; lit, it is left alone. */
	@GameTest
	public void itIsTakenUpAgain(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, new Vec3(3.5, 2.0, 2.5));
		helper.setBlock(CASK, GearBlocks.BREACHING_CASK);
		BlockPos at = helper.absolutePos(CASK);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
		helper.getBlockState(CASK).useWithoutItem(helper.getLevel(), hunter, hit);
		helper.assertTrue(helper.getBlockState(CASK).isAir() && Carried.count(hunter, GearBlocks.BREACHING_CASK.asItem()) == 1, "back in the pack");
		helper.setBlock(CASK, GearBlocks.BREACHING_CASK);
		strike(helper, hunter);
		helper.getBlockState(CASK).useWithoutItem(helper.getLevel(), hunter, hit);
		boolean stands = helper.getBlockState(CASK).is(GearBlocks.BREACHING_CASK);
		helper.setBlock(CASK, Blocks.AIR);
		hunter.level().getServer().getPlayerList().remove(hunter);
		helper.assertTrue(stands, "nobody picks up a burning one");
		helper.succeed();
	}
}
