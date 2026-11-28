package life.shizune.mistinn.test;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.epic.EpicHunts;
import life.shizune.mistinn.epic.EpicService;
import life.shizune.mistinn.epic.EpicState;
import life.shizune.mistinn.epic.EpicStep;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.udasru.Udasru;
import life.shizune.mistinn.udasru.UdasruPlaces;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * 大地的獵物: out in the wild a great creature is sent after the hunter, one at a time, a long way off and well named;
 * the save opened again does not send a second; brought down it pays its salt and the land rests before the next; and
 * none comes in the capital, at the inn, or while the capital is held or the crown is open.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnEpicHuntTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		WorldMode.choose(WorldMode.EPIC);
		Hardship.choose(Hardship.HUNTER);
		TestWorldSave save;
		BlockPos[] wild = new BlockPos[1];
		UUID[] quarry = new UUID[1];
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setWorldType(
			new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(Udasru.PRESET))))
			.create()) {
			save = world.getWorldSave();
			context.waitTicks(100);
			world.getServer().runOnServer(server -> {
				// where nothing is sent: the capital, the inn, the fog shore; and when: before the first tower, the capital held, the crown, the Helm
				check(!EpicHunts.wild(UdasruPlaces.CAPITAL) && !EpicHunts.wild(UdasruPlaces.MIST_INN) && !EpicHunts.wild(new BlockPos(0, 0, 1500)),
					"no hunt comes to the capital, the inn or the fog shore");
				check(!EpicHunts.season(EpicState.FRESH) && !EpicHunts.season(EpicState.FRESH.withTower(1).at(EpicStep.DEFEND))
					&& !EpicHunts.season(EpicState.FRESH.withTower(1).at(EpicStep.CROWN)) && !EpicHunts.season(EpicState.FRESH.withTower(1).at(EpicStep.HELM))
					&& EpicHunts.season(EpicState.FRESH.withTower(1).at(EpicStep.BELLS)), "only once a tower has rung, and never while the capital, crown or Helm calls");
				server.overworld().setAttached(EpicService.STATE, EpicState.FRESH.withTower(UdasruPlaces.Tower.BELL_PLAINS.bit()).at(EpicStep.BELLS));
				ServerPlayer player = player(server);
				player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
				wild[0] = findWild();
				check(wild[0] != null, "the bell plains hold wild country");
				go(player, wild[0]);
				SaltService.set(player, 0);
				for (int i = 0; i < 6 && player.getAttachedOrElse(EpicHunts.HUNT, EpicHunts.Hunt.NONE).quarry().isEmpty(); i++) {
					EpicHunts.look(server);
				}
				List<Mob> sent = quarries(server, player);
				check(sent.size() == 1, "one great creature is sent: " + sent.size());
				Mob mob = sent.getFirst();
				double distance = Math.hypot(mob.getX() - player.getX(), mob.getZ() - player.getZ());
				check(distance >= EpicHunts.NEAR - 1 && distance <= EpicHunts.FAR + 1, "from out of sight: " + distance);
				check(mob.getCustomName() != null && mob.getCustomName().getContents() instanceof TranslatableContents name && name.getKey().equals("epic.mistinn.hunt.name"),
					"with the land's name for it: " + mob.getCustomName());
				check(EliteService.isElite(mob) && EliteService.affixes(mob).size() == 2, "an elite of two titles");
				check(mob.getAttributeValue(Attributes.SCALE) > 1.3 && mob.getMaxHealth() > 60.0, "grown large and long-lived: " + mob.getAttributeValue(Attributes.SCALE)
					+ " " + mob.getMaxHealth());
				check(mob.isPersistenceRequired(), "and it stays until the hunt is done");
				quarry[0] = mob.getUUID();
				check(player.getAttachedOrElse(EpicHunts.HUNT, EpicHunts.Hunt.NONE).quarry().orElse(null).equals(quarry[0]), "the hunter is on its trail");
				EpicHunts.look(server);
				EpicHunts.look(server);
				check(quarries(server, player).size() == 1, "one at a time");
			});
		}
		// opened again: the same quarry, not a second
		try (TestSingleplayerContext world = save.open()) {
			context.waitTicks(60);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(player.getAttachedOrElse(EpicHunts.HUNT, EpicHunts.Hunt.NONE).quarry().orElse(null) != null, "the hunt is kept with the hunter");
				go(player, wild[0]);
				// before its creature has even loaded again, nothing new is sent
				EpicHunts.look(server);
			});
			// the creatures of the land round load a little after the land itself
			context.waitTicks(60);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				EpicHunts.look(server);
				EpicHunts.look(server);
				List<Mob> sent = quarries(server, player);
				check(sent.size() == 1 && sent.getFirst().getUUID().equals(quarry[0]), "opened again, the same one and no other: " + sent.size());
				// brought down: its salt, and a rest before the next
				Mob mob = sent.getFirst();
				for (int i = 0; i < 60 && mob.isAlive(); i++) {
					mob.damageCooldownTime = 0;
					mob.hurtServer(server.overworld(), player.damageSources().playerAttack(player), 100.0F);
				}
				check(!mob.isAlive(), "the quarry is down");
				check(SaltService.get(player) >= EpicHunts.SALT, "and pays its salt: " + SaltService.get(player));
				check(life.shizune.mistinn.achievement.AchievementService.has(player, life.shizune.mistinn.achievement.Achievement.EPIC_HUNT),
					"and earns the land's gift");
				EpicHunts.Hunt hunt = player.getAttachedOrElse(EpicHunts.HUNT, EpicHunts.Hunt.NONE);
				check(hunt.quarry().isEmpty() && hunt.next() > server.overworld().getGameTime(), "the hunt is over, the land rests: " + hunt);
				EpicHunts.look(server);
				check(quarries(server, player).isEmpty(), "nothing sent while it rests");
				// in the capital, even rested, nothing comes
				player.setAttached(EpicHunts.HUNT, EpicHunts.Hunt.NONE);
				go(player, new BlockPos(0, 0, 40));
				EpicHunts.look(server);
				check(player.getAttachedOrElse(EpicHunts.HUNT, EpicHunts.Hunt.NONE).quarry().isEmpty(), "nothing comes into the capital");
				// a hunt left behind: sent, then walked away from
				go(player, wild[0]);
				for (int i = 0; i < 6 && player.getAttachedOrElse(EpicHunts.HUNT, EpicHunts.Hunt.NONE).quarry().isEmpty(); i++) {
					EpicHunts.look(server);
				}
				quarry[0] = player.getAttachedOrElse(EpicHunts.HUNT, EpicHunts.Hunt.NONE).quarry().orElse(null);
				check(quarry[0] != null, "another is sent");
				go(player, new BlockPos(0, 0, 40));
			});
			// far away long enough for its ground to unload
			context.waitTicks(400);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				boolean away = server.overworld().getEntity(quarry[0]) == null;
				life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn epic hunt] the quarry {} when its time ran out", away ? "lay out of reach" : "was still loaded");
				EpicHunts.Hunt hunt = player.getAttachedOrElse(EpicHunts.HUNT, EpicHunts.Hunt.NONE);
				player.setAttached(EpicHunts.HUNT, new EpicHunts.Hunt(hunt.quarry(), server.overworld().getGameTime() - 1, 0L));
				EpicHunts.look(server);
				check(player.getAttachedOrElse(EpicHunts.HUNT, EpicHunts.Hunt.NONE).quarry().isEmpty(), "its time ran out and the hunt is over");
				go(player, wild[0]);
			});
			context.waitTicks(80);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(server.overworld().getEntity(quarry[0]) == null && quarries(server, player).stream().noneMatch(m -> m.getUUID().equals(quarry[0])),
					"back in its country, the abandoned quarry is gone, not left behind");
			});
		}
		WorldMode.choose(null);
		Hardship.choose(null);
	}

	/** A spot in the bell plains' wild country, its ground drawn from the map. */
	private static BlockPos findWild() {
		for (int r = 0; r < 600; r += 40) {
			for (int a = 0; a < 16; a++) {
				BlockPos at = new BlockPos(UdasruPlaces.Tower.BELL_PLAINS.x + (int) (Math.cos(a * Math.PI / 8) * r), 0,
					UdasruPlaces.Tower.BELL_PLAINS.z + (int) (Math.sin(a * Math.PI / 8) * r));
				if (EpicHunts.wild(at)) {
					return at;
				}
			}
		}
		return null;
	}

	private static List<Mob> quarries(final MinecraftServer server, final ServerPlayer player) {
		return server.overworld().getEntitiesOfClass(Mob.class, new AABB(player.blockPosition()).inflate(EpicHunts.FAR + 30.0, 128.0, EpicHunts.FAR + 30.0),
			m -> m.isAlive() && m.entityTags().contains(EpicHunts.TAG));
	}

	/** Stands the hunter on the ground there, the land round loaded as far as a hunt may come from. */
	private static void go(final ServerPlayer player, final BlockPos at) {
		ServerLevel level = player.level();
		for (int cx = (at.getX() >> 4) - 6; cx <= (at.getX() >> 4) + 6; cx++) {
			for (int cz = (at.getZ() >> 4) - 6; cz <= (at.getZ() >> 4) + 6; cz++) {
				level.getChunk(cx, cz);
			}
		}
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
		player.teleportTo(level, at.getX() + 0.5, y, at.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
		life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn epic hunt] ok: {}", what);
	}
}
