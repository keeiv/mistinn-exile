package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import life.shizune.mistinn.faction.Bands;
import life.shizune.mistinn.faction.Faction;
import life.shizune.mistinn.faction.Hold;
import life.shizune.mistinn.faction.Territory;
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
 * village, a fight for the village's square is not fought among its houses, and the villagers are all still there afterwards.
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
					if (Bands.clash(s.overworld(), Faction.BANDIT, square, player)) {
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

	/** Every square round the hunter held by one faction. */
	private static void hold(final MinecraftServer server, final Faction faction) {
		ServerPlayer player = player(server);
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				Territory.set(server.overworld(), new Hold(Hold.square(player.getX()) + dx, Hold.square(player.getZ()) + dz, Optional.of(faction), Optional.of(faction), 3));
			}
		}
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
