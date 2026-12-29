package life.shizune.mistinn.trap;

import life.shizune.mistinn.duel.DuelService;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

/** A piece of hunting gear carried: set down like any block, though not where two are fighting it out head on. */
public final class LaidItem extends BlockItem {
	public LaidItem(final Block block, final Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult place(final BlockPlaceContext context) {
		if (DuelService.practice(context.getLevel())) {
			if (context.getPlayer() instanceof ServerPlayer hunter) {
				hunter.sendOverlayMessage(Component.translatable("message.mistinn.gear.duel", this.getName(context.getItemInHand())));
			}
			return InteractionResult.FAIL;
		}
		return super.place(context);
	}
}
