package life.shizune.mistinn.test;

import life.shizune.mistinn.deep.DeepPlaces;
import life.shizune.mistinn.deep.DeepService;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The places below and beyond, in a world with no story: the Salt Embers crust a stretch of the Nether white, with
 * salt growing from its floor and roof, under their own air; the Rust Reef stains the End's stone beside the landing
 * and hangs its islands in the void round where the anchor would stand.
 */
public final class MistinnDeepPlacesTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode spectator @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			long seed = world.getServer().computeOnServer(server -> server.overworld().getSeed());
			check(DeepPlaces.of(seed, DeepPlaces.Kind.SALT_EMBERS).size() == 4 && DeepPlaces.of(seed, DeepPlaces.Kind.RUST_REEF).size() == 5,
				"every world holds four Salt Embers and five reefs");

			// ── The Salt Embers ─────────────────────────────────────
			DeepPlaces.Place embers = DeepPlaces.of(seed, DeepPlaces.Kind.SALT_EMBERS).getFirst();
			world.getServer().runCommand("execute in minecraft:the_nether run tp @a " + embers.x() + " 70 " + embers.z());
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.NETHER, 400);
			settle(context, world);
			world.getServer().runOnServer(server -> {
				ServerLevel nether = server.getLevel(Level.NETHER);
				BlockPos middle = embers.centre(70);
				check(nether.getBiome(middle).is(DeepPlaces.SALT_EMBERS), "the middle lies under the Salt Embers' air");
				check(count(nether, middle, 24, MistinnBlocks.SALT_CINDER) > 400, "its rock is crusted with salt cinder");
				check(count(nether, middle, 24, MistinnBlocks.SALT_STALK) + count(nether, middle, 24, MistinnBlocks.SALT_DRIP) > 4,
					"salt grows up from its floor and down from its roof");
				check(count(nether, middle, 24, Blocks.CRIMSON_ROOTS) + count(nether, middle, 24, Blocks.WARPED_ROOTS) == 0, "and nothing of the fungus forests is left");
				BlockPos outside = embers.centre(70).offset(embers.radius() + 40, 0, 0);
				check(!nether.getBiome(outside).is(DeepPlaces.SALT_EMBERS), "past its edge the Nether is its own");
			});
			BlockPos view = world.getServer().computeOnServer(server -> floor(server, embers.centre(70)));
			world.getServer().runCommand("execute in minecraft:the_nether run tp @a " + view.getX() + " " + (view.getY() + 2) + " " + view.getZ() + " 30 15");
			world.getConnection().waitForChunksRender();
			context.waitTicks(60);
			context.takeScreenshot("deep-embers");

			// ── The Rust Reef ───────────────────────────────────────
			world.getServer().runCommand("execute in minecraft:the_end run tp @a 100 56 0 -90 0");
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.END, 400);
			settle(context, world);
			world.getServer().runOnServer(server -> {
				ServerLevel end = server.getLevel(Level.END);
				DeepPlaces.Place reef = DeepPlaces.anchorReef(seed);
				check(end.getBiome(new BlockPos(reef.x(), 50, reef.z())).is(DeepPlaces.RUST_REEF), "beside the landing lies the Rust Reef");
				int stained = count(end, new BlockPos(reef.x(), 48, reef.z()), 44, MistinnBlocks.RUST_TIDE_STONE)
					+ count(end, new BlockPos(reef.x(), 48, reef.z()), 44, MistinnBlocks.TIDE_MOSS);
				check(stained > 150, "its islands hang in the void, stained and mossed: " + stained);
				check(count(end, new BlockPos(reef.x(), 48, reef.z()), 44, MistinnBlocks.CHAIN_KELP) > 0, "chain kelp grows on the moss");
				check(end.getBlockState(new BlockPos(100, 48, 0)).is(Blocks.OBSIDIAN), "the landing itself is left as it is");
			});
			world.getServer().runCommand("execute in minecraft:the_end run tp @a 104 60 -14 -60 15");
			world.getConnection().waitForChunksRender();
			context.waitTicks(60);
			context.takeScreenshot("deep-reef");
		}
	}

	/** Waits for the places' chunks to be shaped. */
	private static void settle(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getConnection().waitForChunksRender();
		for (int i = 0; i < 120; i++) {
			context.waitTicks(10);
			if (i > 4 && world.getServer().computeOnServer(server -> DeepService.waiting() == 0)) {
				break;
			}
		}
		context.waitTicks(20);
	}

	/** How many of a block lie within {@code r} of {@code at} across the ground and 24 above and below. */
	private static int count(final ServerLevel level, final BlockPos at, final int r, final Block block) {
		int found = 0;
		for (BlockPos pos : BlockPos.betweenClosed(at.offset(-r, -24, -r), at.offset(r, 24, r))) {
			if (level.getBlockState(pos).is(block)) {
				found++;
			}
		}
		return found;
	}

	/** Some open floor near the middle of the Salt Embers, to stand on and look about. */
	private static BlockPos floor(final MinecraftServer server, final BlockPos middle) {
		ServerLevel nether = server.getLevel(Level.NETHER);
		for (int r = 0; r < 24; r += 2) {
			for (int y = 110; y > 32; y--) {
				BlockPos at = middle.offset(r, y - middle.getY(), r / 2);
				if (nether.getBlockState(at).isAir() && nether.getBlockState(at.above()).isAir() && nether.getBlockState(at.above(2)).isAir()
					&& !nether.getBlockState(at.below()).isAir() && nether.getFluidState(at.below()).isEmpty()) {
					return at;
				}
			}
		}
		return middle;
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
	}
}
