package life.shizune.mistinn.client.mixin;

import com.mojang.blaze3d.audio.Channel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The sound device's own name for a channel, for the acoustics to set its filters. */
@Mixin(Channel.class)
public interface ChannelAccessor {
	@Accessor("source")
	int mistinn$source();
}
