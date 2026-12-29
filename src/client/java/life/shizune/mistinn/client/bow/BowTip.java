package life.shizune.mistinn.client.bow;

import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.text.KeyNames;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.bow.BowDraw;
import life.shizune.mistinn.weapon.bow.HuntingBowItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** What a hunting bow says of itself: what an arrow does at each stage it can be loosed at, and from how far it bites deepest. */
public final class BowTip {
	private static final int TOLD = 0xFFE9E6EA;

	private BowTip() {
	}

	public static List<Component> lines(final ItemStack stack) {
		WeaponMaterial material = HuntingBowItem.material(stack);
		if (material == null) {
			return List.of();
		}
		return List.of(Component.translatable("tooltip.mistinn.bow.stages", at(material, 1), at(material, 2), at(material, BowDraw.FULL)).withColor(TOLD),
			Component.translatable("tooltip.mistinn.bow.bite", Math.round(BowDraw.NEAR), Math.round(BowDraw.FAR)).withStyle(ChatFormatting.GRAY),
			KeyNames.say("tooltip.mistinn.bow.step").withStyle(ChatFormatting.GRAY), KeyNames.say("tooltip.mistinn.bow.volley").withStyle(ChatFormatting.GRAY),
			KeyNames.say("tooltip.mistinn.bow.leap").withStyle(ChatFormatting.GRAY), KeyNames.say("tooltip.mistinn.bow.string").withStyle(ChatFormatting.GRAY));
	}

	private static String at(final WeaponMaterial material, final int stage) {
		return String.format(Locale.ROOT, "%.1f", BowDraw.damage(material) * BowDraw.power(stage));
	}
}
