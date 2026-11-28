package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.client.epic.EpicNameScreen;
import life.shizune.mistinn.client.worldmap.ExploredMapScreen;
import life.shizune.mistinn.epic.EpicGoals;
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
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;

/**
 * Where the epic asks a hunter to go is plain: each objective names its places (the four beasts, then each one's great
 * bell; the chain's foot, then the crown), and they are yellow dots on the minimap and the map, with the way and the
 * distance under the objective. And a world opened again before the last title is written asks for it again.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnEpicGoalsTest implements FabricClientGameTest {
	private static final int YELLOW = 0xF2D24A;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		// the places, read off the tale
		UdasruPlaces.Tower first = UdasruPlaces.Tower.ANCHOR_HILLS;
		check(EpicGoals.of(EpicState.FRESH.at(EpicStep.FIRST_TOWER), 0, 1500).equals(List.of(new BlockPos(first.x, 0, first.z))), "the first tower");
		check(EpicGoals.of(EpicState.FRESH.at(EpicStep.CHRONICLER), 0, 0).equals(List.of(EpicGoals.LIBRARY)), "the library");
		check(EpicGoals.of(EpicState.FRESH.at(EpicStep.BELLS), 0, 0).size() == 4, "the four beasts");
		UdasruPlaces.GreatBell salt = UdasruPlaces.GreatBell.SALT;
		List<BlockPos> after = EpicGoals.of(EpicState.FRESH.withBeast(salt.bit()).at(EpicStep.BELLS), salt.x, salt.z);
		int[] shrine = UdasruSites.shrinePlace(salt);
		check(after.size() == 4 && after.contains(new BlockPos(shrine[0], 0, shrine[1])), "the Sunken Bell down: its great bell in its place " + after);
		check(EpicGoals.of(EpicState.FRESH.withBeast(salt.bit()).withBell(salt.bit()).at(EpicStep.BELLS), 0, 0).size() == 3, "and rung, three left");
		check(EpicGoals.of(EpicState.FRESH.at(EpicStep.CROWN), 0, 0).getFirst().getZ() == UdasruPlaces.CHAIN_SHORE.getZ(), "the chain's foot first");
		check(EpicGoals.of(EpicState.FRESH.at(EpicStep.CROWN), UdasruPlaces.CHAIN_SHORE.getX(), UdasruPlaces.CHAIN_SHORE.getZ() + 10).getFirst()
			.getZ() == UdasruPlaces.ANCHOR_CROWN.getZ(), "then the crown");
		check(EpicGoals.of(EpicState.FRESH.at(EpicStep.ENDED), 0, 0).isEmpty(), "nothing once it is written");

		WorldMode.choose(WorldMode.EPIC);
		Hardship.choose(Hardship.HUNTER);
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setWorldType(
			new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(Udasru.PRESET))))
			.create()) {
			context.waitTicks(60);
			world.getServer().runOnServer(server -> {
				server.overworld().setAttached(EpicService.STATE, EpicState.FRESH.withTower(1).at(EpicStep.BELLS));
				fly(server.getPlayerList().getPlayers().getFirst(), UdasruPlaces.Tower.BELL_PLAINS.x, 150, UdasruPlaces.Tower.BELL_PLAINS.z);
			});
			closeScreens(context);
			context.waitTicks(100);
			closeScreens(context);
			// the panel and the minimap: the way in yellow, and the dots pinned to the minimap's edge
			Path hud = context.takeScreenshot(TestScreenshotOptions.of("epic-goals-hud").disableCounterPrefix().withDestinationDir(Path.of("epic")));
			int onHud = yellow(hud);
			check(onHud > 20, "yellow on the screen: the way under the objective and the dots on the minimap (" + onHud + " pixels)");
			// the map: a dot at each of the four beasts
			context.runOnClient(mc -> mc.gui.setScreen(new ExploredMapScreen()));
			context.waitTicks(10);
			Path map = context.takeScreenshot(TestScreenshotOptions.of("epic-goals-map").disableCounterPrefix().withDestinationDir(Path.of("epic")));
			int onMap = yellow(map);
			check(onMap > 4 * 20, "four yellow dots on the map (" + onMap + " pixels)");
			context.runOnClient(mc -> mc.gui.setScreen(null));
			context.waitTicks(5);

			// the last title unwritten when the world was left: asked for again, without the card that first asked
			world.getServer().runOnServer(server -> server.overworld().setAttached(EpicService.STATE, EpicState.FRESH.withTower(1).at(EpicStep.NAME)));
			boolean asked = false;
			for (int t = 0; t < 200 && !asked; t += 5) {
				context.waitTicks(5);
				asked = context.computeOnClient(mc -> mc.gui.screen() instanceof EpicNameScreen);
			}
			check(asked, "the Chronicler asks for the title again");
			world.getServer().runOnServer(server -> server.overworld().setAttached(EpicService.STATE, EpicState.FRESH.withTower(1).at(EpicStep.ENDED)));
			context.waitTicks(5);
			context.runOnClient(mc -> mc.gui.setScreen(null));
			boolean again = false;
			for (int t = 0; t < 160 && !again; t += 5) {
				context.waitTicks(5);
				again = context.computeOnClient(mc -> mc.gui.screen() instanceof EpicNameScreen);
			}
			check(!again, "and once it is written, never again");
		}
		WorldMode.choose(null);
		Hardship.choose(null);
	}

	/** How many pixels of a screenshot are the marks' yellow. */
	private static int yellow(final Path shot) {
		try (NativeImage image = NativeImage.read(java.nio.file.Files.newInputStream(shot))) {
			int count = 0;
			for (int y = 0; y < image.getHeight(); y++) {
				for (int x = 0; x < image.getWidth(); x++) {
					// the image's own byte order may be either way round
					int rgb = image.getPixel(x, y) & 0xFFFFFF;
					if (rgb == YELLOW || rgb == ((YELLOW & 0xFF) << 16 | YELLOW & 0xFF00 | YELLOW >> 16 & 0xFF)) {
						count++;
					}
				}
			}
			return count;
		} catch (java.io.IOException error) {
			throw new AssertionError("could not read " + shot, error);
		}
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

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
		life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn epic goals] ok: {}", what);
	}
}
