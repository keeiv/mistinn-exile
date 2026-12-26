package life.shizune.mistinn.edge;

import java.util.function.Consumer;
import life.shizune.mistinn.medical.Treatment;
import life.shizune.mistinn.medical.TreatmentItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * 磨刀石: using it opens the hunter's pack to choose which blunt weapon to work on; then they sit down with it across their
 * lap and draw the stone along it ({@link Sharpening}). Each time it is used takes a little off the stone.
 */
public final class WhetstoneItem extends TreatmentItem {
	/** How many times a stone can be used. */
	public static final int USES = 12;
	/** How long sharpening takes, sitting down and getting up included. */
	public static final int TICKS = 40;
	/** Opens the choice of weapon, for a stone in this hand; the client sets it. */
	public static Consumer<InteractionHand> chooser = hand -> {
	};

	public WhetstoneItem(final Properties properties) {
		super(properties);
	}

	@Override
	public Treatment treatment(final ServerPlayer player, final ItemStack stack) {
		return Treatment.SHARPEN;
	}

	/** A weapon has to be chosen first: used from the pouch without one, it says so. */
	@Override
	public @Nullable String refusal(final ServerPlayer player, final ItemStack stack) {
		return "message.mistinn.sharpen.none";
	}

	@Override
	public int ticks(final ServerPlayer player, final ItemStack stack) {
		return TICKS;
	}

	@Override
	public ItemStack target(final ServerPlayer player) {
		return Sharpening.blade(player);
	}

	@Override
	public boolean stillValid(final ServerPlayer player, final ItemStack stack) {
		return Sharpening.going(player);
	}

	@Override
	public void finish(final ServerPlayer player, final ItemStack stack, final InteractionHand hand) {
		Sharpening.finish(player);
		stack.hurtAndBreak(1, player, hand);
	}

	/** Everyone sharpens their own. */
	@Override
	public boolean helps(final ServerPlayer patient, final ItemStack stack) {
		return false;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (player.hasInfiniteMaterials()) {
			// nothing goes blunt in these hands
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			chooser.accept(hand);
		}
		return InteractionResult.CONSUME;
	}
}
