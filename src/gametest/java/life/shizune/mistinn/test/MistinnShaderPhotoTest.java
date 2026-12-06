package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.deep.DeepPlaces;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.world.Builder;
import life.shizune.mistinn.world.Lighthouse;
import life.shizune.mistinn.world.MistInn;
import life.shizune.mistinn.world.SaltWorks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Pictures of the land under whichever shader pack the run folder holds (photo mode, {@code -PphotoMode}): the
 * shore and its lighthouse, the inn with its lamps lit, the salt works, a highland, open water, rain, and the
 * two places below. Nothing is checked: the pictures are there to be looked at. {@code -PphotoSet} picks scenes.
 */
public class MistinnShaderPhotoTest implements FabricClientGameTest {
	private static final int WIDTH = 1920;
	private static final int HEIGHT = 1080;

	private static boolean wants(final String scene) {
		String set = System.getProperty("mistinn.photoset", "");
		return set.isBlank() || java.util.Arrays.asList(set.split(",")).contains(scene);
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass()) || !Boolean.getBoolean("mistinn.photo")) {
			return;
		}
		context.runOnClient(mc -> {
			mc.options.chatVisibility().set(ChatVisiblity.HIDDEN);
			mc.options.graphicsPreset().set(GraphicsPreset.FABULOUS);
			mc.options.renderDistance().set(20);
			mc.options.simulationDistance().set(10);
			mc.options.particles().set(ParticleStatus.ALL);
			mc.getWindow().setWindowed(WIDTH, HEIGHT);
		});
		try (TestSingleplayerContext world = context.worldBuilder()
			.setUseConsistentSettings(false)
			.adjustSettings(s -> s.setSeed("mistinn-exile"))
			.create()) {
			// with Sodium and Iris the chunk checks never report done: a fixed wait for the world and the pack
			context.waitTicks(600);
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule advance_weather false");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("weather clear");
			world.getServer().runCommand("difficulty peaceful");
			world.getServer().runCommand("clear @a");
			world.getServer().runCommand("kill @e[type=!player]");
			BlockPos spawn = world.getServer().computeOnServer(server -> server.overworld().getRespawnData().pos());

			if (wants("land")) {
				world.getServer().runCommand("time set 6000");
				frame(context, world, Level.OVERWORLD, spawn.offset(-14, 9, -16), spawn.offset(0, 1, 2), true);
				shot(context, "land-noon");
				world.getServer().runCommand("time set 23200");
				frame(context, world, Level.OVERWORLD, spawn.offset(-14, 9, -16), spawn.offset(0, 1, 2), false);
				shot(context, "land-dawn");
			}

			BlockPos shore = find(world, Level.OVERWORLD, spawn, Biomes.BEACH, Biomes.STONY_SHORE);
			if (wants("shore")) {
				BlockPos tower = build(world, shore, Lighthouse::lighthouse);
				world.getServer().runCommand("time set 12600");
				// from the edge of the lighthouse's own mist, where the tower still shows through it
				frame(context, world, Level.OVERWORLD, tower.offset(-62, 12, 52), tower.offset(0, 12, 0), true);
				shot(context, "shore-lighthouse-dusk");
				world.getServer().runCommand("time set 18000");
				frame(context, world, Level.OVERWORLD, tower.offset(-62, 12, 52), tower.offset(0, 12, 0), false);
				shot(context, "shore-lighthouse-night");
				world.getServer().runCommand("time set 1000");
				// and from inside the mist, close under the tower
				frame(context, world, Level.OVERWORLD, tower.offset(20, 16, -14), tower.offset(0, 9, 0), true);
				shot(context, "shore-lighthouse-morning");
			}

			if (wants("water")) {
				BlockPos sea = find(world, Level.OVERWORLD, spawn, Biomes.OCEAN, Biomes.COLD_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_OCEAN);
				sea = clearOfMist(world, sea);
				BlockPos over = new BlockPos(sea.getX(), 66, sea.getZ());
				world.getServer().runCommand("time set 11800");
				// looking west, into the low sun, a little above the water
				frame(context, world, Level.OVERWORLD, over, over.offset(-40, -3, 6), true);
				shot(context, "water-low-sun");
				world.getServer().runCommand("time set 6000");
				frame(context, world, Level.OVERWORLD, over.above(8), over.offset(30, -4, 30), false);
				shot(context, "water-noon");
				frame(context, world, Level.OVERWORLD, over.below(7), over.offset(12, -10, 12), false);
				shot(context, "water-under");
			}

			if (wants("inn")) {
				BlockPos ground = find(world, Level.OVERWORLD, spawn, Biomes.PLAINS, Biomes.MEADOW, Biomes.SUNFLOWER_PLAINS, Biomes.FOREST, Biomes.TAIGA);
				BlockPos inn = build(world, ground, MistInn::build);
				world.getServer().runCommand("kill @e[type=!player]");
				world.getServer().runCommand("time set 12500");
				frame(context, world, Level.OVERWORLD, inn.offset(-12, 6, 24), inn.offset(4, 4, 0), true);
				shot(context, "inn-dusk");
				world.getServer().runCommand("time set 18000");
				frame(context, world, Level.OVERWORLD, inn.offset(-12, 6, 24), inn.offset(4, 4, 0), false);
				shot(context, "inn-night");
				frame(context, world, Level.OVERWORLD, inn.offset(3, 2, 2), inn.offset(-4, 2, 0), false);
				shot(context, "inn-hearth");
				world.getServer().runCommand("weather rain");
				world.getServer().runCommand("time set 9000");
				frame(context, world, Level.OVERWORLD, inn.offset(18, 7, 22), inn.offset(4, 3, 0), false);
				context.waitTicks(200);
				shot(context, "inn-rain");
				world.getServer().runCommand("weather clear");
			}

			if (wants("salt")) {
				BlockPos works = build(world, shore.offset(40, 0, 0), SaltWorks::shell);
				world.getServer().runCommand("time set 7500");
				frame(context, world, Level.OVERWORLD, works.offset(-20, 12, 24), works.offset(0, 1, 0), true);
				shot(context, "salt-works");
			}

			if (wants("terra")) {
				Domain highland = world.getServer().computeOnServer(server -> DomainService.of(server, Domain.Kind.TERRA).stream()
					.min(java.util.Comparator.comparingDouble(d -> d.centre().distSqr(spawn))).orElse(null));
				if (highland != null) {
					BlockPos centre = highland.centre();
					frame(context, world, Level.OVERWORLD, centre.atY(200), centre.atY(100), true);
					BlockPos top = surface(world, Level.OVERWORLD, centre);
					world.getServer().runCommand("time set 8500");
					frame(context, world, Level.OVERWORLD, top.offset(-30, 16, 34), top.offset(0, 2, 0), true);
					// sent far below rather than killed: a dying creature lies in the picture for a second
					world.getServer().runCommand("execute as @e[type=!player] at @s run tp @s ~ -400 ~");
					context.waitTicks(3);
					shot(context, "terra-day");
					world.getServer().runCommand("time set 18500");
					frame(context, world, Level.OVERWORLD, top.offset(-18, 8, 20), top.offset(0, 2, 0), false);
					// sent far below rather than killed: a dying creature lies in the picture for a second
					world.getServer().runCommand("execute as @e[type=!player] at @s run tp @s ~ -400 ~");
					context.waitTicks(3);
					shot(context, "terra-night");
				}
			}

			if (wants("embers")) {
				below(context, world, Level.NETHER, DeepPlaces.SALT_EMBERS, "embers");
			}
			if (wants("reef")) {
				below(context, world, Level.END, DeepPlaces.RUST_REEF, "reef");
			}
		}
	}

	/** Two pictures of a place in another dimension, from open ground there. */
	private static void below(final ClientGameTestContext context, final TestSingleplayerContext world, final ResourceKey<Level> dimension,
		final ResourceKey<Biome> biome, final String name) {
		BlockPos start = new BlockPos(0, 70, 0);
		frame(context, world, dimension, start.above(40), start, true);
		BlockPos found = find(world, dimension, start, biome);
		frame(context, world, dimension, found.above(30), found, true);
		BlockPos stand = open(world, dimension, found);
		frame(context, world, dimension, stand.above(3), stand.offset(18, 1, 14), true);
		shot(context, name + "-near");
		frame(context, world, dimension, stand.above(9), stand.offset(-30, -4, -22), false);
		shot(context, name + "-far");
	}

	/** The nearest place of one of the biomes, a little way from {@code from}; {@code from} itself when there is none. */
	@SafeVarargs
	private static BlockPos find(final TestSingleplayerContext world, final ResourceKey<Level> dimension, final BlockPos from, final ResourceKey<Biome>... biomes) {
		return world.getServer().computeOnServer(server -> {
			com.mojang.datafixers.util.Pair<BlockPos, Holder<Biome>> found = server.getLevel(dimension)
				.findClosestBiome3d(h -> java.util.Arrays.stream(biomes).anyMatch(h::is), from.offset(64, 0, 64), 2400, 32, 64);
			return found == null ? from.offset(64, 0, 64) : found.getFirst();
		});
	}

	/** The place moved out of the mist of every lighthouse the world knows of, away from the nearest. */
	private static BlockPos clearOfMist(final TestSingleplayerContext world, final BlockPos at) {
		return world.getServer().computeOnServer(server -> {
			BlockPos place = at;
			double clear = life.shizune.mistinn.world.ShoreMist.REACH + 140.0;
			for (int tries = 0; tries < 8; tries++) {
				BlockPos nearest = null;
				double least = clear;
				for (BlockPos lighthouse : life.shizune.mistinn.world.ShoreMist.lighthouses(server.overworld())) {
					double d = Math.hypot(lighthouse.getX() - place.getX(), lighthouse.getZ() - place.getZ());
					if (d < least) {
						least = d;
						nearest = lighthouse;
					}
				}
				if (nearest == null) {
					break;
				}
				double dx = place.getX() - nearest.getX();
				double dz = place.getZ() - nearest.getZ();
				double length = Math.max(Math.hypot(dx, dz), 1.0);
				double push = clear - least + 8.0;
				place = place.offset((int) Math.round(dx / length * push), 0, (int) Math.round(dz / length * push));
			}
			return place;
		});
	}

	private static BlockPos surface(final TestSingleplayerContext world, final ResourceKey<Level> dimension, final BlockPos at) {
		return world.getServer().computeOnServer(server -> {
			ServerLevel level = server.getLevel(dimension);
			level.getChunk(at);
			return at.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()));
		});
	}

	/** Open ground near {@code near}: air with a floor under it and room above, as high in the column as there is any. */
	private static BlockPos open(final TestSingleplayerContext world, final ResourceKey<Level> dimension, final BlockPos near) {
		return world.getServer().computeOnServer(server -> {
			ServerLevel level = server.getLevel(dimension);
			for (int ring = 0; ring <= 48; ring += 8) {
				for (int dx = -ring; dx <= ring; dx += 8) {
					for (int dz = -ring; dz <= ring; dz += 8) {
						for (int y = 110; y >= 20; y--) {
							BlockPos at = new BlockPos(near.getX() + dx, y, near.getZ() + dz);
							if (!level.getBlockState(at.below()).isAir() && level.getBlockState(at.below()).getFluidState().isEmpty() && roomy(level, at)) {
								return at;
							}
						}
					}
				}
			}
			return near;
		});
	}

	private static boolean roomy(final ServerLevel level, final BlockPos at) {
		for (int up = 0; up < 9; up++) {
			if (!level.getBlockState(at.above(up)).isAir()) {
				return false;
			}
		}
		return true;
	}

	/** Builds a structure on the ground at (x, z) and returns its floor centre. */
	private static BlockPos build(final TestSingleplayerContext world, final BlockPos near, final java.util.function.Consumer<Builder> structure) {
		return world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			level.getChunk(near);
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near.getX(), near.getZ()) - 1;
			BlockPos floor = new BlockPos(near.getX(), y, near.getZ());
			Builder builder = new Builder(level, floor, RandomSource.create(floor.asLong()));
			builder.clear(-6, 1, -6, 6, 12, 6);
			structure.accept(builder);
			return floor;
		});
	}

	/** Puts the player's eyes at {@code eye} looking at {@code target}, and waits for the view. */
	private static void frame(final ClientGameTestContext context, final TestSingleplayerContext world, final ResourceKey<Level> dimension,
		final BlockPos eye, final BlockPos target, final boolean newPlace) {
		double dx = target.getX() - eye.getX();
		double dy = target.getY() - eye.getY();
		double dz = target.getZ() - eye.getZ();
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
		world.getServer().runOnServer(server -> {
			ServerPlayer player = MistinnPhotoTest.player(server);
			player.getAbilities().flying = true;
			player.getAbilities().mayfly = true;
			player.getAbilities().invulnerable = true;
			player.onUpdateAbilities();
			player.teleportTo(server.getLevel(dimension), eye.getX() + 0.5, eye.getY() - 1.62 + 0.5, eye.getZ() + 0.5, Set.of(), yaw, pitch, true);
		});
		context.waitTicks(newPlace ? 400 : 140);
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.runOnClient(mc -> {
			if (!mc.gui.hud.isHidden()) {
				mc.gui.hud.toggle();
			}
		});
		context.waitTicks(2);
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("shader_photos")));
	}
}
