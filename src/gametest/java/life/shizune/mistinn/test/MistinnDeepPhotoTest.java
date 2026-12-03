package life.shizune.mistinn.test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.deep.DeepPlaces;
import life.shizune.mistinn.deep.DeepService;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Photos of the Salt Embers and the Rust Reef in a real world, HUD hidden, with the counts behind their density maps:
 * where the places fall across many seeds, and what each column of the photographed places holds. Runs only in photo
 * mode (-PphotoMode -PonlyTest=MistinnDeepPhotoTest); writes photos/deep-*.png and deepdata/*.csv in the run folder.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnDeepPhotoTest implements FabricClientGameTest {
	private static final String SEED = "mistinn-deep";
	private static final int SEEDS = 6000;
	private static final Block[] EMBER_BLOCKS = {MistinnBlocks.SALT_CINDER, MistinnBlocks.SALT_CRUST, MistinnBlocks.SALT_STALK,
		MistinnBlocks.SALT_DRIP, MistinnBlocks.RUST_VENT, Blocks.BONE_BLOCK, Blocks.IRON_CHAIN};
	private static final String EMBER_HEAD = "cinder,crust,stalk,drip,vent,bone,chain";
	private static final Block[] REEF_BLOCKS = {MistinnBlocks.RUST_TIDE_STONE, MistinnBlocks.TIDE_MOSS, MistinnBlocks.CHAIN_KELP,
		MistinnBlocks.ANCHOR_IRON, Blocks.END_STONE};
	private static final String REEF_HEAD = "stone,moss,kelp,iron,endstone";

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass()) || !Boolean.getBoolean("mistinn.photo")) {
			return;
		}
		context.runOnClient(mc -> {
			mc.options.graphicsPreset().set(GraphicsPreset.FABULOUS);
			mc.options.renderDistance().set(16);
			mc.getWindow().setWindowed(1920, 1080);
		});
		Path data = Path.of("deepdata");
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(SEED)).create()) {
			context.waitTicks(200);
			world.getServer().runCommand("gamemode spectator @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			long seed = world.getServer().computeOnServer(server -> server.overworld().getSeed());
			write(data.resolve("seeds.csv"), seeds(seed));
			context.runOnClient(mc -> mc.gui.hud.toggle());
			try {
				// ── The Salt Embers ─────────────────────────────────────
				DeepPlaces.Place embers = DeepPlaces.of(seed, DeepPlaces.Kind.SALT_EMBERS).getFirst();
				arrive(context, world, Level.NETHER, embers, 70);
				write(data.resolve("embers.csv"), columns(world, Level.NETHER, embers, EMBER_BLOCKS, EMBER_HEAD, 0, 125));
				List<double[]> emberViews = world.getServer().computeOnServer(server -> emberViews(server.getLevel(Level.NETHER), embers));
				shoot(context, world, "deep-embers", emberViews);

				// ── The Rust Reef round the anchor ──────────────────────
				DeepPlaces.Place anchor = DeepPlaces.anchorReef(seed);
				arrive(context, world, Level.END, anchor, 70);
				write(data.resolve("reef-anchor.csv"), columns(world, Level.END, anchor, REEF_BLOCKS, REEF_HEAD, 0, 110));
				List<double[]> anchorViews = new ArrayList<>();
				for (int i = 0; i < 3; i++) {
					double a = Math.PI * 0.35 + i * Math.PI * 0.62;
					anchorViews.add(new double[] {anchor.x() + Math.cos(a) * 62, 66, anchor.z() + Math.sin(a) * 62, anchor.x(), 46, anchor.z()});
				}
				anchorViews.add(new double[] {anchor.x() - 30, 96, anchor.z() + 8, anchor.x() + 6, 46, anchor.z()});
				shoot(context, world, "deep-reef-anchor", anchorViews);

				// ── A far reef ──────────────────────────────────────────
				DeepPlaces.Place far = DeepPlaces.of(seed, DeepPlaces.Kind.RUST_REEF).get(1);
				arrive(context, world, Level.END, far, 80);
				write(data.resolve("reef-far.csv"), columns(world, Level.END, far, REEF_BLOCKS, REEF_HEAD, 0, 110));
				List<double[]> farViews = world.getServer().computeOnServer(server -> farViews(server.getLevel(Level.END), far));
				shoot(context, world, "deep-reef-far", farViews);
			} finally {
				context.runOnClient(mc -> mc.gui.hud.toggle());
			}
		}
	}

	/** Goes to a place, keeps its chunks loaded and waits until every one of them is shaped. */
	private static void arrive(final ClientGameTestContext context, final TestSingleplayerContext world, final ResourceKey<Level> dimension,
		final DeepPlaces.Place place, final int y) {
		String in = "execute in " + dimension.identifier();
		world.getServer().runCommand("forceload remove all");
		world.getServer().runCommand(in + " run tp @a " + place.x() + " " + y + " " + place.z());
		context.waitFor(mc -> mc.level != null && mc.level.dimension() == dimension, 600);
		int r = place.radius() + 8;
		world.getServer().runCommand(in + " run forceload add " + (place.x() - r) + " " + (place.z() - r) + " " + (place.x() + r) + " " + (place.z() + r));
		// with Sodium and Iris the chunk checks never report done: wait on the shaping instead
		for (int i = 0; i < 240; i++) {
			context.waitTicks(10);
			if (i > 20 && world.getServer().computeOnServer(server -> DeepService.waiting() == 0)) {
				break;
			}
		}
		context.waitTicks(100);
	}

	/** Takes one photo per view: camera x, y, z, then the point it looks at. */
	private static void shoot(final ClientGameTestContext context, final TestSingleplayerContext world, final String name, final List<double[]> views) {
		for (int i = 0; i < views.size(); i++) {
			double[] v = views.get(i);
			double dx = v[3] - v[0];
			double dy = v[4] - v[1];
			double dz = v[5] - v[2];
			float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
			float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.teleportTo((ServerLevel) player.level(), v[0], v[1] - player.getEyeHeight(), v[2], Set.of(), yaw, pitch, true);
				player.setDeltaMovement(Vec3.ZERO);
			});
			context.waitTicks(i == 0 ? 260 : 160);
			context.takeScreenshot(TestScreenshotOptions.of(name + "-" + (i + 1)).disableCounterPrefix().withDestinationDir(Path.of("photos")));
		}
	}

	/** Where the places fall in many worlds: one line per place. */
	private static List<String> seeds(final long own) {
		List<String> lines = new ArrayList<>();
		lines.add("seed,kind,x,z,radius");
		for (long s = 1; s <= SEEDS; s++) {
			long seed = s * 0x9E3779B97F4A7C15L;
			for (DeepPlaces.Place place : DeepPlaces.all(seed)) {
				lines.add(seed + "," + place.kind() + "," + place.x() + "," + place.z() + "," + place.radius());
			}
		}
		// leave the cache on this world's own places
		DeepPlaces.all(own);
		return lines;
	}

	/** One line per column round a place: how many of each block it holds, and how many blocks are solid. */
	private static List<String> columns(final TestSingleplayerContext world, final ResourceKey<Level> dimension, final DeepPlaces.Place place,
		final Block[] blocks, final String head, final int low, final int high) {
		return world.getServer().computeOnServer(server -> {
			ServerLevel level = server.getLevel(dimension);
			List<String> lines = new ArrayList<>();
			lines.add("x,z," + head + ",solid");
			int r = place.radius() + 8;
			BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
			for (int x = place.x() - r; x <= place.x() + r; x++) {
				for (int z = place.z() - r; z <= place.z() + r; z++) {
					int[] counts = new int[blocks.length];
					int solid = 0;
					for (int y = low; y <= high; y++) {
						var state = level.getBlockState(at.set(x, y, z));
						if (state.isAir()) {
							continue;
						}
						solid++;
						for (int i = 0; i < blocks.length; i++) {
							if (state.is(blocks[i])) {
								counts[i]++;
							}
						}
					}
					StringBuilder line = new StringBuilder().append(x).append(',').append(z);
					for (int count : counts) {
						line.append(',').append(count);
					}
					lines.add(line.append(',').append(solid).toString());
				}
			}
			return lines;
		});
	}

	/** Views inside the Salt Embers: from open floor round the middle, each looking in across it. */
	private static List<double[]> emberViews(final ServerLevel nether, final DeepPlaces.Place place) {
		List<double[]> views = new ArrayList<>();
		for (double reach : new double[] {0.3, 0.5, 0.65, 0.15}) {
			for (int i = 0; i < 12 && views.size() < 4; i++) {
				double a = i * Math.PI / 6.0 + reach;
				int x = place.x() + (int) Math.round(Math.cos(a) * place.radius() * reach);
				int z = place.z() + (int) Math.round(Math.sin(a) * place.radius() * reach);
				BlockPos floor = floor(nether, x, z);
				if (floor == null) {
					continue;
				}
				// look along the open way, never into a wall
				for (int turn = 0; turn < 8; turn++) {
					double b = a + Math.PI + turn * Math.PI / 4.0;
					double[] view = {x + 0.5, floor.getY() + 3.2, z + 0.5, x + 0.5 + Math.cos(b) * 30, floor.getY() - 1, z + 0.5 + Math.sin(b) * 30};
					if (open(nether, view) && far(views, view)) {
						views.add(view);
						break;
					}
				}
			}
		}
		return views;
	}

	/** Whether the first 24 blocks of a view's line of sight are clear air. */
	private static boolean open(final ServerLevel level, final double[] v) {
		Vec3 from = new Vec3(v[0], v[1], v[2]);
		Vec3 step = new Vec3(v[3] - v[0], v[4] - v[1], v[5] - v[2]).normalize();
		for (int i = 1; i <= 24; i++) {
			if (!level.getBlockState(BlockPos.containing(from.add(step.scale(i)))).isAir()) {
				return false;
			}
		}
		return true;
	}

	/** Whether a view stands well apart from those already taken. */
	private static boolean far(final List<double[]> views, final double[] v) {
		return views.stream().allMatch(o -> Math.hypot(o[0] - v[0], o[2] - v[2]) > 20);
	}

	/** The highest open floor of a Nether column with room above it, or null. */
	private static BlockPos floor(final ServerLevel nether, final int x, final int z) {
		for (int y = 100; y > 34; y--) {
			BlockPos at = new BlockPos(x, y, z);
			if (nether.getBlockState(at).isAir() && nether.getBlockState(at.above()).isAir() && nether.getBlockState(at.above(2)).isAir()
				&& nether.getBlockState(at.above(3)).isAir() && !nether.getBlockState(at.below()).isAir() && nether.getFluidState(at.below()).isEmpty()) {
				return at;
			}
		}
		return null;
	}

	/** Views of a far reef: from above its edge, looking down on its middle, and one low across it. */
	private static List<double[]> farViews(final ServerLevel end, final DeepPlaces.Place place) {
		int ground = 60;
		for (int y = 110; y > 0; y--) {
			if (!end.getBlockState(new BlockPos(place.x(), y, place.z())).isAir()) {
				ground = y;
				break;
			}
		}
		List<double[]> views = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			double a = 0.4 + i * Math.PI * 2.0 / 3.0;
			views.add(new double[] {place.x() + Math.cos(a) * 55, ground + 28, place.z() + Math.sin(a) * 55, place.x(), ground, place.z()});
		}
		views.add(new double[] {place.x() + 24, ground + 4, place.z() - 6, place.x() - 20, ground + 2, place.z() + 4});
		return views;
	}

	private static void write(final Path file, final List<String> lines) {
		try {
			Files.createDirectories(file.getParent());
			Files.write(file, lines);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
