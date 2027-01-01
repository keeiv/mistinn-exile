package life.shizune.mistinn.client.music;

import life.shizune.mistinn.hunt.ThornPursuit;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.thorn.ThornScore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import org.jspecify.annotations.Nullable;

/** Follows the party even when the beast passes behind a ridge or beyond tracking distance. */
public final class ThornMusic {
	public static final Music FIGHT = score(MistinnSounds.MUSIC_THORNCROWN);
	public static final Music NEAR = score(MistinnSounds.MUSIC_THORNCROWN_NEAR);
	public static final Music FURY = score(MistinnSounds.MUSIC_THORNCROWN_FURY);
	public static final Music REQUIEM = score(MistinnSounds.MUSIC_THORNCROWN_REQUIEM);

	private ThornMusic() {
	}

	private static Music score(final SoundEvent sound) {
		return new Music(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), 0, 0, true);
	}

	public static @Nullable Music current() {
		LocalPlayer hunter = Minecraft.getInstance().player;
		ThornScore now = hunter == null || !hunter.isAlive() ? null : ThornScore.of(hunter.getAttachedOrElse(ThornPursuit.PURSUIT, -1));
		return switch (now) {
			case null -> null;
			case NEAR -> NEAR;
			case FIGHT -> FIGHT;
			case FURY -> FURY;
			case REQUIEM -> REQUIEM;
		};
	}
}
