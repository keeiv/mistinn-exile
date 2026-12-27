package life.shizune.mistinn.block;

import java.util.List;
import java.util.Map;
import life.shizune.mistinn.forge.FacingBlock;
import life.shizune.mistinn.gear.Hung;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 武器架: three weapons stand in it, each put in and taken out of the place looked at, and one changed for another in one go. */
public class WeaponRackBlock extends FacingBlock implements EntityBlock {
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.box(0.0, 0.0, 5.0, 16.0, 16.0, 15.0));

	public WeaponRackBlock(final Properties properties) {
		super(properties);
	}

	/** What stands in it: whatever a hunter would carry on their back or at their belt, but for a shield. */
	public static boolean takes(final ItemStack stack) {
		return !Hung.places(stack).isEmpty() && !(stack.getItem() instanceof ShieldItem);
	}

	/** The place looked at, from the left of whoever stands before it. */
	static int place(final BlockHitResult hit, final Direction facing) {
		Vec3 from = hit.getLocation().subtract(Vec3.atCenterOf(hit.getBlockPos()));
		double across = from.dot(facing.getCounterClockWise().getUnitVec3());
		return Math.clamp((int) Math.floor((across + 0.5) * WeaponRackBlockEntity.PLACES), 0, WeaponRackBlockEntity.PLACES - 1);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new WeaponRackBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useItemOn(final ItemStack held, final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand,
		final BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof WeaponRackBlockEntity rack)) {
			return InteractionResult.PASS;
		}
		int place = place(hit, state.getValue(FACING));
		ItemStack there = rack.getItem(place);
		if (!held.isEmpty() && !takes(held) || held.isEmpty() && there.isEmpty()) {
			// something else in the hand is used as it always is
			return held.isEmpty() ? InteractionResult.PASS : InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (held.isEmpty()) {
			player.setItemInHand(hand, rack.removeItemNoUpdate(place));
		} else if (there.isEmpty()) {
			rack.setItem(place, held.consumeAndReturn(1, player));
		} else if (held.getCount() == 1) {
			ItemStack taken = rack.removeItemNoUpdate(place);
			rack.setItem(place, held.copy());
			player.setItemInHand(hand, taken);
		} else {
			return InteractionResult.FAIL;
		}
		rack.setChanged();
		level.playSound(null, pos, held.isEmpty() ? SoundEvents.SHELF_TAKE_ITEM : there.isEmpty() ? SoundEvents.SHELF_PLACE_ITEM : SoundEvents.SHELF_SINGLE_SWAP,
			SoundSource.BLOCKS, 0.9F, 0.85F);
		return InteractionResult.SUCCESS_SERVER;
	}

	@Override
	protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level, final BlockPos pos, final boolean movedByPiston) {
		Containers.updateNeighboursAfterDestroy(state, level, pos);
	}

	@Override
	protected boolean hasAnalogOutputSignal(final BlockState state) {
		return true;
	}

	/** Which places are filled, as a shelf tells it. */
	@Override
	protected int getAnalogOutputSignal(final BlockState state, final Level level, final BlockPos pos, final Direction direction) {
		int filled = 0;
		if (level.getBlockEntity(pos) instanceof WeaponRackBlockEntity rack) {
			List<ItemStack> weapons = rack.getItems();
			for (int i = 0; i < weapons.size(); i++) {
				filled |= weapons.get(i).isEmpty() ? 0 : 1 << i;
			}
		}
		return filled;
	}
}
