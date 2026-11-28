package life.shizune.mistinn.test.mixin;

import com.google.common.collect.Multimap;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What plays now, by its kind, to count the music. */
@Mixin(SoundEngine.class)
public interface SoundEngineAccessor {
	@Accessor("instanceBySource")
	Multimap<SoundSource, SoundInstance> mistinn$bySource();
}
