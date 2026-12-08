package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** A hunter's own arms in a tunnel one block wide: pictures of digging at its end, of a blade swung and of a meal, for looking at. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnTunnelArmsTest implements FabricClientGameTest {
	private static final Path DIR = Path.of("tunnel_arms");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule show_advancement_messages false");
			world.getServer().runCommand("time set 6000");
			for (boolean open : new boolean[] {true, false}) {
				String where = open ? "open-" : "tunnel-";
				world.getServer().runOnServer(server -> {
					ServerLevel level = server.overworld();
					ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
					BlockPos p = player.blockPosition().atY(200);
					for (BlockPos at : BlockPos.betweenClosed(p.offset(-4, -1, -4), p.offset(4, 4, 4))) {
						boolean hollow = at.getY() >= 200 && (open ? at.getZ() <= p.getZ() : at.getX() == p.getX() && at.getY() <= 201 && at.getZ() <= p.getZ());
						level.setBlock(at, (hollow ? Blocks.AIR : Blocks.STONE_BRICKS).defaultBlockState(), 2);
						if (hollow && at.getY() == 200 && at.getZ() == p.getZ() - 3 && at.getX() == p.getX()) {
							level.setBlock(at, Blocks.TORCH.defaultBlockState(), 2);
						}
					}
					player.teleportTo(level, p.getX() + 0.5, 200, p.getZ() + 0.5, Set.of(), 0.0F, 10.0F, true);
					player.getFoodData().setFoodLevel(8);
					player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
				});
				world.getServer().runCommand("effect give @a minecraft:night_vision infinite 0 true");
				world.getServer().runCommand("item replace entity @a armor.chest with iron_chestplate");
				world.getServer().runCommand("effect give @a minecraft:mining_fatigue infinite 3 true");
				context.waitTicks(30);
				context.getInput().holdKey(options -> options.keyAttack);
				for (int i = 0; i < 10; i++) {
					picture(context, where + "dig-" + i);
				}
				context.getInput().releaseKey(options -> options.keyAttack);
				world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COOKED_BEEF)));
				context.waitTicks(20);
				context.getInput().holdKey(options -> options.keyUse);
				context.waitTicks(16);
				picture(context, where + "eat");
				context.getInput().releaseKey(options -> options.keyUse);
				context.waitTicks(10);
			}
		}
	}

	private static void picture(final ClientGameTestContext context, final String name) {
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(DIR));
	}
}
