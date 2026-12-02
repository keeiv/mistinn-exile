package life.shizune.mistinn.story;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;

/**
 * The places of chapters 6 and 7, each built when the story first needs it: the shaft beside the salt works with the
 * dark gate at its foot (overworld), the salt vein and its heart (Nether), the stronghold the chains point to
 * (overworld), and the anchor beside the End's landing.
 */
public record StoryDepths(BlockPos shaft, Optional<BlockPos> vein, Optional<BlockPos> stronghold, Optional<BlockPos> anchor) {
	public static final Codec<StoryDepths> CODEC = RecordCodecBuilder.create(i -> i.group(
		BlockPos.CODEC.fieldOf("shaft").forGetter(StoryDepths::shaft),
		BlockPos.CODEC.optionalFieldOf("vein").forGetter(StoryDepths::vein),
		BlockPos.CODEC.optionalFieldOf("stronghold").forGetter(StoryDepths::stronghold),
		BlockPos.CODEC.optionalFieldOf("anchor").forGetter(StoryDepths::anchor)
	).apply(i, StoryDepths::new));

	public StoryDepths withVein(final BlockPos at) {
		return new StoryDepths(this.shaft, Optional.of(at), this.stronghold, this.anchor);
	}

	public StoryDepths withStronghold(final BlockPos at) {
		return new StoryDepths(this.shaft, this.vein, Optional.of(at), this.anchor);
	}

	public StoryDepths withAnchor(final BlockPos at) {
		return new StoryDepths(this.shaft, this.vein, this.stronghold, Optional.of(at));
	}
}
