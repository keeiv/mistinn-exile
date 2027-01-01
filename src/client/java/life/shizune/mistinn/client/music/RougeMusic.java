package life.shizune.mistinn.client.music;

import java.util.Comparator;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.rouge.Rougeveil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import org.jspecify.annotations.Nullable;

/** What is played of the rougeveil, by what it is about: while it only lets itself be looked at, once it has begun on somebody, while all of it stands open, and over it. */
public final class RougeMusic {
	public static final Music NEAR = score(MistinnSounds.MUSIC_ROUGEVEIL_NEAR);
	public static final Music FIGHT = score(MistinnSounds.MUSIC_ROUGEVEIL);
	public static final Music BLOOM = score(MistinnSounds.MUSIC_ROUGEVEIL_BLOOM);
	public static final Music REQUIEM = score(MistinnSounds.MUSIC_ROUGEVEIL_REQUIEM);
	/** How far off it is still heard as it fights, and how far off as it only looks. */
	private static final double HEARD = 110.0;
	private static final double ROUND = 52.0;

	private RougeMusic() {
	}

	private static Music score(final SoundEvent sound) {
		return new Music(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), 0, 0, true);
	}

	public static @Nullable Music current() {
		LocalPlayer hunter = Minecraft.getInstance().player;
		if (hunter == null || !hunter.isAlive()) {
			return null;
		}
		Rougeveil rouge = hunter.level().getEntitiesOfClass(Rougeveil.class, hunter.getBoundingBox().inflate(HEARD), each -> !each.isRemoved()).stream()
			.min(Comparator.comparingDouble(each -> each.distanceToSqr(hunter))).orElse(null);
		if (rouge == null) {
			return null;
		}
		if (!rouge.isAlive()) {
			return REQUIEM;
		}
		if (rouge.open()) {
			return BLOOM;
		}
		if (rouge.minding()) {
			return FIGHT;
		}
		return rouge.distanceTo(hunter) < ROUND ? NEAR : null;
	}
}
