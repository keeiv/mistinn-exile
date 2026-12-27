package life.shizune.mistinn.wendrake;

import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** What is in the bags at its saddle, kept with it. */
final class Bags {
	private static final String KEY = "Bags";

	private Bags() {
	}

	static void save(final SimpleContainer bags, final ValueOutput output) {
		ValueOutput.TypedOutputList<ItemStackWithSlot> items = output.list(KEY, ItemStackWithSlot.CODEC);
		for (int i = 0; i < bags.getContainerSize(); i++) {
			ItemStack stack = bags.getItem(i);
			if (!stack.isEmpty()) {
				items.add(new ItemStackWithSlot(i, stack));
			}
		}
	}

	static void load(final SimpleContainer bags, final ValueInput input) {
		bags.clearContent();
		for (ItemStackWithSlot item : input.listOrEmpty(KEY, ItemStackWithSlot.CODEC)) {
			if (item.isValidInContainer(bags.getContainerSize())) {
				bags.setItem(item.slot(), item.stack());
			}
		}
	}
}
