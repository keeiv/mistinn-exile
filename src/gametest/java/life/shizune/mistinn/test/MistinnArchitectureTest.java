package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.udasru.UdasruArenas;
import life.shizune.mistinn.udasru.UdasruBuild;
import life.shizune.mistinn.udasru.UdasruCapital;
import life.shizune.mistinn.udasru.UdasruCrown;
import life.shizune.mistinn.udasru.UdasruHalls;
import life.shizune.mistinn.udasru.UdasruInn;
import life.shizune.mistinn.udasru.UdasruLandmarks;
import life.shizune.mistinn.udasru.UdasruLibrary;
import life.shizune.mistinn.udasru.UdasruPlaces;
import life.shizune.mistinn.udasru.UdasruSites;
import life.shizune.mistinn.udasru.UdasruTowers;
import life.shizune.mistinn.world.BellTower;
import life.shizune.mistinn.world.Builder;
import life.shizune.mistinn.world.Lighthouse;
import life.shizune.mistinn.world.MistInn;
import life.shizune.mistinn.world.SaltWorks;
import life.shizune.mistinn.world.Structures;
import life.shizune.mistinn.world.Watchpost;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;

/** The built sites, with the same sight lines across runs. */
public final class MistinnArchitectureTest implements FabricClientGameTest {
	private record View(String name, int lot, double x, double y, double z, double tx, double ty, double tz) {
	}

	private static final View[] VIEWS = {
		new View("coast", 0, 15, 11, 26, -2, 12, 0),
		new View("door", 0, 3, 2.8, 8, 0, 2.6, 3),
		new View("steps", 0, 0.2, 2.6, 2, -2, 3, 2),
		new View("landing", 0, 0, 13.6, 2.2, 0, 12.9, 5),
		new View("lamp", 0, 7, 26, 9, 0, 22.6, 0),
		new View("bell", 1, -13, 10, 23, 0, 10, 0),
		new View("belfry", 1, -2.5, 7.6, -2.85, 0, 7, 1),
		new View("inn", 2, 9, 5, 14, 0, 4.8, 0),
		new View("hearth", 2, 3.6, 2.65, 2.85, -1, 2, 0),
		new View("loft", 2, 3.4, 6.55, 1.6, -2, 6, -1),
		new View("woods", 3, 15, 11, 27, 0, 12, 0),
		new View("lodge", 4, 14, 7, 22, 0, 6, 0),
		new View("tower", 5, 36, 33, 47, 0, 29, 0),
		new View("works", 6, -16, 8, 28, 0, 3, 6),
		new View("kiln", 6, -1, 5, 29, 9, 3.5, 22),
		new View("crown", 7, -23, 24, -37, 0, 24, 0),
		new View("crown-stair", 7, -8, 9, -10, -3, 7, 0),
		new View("hall", 8, 28, 33, 55, 0, 31, 0),
		new View("library", 9, 0, 3, 7, 0, 4, -5),
		new View("house", 10, 9, 5, 11, 0, 4, 0),
		new View("temple", 11, 15, 11, 24, 0, 12, 0),
		new View("forge", 12, 12, 10, 24, 0, 4, 5),
		new View("outpost", 13, 16, 17, 32, 0, 15, 0),
		new View("pot", 6, 6.65, 2.6, 22, 10, 2, 22),
		new View("watch", 14, -11, 9, 18, 0, 8, 0),
		new View("station", 15, 8, 6, 12, 0, 3, 0),
		new View("gate", -1, 10, 9, 22, 0, 8, 0)
	};

	private static BlockPos lot(final BlockPos origin, final int i) {
		if (i == -1) {
			return UdasruPlaces.CAPITAL.offset(0, 0, UdasruSites.WALL);
		}
		return origin.offset(i % 3 * 56, 0, i / 3 * 56);
	}

