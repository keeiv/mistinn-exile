package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.epic.EpicService;
import life.shizune.mistinn.epic.EpicState;
import life.shizune.mistinn.epic.EpicStep;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.udasru.Udasru;
import life.shizune.mistinn.udasru.UdasruPlaces;
import life.shizune.mistinn.udasru.UdasruSites;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/**
 * The land builds itself as a hunter comes to it, as it does in play (no test loading its ground or calling it up): a
 * tower rises when the hunter draws near, the capital as they come to its gate (a few at a time, the game kept running),
 * and the crown and its chain the moment the capital's great bell sends the tide out, though the sea is far away. The
 * view is eight chunks, a common setting.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnEpicSitesTest implements FabricClientGameTest {
	private static long slowest;
	private static long tickStart;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(mc -> mc.options.renderDistance().set(8));
		ServerTickEvents.START_SERVER_TICK.register(server -> tickStart = System.nanoTime());
		ServerTickEvents.END_SERVER_TICK.register(server -> slowest = Math.max(slowest, System.nanoTime() - tickStart));
		WorldMode.choose(WorldMode.EPIC);
		Hardship.choose(Hardship.HUNTER);
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setWorldType(
			new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(Udasru.PRESET))))
			.create()) {
			context.waitTicks(100);
			world.getServer().runOnServer(server -> {
				server.overworld().setAttached(EpicService.STATE, EpicState.FRESH.at(EpicStep.FIRST_TOWER));
				fly(player(server), UdasruPlaces.Tower.ANCHOR_HILLS.x, 170, UdasruPlaces.Tower.ANCHOR_HILLS.z + 40);
			});
			// the first tower, come up to from forty blocks off
			check(waitFor(context, world, "tower_anchor_hills", 800), "the first tower rises as the hunter draws near");
			boolean seen = false;
			for (int i = 0; i < 40 && !seen; i++) {
				closeScreens(context);
				context.waitTicks(5);
				seen = context.computeOnClient(mc -> {
					for (int y = 60; y < 260; y++) {
						if (mc.level.getBlockState(new BlockPos(UdasruPlaces.Tower.ANCHOR_HILLS.x, y, UdasruPlaces.Tower.ANCHOR_HILLS.z)).is(Blocks.BELL)) {
							return true;
						}
					}
					return false;
				});
			}
			check(seen, "and the hunter's own game sees its bell");
			// the capital, walked into from its south gate: what is near rises as the hunter comes to it
			slowest = 0;
			world.getServer().runOnServer(server -> fly(player(server), 0, 170, 150));
			context.waitTicks(200);
			world.getServer().runOnServer(server -> fly(player(server), 0, 170, 40));
			boolean capital = waitFor(context, world, "capital_tower", 1200);
			world.getServer().runOnServer(server -> fly(player(server), 40, 170, 0));
			capital &= waitFor(context, world, "capital_library", 1200);
			world.getServer().runOnServer(server -> fly(player(server), 0, 170, -40));
			capital &= waitFor(context, world, "capital_palace", 1200);
			int built = world.getServer().computeOnServer(server -> (int) UdasruSites.built(server).stream().filter(id -> id.startsWith("capital_")).count());
			life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn epic sites] the capital: {} of its places built; the slowest tick meanwhile {} ms", built,
				slowest / 1_000_000L);
			check(capital, "the capital's great tower, library and palace rise as the hunter walks in among them");
			// one place at a time now: a hitch at worst, never the game stopped for the whole city at once
			check(slowest < 1_500_000_000L, "and the game kept going while it rose: the slowest tick " + slowest / 1_000_000L + " ms");
			// the great bell rung: the crown and its chain bared far to the south, the hunter still at the capital
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos bell = null;
				for (int y = 100; y < 160 && bell == null; y++) {
					for (BlockPos at : BlockPos.betweenClosed(-6, y, -6, 6, y, 6)) {
						if (level.getBlockState(at).is(Blocks.BELL)) {
							bell = at.immutable();
							break;
						}
					}
				}
				check(bell != null, "the capital's great bell hangs");
				level.setAttached(EpicService.STATE, EpicState.FRESH.withTower(1).at(EpicStep.GREAT_BELL));
				ServerPlayer player = player(server);
				player.teleportTo(level, bell.getX() + 1.5, bell.getY(), bell.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
				EpicService.ring(player, bell);
				check(EpicService.state(server).has(EpicState.BRIDGE), "the tide goes out");
				check(UdasruSites.built(server).contains("crown") && UdasruSites.built(server).contains("chain"),
					"and the crown and its chain stand bare at once, though the hunter is far away at the capital");
			});
		}
		WorldMode.choose(null);
		Hardship.choose(null);
		context.runOnClient(mc -> mc.options.renderDistance().set(12));
	}

	/** Waits, cards put away, until the land has built this place by itself. */
	private static boolean waitFor(final ClientGameTestContext context, final TestSingleplayerContext world, final String id, final int ticks) {
		for (int t = 0; t < ticks; t += 10) {
			closeScreens(context);
			context.waitTicks(10);
			if (world.getServer().computeOnServer(server -> UdasruSites.built(server).contains(id))) {
				return true;
			}
		}
		return false;
	}

	private static void fly(final ServerPlayer player, final int x, final int y, final int z) {
		player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
		player.getAbilities().flying = true;
		player.onUpdateAbilities();
		player.teleportTo(player.level(), x + 0.5, y, z + 0.5, Set.of(), 0.0F, 0.0F, true);
	}

	private static void closeScreens(final ClientGameTestContext context) {
		for (int quiet = 0; quiet < 3;) {
			boolean clear = context.computeOnClient(mc -> {
				if (mc.gui.screen() != null) {
					mc.gui.screen().onClose();
				}
				return mc.gui.screen() == null && life.shizune.mistinn.client.story.StoryClient.idle();
			});
			quiet = clear ? quiet + 1 : 0;
			context.waitTicks(1);
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
		life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn epic sites] ok: {}", what);
	}
}
