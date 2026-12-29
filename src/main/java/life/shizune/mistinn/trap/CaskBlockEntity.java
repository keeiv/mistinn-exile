package life.shizune.mistinn.trap;

import java.util.UUID;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.Trap;
import life.shizune.mistinn.registry.GearBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** What a breaching cask keeps: how much of its fuse is left, and whose it is. */
public final class CaskBlockEntity extends BlockEntity {
	/** Ticks its fuse burns for, and how many after another one's blast it goes off itself. */
	public static final int FUSE = 60;
	public static final int CATCHES = 3;
	/** A beast that comes against it faster than this, in blocks a tick, sets it off. */
	private static final double RUNS = 0.22;

	private int left;
	private @Nullable UUID by;

	public CaskBlockEntity(final BlockPos pos, final BlockState state) {
		super(GearBlocks.CASK_ENTITY, pos, state);
	}

	void by(final ServerPlayer hunter) {
		this.by = hunter.getUUID();
		this.setChanged();
	}

	void burns(final int ticks) {
		this.left = ticks;
		this.setChanged();
	}

	int left() {
		return this.left;
	}

	/** Who put the cask here, or struck it last: what it does is theirs. */
	static @Nullable ServerPlayer whose(final ServerLevel level, final BlockPos pos) {
		return level.getBlockEntity(pos) instanceof CaskBlockEntity cask && cask.by != null ? level.getServer().getPlayerList().getPlayer(cask.by) : null;
	}

	static void tick(final Level world, final BlockPos pos, final BlockState state, final CaskBlockEntity self) {
		if (!(world instanceof ServerLevel level)) {
			return;
		}
		if (state.getValue(CaskBlock.LIT)) {
			double high = pos.getY() + 1.15 + 0.22 * Math.min(1.0, self.left / (double) FUSE);
			level.sendParticles(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5, high, pos.getZ() + 0.5, 1, 0.02, 0.02, 0.02, 0.005);
			if (self.left % 3 == 0) {
				level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, high + 0.1, pos.getZ() + 0.5, 1, 0.03, 0.05, 0.03, 0.01);
			}
			if (self.left % 12 == 0) {
				level.playSound(null, pos, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.7F, 1.8F);
			}
			if (--self.left <= 0) {
				CaskBlock.burst(level, pos, whose(level, pos));
			}
			return;
		}
		if (level.getGameTime() % 10 == 0 && burning(level, pos)) {
			CaskBlock.light(level, pos, FUSE, null);
			return;
		}
		for (GreatBeast beast : level.getEntitiesOfClass(GreatBeast.class, new AABB(pos).inflate(0.35))) {
			if (!beast.sleeping() && Trap.holding(beast) == null && beast.getDeltaMovement().horizontalDistance() > RUNS) {
				CaskBlock.burst(level, pos, whose(level, pos));
				return;
			}
		}
	}

	private static boolean burning(final ServerLevel level, final BlockPos pos) {
		for (Direction side : Direction.values()) {
			BlockPos near = pos.relative(side);
			if (level.getBlockState(near).is(BlockTags.FIRE) || level.getFluidState(near).is(FluidTags.LAVA)) {
				return true;
			}
		}
		return false;
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.left = input.getIntOr("left", FUSE);
		this.by = input.read("by", UUIDUtil.CODEC).orElse(null);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("left", this.left);
		if (this.by != null) {
			output.store("by", UUIDUtil.CODEC, this.by);
		}
	}
}
