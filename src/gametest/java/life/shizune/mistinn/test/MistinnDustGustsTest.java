package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.wild.DustGusts;
import life.shizune.mistinn.wild.DustStorm;
import life.shizune.mistinn.wild.WildService;
import life.shizune.mistinn.wild.WildWeather;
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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Gusts in a dust storm over the ochre spires. Before the storm, none comes. Once it blows: a gust is seen coming, and a
 * hunter standing up is shoved a good way downwind; the next one, met crouched, only rocks them; one met in the lee of
 * a wall does not touch them. Picture: the streak of grit sweeping in (wild-dust-gust.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnDustGustsTest implements FabricClientGameTest {
	private static final int Y = 140;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 6000");
			context.waitTicks(20);

			// a wide floor of grit far out, made a stand of spires
			BlockPos[] at = new BlockPos[1];
			Domain[] spires = new Domain[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y).offset(0, 0, 200);
				BlockPos p = at[0];
				for (int x = -16; x <= 16; x++) {
					for (int z = -16; z <= 16; z++) {
						level.setBlock(p.offset(x, -1, z), MistinnBlocks.OCHRE_GRIT.defaultBlockState(), 2);
						for (int y = 0; y <= 12; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				spires[0] = WildService.settleAt(level, Domain.Kind.SPIRES, p, 40);
				player.setGameMode(GameType.SURVIVAL);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 12000, 4));
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, 10.0F, true);
				DustGusts.certain = true;
			});
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();

			// before the storm, none comes
			boolean came = false;
			for (int i = 0; i < 50 && !came; i++) {
				context.waitTick();
				came = world.getServer().computeOnServer(server -> DustGusts.coming(player(server)));
			}
			check(!came, "with no storm blowing, no gust comes");

			// the storm rises
			world.getServer().runOnServer(server -> DustStorm.WEATHER.gather(server.overworld(), spires[0], 20));
			for (int i = 0; i < 80 && !world.getServer().computeOnServer(server -> DustStorm.WEATHER.sky(player(server)) == WildWeather.Stage.RAGING); i++) {
				context.waitTick();
			}
			check(world.getServer().computeOnServer(server -> DustStorm.WEATHER.sky(player(server)) == WildWeather.Stage.RAGING), "the storm blows");

			// a gust comes, and shoves a hunter standing up
			float shoved = gust(context, world, true);
			check(shoved > 1.5F, "a hunter standing up is shoved a good way: " + shoved);

			// the next, met crouched, only rocks them
			context.runOnClient(mc -> mc.options.keyShift.setDown(true));
			float rocked = gust(context, world, false);
			context.runOnClient(mc -> mc.options.keyShift.setDown(false));
			check(rocked < 0.8F, "a hunter crouched against it is only rocked: " + rocked);

			// the next, in the lee of a wall raised upwind of them as it comes, does not touch them
			came = false;
			for (int i = 0; i < 240 && !came; i++) {
				context.waitTick();
				came = world.getServer().computeOnServer(server -> DustGusts.coming(player(server)));
			}
			check(came, "another gust comes");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				Vec3 way = DustGusts.way(player);
				// a wall two steps upwind, across the wind, clear of the hunter
				for (int side = -1; side <= 1; side++) {
					for (int y = 0; y <= 2; y++) {
						BlockPos pos = BlockPos.containing(player.getX() - way.x * 2.0 - way.z * side, player.getY() + y, player.getZ() - way.z * 2.0 + way.x * side);
						server.overworld().setBlock(pos, MistinnBlocks.CHALK_STONE.defaultBlockState(), 2);
					}
				}
				check(DustGusts.sheltered(server.overworld(), player, way), "a wall stands upwind of the hunter");
			});
			Vec3 still = world.getServer().computeOnServer(server -> player(server).position());
			for (int i = 0; i < DustGusts.WARNS + 5 && world.getServer().computeOnServer(server -> DustGusts.coming(player(server))); i++) {
				context.waitTick();
			}
			context.waitTicks(30);
			Vec3 moved = world.getServer().computeOnServer(server -> player(server).position());
			float lee = (float) Math.hypot(moved.x - still.x, moved.z - still.z);
			check(lee < 0.3F, "in the lee of it, the gust does not touch them: " + lee);

			// the last, seen coming by a hunter who is out of the storm before it strikes, does not follow them
			came = false;
			for (int i = 0; i < 240 && !came; i++) {
				context.waitTick();
				came = world.getServer().computeOnServer(server -> DustGusts.coming(player(server)));
			}
			check(came, "one more gust comes");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				BlockPos away = at[0].offset(0, 0, 600);
				for (BlockPos pos : BlockPos.betweenClosed(away.offset(-4, -1, -4), away.offset(4, -1, 4))) {
					server.overworld().setBlock(pos, MistinnBlocks.CHALK_STONE.defaultBlockState(), 2);
				}
				player.teleportTo(server.overworld(), away.getX() + 0.5, away.getY(), away.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
				check(!DustStorm.raging(server.overworld(), player.getX(), player.getZ()), "they are out of the storm");
			});
			context.waitTicks(2);
			Vec3 clear = world.getServer().computeOnServer(server -> player(server).position());
			check(!world.getServer().computeOnServer(server -> DustGusts.coming(player(server))), "and the gust with it");
			context.waitTicks(DustGusts.WARNS + 20);
			Vec3 stood = world.getServer().computeOnServer(server -> player(server).position());
			check(Math.hypot(stood.x - clear.x, stood.z - clear.z) < 0.1, "nothing shoves them where they went");

			world.getServer().runOnServer(server -> {
				DustStorm.WEATHER.stop(server.overworld(), spires[0]);
				DustGusts.certain = false;
			});
		}
	}

	/** Waits for a gust, puts the hunter back on the spot as it comes, and gives how far it moved them. */
	private static float gust(final ClientGameTestContext context, final TestSingleplayerContext world, final boolean photo) {
		boolean came = false;
		for (int i = 0; i < 240 && !came; i++) {
			context.waitTick();
			came = world.getServer().computeOnServer(server -> DustGusts.coming(player(server)));
		}
		check(came, "a gust is seen coming");
		if (photo) {
			// turn to face the way it comes from
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				Vec3 way = DustGusts.way(player);
				float yaw = (float) Math.toDegrees(Math.atan2(way.x, -way.z));
				player.teleportTo(server.overworld(), player.getX(), player.getY(), player.getZ(), Set.of(), yaw, 5.0F, true);
			});
			context.runOnClient(mc -> mc.gui.hud.toggle());
			context.waitTicks(8);
			context.takeScreenshot(TestScreenshotOptions.of("wild-dust-gust").disableCounterPrefix().withDestinationDir(Path.of("photos")));
			context.runOnClient(mc -> mc.gui.hud.toggle());
		}
		Vec3 before = world.getServer().computeOnServer(server -> player(server).position());
		for (int i = 0; i < DustGusts.WARNS + 5 && world.getServer().computeOnServer(server -> DustGusts.coming(player(server))); i++) {
			context.waitTick();
		}
		context.waitTicks(30);
		Vec3 after = world.getServer().computeOnServer(server -> player(server).position());
		return (float) Math.hypot(after.x - before.x, after.z - before.z);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn dust gusts] ok: " + what);
	}
}
