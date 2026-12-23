package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.faction.BandGround;
import life.shizune.mistinn.faction.Faction;
import life.shizune.mistinn.faction.Hold;
import life.shizune.mistinn.faction.TerraTruce;
import life.shizune.mistinn.faction.Territory;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.terra.TerraService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * 泰拉休戰: the Terra highlands keep out of the factions' quarrel. A square there held by a faction in an old save is let go, unless it
 * is the station's; no faction but the station takes a highland square or sends a band into the highlands; and anyone of a faction
 * standing there but the station's people is gone at once, while the 晶耕族, the drakes, the beasts and the villagers and traders, who
 * cannot fight, are left as they are.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnTerraTruceTest implements FabricClientGameTest {
	private static final List<Mob> PUT = new ArrayList<>();

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("time set day");
			context.waitTicks(20);
			world.getServer().runOnServer(MistinnTerraTruceTest::squares);
			world.getServer().runOnServer(MistinnTerraTruceTest::people);
			context.waitTicks(40);
			world.getServer().runOnServer(MistinnTerraTruceTest::swept);
		}
	}

	/** Old holds let go, and no faction but the station taking highland ground in two hundred rounds. */
	private static void squares(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		ServerPlayer player = player(server);
		int x = Hold.square(player.getX());
		int z = Hold.square(player.getZ());
		BlockPos middle = new BlockPos(x * Hold.SIDE + Hold.SIDE / 2, 0, z * Hold.SIDE + Hold.SIDE / 2);
		TerraService.settleAt(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, middle), Hold.SIDE * 3);
		check(TerraTruce.terra(level, player.getX(), player.getZ()), "the hunter stands in the highlands");

		// as an old save left them: a bandit square, an illager square that calls itself home, and the station's
		Territory.set(level, new Hold(x, z, Optional.of(Faction.BANDIT), Optional.of(Faction.BANDIT), 3));
		Territory.set(level, new Hold(x + 1, z, Optional.of(Faction.ILLAGER), Optional.of(Faction.ILLAGER), 4));
		Territory.set(level, new Hold(x - 1, z, Optional.of(Faction.STATION), Optional.of(Faction.STATION), 3));
		TerraTruce.cleanse(level);
		check(Territory.all(level).get(Hold.key(x, z)).owner().isEmpty() && Territory.all(level).get(Hold.key(x + 1, z)).home().isEmpty(),
			"a highland square of an old save is nobody's any more");
		check(Territory.all(level).get(Hold.key(x - 1, z)).heldBy(Faction.STATION), "but the station keeps its own");

		// the middle left bare among squares a strong bandit band holds (as if before the truce): nobody takes it
		Territory.set(level, new Hold(x, z, Optional.empty(), Optional.empty(), 0));
		for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
			Territory.set(level, new Hold(x + side[0], z + side[1], Optional.of(Faction.BANDIT), Optional.of(Faction.BANDIT), Hold.FIRMEST));
		}
		for (int i = 0; i < 200; i++) {
			Territory.round(level);
		}
		check(Territory.all(level).get(Hold.key(x, z)).owner().isEmpty(), "in two hundred rounds no faction takes a highland square");
		check(BandGround.keepsOff(level, player.blockPosition(), Faction.BANDIT) && BandGround.keepsOff(level, player.blockPosition(), Faction.RIFT),
			"no band but the station's sets foot in the highlands");
		check(!TerraTruce.closed(level, player.getX(), player.getZ(), Faction.STATION), "the station's may");
	}

	/** One of every kind, round the hunter in the highlands. */
	private static void people(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		ServerPlayer player = player(server);
		put(level, MistinnEntities.BANDIT, player, 4);
		put(level, EntityTypes.PILLAGER, player, 6);
		put(level, EntityTypes.VILLAGER, player, 8);
		put(level, MistinnEntities.MILITIA, player, 10);
		put(level, MistinnEntities.STATION_PATROL, player, -4);
		put(level, MistinnEntities.TILLER, player, -6);
		put(level, EntityTypes.SHEEP, player, -8);
		put(level, EntityTypes.IRON_GOLEM, player, 12);
		put(level, EntityTypes.WANDERING_TRADER, player, -10);
	}

	private static void swept(final MinecraftServer server) {
		check(PUT.get(0).isRemoved() && PUT.get(1).isRemoved(), "a bandit and a pillager in the highlands are gone");
		check(PUT.get(3).isRemoved() && PUT.get(7).isRemoved(), "and the villages' fighters, their militia and golems");
		check(!PUT.get(2).isRemoved() && !PUT.get(8).isRemoved(), "but a villager and a trader, who cannot fight, stay");
		check(!PUT.get(4).isRemoved(), "the station's patrol stays");
		check(!PUT.get(5).isRemoved() && !PUT.get(6).isRemoved(), "the 晶耕族 and the beasts are left as they are");
		PUT.forEach(Mob::discard);
		PUT.clear();
	}

	private static void put(final ServerLevel level, final EntityType<? extends Mob> type, final ServerPlayer player, final int aside) {
		Mob mob = type.create(level, EntitySpawnReason.COMMAND);
		check(mob != null, "a " + type + " can be made");
		BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition().offset(aside, 0, 3));
		mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.COMMAND, null);
		mob.setNoAi(true);
		level.addFreshEntity(mob);
		PUT.add(mob);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn terra truce] ok: {}", what);
	}
}
