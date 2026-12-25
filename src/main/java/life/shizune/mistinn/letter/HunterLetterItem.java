package life.shizune.mistinn.letter;

import java.util.function.Consumer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** 寫給追獵者的一封信: opens on a screen of its own, drawn by the client ({@link LetterService} tells how it is come by). */
public final class HunterLetterItem extends Item {
	/** Opens the letter in this stack; the client sets it. */
	public static Consumer<ItemStack> opener = stack -> {
	};

	public HunterLetterItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (level.isClientSide()) {
			opener.accept(player.getItemInHand(hand));
		} else {
			player.awardStat(Stats.ITEM_USED.get(this));
		}
		return InteractionResult.SUCCESS;
	}
}
