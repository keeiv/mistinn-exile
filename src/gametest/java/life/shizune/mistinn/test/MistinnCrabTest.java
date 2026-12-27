package life.shizune.mistinn.test;

import java.util.EnumSet;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.food.StationFood;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.shore.MistHeron;
import life.shizune.mistinn.shore.SaltCrab;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Salt crabs: they run and dig in from who walks up on them and from noise, and come up in a hand from any side but the front; and what herons do about them. */
public final class MistinnCrabTest {
	private static SaltCrab crab(final GameTestHelper helper) {
		for (BlockPos at : BlockPos.betweenClosed(0, 0, 0, 7, 1, 7)) {
			helper.setBlock(at, at.getY() == 0 ? Blocks.STONE : Blocks.SAND);
		}
		return helper.spawn(MistinnEntities.SALT_CRAB, new Vec3(4.0, 2.0, 4.0));
	}

	private static ServerPlayer hunter(final GameTestHelper helper, final double z, final boolean crouched) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(new Vec3(4.0, 2.0, z));
		hunter.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		hunter.setShiftKeyDown(crouched);
		hunter.setPose(crouched ? Pose.CROUCHING : Pose.STANDING);
		hunter.getInventory().clearContent();
		return hunter;
	}

	private static int caught(final ServerPlayer hunter) {
		return hunter.getInventory().countItem(MistinnItems.FOODS.get(StationFood.SALT_CRAB));
	}

	@GameTest(maxTicks = 200)
	public void theyDigInFromAWalker(final GameTestHelper helper) {
		SaltCrab crab = crab(helper);
		ServerPlayer hunter = hunter(helper, 1.0, true);
		helper.runAfterDelay(20, () -> {
			helper.assertFalse(crab.buried(), "one crouched three blocks off does not trouble it");
			hunter.setShiftKeyDown(false);
			hunter.setPose(Pose.STANDING);
		});
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(crab.buried(), "one who stands there sends it into the sand");
			helper.assertTrue(crab.getBbHeight() < 0.2F, "with only its eyes out: " + crab.getBbHeight());
			crab.interact(hunter, InteractionHand.MAIN_HAND, Vec3.ZERO);
			helper.assertTrue(crab.isAlive() && caught(hunter) == 0, "a bare hand does not get it out");
			ItemStack shovel = new ItemStack(Items.IRON_SHOVEL);
			hunter.setItemInHand(InteractionHand.MAIN_HAND, shovel);
			crab.interact(hunter, InteractionHand.MAIN_HAND, Vec3.ZERO);
			helper.assertTrue(crab.isRemoved() && caught(hunter) == 1 && shovel.getDamageValue() == 1, "a shovel does");
			hunter.level().getServer().getPlayerList().remove(hunter);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void aHandFromBehindButNotFromTheFront(final GameTestHelper helper) {
		SaltCrab crab = crab(helper);
		crab.setNoAi(true);
		ServerPlayer hunter = hunter(helper, 2.8, true);
		helper.runAfterDelay(5, () -> {
			crab.setYBodyRot(180.0F);
			helper.assertTrue(crab.facing(hunter.position()), "its claws are towards the hunter");
			crab.interact(hunter, InteractionHand.MAIN_HAND, Vec3.ZERO);
			helper.assertTrue(crab.isAlive() && caught(hunter) == 0, "from the front it pinches and gets away");
			crab.setYBodyRot(0.0F);
			helper.assertFalse(crab.facing(hunter.position()), "its back is towards the hunter");
			crab.interact(hunter, InteractionHand.MAIN_HAND, Vec3.ZERO);
			helper.assertTrue(crab.isRemoved() && caught(hunter) == 1, "from behind it is caught");
			hunter.level().getServer().getPlayerList().remove(hunter);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void aLoudNoiseSendsThemDown(final GameTestHelper helper) {
		SaltCrab crab = crab(helper);
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(crab.onGround() && !crab.buried(), "it stands on the sand");
			NoiseService.hear(helper.getLevel(), helper.absoluteVec(new Vec3(4.0, 2.0, 0.0)), 20.0);
		});
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(crab.buried(), "a loud noise sends it into the sand at once");
			helper.succeed();
		});
	}

	/** Well away from the other tests: a heron that sees a hunter or a creature of the mist goes up. */
	@GameTest(maxTicks = 1200, padding = 12)
	public void aHeronStalksOneAndStabs(final GameTestHelper helper) {
		SaltCrab crab = crab(helper);
		crab.setNoAi(true);
		crab.snapTo(helper.absoluteVec(new Vec3(6.0, 2.0, 6.0)));
		// one that never moves never finds out that it stands on something, and only digs in where it does
		crab.setOnGround(true);
		MistHeron heron = helper.spawn(MistinnEntities.MIST_HERON, new Vec3(1.5, 2.0, 1.5));
		EnumSet<MistHeron.Posture> seen = EnumSet.noneOf(MistHeron.Posture.class);
		helper.onEachTick(() -> seen.add(heron.posture()));
		helper.succeedWhen(() -> {
			helper.assertTrue(crab.isRemoved() || crab.buried(), "it is eaten, or dug in from a stab that missed; crab on the ground: " + crab.onGround());
			helper.assertTrue(seen.containsAll(EnumSet.of(MistHeron.Posture.STALK, MistHeron.Posture.DRAWN, MistHeron.Posture.STAB)), "after a stalk and a drawn neck: " + seen);
			helper.assertTrue(heron.posture() == MistHeron.Posture.NONE, "and the heron stands easy again");
		});
	}
}