	private static void capital(final ServerLevel level) {
		Builder b = new Builder(level, UdasruPlaces.CAPITAL, RandomSource.create(14));
		int wall = UdasruSites.WALL;
		int corner = (int) Math.round(wall / Math.sqrt(2));
		b.fill(-46, -1, wall - 29, 46, 0, wall + 32, Blocks.STONE_BRICKS);
		UdasruCapital.gate(b, UdasruSites.Direction4.SOUTH);
		for (int k : new int[] {2, 1, 3, 4}) {
			UdasruCapital.wall(b, k * Math.PI / 8, (k + 1) * Math.PI / 8);
		}
		BuildingWalk.ladder(b, corner + 2, corner, 10);
		new BuildingWalk(level, b).to(corner - 4, corner).to(corner, corner).both(0, 0);
		for (int x : new int[] {-7, 7}) {
			BuildingWalk.ladder(b, x, wall + 1, 10);
			new BuildingWalk(level, b).to(x, wall - 4).to(x, wall).both(0, 0);
		}
		new BuildingWalk(level, b).to(-7, wall).to(7, wall).both(10, 10);
		new BuildingWalk(level, b).to(0, wall - 4).to(0, wall + 4).both(0, 0);
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode spectator @a");
			world.getServer().runCommand("time set 2000");
			BlockPos origin = world.getServer().computeOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos at = new BlockPos(-112, 102, -448);
				for (int i = 0; i <= 15; i++) {
					Builder b = new Builder(level, lot(at, i), RandomSource.create(14));
					b.fill(-26, -1, -26, 26, 0, 26, Blocks.GRASS_BLOCK);
					switch (i) {
						case 0 -> Lighthouse.lighthouse(b);
						case 1 -> BellTower.build(b);
						case 2 -> MistInn.build(b);
						case 3 -> UdasruArenas.woodsLighthouse(b);
						case 4 -> UdasruInn.build(b);
						case 5 -> UdasruLandmarks.greatTower(b);
						case 6 -> SaltWorks.shell(b);
						case 7 -> UdasruCrown.build(b);
						case 8 -> UdasruHalls.greatTower(b);
						case 9 -> UdasruLibrary.build(b);
						case 10 -> UdasruBuild.house(b, UdasruBuild.Style.WOODS, 4, 3, 2);
						case 11 -> UdasruArenas.saltTemple(b);
						case 12 -> UdasruArenas.forgeYard(b);
						case 13 -> UdasruTowers.tower(b);
						case 14 -> Watchpost.watchpost(b);
						case 15 -> Structures.station(b, Structures.Station.INTACT);
					}
					b.settle();
					switch (i) {
						case 0 -> BuildingWalk.coast(level, b);
						case 1 -> BuildingWalk.bell(level, b);
						case 2 -> BuildingWalk.ladder(b, 4, -3, 4);
						case 3 -> BuildingWalk.spiral(level, b, 3, 0, 21, Direction.EAST);
						case 5 -> BuildingWalk.spiral(level, b, 4, 1, UdasruLandmarks.BELFRY, Direction.SOUTH);
						case 6 -> new BuildingWalk(level, b).to(0, 16).to(0, 22).to(8, 22).to(8, 23).to(10, 23).both(0, 0);
						case 7 -> BuildingWalk.spiral(level, b, 4, 0, UdasruCrown.DECK + 1, Direction.NORTH);
						case 8 -> BuildingWalk.spiral(level, b, 5, 0, UdasruHalls.GREAT_TOWER + 1, Direction.SOUTH);
						case 10 -> BuildingWalk.ladder(b, 3, -2, 4);
						case 11 -> BuildingWalk.ladder(b, 0, -2, BellTower.DECK);
						case 12 -> new BuildingWalk(level, b).to(0, 16).to(0, 0).both(0, 0);
						case 14 -> BuildingWalk.watch(b);
						case 13 -> BuildingWalk.ladder(b, 0, -3, UdasruTowers.SHAFT + 1);
					}
				}
				for (Rotation turn : Rotation.values()) {
					if (turn != Rotation.NONE) {
						Builder light = new Builder(level, lot(at, 15 + turn.ordinal()), RandomSource.create(40 + turn.ordinal())).rotated(turn);
						Lighthouse.lighthouse(light);
						BuildingWalk.coast(level, light);
					}
				}
				BuildingWalk.slope(level, new Builder(level, lot(at, 19), RandomSource.create(14)), 3);
				BuildingWalk.slope(level, new Builder(level, lot(at, 20), RandomSource.create(14)), -3);
				capital(level);
				// no shore mist over the masonry in the inspection world
				level.removeAttached(life.shizune.mistinn.world.ShoreMist.LIGHTHOUSES);
				return at;
			});
			context.runOnClient(mc -> mc.gui.hud.toggle());
			for (View v : VIEWS) {
				world.getServer().runOnServer(server -> {
					ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
					BlockPos at = lot(origin, v.lot());
					double dx = v.tx() - v.x();
					double dz = v.tz() - v.z();
					float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
					float pitch = (float) Math.toDegrees(Math.atan2(v.y() - v.ty(), Math.hypot(dx, dz)));
					player.teleportTo(player.level(), at.getX() + 0.5 + v.x(), at.getY() + v.y() - player.getEyeHeight(), at.getZ() + 0.5 + v.z(), Set.of(), yaw, pitch, true);
				});
				context.waitTicks(24);
				context.takeScreenshot(TestScreenshotOptions.of(v.name()).withSize(1600, 900).disableCounterPrefix());
			}
			context.runOnClient(mc -> mc.gui.hud.toggle());
		}
	}
}
