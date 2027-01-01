package life.shizune.mistinn.work;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.MistinnComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * What a builder's stake keeps: the work chosen there, how far it is paid for, and how much of it stands. Taken up, the
 * stake takes its building down and carries what was paid with it, and puts it up again wherever it is next set down.
 */
public final class WorksPostBlockEntity extends BlockEntity {
	/** How far down a footing is laid where the ground falls away. */
	private static final int FOOTING = 4;
	/** What the footing is laid in: tiles, which no ground is made of, so nothing else is taken up with it. */
	private static final BlockState FOOT = Blocks.DEEPSLATE_TILES.defaultBlockState();
	/** No block of any work is farther from its stake than this. */
	private static final int SPAN = 40;

	private @Nullable WorkSite site;
	private int standing;
	private final List<BlockPos> footings = new ArrayList<>();

	public WorksPostBlockEntity(final BlockPos pos, final BlockState state) {
		super(HuntBlocks.WORKS_POST_ENTITY, pos, state);
	}

	public @Nullable WorkSite site() {
		return this.site;
	}

	/** How many stages of it are up. */
	public int standing() {
		return this.standing;
	}

	private Direction front() {
		return this.getBlockState().getValue(WorksPostBlock.FACING);
	}

	void set(final @Nullable WorkSite to) {
		this.site = to;
		this.changed();
	}

