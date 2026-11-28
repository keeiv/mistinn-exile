package life.shizune.mistinn.client.music;

import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.Music;
import org.jspecify.annotations.Nullable;

/**
 * The menus' one voice at a time. The shore's bell, rung as the title (or the title's world map) opens, is played as the
 * music is: it waits for the menu's music to come to a rest and rings between pieces, never over them; and while the
 * epic's opening beats its heart in the dark, no music plays at all.
 */
public final class MenuMusic {
	/** The bell, once, then a few seconds' quiet before the menu's music goes on. */
	public static final Music BELL = new Music(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(MistinnSounds.MUSIC_SHORE), 100, 100, false);
	/** Whether the bell waits to be rung. */
	private static boolean asked;
	/** Whether the bell has begun to ring and not yet died away. */
	private static boolean ringing;

	private MenuMusic() {
	}

	/** The title (or its world map) has opened: the bell rings when the music next comes to a rest. */
	public static void ring() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null && !ringing && !mc.getMusicManager().isPlayingMusic(BELL)) {
			asked = true;
		}
	}

	/** What the menus want now: the bell while it waits or rings; otherwise nothing of theirs (the game's menu music). */
	public static @Nullable Music current() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null) {
			asked = false;
			ringing = false;
			return null;
		}
		boolean playing = mc.getMusicManager().isPlayingMusic(BELL);
		if (asked && playing) {
			asked = false;
			ringing = true;
		} else if (ringing && !playing) {
			ringing = false;
		}
		return asked || ringing ? BELL : null;
	}
}
