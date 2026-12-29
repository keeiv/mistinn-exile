package life.shizune.mistinn.trap;

import life.shizune.mistinn.body.Hands;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.hunt.Trap;
import life.shizune.mistinn.path.Floored;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

/** A trap in a hunter's hands: the use key held on level ground sets it, bent over it all the while. A blow, or looking away, and it is not set. */
public final class TrapItem extends BlockItem {
	/** The tick the first stroke of the work ends on, and the ticks from one to the next. */
	public static final int FIRST = 11;
	public static final int STROKE = 9;

	private final Trap trap;

	public TrapItem(final TrapBlock block, final Properties properties) {
		super(block, properties);
		this.trap = block.trap;
	}

	public Trap trap() {
		return this.trap;
	}

	/** How many strokes of it there are. */
	public static int strokes(final Trap trap) {
		return (trap.sets() - FIRST) / STROKE + 1;
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null || Floored.bound(player) || player.isPassenger()) {
			return InteractionResult.PASS;
		}
		if (context.getLevel().getBlockState(context.getClickedPos()).getBlock() instanceof TrapBlock) {
			// the key still held over the one just set
			return InteractionResult.PASS;
		}
		BlockPos middle = middle(context.getLevel(), new BlockHitResult(context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), false));
		if (middle == null) {
			return InteractionResult.PASS;
		}
		TrapBlock.Ground ground = TrapBlock.ground(context.getLevel(), middle, this.trap);
		if (ground != TrapBlock.Ground.FIT) {
			if (player instanceof ServerPlayer hunter) {
				hunter.sendOverlayMessage(Component.translatable(ground.told()));
			}
			return InteractionResult.FAIL;
		}
		if (player instanceof ServerPlayer hunter) {
			Hands.take(hunter);
		}
		player.startUsingItem(context.getHand());
		return InteractionResult.CONSUME;
	}

	/** Where the middle of a trap set on this spot would be; null where there is no ground to set it in. */
	private static @Nullable BlockPos middle(final Level level, final BlockHitResult at) {
		if (at.getType() == HitResult.Type.MISS) {
			return null;
		}
		if (level.getBlockState(at.getBlockPos()).canBeReplaced()) {
			// grass and snow are trodden down
			return at.getBlockPos();
		}
		return at.getDirection() == Direction.UP ? at.getBlockPos().above() : null;
	}

	private static BlockHitResult looksAt(final Level level, final LivingEntity user) {
		return user instanceof Player player ? getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE) : BlockHitResult.miss(user.position(), Direction.UP, user.blockPosition());
	}

	@Override
	public void onUseTick(final Level level, final LivingEntity user, final ItemStack stack, final int remaining) {
		int held = this.getUseDuration(stack, user) - remaining;
		if (user.hurtTime > 0 || middle(level, looksAt(level, user)) == null) {
			user.stopUsingItem();
			return;
		}
		if (held >= FIRST && (held - FIRST) % STROKE == 0 && user instanceof ServerPlayer hunter) {
			SoundEvent goesIn = this.trap == Trap.STORMWIRE ? SoundEvents.COPPER_HIT : SoundEvents.ROOTED_DIRT_HIT;
			hunter.level().playSound(null, hunter.blockPosition(), goesIn, SoundSource.PLAYERS, 1.0F, 0.7F + 0.3F * held / this.trap.sets());
		}
	}

	@Override
	public ItemStack finishUsingItem(final ItemStack stack, final Level level, final LivingEntity user) {
		if (user instanceof Player player && middle(level, looksAt(level, user)) != null) {
			InteractionHand hand = player.getUsedItemHand();
			InteractionResult set = this.place(new BlockPlaceContext(player, hand, stack, looksAt(level, user)));
			if (player instanceof ServerPlayer hunter) {
				if (set.consumesAction()) {
					hunter.level().playSound(null, hunter.blockPosition(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 1.0F, 0.6F);
					NoiseService.emit(hunter, NoiseService.Noise.ROLL);
				} else {
					hunter.sendOverlayMessage(Component.translatable(TrapBlock.Ground.UNEVEN.told()));
				}
			}
		}
		return stack;
	}

	@Override
	public int getUseDuration(final ItemStack stack, final LivingEntity user) {
		return this.trap.sets();
	}

	@Override
	public ItemUseAnimation getUseAnimation(final ItemStack stack) {
		return ItemUseAnimation.BRUSH;
	}
}
