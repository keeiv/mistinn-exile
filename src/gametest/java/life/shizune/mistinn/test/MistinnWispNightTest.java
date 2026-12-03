package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.client.wild.WispNightClient;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.wild.LanternLurker;
import life.shizune.mistinn.wild.WildService;
import life.shizune.mistinn.wild.WildWeather;
import life.shizune.mistinn.wild.WispNight;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * A night of lights over a lantern fen: none comes of itself in a test world; one gathers after dark (the hunter's
 * client is told, and the first lights rise), then breaks; a hunter standing a little further from a lurker's lamp than
 * it would dare on another night is struck at all the same; lights drift all round the pools; at dawn it passes and the
 * lights go out. Picture: the fen at the height of the night (wild-wisp-night.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnWispNightTest implements FabricClientGameTest {
	private static final int Y = 100;
	/** Between how near a lurker dares on another night and how near on this one. */
	private static final double BETWEEN = 5.5;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("time set 18000");
			context.waitTicks(20);

			// a floor of peat with pools in it, made a fen
			BlockPos[] at = new BlockPos[1];
			Domain[] fen = new Domain[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y).offset(0, 0, 160);
				BlockPos p = at[0];
				for (int x = -24; x <= 24; x++) {
					for (int z = -24; z <= 24; z++) {
						boolean pool = Math.abs(x) <= 2 && Math.abs(z) <= 2 || Math.floorMod(x * 7 + z * 13, 11) < 3 && Math.abs(z) > 6;
						level.setBlock(p.offset(x, -3, z), MistinnBlocks.FEN_PEAT.defaultBlockState(), 2);
						level.setBlock(p.offset(x, -2, z), pool ? Blocks.WATER.defaultBlockState() : MistinnBlocks.FEN_PEAT.defaultBlockState(), 2);
						level.setBlock(p.offset(x, -1, z), pool ? Blocks.WATER.defaultBlockState() : MistinnBlocks.FEN_PEAT.defaultBlockState(), 2);
						for (int y = 0; y <= 6; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				fen[0] = WildService.settleAt(level, Domain.Kind.FEN, p, 40);
				player.setGameMode(GameType.CREATIVE);
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() - 12.5, Set.of(), 0.0F, 20.0F, true);
				check(WispNight.WEATHER.storm(server, fen[0].id()) == null, "no night of lights comes of itself in a test world");
			});
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();

			// a lurker in the middle pool, and a hunter a little further from its lamp than it dares on another night
			LanternLurker[] lurker = new LanternLurker[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				BlockPos p = at[0];
				lurker[0] = MistinnEntities.LANTERN_LURKER.create(level, EntitySpawnReason.EVENT);
				lurker[0].snapTo(p.getX() + 0.5, p.getY() - 1.6, p.getZ() + 0.5, 180.0F, 0.0F);
				lurker[0].setPersistenceRequired();
				level.addFreshEntity(lurker[0]);
				player.getAbilities().flying = false;
				player.setGameMode(GameType.SURVIVAL);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 6000, 3));
				player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 6000, 1));
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5 - BETWEEN, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(60);
			world.getServer().runOnServer(server -> {
				check(lurker[0].ambush() == LanternLurker.AMBUSH, "on another night it dares only so near");
				check(lurker[0].getTarget() == null, "and leaves a hunter " + BETWEEN + " blocks off alone");
			});

			// the lights gather
			world.getServer().runOnServer(server -> {
				WispNight.WEATHER.gather(server.overworld(), fen[0], 40);
				check(WispNight.WEATHER.storm(server, fen[0].id()).coming(), "a night of lights gathers");
			});
			context.waitTicks(25);
			check(world.getServer().computeOnServer(server -> WispNight.WEATHER.sky(player(server)) == WildWeather.Stage.GATHERING),
				"the hunter is told it gathers");
			check(context.computeOnClient(mc -> WispNightClient.glow() > 0.0F), "and the first lights rise");

			// it breaks, and the lurker dares further
			// (the hunter is told what the sky does once a second, so it may be a second late)
			waitForStage(context, world, WispNight.WEATHER, WildWeather.Stage.RAGING);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(WispNight.WEATHER.sky(player) == WildWeather.Stage.RAGING, "it breaks");
				check(lurker[0].ambush() == LanternLurker.AMBUSH_WISPS, "on a night of lights the lurker dares further");
			});
			boolean struck = false;
			for (int i = 0; i < 120 && !struck; i++) {
				context.waitTick();
				struck = world.getServer().computeOnServer(server -> lurker[0].getTarget() == player(server));
			}
			check(struck, "and goes for the hunter " + BETWEEN + " blocks off");

			// the picture: lights drifting all round the pools
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				BlockPos p = at[0];
				player.setGameMode(GameType.CREATIVE);
				lurker[0].setTarget(null);
				player.teleportTo(server.overworld(), p.getX() + 0.5, Y + 2.0, p.getZ() - 18.5, Set.of(), 0.0F, 10.0F, true);
			});
			boolean full = false;
			for (int i = 0; i < 400 && !full; i++) {
				context.waitTick();
				full = context.computeOnClient(mc -> WispNightClient.lights() >= 30);
			}
			check(full, "lights drift all round the pools: " + context.computeOnClient(mc -> WispNightClient.lights()));
			world.getServer().runCommand("title @a clear");
			context.waitTicks(10);
			context.takeScreenshot(TestScreenshotOptions.of("wild-wisp-night").disableCounterPrefix().withDestinationDir(Path.of("photos")));

			// at dawn it passes, and the lights go out
			world.getServer().runCommand("time set 1000");
			context.waitTicks(45);
			world.getServer().runOnServer(server -> {
				check(!WispNight.WEATHER.storm(server, fen[0].id()).coming(), "at dawn the night of lights passes");
				check(WispNight.WEATHER.sky(player(server)) == WildWeather.Stage.CALM, "the hunter is told it has passed");
				check(lurker[0].ambush() == LanternLurker.AMBUSH, "and the lurker dares only so near again");
			});
			context.waitTicks(120);
			check(context.computeOnClient(mc -> WispNightClient.glow() < 0.1F), "and the lights go out");
		}
	}

	/** Waits, at most two seconds and a half, until the hunter is told the sky has come to this stage. */
	private static void waitForStage(final ClientGameTestContext context, final TestSingleplayerContext world, final WildWeather weather,
		final WildWeather.Stage stage) {
		for (int i = 0; i < 50; i++) {
			if (world.getServer().computeOnServer(server -> weather.sky(player(server)) == stage)) {
				return;
			}
			context.waitTick();
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn wisp night] ok: " + what);
	}
}
