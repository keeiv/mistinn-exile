package life.shizune.mistinn.sound;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

/**
 * A server level's blocks as far as they are already loaded, and open air past that. A line of sound walked across the
 * world must never make the server load or generate ground just to learn what is in the way; where nothing is loaded,
 * nothing is taken to stand.
 */
public final class LoadedBlocks implements BlockGetter {
	private final ServerLevel level;

	public LoadedBlocks(final ServerLevel level) {
		this.level = level;
	}

	private @Nullable LevelChunk chunk(final BlockPos pos) {
		return this.level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
	}

	@Override
	public @Nullable BlockEntity getBlockEntity(final BlockPos pos) {
		return null;
	}

	@Override
	public BlockState getBlockState(final BlockPos pos) {
		LevelChunk chunk = this.chunk(pos);
		return chunk == null ? Blocks.AIR.defaultBlockState() : chunk.getBlockState(pos);
	}

	@Override
	public FluidState getFluidState(final BlockPos pos) {
		LevelChunk chunk = this.chunk(pos);
		return chunk == null ? Fluids.EMPTY.defaultFluidState() : chunk.getFluidState(pos);
	}

	@Override
	public int getHeight() {
		return this.level.getHeight();
	}

	@Override
	public int getMinY() {
		return this.level.getMinY();
	}
}
