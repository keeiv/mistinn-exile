package life.shizune.mistinn.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.OreFeature;

/**
 * Silver ore, laid down the way gold is, in stone and in deepslate. Written in the data exactly as a
 * vanilla ore is, under its own type: only frostsilver worlds held it once, no land does now, and the data
 * still names it.
 */
public final class SilverOre implements Feature {
	public static final MapCodec<SilverOre> CODEC = OreFeature.CODEC.xmap(SilverOre::new, silver -> silver.ore);

	private final OreFeature ore;

	private SilverOre(final OreFeature ore) {
		this.ore = ore;
	}

	@Override
	public MapCodec<SilverOre> codec() {
		return CODEC;
	}

	@Override
	public boolean place(final WorldGenLevel level, final ChunkGenerator generator, final RandomSource random, final BlockPos origin) {
		return this.ore.place(level, generator, random, origin);
	}
}
