package life.shizune.mistinn.client.training;

import java.io.IOException;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.text.Reading;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.training.TrainingGround;
import life.shizune.mistinn.training.TrainingLesson;
import life.shizune.mistinn.training.TrainingService;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FileUtil;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.jspecify.annotations.Nullable;

/** Creates the training save and shows the instructor's objectives and final dispatch. */
public final class TrainingClient {
	private static final int GOLD = 0xFFE0AF63;
	private static final int PAPER = 0xFFECE3D2;
	private static final int ASH = 0xFFB8B0A0;
	private static @Nullable TrainingLesson last;
	/** The least a line from the radio stays, however short it is. */
	private static final int LINE_TICKS = 120;
	private static int radioTicks;
	/** Whose line the radio is saying: it is heard out even when the hunter is already on the next lesson. */
	private static @Nullable TrainingLesson speaking;
	/** The least an announcement stays. */
	private static final int BROADCAST_TICKS = 160;
	/** Helm's announcement on screen: which line, how long it is up and has left, and the last one heard in this save. */
	private static int broadcastLine;
	private static int broadcastFor;
	private static int broadcastTicks;
	private static int lastBroadcast = -1;

	private TrainingClient() {
	}

	public static void createWorld(final Minecraft mc, final Hardship hardship) {
		String title = Component.translatable("mode.mistinn.training").getString();
		try {
			String folder = FileUtil.findAvailableName(mc.getLevelSource().getBaseDir(), title, "");
			DataPackConfig packs = new DataPackConfig(List.of("vanilla", TrainingGround.PACK_ID), List.of());
			WorldDataConfiguration config = new WorldDataConfiguration(packs, WorldDataConfiguration.DEFAULT.enabledFeatures());
			Difficulty difficulty = switch (hardship) {
				case EASY -> Difficulty.EASY;
				case NORMAL -> Difficulty.NORMAL;
				case RUST_ANCHOR -> Difficulty.HARD;
				case HUNTER -> Difficulty.NORMAL;
			};
			LevelSettings settings = new LevelSettings(title, GameType.SURVIVAL,
				new LevelSettings.DifficultySettings(difficulty, false, false), false, config);
			WorldMode.choose(null);
			// read by the new world's server when it first starts
			Hardship.choose(hardship);
			mc.createWorldOpenFlows().createFreshLevel(folder, settings, WorldOptions.defaultWithRandomSeed(),
				WorldPresets::createNormalWorldDimensions, mc.gui.screen());
		} catch (IOException error) {
			Mistinn.LOGGER.warn("Could not create the hunter training save", error);
			SystemToast.onWorldAccessFailure(mc, title);
		}
	}

	static @Nullable TrainingLesson current(final Minecraft mc) {
		return mc.player == null || !mc.player.level().dimension().equals(TrainingGround.KEY)
			? null : mc.player.getAttached(TrainingService.LESSON);
	}

