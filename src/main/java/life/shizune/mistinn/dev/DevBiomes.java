package life.shizune.mistinn.dev;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** The developer world's biomes: one for the level ground, one for the beach, one for the sea and one for the hills. */
public final class DevBiomes extends BiomeSource {
	public static final MapCodec<DevBiomes> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		Biome.CODEC.fieldOf("level").forGetter(source -> source.level),
		Biome.CODEC.fieldOf("beach").forGetter(source -> source.beach),
		Biome.CODEC.fieldOf("sea").forGetter(source -> source.sea),
		Biome.CODEC.fieldOf("hills").forGetter(source -> source.hills)
	).apply(i, DevBiomes::new));

	/** How wide the beach is before the sea's own biome begins. */
	private static final int BEACH = 24;

	private final Holder<Biome> level;
	private final Holder<Biome> beach;
	private final Holder<Biome> sea;
	private final Holder<Biome> hills;

	public DevBiomes(final Holder<Biome> level, final Holder<Biome> beach, final Holder<Biome> sea, final Holder<Biome> hills) {
		this.level = level;
		this.beach = beach;
		this.sea = sea;
		this.hills = hills;
	}

	@Override
	protected MapCodec<DevBiomes> codec() {
		return CODEC;
	}

	@Override
	protected Stream<Holder<Biome>> collectPossibleBiomes() {
		return Stream.of(this.level, this.beach, this.sea, this.hills).distinct();
	}

	@Override
	public BiomeResolver createResolver(final Climate.Sampler sampler) {
		return (quartX, quartY, quartZ) -> {
			int z = quartZ << 2;
			if (z >= DevGround.SHORE + BEACH) {
				return this.sea;
			}
			if (z >= DevGround.SHORE) {
				return this.beach;
			}
			return z < DevGround.HILLS ? this.hills : this.level;
		};
	}
}
