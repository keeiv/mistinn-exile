package life.shizune.mistinn.client.duel;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.dragon.DragonHunt;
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
 * 正面交鋒, on the hunter's side: makes its world, and in it follows what the world says the hunter is doing. In
 * 神火村 the hunter walks free, and the list is asked for at the board; a fight asked for is drummed out under its
 * name, plays its opening, once, and when it is over shows how it went until the world takes the hunter back to
 * the square.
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
	private static boolean enterHeld = true;
	/** Ticks since the hunter came into the village's world, while its name is still up; -1 once it is down. */
	private static int arrived = -1;
	private static final int ARRIVED_TICKS = 110;

	private DuelClient() {
	}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.duel.VillagePurse.ShopPayload.TYPE,
			(payload, context) -> context.client().gui.setScreen(new VillageShopScreen(payload.saves(), payload.titles(), payload.waiting())));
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
			arrived = -1;
			return;
		}
		if (lastPhase == -1) {
			arrived = 0;
		} else if (arrived >= 0 && ++arrived > ARRIVED_TICKS) {
			arrived = -1;
		}
		DuelService.State state = state(mc);
		Duel duel = Duel.byIndex(state.duel());
		int phase = state.phase();
		boolean lost = phase == DuelService.END && state.outcome() == DuelService.LOST;
		if ((phase == DuelService.INTRO || lost) && duel != null) {
			// an end is seen out where they fell first, and only then from outside
			long from = state.start() + (lost ? DragonHunt.DIMS : 0);
			if (state.start() != begun && DuelCutscene.current() == null && (!lost || mc.level.getGameTime() >= from)) {
				begun = state.start();
				DuelCutscene.begin(mc, duel, lost ? duel.clip + "_lost" : state.outcome() == DragonHunt.BRIEFLY ? duel.clip + "_short" : duel.clip, phase, state.foe(), from);
			}
		} else if (DuelCutscene.current() != null) {
			// the world has gone on without it
			DuelCutscene.current().end(mc, false);
		}
		if (phase != DuelService.SELECT && (mc.gui.screen() instanceof DuelSelectScreen || mc.gui.screen() instanceof DuelLoadoutScreen
			|| mc.gui.screen() instanceof life.shizune.mistinn.client.station.StationTalkScreen)) {
			// asked for: the hunter looks up from the board to be seen off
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
		if (phase == DuelService.RESULT || phase == DuelService.END) {
			// Enter is nobody's key out of a screen: it asks for the same fight again
			boolean enter = InputConstants.isKeyDown(InputConstants.KEY_RETURN) || InputConstants.isKeyDown(InputConstants.KEY_NUMPADENTER);
			// and only a press of its own: the one that sent a line of chat is still down when the chat has closed
			boolean pressed = enter && !enterHeld && lastPhase == phase;
			enterHeld = enter;
			if (pressed && (phase == DuelService.END || resultTicks > DuelService.AGAIN_FROM) && mc.gui.screen() == null) {
				ClientPlayNetworking.send(new DuelService.PassPayload(phase));
			}
		}
		lastPhase = phase;
	}

	/**
	 * Asked of someone who keeps a board: the list, opened on the beasts for the one in the square and on the fire's
	 * trials for the one in the hall. Returns whether this was such a question.
	 */
	public static boolean board(final Minecraft mc, final life.shizune.mistinn.station.StaffRole role, final String ask) {
		if (role == life.shizune.mistinn.station.StaffRole.GODFIRE_MERCHANT && "wares".equals(ask) && state(mc).phase() == DuelService.SELECT) {
			// the keeper answers with what there is, and the worlds a parcel may go to
			ClientPlayNetworking.send(new life.shizune.mistinn.duel.VillagePurse.BrowsePayload());
			mc.gui.setScreen(null);
			return true;
		}
		boolean hunts = role == life.shizune.mistinn.station.StaffRole.GODFIRE_QUEST && "hunt".equals(ask);
		boolean trials = role == life.shizune.mistinn.station.StaffRole.GODFIRE_HALL && "trial".equals(ask);
		// once the drum is going nothing is opened: the topic's own line answers instead
		if (!hunts && !trials || state(mc).phase() != DuelService.SELECT) {
			return false;
		}
		mc.gui.setScreen(new DuelSelectScreen(hunts ? Duel.ROCKJAW : Duel.SNUFFER));
		return true;
	}

	/** The list, as the board would open it: for a test, which has nobody to ask. */
	public static void list(final Minecraft mc) {
		if (state(mc).phase() == DuelService.SELECT) {
			mc.gui.setScreen(new DuelSelectScreen(null));
		}
	}

	/** Over the world: the village's name as the hunter comes to it, the fight's name as the drum sends them out, and how it went after. */
	public static void draw(final GuiGraphicsExtractor g, final DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (!DuelMusic.active() || mc.player == null || mc.level == null) {
			return;
		}
		DuelService.State state = state(mc);
		if (state.phase() == DuelService.ARRIVE) {
			// the place wakes in the dark
			g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xFF000000);
			return;
		}
		if (mc.gui.screen() != null) {
			return;
		}
		if (state.phase() == DuelService.DEPART) {
			DuelCards.depart(g, mc, state, mc.level.getGameTime() - state.start() + delta.getGameTimeDeltaPartialTick(false));
			return;
		}
		if (state.phase() == DuelService.SELECT && arrived >= 0) {
			DuelCards.village(g, mc, arrived + delta.getGameTimeDeltaPartialTick(false), ARRIVED_TICKS);
			return;
		}
		if (state.phase() == DuelService.END && state.outcome() == DuelService.WON && mc.level.getGameTime() - state.start() > 100L) {
			Component hint = Component.translatable("duel.mistinn.skip.enter");
			g.text(mc.font, hint, g.guiWidth() - mc.font.width(hint) - 8, g.guiHeight() - 14, 0x66FFFFFF, false);
		}
		if (state.phase() != DuelService.RESULT) {
			return;
		}
		if (Duel.byIndex(state.duel()) == Duel.WHITE_DRAGON && state.outcome() != DuelService.WON) {
			// its last picture went dark, and nothing is to be seen after it
			g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xFF000000);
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
		if (t > DuelService.AGAIN_FROM) {
			Component again = Component.translatable("duel.mistinn.again");
			g.text(mc.font, again, (w - mc.font.width(again)) / 2, mid + 36, a << 24 | PAPER, true);
		}
		// the picture goes dark as the hunter is taken back
		float dark = 1.0F - Mth.clamp((DuelService.RESULT_TICKS - t) / 10.0F, 0.0F, 1.0F);
		if (dark > 0.0F) {
			g.fill(0, 0, w, g.guiHeight(), Math.round(dark * 255.0F) << 24);
		}
	}
}
