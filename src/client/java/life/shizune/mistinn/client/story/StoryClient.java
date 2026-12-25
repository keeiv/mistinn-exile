package life.shizune.mistinn.client.story;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import life.shizune.mistinn.client.text.Reading;
import life.shizune.mistinn.story.StoryProgress;
import life.shizune.mistinn.story.StoryScript;
import life.shizune.mistinn.story.StoryService;
import life.shizune.mistinn.story.StoryStep;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import org.jspecify.annotations.Nullable;

/**
 * The story on the client: the lines being spoken (radio subtitles, or an in-world scene), the
 * cards waiting to be shown, and the flash when the objective changes.
 */
public final class StoryClient {
	/** Characters typed per second in subtitles and cards. */
	public static final float TYPE_SPEED = 26.0F;
	/** How long a new objective stays highlighted, in ticks. */
	public static final int FLASH_TICKS = 100;

	/** A sequence being played: its lines, and the entity a scene holds the view on (-1 for none). */
	public record Playing(List<StoryScript.Line> lines, int focus, String cardAfter) {
	}

	private static @Nullable Playing playing;
	private static int line;
	private static int lineTicks;
	private static final Deque<String> CARDS = new ArrayDeque<>();
	/** What has been sent and not yet begun, in the order it came. */
	private static final Deque<StoryService.LinesPayload> WAITING = new ArrayDeque<>();
	private static @Nullable StoryStep lastStep;
	private static int flash;

	private StoryClient() {
	}

	/** Whether no story card or line is on screen or waiting: the story has nothing more to show for now. */
	public static boolean idle() {
		net.minecraft.client.gui.screens.Screen on = net.minecraft.client.Minecraft.getInstance().gui.screen();
		return CARDS.isEmpty() && WAITING.isEmpty() && playing == null && !(on instanceof StoryCardScreen) && !(on instanceof SapphireStarScreen);
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(StoryService.CardPayload.TYPE, (payload, context) -> CARDS.add(payload.card()));
		ClientPlayNetworking.registerGlobalReceiver(StoryService.LinesPayload.TYPE, (payload, context) -> hear(payload));
	}

	/** Lines from the server: words over the radio wait for what is being said; a scene does not wait, and what it breaks off still has its card. */
	private static void hear(final StoryService.LinesPayload payload) {
		if (payload.focus() < 0 && (playing != null || !WAITING.isEmpty())) {
			WAITING.add(payload);
			return;
		}
		if (playing != null && !playing.cardAfter().isEmpty()) {
			CARDS.add(playing.cardAfter());
		}
		start(payload);
	}

	private static void start(final StoryService.LinesPayload payload) {
		// the Snuffer's last words may go on, when the ledger has gone wrong
		List<StoryScript.Line> lines = life.shizune.mistinn.client.ledger.SnufferScare.lines(payload.sequence(), payload.focus());
		playing = new Playing(lines, payload.focus(), life.shizune.mistinn.client.ledger.SnufferScare.cardAfter(payload.sequence(), payload.cardAfter()));
		line = 0;
		lineTicks = 0;
		if (payload.focus() >= 0) {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(new SceneScreen(payload.focus()));
		}
	}

