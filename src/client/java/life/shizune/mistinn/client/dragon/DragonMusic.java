package life.shizune.mistinn.client.dragon;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.dragon.DragonHunt;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.duel.DuelService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.jspecify.annotations.Nullable;

/**
 * The music of the fight with the white dragon: a loop for each stretch of it, a few bars that turn the one into the next, and
 * a piece for either way it ends, as long as that end is.
 */
public final class DragonMusic {
	private static final String NAME = "music.duel.white_dragon.";
	/** Two, three and two bars at 158 beats a minute, rounded to the nearest tick. The opening leads straight into the first loop. */
	private static final Map<DragonPhase, Integer> TURNS = new EnumMap<>(Map.of(DragonPhase.LIT, 61, DragonPhase.DARK, 91, DragonPhase.LAST, 61));
	/** The loop is asked for this much before the bars are done: it takes a moment to be read. */
	private static final int EARLY = 2;
	private static final Map<DragonPhase, Music> LOOPS = new EnumMap<>(DragonPhase.class);

	private static @Nullable DragonPhase playing;
	private static int turning;
	private static @Nullable SoundInstance once;
	private static int lastPhase = -1;
	/** A fight won has nothing played to it until its end is seen from outside: the last blow is heard by itself. */
	private static boolean waits;

	private DragonMusic() {
	}

	/** What its opening is played to: the long one's or the short one's. */
	public static String leadIn(final DuelService.State state) {
		return NAME + (state.outcome() == DragonHunt.BRIEFLY ? "intro_short" : "intro");
	}

	/** The loop wanted now, or null while the bars into it are played. */
	public static @Nullable Music current() {
		return playing == null || turning > EARLY ? null
			: LOOPS.computeIfAbsent(playing, each -> new Music(Holder.direct(SoundEvent.createVariableRangeEvent(Mistinn.id(NAME + each.name().toLowerCase(Locale.ROOT)))), 0, 0, true));
	}

	static void tick(final Minecraft mc, final DuelService.@Nullable State state) {
		int phase = state == null ? -1 : state.phase();
		if (phase != lastPhase) {
			if (phase == DuelService.FIGHT) {
				playing = DragonPhase.WHITE;
				turning = 0;
			} else {
				playing = null;
				stop(mc);
			}
			if (phase == DuelService.END) {
				mc.getMusicManager().stopPlaying();
				waits = state.outcome() == DuelService.WON;
				if (!waits) {
					play(mc, "lost");
				}
			}
			lastPhase = phase;
		}
		if (waits && phase == DuelService.END && mc.level.getGameTime() - state.start() >= DragonHunt.SEEN) {
			waits = false;
			play(mc, "won");
		}
		turning = Math.max(0, turning - 1);
		WhiteDragon dragon = DragonClient.dragon();
		if (phase == DuelService.FIGHT && dragon != null && dragon.phase() != playing) {
			playing = dragon.phase();
			turning = TURNS.getOrDefault(playing, 0);
			mc.getMusicManager().stopPlaying();
			stop(mc);
			if (turning > 0) {
				play(mc, playing.name().toLowerCase(Locale.ROOT) + "_turn");
			}
		}
	}

	private static void play(final Minecraft mc, final String what) {
		once = new SimpleSoundInstance(Mistinn.id(NAME + what), SoundSource.MUSIC, 1.0F, 1.0F, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE,
			0.0, 0.0, 0.0, true);
		mc.getSoundManager().play(once);
	}

	private static void stop(final Minecraft mc) {
		if (once != null) {
			mc.getSoundManager().stop(once);
			once = null;
		}
	}
}
