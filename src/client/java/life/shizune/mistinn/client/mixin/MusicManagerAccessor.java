package life.shizune.mistinn.client.mixin;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The music playing now, for letting it fall away (the epic's opening) and for the tests. */
@Mixin(MusicManager.class)
public interface MusicManagerAccessor {
	@Accessor("currentMusic")
	SoundInstance mistinn$current();
}
