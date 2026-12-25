package life.shizune.mistinn.hunt;

import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** 予願圖騰項鍊 as an item: the bar beneath it tells how many wishes are left, once one of them is gone. */
public final class WishPendantItem extends Item {
	private static final int BAR = 13;

	public WishPendantItem(final Properties properties) {
		super(properties);
	}

	@Override
	public boolean isBarVisible(final ItemStack stack) {
		return WishPendant.left(stack) < WishPendant.WISHES;
	}

	@Override
	public int getBarWidth(final ItemStack stack) {
		return Math.max(1, Math.round((float) BAR * WishPendant.left(stack) / WishPendant.WISHES));
	}

	@Override
	public int getBarColor(final ItemStack stack) {
		return life.shizune.mistinn.tier.Tier.VII.along(Mth.clamp((float) WishPendant.left(stack) / WishPendant.WISHES, 0.0F, 1.0F)) & 0xFFFFFF;
	}
}
