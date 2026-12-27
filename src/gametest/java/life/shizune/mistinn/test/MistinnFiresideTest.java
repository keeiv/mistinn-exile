package life.shizune.mistinn.test;

import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.home.Fireside;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Sitting down by a campfire: who may, what it does for them, and what has them up again. */
public final class MistinnFiresideTest {
	private static final BlockPos FIRE = new BlockPos(3, 2, 3);

	private static ServerPlayer hunter(final GameTestHelper helper, final double x, final double z) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(new Vec3(x, 2.0, z));
		hunter.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		hunter.setOnGround(true);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		return hunter;
	}

	private static void reach(final GameTestHelper helper, final ServerPlayer hunter) {
		BlockPos at = helper.absolutePos(FIRE);
		hunter.gameMode.useItemOn(hunter, helper.getLevel(), hunter.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
	}

	private static void check(final GameTestHelper helper, final boolean ok, final String what) {
		helper.assertTrue(ok, Component.literal(what));
	}

	private static boolean sits(final ServerPlayer hunter) {
		return hunter.getVehicle() instanceof Fireside;
	}

	private static void lay(final GameTestHelper helper) {
		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
		helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState());
	}

	@GameTest(maxTicks = 80)
	public void aBareHandAtAFireSitsDown(final GameTestHelper helper) {
		lay(helper);
		ServerPlayer hunter = hunter(helper, 1.5, 3.5);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
		reach(helper, hunter);
		check(helper, !sits(hunter), "a hand with something in it does not sit down");
		hunter.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		check(helper, Fireside.mending(hunter) == 1.0F, "one who stands mends as ever");
		reach(helper, hunter);
		check(helper, sits(hunter), "a bare hand does");
		check(helper, Math.abs(hunter.getY() - helper.absoluteVec(new Vec3(0.0, 2.0, 0.0)).y) < 0.7, "and sits on the ground");
		check(helper, Fireside.mending(hunter) == Fireside.MENDS, "alone at it");
		ServerPlayer other = hunter(helper, 5.5, 3.5);
		reach(helper, other);
		check(helper, sits(other) && Fireside.mending(hunter) == Fireside.MENDS_TOGETHER, "and with company");
		hunter.setTicksFrozen(100);
		helper.runAfterDelay(25, () -> {
			// a stand-in may not be ticked by itself, but its seat is
			check(helper, hunter.getTicksFrozen() == 0, "the frost goes out of them: " + hunter.getTicksFrozen());
			check(helper, sits(hunter) && sits(other), "and they stay sitting");
			helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
			helper.runAfterDelay(12, () -> {
				check(helper, !sits(hunter) && !sits(other), "until the fire is out");
				reach(helper, hunter);
				check(helper, !sits(hunter), "and nobody sits down by a dead one");
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 60)
	public void aBlowHasThemUp(final GameTestHelper helper) {
		lay(helper);
		ServerPlayer hunter = hunter(helper, 1.5, 3.5);
		reach(helper, hunter);
		check(helper, sits(hunter), "sat down");
		hunter.hurtTime = 10;
		helper.runAfterDelay(3, () -> {
			check(helper, !sits(hunter), "a blow has them up");
			helper.succeed();
		});
	}

	/** What mends by itself every five seconds mends twice over by a fire. */
	@GameTest(maxTicks = 320)
	public void aHunterMendsSoonerThere(final GameTestHelper helper) {
		lay(helper);
		ServerPlayer hunter = hunter(helper, 1.5, 3.5);
		ServerPlayer away = hunter(helper, 5.5, 5.5);
		for (ServerPlayer each : new ServerPlayer[] {hunter, away}) {
			each.getFoodData().setFoodLevel(20);
			Body body = BodyService.get(each);
			BodyService.set(each, body.with(BodyPart.LEFT_ARM, 2.0F));
		}
		reach(helper, hunter);
		helper.succeedWhen(() -> {
			float here = BodyService.get(hunter).get(BodyPart.LEFT_ARM) - 2.0F;
			float there = BodyService.get(away).get(BodyPart.LEFT_ARM) - 2.0F;
			check(helper, there > 0.0F && Math.abs(here - there * Fireside.MENDS) < 0.01F, "by the fire " + here + ", away from it " + there);
		});
	}
}
