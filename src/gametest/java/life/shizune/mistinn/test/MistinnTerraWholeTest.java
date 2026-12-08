package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;

/**
 * A Terra highland come upon in real country, flown over with a long view: every chunk of it that is loaded has been
 * turned, none is passed over, and the client was never shown one before it was.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnTerraWholeTest implements FabricClientGameTest {
	private static final int VIEW = 18;
	private static final int HIGH = 190;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		int view = context.computeOnClient(mc -> mc.options.renderDistance().get());
		context.runOnClient(mc -> {
			mc.options.renderDistance().set(VIEW);
			mc.options.simulationDistance().set(8);
		});
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed("terra whole")).create()) {
			world.getServer().runCommand("gamemode spectator @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("weather clear");
			context.waitTicks(20);
			Domain terra = world.getServer().computeOnServer(server -> DomainService.of(server, Domain.Kind.TERRA).getFirst());
			BlockPos centre = terra.centre();
			// in from outside its edge: the first half slowly, each step's chunks long there before the next, then at a fast flight
			int from = -(terra.radius() + 220);
			for (int x = from; x <= 0; x += 16) {
				int at = x;
				world.getServer().runOnServer(server -> stand(server.getPlayerList().getPlayers().getFirst(), centre, at));
				context.waitTicks(x < from / 2 ? 40 : 8);
				int[] seen = report(context, world, terra, "x " + x);
				check(seen[1] == 0, "no land is shown before it is turned: " + seen[1] + " of " + seen[0]);
			}
			int[] seen = report(context, world, terra, "over the middle");
			int[] before = {0, 0};
			for (int i = 0; i < 60 && (i < 3 || seen[0] > before[0]); i++) {
				before = seen;
				context.waitTicks(40);
				seen = report(context, world, terra, "wait " + i);
			}
			check(seen[0] > 600 && seen[1] == 0, "the whole highland is shown, all of it turned: " + seen[1] + " of " + seen[0] + " not");
			context.waitTicks(100);
			context.takeScreenshot(TestScreenshotOptions.of("terra-whole").disableCounterPrefix());
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.teleportTo(player.level(), centre.getX(), 300, centre.getZ(), Set.of(), -90.0F, 90.0F, true);
			});
			context.waitTicks(60);
			context.takeScreenshot(TestScreenshotOptions.of("terra-whole-above").disableCounterPrefix());
			// the lake's banks, as seen from a boat on it
			for (int i = 0; i < 4; i++) {
				float yaw = i * 90.0F;
				world.getServer().runOnServer(server -> {
					ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
					life.shizune.mistinn.terra.TerraLake.Lake lake = life.shizune.mistinn.terra.TerraLake.placed(player.level(), terra.id());
					net.minecraft.world.phys.Vec3 back = net.minecraft.world.phys.Vec3.directionFromRotation(0.0F, yaw).scale(-12.0);
					player.teleportTo(player.level(), lake.x() + back.x, lake.level() + 9.0, lake.z() + back.z, Set.of(), yaw, -4.0F, true);
				});
				context.waitTicks(40);
				context.takeScreenshot(TestScreenshotOptions.of("terra-bank-" + i).disableCounterPrefix());
			}
		} finally {
			context.runOnClient(mc -> mc.options.renderDistance().set(view));
		}
	}

	/** How many of the highland's chunks the client has been shown, and how many of those are still as nature had them. */
	private static int[] report(final ClientGameTestContext context, final TestSingleplayerContext world, final Domain terra, final String when) {
		int reach = terra.radius() - DomainService.EDGE - 12;
		List<ChunkPos> shown = context.computeOnClient(mc -> {
			List<ChunkPos> there = new ArrayList<>();
			for (int cx = (terra.centre().getX() - reach) >> 4; cx <= (terra.centre().getX() + reach) >> 4; cx++) {
				for (int cz = (terra.centre().getZ() - reach) >> 4; cz <= (terra.centre().getZ() + reach) >> 4; cz++) {
					ChunkPos pos = new ChunkPos(cx, cz);
					if (terra.distance(pos.getMiddleBlockX(), pos.getMiddleBlockZ()) <= reach && mc.level.getChunkSource().hasChunk(cx, cz)) {
						there.add(pos);
					}
				}
			}
			return there;
		});
		return world.getServer().computeOnServer(server -> {
			int raw = 0;
			for (ChunkPos pos : shown) {
				raw += DomainService.worked(server, terra.id(), pos) ? 0 : 1;
			}
			System.out.println("[mistinn terra whole] " + when + ": shown " + shown.size() + " raw " + raw + " waiting " + DomainService.waiting()
				+ " tick ms " + server.getAverageTickTimeNanos() / 1_000_000L);
			return new int[] {shown.size(), raw};
		});
	}

	private static void stand(final ServerPlayer player, final BlockPos centre, final int x) {
		player.teleportTo(player.level(), centre.getX() + x, HIGH, centre.getZ(), Set.of(), -90.0F, 50.0F, true);
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn terra whole] ok: " + what);
	}
}