	/** Helm speaks over the station's speakers: a chime, then the line typed out at the top of the screen. */
	public static void broadcast(final int line) {
		broadcastLine = line;
		broadcastFor = Math.max(BROADCAST_TICKS, stay(words(line)));
		broadcastTicks = broadcastFor;
		lastBroadcast = line;
		Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
			net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), 0.75F, 0.6F));
	}

	/** The drop has begun: the choice closes and the station goes dark over the three bells. */
	public static void drop(final int release) {
		Minecraft.getInstance().gui.setScreen(null);
		DropCinematic.station(release);
	}

	/** Whether the drop is on screen. */
	public static boolean dropping() {
		return DropCinematic.active();
	}

	/** The last announcement heard at this station, or -1. */
	public static int lastBroadcast() {
		return lastBroadcast;
	}

	public static void tick(final Minecraft mc) {
		TrainingLesson current = current(mc);
		DropCinematic.tick(mc);
		StationAmbience.tick(mc, current, dropping());
		if (current == null) {
			lastBroadcast = -1;
			broadcastTicks = 0;
		} else if (broadcastTicks > 0 && radioTicks <= 0 && mc.gui.screen() == null) {
			broadcastTicks--;
		}
		if (radioTicks > 0 && mc.gui.screen() == null) {
			radioTicks--;
		}
		if (current != last) {
			last = current;
			if (current == null) {
				speaking = null;
				radioTicks = 0;
			} else if (current.radio) {
				speaking = current;
				radioTicks = Math.max(LINE_TICKS, stay(radioLine(current).getString()));
			}
		}
		if (mc.gui.screen() instanceof TrainingCompleteScreen && current != TrainingLesson.DEPLOY) {
			mc.gui.setScreen(null);
		}
		if (current == TrainingLesson.DEPLOY && mc.player != null && mc.player.isPassenger() && mc.gui.screen() == null && !dropping()) {
			mc.gui.setScreen(new TrainingCompleteScreen(mode ->
				ClientPlayNetworking.send(new TrainingService.DeployPayload(mode == WorldMode.STORY))));
		}
	}

	public static void draw(final GuiGraphicsExtractor g, final DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (dropping()) {
			// the drop is drawn by its own screen; between its screens (a world loading) it is drawn here
			if (!(mc.gui.screen() instanceof DropScreen)) {
				DropCinematic.draw(g, delta.getGameTimeDeltaPartialTick(false));
			}
			return;
		}
		TrainingLesson lesson = current(mc);
		if (lesson == null || mc.player == null || mc.gui.screen() != null || mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		int distance = (int) Math.round(Math.hypot(mc.player.getX() - lesson.target.getX() - 0.5,
			mc.player.getZ() - lesson.target.getZ() - 0.5));
		Component heading = Component.translatable("mode.mistinn.training");
		Component name = Component.translatable(lesson.key());
		Component station = distance == 0 ? name : Component.translatable("training.mistinn.station", name, distance);
		Component hint = Component.translatable(lesson.key() + ".hint",
			key("key.mistinn.roll"), key("key.sprint"), key("key.inventory"), key("key.use"), key("key.mistinn.skytow"), key("key.sneak"), key("key.mistinn.journal"));
		int width = Math.min(220, g.guiWidth() / 2 - 12);
		List<net.minecraft.util.FormattedCharSequence> rows = mc.font.split(hint, width - 14);
		g.fill(6, 6, 6 + width, 35 + rows.size() * 10, 0xAA080A0E);
		g.fill(6, 6, 8, 35 + rows.size() * 10, GOLD);
		g.text(mc.font, heading, 13, 11, GOLD, true);
		g.text(mc.font, station, 13, 22, PAPER, true);
		int y = 33;
		for (net.minecraft.util.FormattedCharSequence row : rows) {
			g.text(mc.font, row, 13, y, ASH, true);
			y += 10;
		}
		int textBottom = y + 2;
		if (radioTicks > 0 || broadcastTicks > 0) {
			textBottom = caption(g, mc, width, textBottom);
		}
		TrainingGuide.drawDirection(g, mc, lesson, textBottom);
	}

	private static Component key(final String id) {
		return Component.keybind(id).withColor(GOLD);
	}

	/** Use one subtitle at a time. On small screens it fits under the instructions, away from the reticle. */
	private static int caption(final GuiGraphicsExtractor g, final Minecraft mc, final int panelWidth, final int panelBottom) {
		Component said = said();
		boolean radio = said != null;
		Component line = said != null ? said : announcement();
		Component source = Component.translatable(radio ? "training.mistinn.instructor" : "training.mistinn.broadcast");
		boolean compact = g.guiWidth() < 2 * (panelWidth + 16) + 300 || g.guiHeight() < 280;
		int width = compact ? panelWidth : radio ? 350 : 300;
		List<net.minecraft.util.FormattedCharSequence> rows = mc.font.split(line, width - 14);
		int height = 19 + Math.max(1, rows.size()) * 11;
		int left = compact ? 6 : (g.guiWidth() - width) / 2;
		int top = compact ? panelBottom + 3 : radio ? g.guiHeight() - 80 - height : 8;
		g.fill(left, top, left + width, top + height, 0xD00A0C10);
		g.fill(left, top, left + 2, top + height, radio ? GOLD : 0xFF72C5C2);
		g.text(mc.font, source, left + 7, top + 5, GOLD, true);
		int y = top + 17;
		for (net.minecraft.util.FormattedCharSequence row : rows) {
			g.text(mc.font, row, left + 7, y, PAPER, true);
			y += 11;
		}
		return compact ? top + height : panelBottom;
	}

	/** What the radio is saying, or null while it is silent. */
	public static @Nullable Component said() {
		return radioTicks > 0 && speaking != null ? radioLine(speaking) : null;
	}

	private static Component radioLine(final TrainingLesson lesson) {
		return Component.translatable(lesson.key() + ".radio");
	}

	private static String words(final int line) {
		return net.minecraft.locale.Language.getInstance().getOrDefault(life.shizune.mistinn.station.StationBroadcast.key(line));
	}

	/** Ticks a line needs to be read: a moment to see it, and then as long as its words take. */
	private static int stay(final String words) {
		return 40 + Reading.ticks(words, 9.0F);
	}

	private static Component announcement() {
		String text = words(broadcastLine);
		int shown = Math.min(text.length(), (int) ((broadcastFor - broadcastTicks) * 1.5F));
		return Component.literal(text.substring(0, shown));
	}
}
