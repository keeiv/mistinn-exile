package life.shizune.mistinn.work;

import life.shizune.mistinn.forge.FacingBlock;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** 工樁: a stout post with a plan nailed to it, set down where something is to be built ({@link Work}); the building goes up behind it. */
public class WorksPostBlock extends FacingBlock implements EntityBlock {
	public WorksPostBlock(final Properties properties) {
		super(properties);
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
