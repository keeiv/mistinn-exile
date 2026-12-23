package life.shizune.mistinn.test;

import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.hardship.Hardship;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.Hud;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** What a hunter may not use says why, on their own screen. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnRefusalsTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		Hardship.choose(Hardship.RUST_ANCHOR);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 -60");
			hold(world, new ItemStack(Items.CARROT));
			context.waitTicks(10);
			use(context);
			check("message.mistinn.food.stock", said(context), "stock is not eaten");

			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				BlockPos at = hunter.blockPosition().south();
				hunter.level().setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());
				hunter.level().setBlockAndUpdate(at, Blocks.CAKE.defaultBlockState());
				hunter.teleportTo(hunter.level(), at.getX() + 0.5, at.getY(), at.getZ() - 0.5, java.util.Set.of(), 0.0F, 55.0F, true);
			});
			hold(world, ItemStack.EMPTY);
			context.waitTicks(10);
			use(context);
			check("message.mistinn.food.cake", said(context), "nor is cake");

			world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 -60");
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				hunter.setAttached(LostLimbs.LOST, 1 << LostLimbs.arm(hunter.getMainArm().getOpposite()).ordinal());
			});
			hold(world, new ItemStack(Items.BOW));
			context.waitTicks(10);
			use(context);
			check("message.mistinn.limb.two_hands", said(context), "a bow takes two hands");
		} finally {
			Hardship.choose(null);
		}
	}

	private static void hold(final TestSingleplayerContext world, final ItemStack stack) {
		world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setItemInHand(InteractionHand.MAIN_HAND, stack));
	}

	private static void use(final ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);
	}

	/** The line over the hotbar. */
	private static String said(final ClientGameTestContext context) {
		return context.computeOnClient(mc -> {
			try {
				java.lang.reflect.Field line = Hud.class.getDeclaredField("overlayMessageString");
				line.setAccessible(true);
				Component said = (Component) line.get(mc.gui.hud);
				return said != null && said.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents words ? words.getKey() : "nothing";
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
	}

	private static void check(final String wanted, final String said, final String what) {
		if (!wanted.equals(said)) {
			throw new AssertionError(what + ", and says so: " + said);
		}
	}
}