	public static @Nullable StoryProgress progress() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player == null ? null : mc.player.getAttached(StoryService.PROGRESS);
	}

	public static @Nullable Playing playing() {
		return playing;
	}

	public static boolean inScene() {
		return playing != null && playing.focus() >= 0;
	}

	/** The line on screen now, or null. */
	public static StoryScript.@Nullable Line line() {
		return playing == null || line >= playing.lines().size() ? null : playing.lines().get(line);
	}

	/** Seconds the current line has been showing. */
	public static float lineSeconds(final float partial) {
		return (lineTicks + partial) / 20.0F;
	}

	/** Ticks the new-objective highlight has left. */
	public static int flash() {
		return flash;
	}

	/** How long a line stays: typed out, then held long enough to read. */
	private static int lineLength(final StoryScript.Line current) {
		String text = life.shizune.mistinn.client.ledger.Haunting.text(current.key()).getString();
		return life.shizune.mistinn.client.ledger.SnufferScare.length(current.key(), Reading.ticks(text, TYPE_SPEED) + Math.round((1.6F + Reading.weight(text) * 0.045F) * 20.0F));
	}

	/** Whether the line on screen is all typed out. */
	private static boolean typed() {
		StoryScript.Line current = line();
		return current != null && lineTicks >= Reading.ticks(life.shizune.mistinn.client.ledger.Haunting.text(current.key()).getString(), TYPE_SPEED);
	}

	/** Which line of the playing sequence is on screen. */
	public static int lineIndex() {
		return line;
	}

	/** Test hook: plays a sequence as if the server had sent it. */
	public static void play(final String sequence, final int focus, final String cardAfter) {
		start(new StoryService.LinesPayload(sequence, focus, cardAfter));
	}

	/** Skips the rest of the line being typed, or on to the next line. */
	public static void advanceLine() {
		StoryScript.Line current = line();
		if (current == null) {
			return;
		}
		int typed = Reading.ticks(life.shizune.mistinn.client.ledger.Haunting.text(current.key()).getString(), TYPE_SPEED);
		if (lineTicks < typed) {
			lineTicks = typed;
		} else {
			line++;
			lineTicks = 0;
		}
	}

	/** Ends the scene that has this creature in it at once (skipped with Esc), and no other that has begun since. */
	public static void skip(final int focus) {
		if (playing != null && playing.focus() == focus) {
			line = playing.lines().size();
		}
	}

	/** Test hook: ends whatever is playing, and whatever waits behind it, leaving only their cards. */
	public static void skip() {
		if (playing != null) {
			skip(playing.focus());
		}
		WAITING.stream().map(StoryService.LinesPayload::cardAfter).filter(card -> !card.isEmpty()).forEach(CARDS::add);
		WAITING.clear();
	}

	public static void tick(final Minecraft mc) {
		if (mc.player == null) {
			playing = null;
			WAITING.clear();
			CARDS.clear();
			life.shizune.mistinn.client.ledger.SnufferScare.forget();
			lastStep = null;
			return;
		}
		StoryProgress progress = progress();
		StoryStep step = progress == null ? null : progress.step();
		if (step != null && lastStep != null && step != lastStep) {
			flash = FLASH_TICKS;
			mc.player.playSound(SoundEvents.UI_TOAST_IN, 0.8F, 1.0F);
		}
		lastStep = step;
		if (flash > 0) {
			flash--;
		}
		StoryScript.Line shown = line();
		boolean looking = life.shizune.mistinn.client.ledger.SnufferScare.phase() != life.shizune.mistinn.client.ledger.SnufferScare.Phase.NONE;
		if (life.shizune.mistinn.client.ledger.SnufferScare.tick(playing != null && line >= StoryScript.sequence(StoryScript.SNUFFER_END).size(),
			shown != null && (life.shizune.mistinn.client.ledger.SnufferScare.COUNT.equals(shown.key()) || life.shizune.mistinn.client.ledger.SnufferScare.KEPT.equals(shown.key())),
			typed())
			&& playing != null) {
			// it has looked back: the scene ends, and the lamp room is shown
			line = playing.lines().size();
			CARDS.add(life.shizune.mistinn.client.ledger.SnufferScare.CARD);
			if (mc.gui.screen() instanceof SceneScreen) {
				mc.gui.setScreen(null);
			}
			playing = null;
		}
		// only once what goes with that line has played: at the gentler levels there is nothing, and the line is read as any other
		if (looking && playing != null && shown != null && life.shizune.mistinn.client.ledger.SnufferScare.KEPT.equals(shown.key())
			&& life.shizune.mistinn.client.ledger.SnufferScare.phase() == life.shizune.mistinn.client.ledger.SnufferScare.Phase.NONE) {
			line++;
			lineTicks = 0;
		}
		if (playing != null) {
			StoryScript.Line current = line();
			// words over the radio wait while something covers them
			boolean covered = playing.focus() < 0 && (mc.isPaused() || mc.gui.screen() != null);
			if (current != null && !covered && ++lineTicks > lineLength(current)) {
				line++;
				lineTicks = 0;
			}
			if (line() == null) {
				if (!playing.cardAfter().isEmpty()) {
					// before any that came in while it was being said
					CARDS.addFirst(playing.cardAfter());
				}
				boolean scene = playing.focus() >= 0;
				playing = null;
				if (scene && mc.gui.screen() instanceof SceneScreen) {
					mc.gui.setScreen(null);
				}
			}
		}
		if (playing == null && CARDS.isEmpty() && !WAITING.isEmpty() && mc.gui.screen() == null) {
			start(WAITING.poll());
		}
		if (!CARDS.isEmpty() && playing == null && mc.gui.screen() == null) {
			StoryScript.Card card = StoryScript.card(CARDS.poll());
			if (card != null) {
				mc.gui.setScreen(new StoryCardScreen(card));
			}
		}
	}
}
