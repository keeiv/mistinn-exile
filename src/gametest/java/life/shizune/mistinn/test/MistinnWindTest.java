package life.shizune.mistinn.test;

import java.util.Set;
import java.util.function.BooleanSupplier;
import life.shizune.mistinn.client.ClientSettings;
import life.shizune.mistinn.client.sound.Acoustics;
import life.shizune.mistinn.client.sound.Wind;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The wind, measured rather than heard (the tests run silent). High up on an open platform it blows strong; a little
 * above the sea it is weaker, and a storm there makes it stronger; under a roof with open sides it is faint and comes
 * through the walls; shut in a hut it is fainter and duller still; under rock all round it dies away and stops. The sound device gives back no error throughout.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnWindTest implements FabricClientGameTest {
	private static final int HIGH = 200;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule advance_weather false");
			world.getServer().runCommand("weather clear");
			context.runOnClient(mc -> ClientSettings.set(ClientSettings.ACOUSTICS, true));
			BlockPos[] at = new BlockPos[2];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos base = player(server).blockPosition();
				at[0] = base.atY(HIGH);
				at[1] = base.offset(64, 0, 0).atY(level.getSeaLevel() + 2);
				fill(level, at[0], -12, -1, -12, 12, -1, 12, Blocks.STONE);
				fill(level, at[1], -12, -1, -12, 12, -1, 12, Blocks.STONE);
				fill(level, at[1], -12, 0, -12, 12, 6, 12, Blocks.AIR);
			});
			BlockPos high = at[0];
			BlockPos low = at[1];

			// high and open
			stand(context, world, high);
			check(context.computeOnClient(mc -> Wind.sky()) > 0.99F, "the platform high up is open to the sky: " + context.computeOnClient(mc -> Wind.sky()));
			float strong = context.computeOnClient(mc -> Wind.target());
			check(strong > 0.8F, "high and open, the wind blows strong: " + strong);
			check(eventually(context, () -> context.computeOnClient(mc -> Wind.playing() && Wind.volume() > Wind.LOUDEST * 0.5F), 200),
				"and is heard, rising to it: " + context.computeOnClient(mc -> Wind.volume()));
			check(context.computeOnClient(mc -> Wind.depth()) == 0.0F, "with nothing between");

			// just above the sea: weaker, and a storm makes it stronger
			stand(context, world, low);
			float calm = context.computeOnClient(mc -> Wind.target());
			check(calm < strong * 0.6F && calm > 0.05F, "just above the sea it is weaker: " + calm + " against " + strong);
			world.getServer().runCommand("weather thunder");
			check(eventually(context, () -> context.computeOnClient(mc -> Wind.target()) > calm + 0.3F, 400),
				"a storm there makes it stronger: " + context.computeOnClient(mc -> Wind.target()) + " against " + calm);
			world.getServer().runCommand("weather clear");

			// under a roof with open sides: faint, through the walls
			stand(context, world, high);
			world.getServer().runOnServer(server -> fill(server.overworld(), high, -5, 3, -5, 5, 3, 5, Blocks.STONE));
			context.waitTicks(12);
			float sky = context.computeOnClient(mc -> Wind.sky());
			float roofed = context.computeOnClient(mc -> Wind.target());
			check(sky > 0.2F && sky < 0.7F, "under the roof the sky is only seen about: " + sky);
			check(roofed > 0.02F && roofed < strong * 0.7F, "the wind there is fainter: " + roofed + " against " + strong);
			float roofDepth = context.computeOnClient(mc -> Wind.depth());
			check(roofDepth > 0.2F, "and comes a little dulled: " + roofDepth);

			// a closed hut in the open: the wind outside is heard, dull, through its walls
			box(world, high, Blocks.STONE);
			context.waitTicks(12);
			float hut = context.computeOnClient(mc -> Wind.target());
			check(hut > 0.0F && hut < roofed * 0.7F, "shut in a hut, the wind outside is fainter still: " + hut + " against " + roofed);
			check(context.computeOnClient(mc -> Wind.depth()) > roofDepth + 0.4F, "and duller: " + context.computeOnClient(mc -> Wind.depth()));

			// deep in the rock, no sky near: it dies away and stops
			world.getServer().runOnServer(server -> fill(server.overworld(), high, -12, 8, -12, 12, 8, 12, Blocks.STONE));
			context.waitTicks(12);
			check(context.computeOnClient(mc -> Wind.sky()) == 0.0F && context.computeOnClient(mc -> Wind.target()) == 0.0F,
				"under rock all round, no sky near: no wind");
			check(eventually(context, () -> !context.computeOnClient(mc -> Wind.playing()), 300), "it dies away and stops");
			world.getServer().runOnServer(server -> fill(server.overworld(), high, -12, 8, -12, 12, 8, 12, Blocks.AIR));
			box(world, high, Blocks.AIR);
			check(eventually(context, () -> context.computeOnClient(mc -> Wind.playing()), 40), "and starts again once the rock is gone");
			check(context.computeOnClient(mc -> Acoustics.errors()) == 0, "the sound device gave back no error");
		}
	}

	private static void stand(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos at) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.getAbilities().flying = false;
			player.onUpdateAbilities();
			player.teleportTo(server.overworld(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
		});
		context.waitTicks(25);
	}

	/** A closed room of a block round the listener (nine across, four high inside), or none (air). */
	private static void box(final TestSingleplayerContext world, final BlockPos p, final Block block) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			fill(level, p, -5, 0, -5, 5, 4, 5, block);
			fill(level, p, -4, 0, -4, 4, 3, 4, Blocks.AIR);
		});
	}

	private static void fill(final ServerLevel level, final BlockPos p, final int x0, final int y0, final int z0, final int x1, final int y1,
		final int z1, final Block block) {
		for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
			for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
				for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
					level.setBlock(p.offset(x, y, z), block.defaultBlockState(), 2);
				}
			}
		}
	}

	private static boolean eventually(final ClientGameTestContext context, final BooleanSupplier test, final int ticks) {
		for (int i = 0; i < ticks; i++) {
			if (test.getAsBoolean()) {
				return true;
			}
			context.waitTick();
		}
		return test.getAsBoolean();
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn wind] ok: " + what);
	}
}
