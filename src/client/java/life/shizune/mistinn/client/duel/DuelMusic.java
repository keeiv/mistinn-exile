package life.shizune.mistinn.client.duel;

import java.util.EnumMap;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.dragon.DragonMusic;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelGround;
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
 * 對戰的音樂: in the duel ground the music is the duel's alone. Each fight has a short lead-in, cut to end on the
 * tick its opening hands the fight over, and a loop that takes up from it; the village has its evening tune, and the
 * board's list a quieter one of its own. The drum that sends a hunter out is heard with no music under it. An opening skipped drops the lead-in where it is and the loop starts at once.
 */
public final class DuelMusic {
	private static final Map<Duel, Music> LOOPS = new EnumMap<>(Duel.class);
	private static final Music LIST = loop("music.duel.list");
	/**
	 * How long the list's tune is kept after its screens close. A fight picked closes them a moment before the drum
	 * begins: the village's tune must not be started in that moment, to be stopped while it is still loading.
	 */
	private static final int LINGER = 20;
	private static final Music VILLAGE = loop("music.duel.village");
	private static @Nullable SoundInstance leadIn;
	private static int lastPhase = -1;
	/** Ticks since a list of fights or what is carried was last up. */
	private static int sinceList = LINGER;

	private DuelMusic() {
	}

	private static Music loop(final String name) {
		return new Music(Holder.direct(SoundEvent.createVariableRangeEvent(Mistinn.id(name))), 0, 0, true);
	}

	/** Whether the duel ground has the music now. */
	public static boolean active() {
		Minecraft mc = Minecraft.getInstance();
		return mc.level != null && mc.player != null && mc.level.dimension().equals(DuelGround.KEY);
	}

	/** Whether a fight's lead-in has been set playing and not stopped since. */
	public static boolean leading() {
		return leadIn != null;
	}

	/** The music the duel ground wants now; null for none (the lead-in is playing, or the breath after a fight). */
	public static @Nullable Music current() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return null;
		}
		DuelService.State state = mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING);
		Duel duel = Duel.byIndex(state.duel());
		return switch (state.phase()) {
			// the village's own tune while the hunter walks it; the board's quiet one while its list is up
			case DuelService.SELECT, DuelService.ARRIVE -> sinceList < LINGER ? LIST : VILLAGE;
			case DuelService.FIGHT -> duel == null ? null : duel == Duel.WHITE_DRAGON ? DragonMusic.current() : LOOPS.computeIfAbsent(duel, each -> loop("music.duel." + each.music()));
			default -> null;
		};
	}

	/** Which tune the duel ground wants now, by name: the village's, the list's, a fight's, or none. */
	public static @Nullable String wanted() {
		Music now = current();
		return now == null ? null : now == VILLAGE ? "village" : now == LIST ? "list" : "fight";
	}

	/** Follows the phase: the lead-in starts with the opening and stops if it is skipped; a change to a phase without a tune stops the last one. */
	public static void tick(final Minecraft mc) {
		if (!active() || mc.player == null) {
			if (lastPhase != -1) {
				stopLeadIn(mc);
				lastPhase = -1;
			}
			return;
		}
		sinceList = mc.gui.screen() instanceof DuelSelectScreen || mc.gui.screen() instanceof DuelLoadoutScreen ? 0 : Math.min(LINGER, sinceList + 1);
		DuelService.State state = mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING);
		if (state.phase() == lastPhase) {
			return;
		}
		Duel duel = Duel.byIndex(state.duel());
		if (state.phase() == DuelService.INTRO && duel != null) {
			// the first downbeat on frame zero, after the dragon is in place
			if (duel == Duel.WHITE_DRAGON && mc.level != null && mc.level.getGameTime() < state.start()) {
				return;
			}
			mc.getMusicManager().stopPlaying();
			leadIn = new SimpleSoundInstance(Mistinn.id(duel == Duel.WHITE_DRAGON ? DragonMusic.leadIn(state) : "music.duel." + duel.music() + ".intro"), SoundSource.MUSIC, 1.0F, 1.0F,
				SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true);
			mc.getSoundManager().play(leadIn);
		} else if (state.phase() == DuelService.FIGHT) {
			// played through, the lead-in's last note rings on over the loop's first bar; skipped, it is cut
			if (lastPhase == DuelService.INTRO && DuelCutscene.skipped()) {
				stopLeadIn(mc);
			}
		} else {
			stopLeadIn(mc);
			// a phase with a tune of its own (the list) lets the game change over to it; stopping here could catch
			// that tune in the tick it starts, while it is still loading, and a stop then is lost: it would play on,
			// no longer the game's to stop, under every fight after
			if (current() == null) {
				mc.getMusicManager().stopPlaying();
			}
		}
		lastPhase = state.phase();
	}

	private static void stopLeadIn(final Minecraft mc) {
		if (leadIn != null) {
			mc.getSoundManager().stop(leadIn);
			leadIn = null;
		}
	}
}
