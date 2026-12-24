package life.shizune.mistinn.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 盔鏡台: a workbench with a helmet stand and a vise, where night-vision goggles are lashed to a helmet's brow. */
public class GoggleBenchBlock extends FacingBlock {
	public GoggleBenchBlock(final Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (!level.isClientSide()) {
			player.openMenu(new SimpleMenuProvider((id, inventory, who) -> new GoggleBenchMenu(id, inventory, ContainerLevelAccess.create(level, pos)),
				Component.translatable("container.mistinn.goggle_bench")));
		}
		return InteractionResult.SUCCESS;
	}
}
