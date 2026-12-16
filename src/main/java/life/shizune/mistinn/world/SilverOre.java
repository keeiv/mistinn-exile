package life.shizune.mistinn.world;

import com.mojang.serialization.MapCodec;
import life.shizune.mistinn.edition.Exclusives;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.OreFeature;

/**
 * Silver ore, laid down the way gold is, in stone and in deepslate; but only in a frostsilver world's land
 * ({@link Exclusives#stands}). A gilded world's stone never holds it, so its hunters come by silver in trade. Written
 * in the data exactly as a vanilla ore is, under its own type.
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
		return Exclusives.stands("silver_ore", level.getLevel(), random) && this.ore.place(level, generator, random, origin);
	}
}