	private void changed() {
		this.setChanged();
		if (this.level != null) {
			this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** Where something stands in the way of this work, whole, that is not a part of it. */
	List<BlockPos> inTheWay(final ServerLevel world, final Work work) {
		List<BlockPos> all = new ArrayList<>();
		for (int stage = this.standing + 1; stage <= Work.STAGES; stage++) {
			work.plan(stage).each(this.getBlockPos(), this.front(), (at, state) -> {
				BlockState there = world.getBlockState(at);
				if (!world.isInWorldBounds(at) || !there.canBeReplaced() && !this.ours(work, at, there)) {
					all.add(at);
				}
			});
		}
		return all;
	}

	/** Whether what is at this place is a part of the work already up. */
	private boolean ours(final Work work, final BlockPos place, final BlockState there) {
		for (int stage = this.standing; stage > 0; stage--) {
			BlockState put = work.plan(stage).at(this.getBlockPos(), this.front(), place);
			if (put != null && there.is(put.getBlock())) {
				return true;
			}
		}
		return false;
	}

	/** The stake of the work that this block is a part of, walls or footing, or null. */
	public static @Nullable WorksPostBlockEntity of(final Level level, final BlockPos place, final BlockState there) {
		return around(level, place, SPAN).stream().filter(post -> post.site != null
			&& (post.ours(post.site.work(), place, there) || there.is(FOOT.getBlock()) && post.footings.contains(place))).findFirst().orElse(null);
	}

	/** Puts up every stage that is paid for and does not stand yet; false if there is no room for it. */
	boolean raise(final ServerLevel world) {
		if (this.site == null || this.standing >= this.site.stage()) {
			return true;
		}
		if (!this.inTheWay(world, this.site.work()).isEmpty()) {
			return false;
		}
		List<BlockPos> put = new ArrayList<>();
		while (this.standing < this.site.stage()) {
			this.standing++;
			this.site.work().plan(this.standing).each(this.getBlockPos(), this.front(), (at, state) -> {
				world.setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 2, 0.3, 0.3, 0.3, 0.0);
				put.add(at);
				if (at.getY() == this.getBlockPos().getY()) {
					this.foot(world, at);
				}
			});
		}
		for (BlockPos at : put) {
			BlockState there = world.getBlockState(at);
			world.setBlock(at, Block.updateFromNeighbourShapes(there, world, at), Block.UPDATE_ALL);
		}
		world.playSound(null, this.getBlockPos(), SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.5F, 0.7F);
		world.playSound(null, this.getBlockPos(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6F, 0.8F);
		this.changed();
		return true;
	}

	private void foot(final ServerLevel world, final BlockPos at) {
		BlockPos.MutableBlockPos under = at.mutable();
		for (int down = 0; down < FOOTING && world.getBlockState(under.move(Direction.DOWN)).canBeReplaced(); down++) {
			world.setBlock(under, FOOT, Block.UPDATE_ALL);
			this.footings.add(under.immutable());
		}
	}

	/** Takes the building down with its footing: every block of it still as it was put. */
	@Override
	public void preRemoveSideEffects(final BlockPos pos, final BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (!(this.level instanceof ServerLevel world) || this.site == null) {
			return;
		}
		Set<BlockPos> down = new LinkedHashSet<>();
		for (int stage = this.standing; stage > 0; stage--) {
			this.site.work().plan(stage).each(pos, state.getValue(WorksPostBlock.FACING), (at, was) -> {
				if (world.getBlockState(at).is(was.getBlock())) {
					down.add(at);
				}
			});
		}
		this.footings.stream().filter(at -> world.getBlockState(at).is(FOOT.getBlock())).forEach(down::add);
		down.forEach(at -> world.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS));
		this.standing = 0;
		this.footings.clear();
		// all of it gone first, so that only what others hung on it or stood on it comes loose, and drops as it should
		for (BlockPos at : down) {
			Blocks.AIR.defaultBlockState().updateNeighbourShapes(world, at, Block.UPDATE_ALL);
			world.updateNeighborsAt(at, Blocks.AIR);
		}
	}

	/** How far this work has come at any stake within this many blocks: the furthest of them, since two do no more than one. */
	public static int near(final Level level, final BlockPos from, final Work work, final int reach) {
		return around(level, from, reach).stream().filter(post -> post.site != null && post.site.work() == work).mapToInt(post -> post.standing).max().orElse(0);
	}

	/** The nearest stake within this many blocks, or null. */
	public static @Nullable WorksPostBlockEntity nearest(final Level level, final BlockPos from, final int reach) {
		return around(level, from, reach).stream().min(Comparator.comparingDouble(post -> post.getBlockPos().distSqr(from))).orElse(null);
	}

	private static List<WorksPostBlockEntity> around(final Level level, final BlockPos from, final int reach) {
		List<WorksPostBlockEntity> found = new ArrayList<>();
		for (int x = from.getX() - reach >> 4; x <= from.getX() + reach >> 4; x++) {
			for (int z = from.getZ() - reach >> 4; z <= from.getZ() + reach >> 4; z++) {
				// land on its way counts as there, and reading it waits for it: after a journey, a tick or two at a time
				LevelChunk there = level.getChunkSource().getChunkNow(x, z);
				if (there == null) {
					continue;
				}
				for (BlockEntity each : there.getBlockEntities().values()) {
					if (each instanceof WorksPostBlockEntity post && post.getBlockPos().closerThan(from, reach)) {
						found.add(post);
					}
				}
			}
		}
		return found;
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.site = input.read("site", WorkSite.CODEC).orElse(null);
		this.standing = input.getIntOr("standing", 0);
		this.footings.clear();
		this.footings.addAll(input.read("footings", BlockPos.CODEC.listOf()).orElse(List.of()));
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		if (this.site != null) {
			output.store("site", WorkSite.CODEC, this.site);
		}
		output.putInt("standing", this.standing);
		output.store("footings", BlockPos.CODEC.listOf(), List.copyOf(this.footings));
	}

	@Override
	protected void applyImplicitComponents(final DataComponentGetter components) {
		super.applyImplicitComponents(components);
		this.site = components.get(MistinnComponents.WORK_SITE);
	}

	@Override
	protected void collectImplicitComponents(final DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		components.set(MistinnComponents.WORK_SITE, this.site);
	}

	@Override
	public CompoundTag getUpdateTag(final HolderLookup.Provider registries) {
		return this.saveWithoutMetadata(registries);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
