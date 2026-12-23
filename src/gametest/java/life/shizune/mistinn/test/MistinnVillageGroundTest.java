package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import life.shizune.mistinn.client.worldmap.ExploredMapScreen;
import life.shizune.mistinn.faction.Faction;
import life.shizune.mistinn.faction.Hold;
import life.shizune.mistinn.faction.Territory;
import life.shizune.mistinn.faction.Villages;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;

/**
 * A village that lies across several squares of the land is the villagers' from one end to the other, not only where the hunter stood:
 * also in a world where the rest of it had gone to somebody else, and however hard its ground is pressed. Emptied of people it is
 * theirs no longer, and it is again once somebody lives there.
 */
public final class MistinnVillageGroundTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(mc -> mc.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED));
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed("3412")).create()) {
			world.getConnection().waitForChunksRender();
			TestServerContext server = world.getServer();
			server.runCommand("difficulty peaceful");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set noon");
			server.runCommand("gamemode creative @a");
			BlockPos village = server.computeOnServer(s -> s.overworld().findNearestMapStructure(StructureTags.VILLAGE, player(s).blockPosition(), 100, false));
			check(village != null, "there is a village to stand in");
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				player.teleportTo(s.overworld(), village.getX() + 0.5, 200.0, village.getZ() + 0.5, Set.of(), 0.0F, 60.0F, true);
			});
			context.waitTicks(200);
			server.runOnServer(s -> {
				int y = s.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, village.getX(), village.getZ());
				player(s).teleportTo(s.overworld(), village.getX() + 0.5, y + 1.0, village.getZ() + 0.5, Set.of(), 0.0F, 30.0F, true);
			});
			context.waitTicks(100);
			int squares = server.computeOnServer(s -> {
				Set<Long> on = new HashSet<>();
				houses(s, village).forEach(at -> on.add(Hold.key(Hold.square(at.getX()), Hold.square(at.getZ()))));
				return on.size();
			});
			String whose = server.computeOnServer(s -> holders(s, village).toString());
			System.out.println("[mistinn village ground] " + squares + " squares, houses held by " + whose);
			check(squares > 1, "the village lies across more than one square: " + squares);
			check(server.computeOnServer(s -> theirs(s, village)), "all of it is the villagers': " + whose);

			// ── a world from before: the rest of it had gone to the bandits ──
			server.runOnServer(s -> bandits(s, village));
			check(!server.computeOnServer(s -> theirs(s, village)), "taken by hand, it is not");
			context.waitTicks(40);
			check(server.computeOnServer(s -> theirs(s, village)), "but a second later it is theirs again");

			// ── pressed from every side ──
			server.runOnServer(s -> {
				ServerLevel level = s.overworld();
				int x = Hold.square(village.getX());
				int z = Hold.square(village.getZ());
				for (int dx = -3; dx <= 3; dx++) {
					for (int dz = -3; dz <= 3; dz++) {
						Hold hold = Territory.all(level).get(Hold.key(x + dx, z + dz));
						if (hold == null || !hold.heldBy(Faction.VILLAGE)) {
							Territory.set(level, new Hold(x + dx, z + dz, Optional.of(Faction.BANDIT), Optional.of(Faction.BANDIT), Hold.FIRMEST));
						}
					}
				}
				for (int i = 0; i < 300; i++) {
					Territory.round(level);
				}
			});
			check(server.computeOnServer(s -> theirs(s, village)), "three hundred rounds of attacks do not take it from them");
			context.runOnClient(mc -> mc.gui.setScreen(new ExploredMapScreen()));
			context.waitForScreen(ExploredMapScreen.class);
			context.waitTicks(20);
			photo(context, "lived");
			context.runOnClient(mc -> mc.gui.setScreen(null));

			// ── nobody left ───────────────────────────────────────
			int gone = server.computeOnServer(s -> {
				List<Villager> people = s.overworld().getEntitiesOfClass(Villager.class, new AABB(village).inflate(140.0));
				people.forEach(Villager::discard);
				return people.size();
			});
			check(gone > 0, "people lived there: " + gone);
			context.waitTicks(400);
			check(server.computeOnServer(s -> Villages.at(s.overworld(), village.getX(), village.getZ(), 0.0) != null), "a village is not given up on a first look");
			context.waitTicks(500);
			check(server.computeOnServer(s -> Villages.at(s.overworld(), village.getX(), village.getZ(), 0.0) == null && !theirs(s, village)), "with nobody left it is a village no longer");
			context.runOnClient(mc -> mc.gui.setScreen(new ExploredMapScreen()));
			context.waitForScreen(ExploredMapScreen.class);
			context.waitTicks(20);
			photo(context, "fallen");
			context.runOnClient(mc -> mc.gui.setScreen(null));
			server.runCommand("execute as @p at @s run summon minecraft:villager ~2 ~ ~");
			context.waitTicks(160);
			check(server.computeOnServer(s -> theirs(s, village)), "and it is one again once somebody lives there");
		}
	}

	/** The middle of every house and street of the village here. */
	private static List<BlockPos> houses(final MinecraftServer server, final BlockPos village) {
		StructureStart start = server.overworld().structureManager().startsForStructure(SectionPos.blockToSectionCoord(village.getX()), SectionPos.blockToSectionCoord(village.getZ()),
			structure -> true).stream().filter(s -> s.getPieces().size() > 8).findFirst().orElseThrow();
		return start.getPieces().stream().map(StructurePiece::getBoundingBox).map(box -> box.getCenter()).toList();
	}

	private static Map<String, Integer> holders(final MinecraftServer server, final BlockPos village) {
		Map<String, Integer> count = new TreeMap<>();
		for (BlockPos at : houses(server, village)) {
			Hold hold = Territory.at(server.overworld(), at.getX(), at.getZ());
			count.merge(hold == null ? "unknown" : hold.owner().map(faction -> faction.id).orElse("nobody"), 1, Integer::sum);
		}
		return count;
	}

	private static boolean theirs(final MinecraftServer server, final BlockPos village) {
		return holders(server, village).keySet().equals(Set.of(Faction.VILLAGE.id));
	}

	private static void bandits(final MinecraftServer server, final BlockPos village) {
		for (BlockPos at : houses(server, village)) {
			Territory.set(server.overworld(), new Hold(Hold.square(at.getX()), Hold.square(at.getZ()), Optional.of(Faction.VILLAGE), Optional.of(Faction.BANDIT), 3));
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void photo(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of("village_ground_" + name).disableCounterPrefix().withDestinationDir(Path.of("photos", "territory")));
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn village ground] ok: " + what);
	}
}
