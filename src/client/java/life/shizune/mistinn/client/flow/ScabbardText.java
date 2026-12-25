package life.shizune.mistinn.client.flow;

import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.grid.GridRules;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.weapon.flow.ScabbardItem;
import life.shizune.mistinn.weapon.flow.Scabbards;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What a long sword's tooltip says of its scabbard, and a scabbard's own. */
public final class ScabbardText {
	private static final int PLAIN = 0xFFB9B4A8;
	private static final int BETTER = 0xFF7FC97A;
	private static final int WORSE = 0xFFD0564B;

	private ScabbardText() {
	}

	public static void decorate(final ItemStack stack, final List<Component> lines) {
		if (stack.isEmpty() || lines.isEmpty()) {
			return;
		}
		if (stack.getItem() instanceof ScabbardItem scabbard) {
			int keenest = Scabbards.keenest(scabbard.material);
			lines.add(Component.translatable("tooltip.mistinn.scabbard.holds", String.format(Locale.ROOT, "%.2f", Scabbards.gathers(scabbard.material)),
				Component.translatable("tooltip.mistinn.scabbard.edge." + keenest)).withColor(PLAIN));
			for (String line : List.of("pair", "wear")) {
				lines.add(Component.translatable("tooltip.mistinn.scabbard." + line).withColor(PLAIN));
			}
			return;
		}
		Player player = Minecraft.getInstance().player;
		if (player == null || !Scabbards.sword(stack)) {
			return;
		}
		if (GridRules.usesGrid(player) && Scabbards.metal(player) == null) {
			lines.add(Component.translatable("tooltip.mistinn.scabbard.none").withColor(WORSE));
			return;
		}
		double drawn = Scabbards.drawn(player, stack);
		ItemStack worn = player.getAttachedOrElse(MistinnAttachments.SCABBARD, ItemStack.EMPTY);
		if (!worn.isEmpty()) {
			lines.add(Component.translatable("tooltip.mistinn.scabbard.worth", worn.getHoverName(), signed(drawn), signed(Scabbards.spirited(player, stack)))
				.withColor(drawn > 0.0 ? BETTER : drawn < 0.0 ? WORSE : PLAIN));
		}
	}

	private static String signed(final double share) {
		return String.format(Locale.ROOT, "%+d%%", Math.round(share * 100.0));
	}
}
