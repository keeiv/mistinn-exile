package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import life.shizune.mistinn.faction.Bands;
import life.shizune.mistinn.faction.Clashes;
import life.shizune.mistinn.faction.Faction;
import life.shizune.mistinn.faction.Hold;
import life.shizune.mistinn.faction.Territory;
import life.shizune.mistinn.faction.Village;
import life.shizune.mistinn.faction.Villages;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.AABB;

/**
 * A hunter standing in a village, with the 窳民 and the bandits holding the ground round it: their bands do not come into the
 * village, a fight for the village's square is not fought among its houses, a band sent from one side of it to the other goes
 * round, and the villagers are all still there afterwards.
 * The village's own militia still walks in, so it is the village that is kept, not the hunter.
 */
public final class MistinnBandsVillageTest implements FabricClientGameTest {
	private static final long SEED = 3412L;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(mc -> mc.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED));
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(String.valueOf(SEED))).create()) {
			world.getConnection().waitForChunksRender();
			TestServerContext server = world.getServer();
			server.runCommand("difficulty normal");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule advance_weather false");
			server.runCommand("time set noon");
			server.runCommand("gamemode creative @a");
			server.runOnServer(s -> {
				((ServerLevelData) s.overworld().getLevelData()).setGameTime(Bands.QUIET_DAY + 1L);
				s.overworld().getGameRules().set(GameRules.SPAWN_MOBS, true, s);
			});
			BlockPos village = server.computeOnServer(s -> s.overworld().findNearestMapStructure(StructureTags.VILLAGE, player(s).blockPosition(), 100, false));
			check(village != null, "seed " + SEED + " has a village to stand in");
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				player.teleportTo(s.overworld(), village.getX() + 0.5, 220.0, village.getZ() + 0.5, Set.of(), 0.0F, 60.0F, true);
			});
			context.waitTicks(160);
			// stood among the houses: the bell, or failing that the middle the map knows
			BlockPos stand = server.computeOnServer(s -> {
				ServerLevel level = s.overworld();
				int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, village.getX(), village.getZ());
				BlockPos at = new BlockPos(village.getX(), y, village.getZ());
				player(s).teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), 0.0F, 30.0F, true);
				return at;
			});
			context.waitTicks(100);
			boolean among = server.computeOnServer(s -> s.overworld().isVillage(stand));
			check(among, "the hunter stands in the village at " + stand.toShortString());
			int villagers = server.computeOnServer(s -> villagers(s, stand));
			System.out.println("[mistinn village] " + villagers + " villagers about " + stand.toShortString());

			// ── the village keeps a watch of its own ──────────────
			context.waitTicks(260);
			int[] watch = server.computeOnServer(s -> watch(s, stand));
			check(watch[0] >= 2 && watch[0] <= 4 && watch[1] == watch[0], "a village with people in it has its own militia about, " + watch[0] + " of them, " + watch[1] + " among the houses");
			context.waitTicks(1200);
			int[] later = server.computeOnServer(s -> watch(s, stand));
			check(later[0] == watch[0] && later[1] == later[0], "a minute on they are still there and no more have come: " + later[0] + ", " + later[1] + " among the houses");

			// ── the 窳民 hold the ground all round: none of theirs comes in ──
			String raiders = server.computeOnServer(s -> {
				hold(s, Faction.ILLAGER);
				int came = 0;
				int inside = 0;
				for (int i = 0; i < 6; i++) {
					people(s).forEach(Mob::discard);
					Bands.forget();
					hold(s, Faction.ILLAGER);
					if (Bands.wander(s.overworld(), player(s), 1.0F)) {
						came++;
						inside += (int) people(s).stream().filter(mob -> s.overworld().isCloseToVillage(mob.blockPosition(), 2)).count();
					}
				}
				check(inside == 0, "no band of the 窳民 is set down in the village (" + came + " came of 6, " + inside + " set down inside)");
				return came + " of 6";
			});

			// ── a fight for the village's own square is not fought among its houses ──
			boolean met = server.computeOnServer(s -> {
				people(s).forEach(Mob::discard);
				Bands.forget();
				ServerPlayer player = player(s);
				Hold square = new Hold(Hold.square(player.getX()), Hold.square(player.getZ()), Optional.of(Faction.VILLAGE), Optional.of(Faction.VILLAGE), 2);
				Territory.set(s.overworld(), square);
				for (int i = 0; i < 6; i++) {
					if (Clashes.clash(s.overworld(), Faction.BANDIT, square, player)) {
						return true;
					}
				}
				return false;
			});
			if (met) {
				long bandits = server.computeOnServer(s -> people(s).stream().filter(mob -> Faction.of(mob) == Faction.BANDIT && s.overworld().isCloseToVillage(mob.blockPosition(), 2)).count());
				check(bandits == 0, "the bandits sent at the village's square are set down outside it (" + bandits + " inside)");
			}
			// let whoever came walk a while: twenty seconds is long enough for a band to reach where it was bound
			context.waitTicks(400);
			long walkedIn = server.computeOnServer(s -> people(s).stream().filter(mob -> Faction.of(mob).hostile(Faction.VILLAGE) && s.overworld().isVillage(mob.blockPosition())).count());
			check(walkedIn == 0, "none who would fight the villagers has walked in among the houses (" + walkedIn + ")");
			int after = server.computeOnServer(s -> villagers(s, stand));
			check(after >= villagers, "the villagers are all still there, " + after + " of " + villagers);

			// ── a band of the 窳民 sent from one side of the village to the other goes round it, not through ──
			BlockPos[] ends = server.computeOnServer(s -> {
				people(s).forEach(Mob::discard);
				Bands.forget();
				ServerLevel level = s.overworld();
				// over the middle, where both ends are in reach and the hunter is nobody's quarry
				player(s).teleportTo(level, stand.getX() + 0.5, stand.getY() + 12.0, stand.getZ() + 0.5, Set.of(), 0.0F, 60.0F, true);
				for (int out = 76; out <= 100; out += 6) {
					for (int[] way : new int[][] {{1, 0}, {0, 1}, {1, 1}, {1, -1}}) {
						BlockPos from = ground(level, stand.getX() - way[0] * out, stand.getZ() - way[1] * out);
						BlockPos to = ground(level, stand.getX() + way[0] * out, stand.getZ() + way[1] * out);
						if (from != null && to != null && !level.isCloseToVillage(from, 2) && !level.isCloseToVillage(to, 2)) {
							return new BlockPos[] {from, to};
						}
					}
				}
				return null;
			});
			check(ends != null, "there is open ground on both sides of the village");
			int crossed = 0;
			double began = ends[0].distManhattan(ends[1]);
			double nearest = began;
			for (int i = 0; i < 200 && nearest > began - 60; i++) {
				if (i % 40 == 0) {
					// a band may think of somewhere else to go on the way: another is sent then
					server.runOnServer(s -> {
						people(s).forEach(Mob::discard);
						Bands.forget();
						Bands.raise(s.overworld(), Faction.ILLAGER, ends[0], ends[1], 4);
					});
				}
				context.waitTicks(20);
				int[] seen = server.computeOnServer(s -> {
					List<Mob> band = people(s).stream().filter(mob -> Faction.of(mob) == Faction.ILLAGER).toList();
					int inside = (int) band.stream().filter(mob -> s.overworld().isVillage(mob.blockPosition())).count();
					int off = band.stream().mapToInt(mob -> mob.blockPosition().distManhattan(ends[1])).min().orElse(9999);
					return new int[] {inside, off, band.size()};
				});
				crossed = Math.max(crossed, seen[0]);
				nearest = Math.min(nearest, seen[1]);
			}
			System.out.println("[mistinn village] a band sent across from " + ends[0].toShortString() + " to " + ends[1].toShortString() + ": got from " + (int) began
				+ " to " + (int) nearest + " off, the most inside at once " + crossed);
			check(crossed == 0, "a band of the 窳民 sent across the village goes round it, none of them in among the houses (" + crossed + " at most)");
			check(nearest < began - 20, "and it does go, " + (int) (began - nearest) + " blocks nearer");
			int afterCrossing = server.computeOnServer(s -> villagers(s, stand));
			check(afterCrossing >= villagers, "and the villagers are all still there, " + afterCrossing + " of " + villagers);
			server.runOnServer(s -> {
				people(s).forEach(Mob::discard);
				Bands.forget();
				player(s).teleportTo(s.overworld(), stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, Set.of(), 0.0F, 30.0F, true);
			});
			context.waitTicks(20);

			// ── the village's own still come ──
			int militia = server.computeOnServer(s -> {
				int came = 0;
				for (int i = 0; i < 6; i++) {
					people(s).forEach(Mob::discard);
					Bands.forget();
					hold(s, Faction.VILLAGE);
					came += Bands.wander(s.overworld(), player(s), 1.0F) ? 1 : 0;
				}
				return came;
			});
			check(militia >= 4, "the village's own militia still walks in to the hunter, " + militia + " times of 6");
			System.out.println("[mistinn village] raiders came " + raiders + "; clash " + (met ? "sent outside" : "found no room outside") + "; militia came " + militia + " of 6");
		}
	}

	/** The village's watch: how many there are, and how many of them are in the village or by its outermost houses. */
	private static int[] watch(final MinecraftServer server, final BlockPos stand) {
		Village village = Villages.at(server.overworld(), stand.getX(), stand.getZ(), 0.0);
		check(village != null, "the village is known");
		List<Mob> watch = people(server).stream().filter(mob -> mob.entityTags().contains(Bands.WATCH)).toList();
		return new int[] {watch.size(), (int) watch.stream().filter(mob -> village.covers(mob.getX(), mob.getZ(), 24.0)).count()};
	}

	/** Every square round the hunter held by one faction. */
	private static void hold(final MinecraftServer server, final Faction faction) {
		ServerPlayer player = player(server);
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				Territory.set(server.overworld(), new Hold(Hold.square(player.getX()) + dx, Hold.square(player.getZ()) + dz, Optional.of(faction), Optional.of(faction), 3));
			}
		}
	}

	/** The land's own top in this column, if it is loaded and dry. */
	private static @org.jspecify.annotations.Nullable BlockPos ground(final ServerLevel level, final int x, final int z) {
		if (!level.hasChunk(x >> 4, z >> 4)) {
			return null;
		}
		BlockPos at = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
		return level.getFluidState(at.below()).isEmpty() ? at : null;
	}

	private static int villagers(final MinecraftServer server, final BlockPos at) {
		return server.overworld().getEntitiesOfClass(AbstractVillager.class, new AABB(at).inflate(80.0), AbstractVillager::isAlive).size();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn village] ok: " + what);
	}

	private static List<Mob> people(final MinecraftServer server) {
		List<Mob> people = new ArrayList<>();
		server.overworld().getAllEntities().forEach(entity -> {
			if (entity instanceof Mob mob && mob.isAlive() && mob.entityTags().contains(Bands.MARK)) {
				people.add(mob);
			}
		});
		return people;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
