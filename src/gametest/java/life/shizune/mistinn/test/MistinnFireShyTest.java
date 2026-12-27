package life.shizune.mistinn.test;

import java.util.concurrent.atomic.AtomicReference;
import life.shizune.mistinn.enemy.FireShy;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A beast and a flame. */
public final class MistinnFireShyTest {
	private static ServerPlayer hunter(final GameTestHelper helper) {
		// the test's own ground is walled in: room to go round in, and no walls
		for (BlockPos pos : BlockPos.betweenClosed(-10, 1, -10, 12, 6, 12)) {
			helper.setBlock(pos, pos.getY() == 1 ? Blocks.STONE : Blocks.AIR);
		}
		MockHunter.hold(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)), 24);
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
		return hunter;
	}

	private static void part(final ServerPlayer hunter, final Mob beast) {
		beast.discard();
		hunter.level().getServer().getPlayerList().remove(hunter);
	}

	/** It goes round a hunter with a torch without coming near, and comes in when the torch is put away. */
	@GameTest(maxTicks = 300, padding = 16)
	public void itKeepsOff(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		hunter.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
		Mob beast = helper.spawn(EntityTypes.SPIDER, new BlockPos(8, 2, 1));
		beast.setTarget(hunter);
		AtomicReference<Double> near = new AtomicReference<>(99.0);
		AtomicReference<Boolean> shied = new AtomicReference<>(false);
		helper.onEachTick(() -> {
			if (beast.isRemoved()) {
				return;
			}
			beast.setTarget(hunter);
			if (helper.getTick() > 10 && helper.getTick() < 120) {
				near.set(Math.min(near.get(), beast.distanceTo(hunter)));
				shied.set(shied.get() || FireShy.shying(beast));
			}
		});
		helper.runAfterDelay(121, () -> {
			helper.assertTrue(shied.get(), "the torch holds it off");
			helper.assertTrue(near.get() > 3.0, "it never comes near: " + near.get());
			hunter.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
			helper.succeedWhen(() -> {
				helper.assertTrue(beast.distanceTo(hunter) < 2.6, "without it, it comes in: " + beast.distanceTo(hunter));
				part(hunter, beast);
			});
		});
	}

	/** In time it finds its courage; a blow with the torch sets it alight and takes that away again. */
	@GameTest(maxTicks = 700, padding = 16)
	public void itFindsItsCourage(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH));
		Mob beast = helper.spawn(EntityTypes.SPIDER, new BlockPos(6, 2, 1));
		beast.setTarget(hunter);
		helper.onEachTick(() -> {
			if (!beast.isRemoved()) {
				beast.setTarget(hunter);
			}
		});
		helper.startSequence().thenWaitUntil(() -> helper.assertTrue(FireShy.shying(beast), "the torch holds it off"))
			.thenWaitUntil(() -> helper.assertTrue(!FireShy.shying(beast) && beast.distanceTo(hunter) < 2.6, "in time it comes in all the same"))
			.thenExecute(() -> {
				helper.assertTrue(helper.getTick() > FireShy.HELD * 0.8, "but not at once: " + helper.getTick());
				beast.damageCooldownTime = 0;
				beast.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 1.0F);
				helper.assertTrue(beast.isOnFire(), "struck with the torch it catches");
			})
			.thenWaitUntil(() -> helper.assertTrue(FireShy.shying(beast), "and shies afresh"))
			.thenExecute(() -> part(hunter, beast)).thenSucceed();
	}
}
