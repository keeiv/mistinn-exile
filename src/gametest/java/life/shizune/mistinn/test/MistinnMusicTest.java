package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.client.mixin.MusicManagerAccessor;
import life.shizune.mistinn.client.music.MenuMusic;
import life.shizune.mistinn.client.music.MistinnMusic;
import life.shizune.mistinn.epic.EpicService;
import life.shizune.mistinn.epic.EpicState;
import life.shizune.mistinn.epic.EpicStep;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.test.mixin.SoundEngineAccessor;
import life.shizune.mistinn.test.mixin.SoundManagerAccessor;
import life.shizune.mistinn.udasru.Udasru;
import life.shizune.mistinn.udasru.UdasruPlaces;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Music plays one piece at a time, and the mod's loops come round without a seam. On the menus the shore's bell rings
 * as music does (never over the menu's own piece, as it did when the title played it beside the music). In Udasru the
 * land's piece is one looping stream; walking into the capital, it falls away (it is not cut) before the capital's
 * comes in; and never are two pieces heard at once.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnMusicTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		// the menus: the bell, asked for with the music stopped, rings as the music; at most one piece at any time
		context.runOnClient(mc -> {
			mc.getMusicManager().stopPlaying();
			MenuMusic.ring();
		});
		boolean rang = false;
		int most = 0;
		for (int t = 0; t < 900 && !rang; t += 5) {
			context.waitTicks(5);
			most = Math.max(most, context.computeOnClient(MistinnMusicTest::playing));
			rang = context.computeOnClient(mc -> mc.getMusicManager().isPlayingMusic(MenuMusic.BELL));
		}
		check(rang, "the shore's bell rings, played as the menu's music");
		check(context.computeOnClient(mc -> net.minecraft.locale.Language.getInstance().has(mc.getMusicManager().getCurrentMusicTranslationKey().replace("/", "."))),
			"and the pause screen has a title to call it by");
		// the title opened again (as going back to it from a menu does) while the bell rings: no second bell beside it
		context.runOnClient(mc -> mc.gui.setScreen(new life.shizune.mistinn.client.title.MistinnTitleScreen()));
		for (int t = 0; t < 200; t += 5) {
			context.waitTicks(5);
			most = Math.max(most, context.computeOnClient(MistinnMusicTest::playing));
		}
		check(most <= 1, "never two pieces of music at once on the menus: " + most);

		// Udasru: the field's piece, one stream going round; into the capital it falls away, then the capital's comes
		WorldMode.choose(WorldMode.EPIC);
		Hardship.choose(Hardship.HUNTER);
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setWorldType(
			new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(Udasru.PRESET))))
			.create()) {
			context.waitTicks(60);
			// past the cards: the hunt for the bells, out on the bell plains
			world.getServer().runOnServer(server -> {
				server.overworld().setAttached(EpicService.STATE, EpicState.FRESH.withTower(1).at(EpicStep.BELLS));
				fly(server.getPlayerList().getPlayers().getFirst(), UdasruPlaces.Tower.BELL_PLAINS.x, 180, UdasruPlaces.Tower.BELL_PLAINS.z);
			});
			MistinnMusic field = null;
			for (int t = 0; t < 1200 && field == null; t += 5) {
				closeScreens(context);
				context.waitTicks(5);
				field = context.computeOnClient(mc -> current(mc) instanceof MistinnMusic ours && "music.epic_field".equals(ours.getIdentifier().getPath()) ? ours : null);
			}
			check(field != null, "out in the land, the field's piece plays");
			check(field.isLooping() && field.loops(), "as one stream going round, not a piece played and played again");
			context.waitTicks(40);
			check(context.computeOnClient(mc -> current(mc)) == field, "and it is still the same stream a while later");
			// into the capital
			world.getServer().runOnServer(server -> fly(server.getPlayerList().getPlayers().getFirst(), UdasruPlaces.CAPITAL.getX(), 180,
				UdasruPlaces.CAPITAL.getZ() + 20));
			boolean fell = false;
			boolean capital = false;
			int mostHere = 0;
			for (int t = 0; t < 1200 && !capital; t += 2) {
				context.waitTicks(2);
				final MistinnMusic was = field;
				fell |= context.computeOnClient(mc -> was.fallingAway());
				mostHere = Math.max(mostHere, context.computeOnClient(MistinnMusicTest::playing));
				capital = context.computeOnClient(mc -> current(mc) instanceof MistinnMusic ours && "music.epic_capital".equals(ours.getIdentifier().getPath()));
			}
			check(capital, "within the walls, the capital's piece");
			check(fell, "the field's piece fell away before it, rather than being cut");
			check(mostHere <= 1, "and never both at once: " + mostHere);
		}
		WorldMode.choose(null);
		Hardship.choose(null);
	}

	private static SoundInstance current(final Minecraft mc) {
		return ((MusicManagerAccessor) mc.getMusicManager()).mistinn$current();
	}

	/** How many pieces of music are playing now. */
	private static int playing(final Minecraft mc) {
		net.minecraft.client.sounds.SoundEngine engine = ((SoundManagerAccessor) mc.getSoundManager()).mistinn$engine();
		return ((SoundEngineAccessor) engine).mistinn$bySource().get(SoundSource.MUSIC).size();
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
		life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn music] ok: {}", what);
	}
}
