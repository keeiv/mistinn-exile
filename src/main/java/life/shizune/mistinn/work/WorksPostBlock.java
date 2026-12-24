package life.shizune.mistinn.work;

import life.shizune.mistinn.forge.FacingBlock;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** 工樁: a stout post with a plan nailed to it, set down where something is to be built ({@link Work}); the building goes up behind it. */
public class WorksPostBlock extends FacingBlock implements EntityBlock {
	private static final int STEAM = 20;

	public WorksPostBlock(final Properties properties) {
		super(properties);
	}

	/** Steam off the water of a hot spring. */
	@Override
	public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource random) {
		if (level.getBlockEntity(pos) instanceof WorksPostBlockEntity post && post.standing() > 0 && post.site() != null && post.site().work() == Work.SPRING) {
			Direction back = state.getValue(FACING).getOpposite();
			for (int i = 0; i < STEAM; i++) {
				Vec3 at = Vec3.atBottomCenterOf(pos).add(back.getUnitVec3().scale(3.0 + 3.0 * random.nextDouble())).add(back.getClockWise().getUnitVec3().scale(4.0 * random.nextDouble() - 2.0));
				level.addParticle(i % 5 == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.WHITE_SMOKE, at.x, at.y + 0.9, at.z, 0.0, 0.01 + 0.02 * random.nextDouble(), 0.0);
			}
		}
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new WorksPostBlockEntity(pos, state);
	}

	@Override
	public void setPlacedBy(final Level level, final BlockPos pos, final BlockState state, final @Nullable LivingEntity by, final ItemStack stack) {
		super.setPlacedBy(level, pos, state, by, stack);
		if (level instanceof ServerLevel world && by instanceof ServerPlayer hunter && level.getBlockEntity(pos) instanceof WorksPostBlockEntity post) {
			// one that was taken up brings its building with it
			WorkService.raise(world, hunter, post);
		}
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (player instanceof ServerPlayer hunter) {
			ServerPlayNetworking.send(hunter, new WorkService.OpenPayload(pos));
		}
		return InteractionResult.SUCCESS;
	}
}
