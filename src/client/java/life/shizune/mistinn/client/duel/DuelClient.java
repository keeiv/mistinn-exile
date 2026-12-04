package life.shizune.mistinn.client.duel;

import java.io.IOException;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelGround;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FileUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * 正面交鋒, on the hunter's side: makes its world, and in it follows what the world says the hunter is doing. On
 * the quay the list is up whenever nothing else is; a fight picked plays its opening, once; a fight over shows
 * how it went until the world takes the hunter back to the quay.
 */
public final class DuelClient {
	private static final int GOLD = 0xE0AF63;
	private static final int PAPER = 0xECE3D2;
	private static final int RUST = 0xC0503A;

	/** The opening last begun, by the game time its fight was to start at: each is played once. */
	private static long begun = Long.MIN_VALUE;
	private static int lastPhase = -1;
	/** Ticks the result has been up. */
	private static int resultTicks;

	private DuelClient() {
	}

	public static void init() {
		ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
			// in a fight the game's menu also offers the way back to the list
			if (screen instanceof PauseScreen && mc.player != null && DuelMusic.active() && state(mc).phase() == DuelService.FIGHT) {
				Screens.getWidgets(screen).add(Button.builder(Component.translatable("duel.mistinn.leave"), button -> {
					ClientPlayNetworking.send(new DuelService.PassPayload(DuelService.FIGHT));
					mc.gui.setScreen(null);
				}).bounds(width / 2 - 102, height - 30, 204, 20).build());
			}
		});
	}

	/** Makes a head-on world and goes into it: nothing is asked, it is always the same place. */
	public static void createWorld(final Minecraft mc) {
		String title = Component.translatable("mode.mistinn.duel").getString();
		try {
			String folder = FileUtil.findAvailableName(mc.getLevelSource().getBaseDir(), title, "");
			DataPackConfig packs = new DataPackConfig(List.of("vanilla", DuelGround.PACK_ID), List.of());
			WorldDataConfiguration config = new WorldDataConfiguration(packs, WorldDataConfiguration.DEFAULT.enabledFeatures());
			LevelSettings settings = new LevelSettings(title, GameType.SURVIVAL,
				new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), false, config);
			WorldMode.choose(null);
			// read by the new world's server when it first starts
			Hardship.choose(Hardship.NORMAL);
			mc.createWorldOpenFlows().createFreshLevel(folder, settings, WorldOptions.defaultWithRandomSeed(),
				WorldPresets::createNormalWorldDimensions, mc.gui.screen());
		} catch (IOException error) {
			Mistinn.LOGGER.warn("Could not create the head-on save", error);
			SystemToast.onWorldAccessFailure(mc, title);
		}
	}

	private static DuelService.State state(final Minecraft mc) {
		return mc.player == null ? DuelService.State.WAITING : mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING);
	}

	public static void tick(final Minecraft mc) {
		DuelCutscene.tick(mc);
		DuelMusic.tick(mc);
		if (!DuelMusic.active() || mc.player == null) {
			lastPhase = -1;
			begun = Long.MIN_VALUE;
			return;
		}
		DuelService.State state = state(mc);
		Duel duel = Duel.byIndex(state.duel());
		int phase = state.phase();
		if (phase == DuelService.INTRO && duel != null && state.start() != begun && DuelCutscene.current() == null) {
			begun = state.start();
			DuelCutscene.begin(mc, duel, state.foe(), state.start());
		} else if (phase != DuelService.INTRO && DuelCutscene.current() != null) {
			// the world has gone on without it
			DuelCutscene.current().end(mc, false);
		}
		if (phase == DuelService.SELECT && mc.gui.screen() == null) {
			mc.gui.setScreen(new DuelSelectScreen());
		} else if (phase != DuelService.SELECT && phase != DuelService.ARRIVE && mc.gui.screen() instanceof DuelSelectScreen) {
			// the list stays dark over the place while it wakes
			mc.gui.setScreen(null);
		}
		if (phase == DuelService.RESULT) {
			if (lastPhase != DuelService.RESULT) {
				resultTicks = 0;
				mc.getSoundManager().play(SimpleSoundInstance.forUI(
					state.outcome() == DuelService.WON ? MistinnSounds.DUEL_WON : MistinnSounds.DUEL_LOST, 1.0F, 0.9F));
			}
			resultTicks++;
		}
		lastPhase = phase;
	}

	/** How the fight went, over the world, until the hunter is taken back to the quay. */
	public static void draw(final GuiGraphicsExtractor g, final DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (!DuelMusic.active() || mc.player == null || mc.gui.screen() != null) {
			return;
		}
		DuelService.State state = state(mc);
		if (state.phase() != DuelService.RESULT) {
			return;
		}
		float t = resultTicks + delta.getGameTimeDeltaPartialTick(false);
		boolean won = state.outcome() == DuelService.WON;
		int colour = won ? GOLD : RUST;
		float in = 1.0F - (float) Math.pow(1.0F - Mth.clamp(t / 10.0F, 0.0F, 1.0F), 3.0);
		float out = Mth.clamp((DuelService.RESULT_TICKS - t) / 16.0F, 0.0F, 1.0F);
		int a = Math.max(4, Math.round(Math.min(in, out) * 255.0F));
		int w = g.guiWidth();
		int mid = g.guiHeight() * 2 / 5;
		g.fill(0, mid - 26, w, mid + 30, Math.round(a * 0.62F) << 24);
		int half = Math.round(w * 0.5F * in);
		g.fill(w / 2 - half, mid - 26, w / 2 + half, mid - 25, a << 24 | colour);
		g.fill(w / 2 - half, mid + 29, w / 2 + half, mid + 30, a << 24 | colour);
		Component word = Component.translatable(won ? "duel.mistinn.won" : "duel.mistinn.lost");
		float scale = 3.0F + (1.0F - in) * 0.6F;
		g.pose().pushMatrix();
		g.pose().translate(w / 2.0F, mid - 16.0F);
		g.pose().scale(scale, scale);
		g.text(mc.font, word, -mc.font.width(word) / 2, 0, a << 24 | (won ? PAPER : 0xE8C8BE), true);
		g.pose().popMatrix();
		Component under = Component.translatable(won ? "duel.mistinn.won.under" : "duel.mistinn.lost.under");
		g.text(mc.font, under, (w - mc.font.width(under)) / 2, mid + 15, a << 24 | colour, true);
		// the picture goes dark as the hunter is taken back
		float dark = 1.0F - Mth.clamp((DuelService.RESULT_TICKS - t) / 10.0F, 0.0F, 1.0F);
		if (dark > 0.0F) {
			g.fill(0, 0, w, g.guiHeight(), Math.round(dark * 255.0F) << 24);
		}
	}
}
