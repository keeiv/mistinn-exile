package life.shizune.mistinn.client.music;

import java.util.Comparator;
import life.shizune.mistinn.dawn.Dawnmane;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import org.jspecify.annotations.Nullable;

/** What is played of the dawnmane, by what it is about: while it only goes round somebody, once it has begun on them, while it burns, and over it. */
public final class DawnMusic {
	public static final Music NEAR = score(MistinnSounds.MUSIC_DAWNMANE_NEAR);
	public static final Music FIGHT = score(MistinnSounds.MUSIC_DAWNMANE);
	public static final Music ABLAZE = score(MistinnSounds.MUSIC_DAWNMANE_ABLAZE);
	public static final Music REQUIEM = score(MistinnSounds.MUSIC_DAWNMANE_REQUIEM);
	/** How far off it is still heard as it fights, and how far off as it only goes round. */
	private static final double HEARD = 110.0;
	private static final double ROUND = 52.0;

	private DawnMusic() {
	}

	private static Music score(final SoundEvent sound) {
		return new Music(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), 0, 0, true);
	}

	public static @Nullable Music current() {
		LocalPlayer hunter = Minecraft.getInstance().player;
		if (hunter == null || !hunter.isAlive()) {
			return null;
		}
		Dawnmane dawn = hunter.level().getEntitiesOfClass(Dawnmane.class, hunter.getBoundingBox().inflate(HEARD), each -> !each.isRemoved()).stream()
			.min(Comparator.comparingDouble(each -> each.distanceToSqr(hunter))).orElse(null);
		if (dawn == null) {
			return null;
		}
		if (!dawn.isAlive()) {
			return REQUIEM;
		}
		if (dawn.minding()) {
			return dawn.burning() ? ABLAZE : FIGHT;
		}
		return dawn.distanceTo(hunter) < ROUND ? NEAR : null;
	}
}
