package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.wild.FenGas;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * The fen's gas. A hunter in the mire with a lantern in hand: the mire never hisses. With a torch: it hisses, and a
 * moment later goes up round them (they are set alight). With a torch again, stepping out onto the peat as it hisses:
 * nothing goes up. Picture: the gas going up round a torch (wild-fen-gas.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnFenGasTest implements FabricClientGameTest {
	private static final int Y = 100;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 18000");
			context.waitTicks(20);

			// mire to the east, peat to the west
			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y).offset(0, 0, 120);
				BlockPos p = at[0];
				for (int x = -8; x <= 8; x++) {
					for (int z = -8; z <= 8; z++) {
						level.setBlock(p.offset(x, -1, z), (x >= 0 ? MistinnBlocks.FEN_MIRE : MistinnBlocks.FEN_PEAT).defaultBlockState(), 2);
						level.setBlock(p.offset(x, -2, z), MistinnBlocks.FEN_PEAT.defaultBlockState(), 2);
						for (int y = 0; y <= 5; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				player.setGameMode(GameType.SURVIVAL);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 6000, 2));
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LANTERN));
				player.teleportTo(level, p.getX() + 3.5, Y, p.getZ() + 0.5, Set.of(), 90.0F, 55.0F, true);
				FenGas.certain = true;
			});
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();
			check(world.getServer().computeOnServer(server -> FenGas.inMire(player(server))), "the hunter stands in the mire");

			// a lantern keeps its flame behind glass
			boolean hissed = false;
			for (int i = 0; i < 60 && !hissed; i++) {
				context.waitTick();
				hissed = world.getServer().computeOnServer(server -> FenGas.hissing(player(server)));
			}
			check(!hissed, "with a lantern in hand the mire never hisses");

			// a torch: it hisses, then goes up
			world.getServer().runOnServer(server -> player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH)));
			for (int i = 0; i < 40 && !hissed; i++) {
				context.waitTick();
				hissed = world.getServer().computeOnServer(server -> FenGas.hissing(player(server)));
			}
			check(hissed, "with a torch in hand the mire hisses");
			boolean alight = false;
			for (int i = 0; i < FenGas.HISS + 10 && !alight; i++) {
				context.waitTick();
				alight = world.getServer().computeOnServer(server -> player(server).isOnFire());
			}
			check(alight, "a moment later the gas goes up round the hunter");
			context.runOnClient(mc -> mc.gui.hud.toggle());
			context.waitTicks(2);
			context.takeScreenshot(TestScreenshotOptions.of("wild-fen-gas").disableCounterPrefix().withDestinationDir(Path.of("photos")));
			context.runOnClient(mc -> mc.gui.hud.toggle());

			// a torch again, but the hunter steps out onto the peat as it hisses
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.clearFire();
				player.teleportTo(server.overworld(), at[0].getX() + 5.5, Y, at[0].getZ() + 4.5, Set.of(), 90.0F, 30.0F, true);
			});
			// the mire rests a while after it goes up
			hissed = false;
			for (int i = 0; i < 260 && !hissed; i++) {
				context.waitTick();
				hissed = world.getServer().computeOnServer(server -> FenGas.hissing(player(server)));
			}
			check(hissed, "after a rest the mire hisses again");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.teleportTo(server.overworld(), at[0].getX() - 4.5, Y, at[0].getZ() + 4.5, Set.of(), 90.0F, 30.0F, true);
			});
			boolean burnt = false;
			for (int i = 0; i < FenGas.HISS + 10; i++) {
				context.waitTick();
				burnt |= world.getServer().computeOnServer(server -> player(server).isOnFire());
			}
			check(!burnt, "a hunter who steps out of the mire as it hisses is not caught");
			world.getServer().runOnServer(server -> FenGas.certain = false);
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn fen gas] ok: " + what);
	}
}
