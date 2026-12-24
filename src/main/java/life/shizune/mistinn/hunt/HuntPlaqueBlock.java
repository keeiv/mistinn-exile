package life.shizune.mistinn.hunt;

import java.util.Map;
import life.shizune.mistinn.forge.FacingBlock;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 狩獵銘牌 on a wall: flat against whatever it was hung on, and read with a click. */
public class HuntPlaqueBlock extends FacingBlock implements EntityBlock {
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.box(0.0, 0.0, 14.0, 16.0, 16.0, 16.0));

	public HuntPlaqueBlock(final Properties properties) {
		super(properties);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		return face.getAxis().isHorizontal() ? this.defaultBlockState().setValue(FACING, face) : super.getStateForPlacement(context);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new HuntPlaqueBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (player instanceof ServerPlayer hunter && level.getBlockEntity(pos) instanceof HuntPlaqueBlockEntity there && there.plaque() != null) {
			ServerPlayNetworking.send(hunter, new HuntPlaque.ReadPayload(there.plaque()));
		}
		return InteractionResult.SUCCESS;
	}
}
