package life.shizune.mistinn.client.combat;

import java.util.List;
import life.shizune.mistinn.gear.LanternHold;
import life.shizune.mistinn.weapon.SpecialWeapon;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/**
 * Weapon tooltips: how to charge a heavy blow, and for a special weapon what it asks of its bearer,
 * each requirement green when this hunter meets it and red when not.
 */
public final class WeaponText {
	private static final int MET = 0xFF7FC97A;
	private static final int UNMET = 0xFFD0564B;
	private static final int PLAIN = 0xFFB9B4A8;

	private WeaponText() {
	}

	public static void decorate(final ItemStack stack, final List<Component> lines) {
		if (stack.isEmpty() || lines.isEmpty() || WeaponStyle.of(stack) == null) {
			return;
		}
		Player player = Minecraft.getInstance().player;
		boolean shield = player != null && player.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS);
		if (WeaponStyle.of(stack) == WeaponStyle.DRAW) {
			for (String line : new String[] {"cuts", "edge", "steps", "sheathe"}) {
				lines.add(life.shizune.mistinn.text.KeyNames.say("tooltip.mistinn.flow." + line).withColor(PLAIN));
			}
			return;
		}
		lines.add(Component.translatable(shield ? "tooltip.mistinn.heavy_shield" : "tooltip.mistinn.heavy").withColor(PLAIN));
		if (player != null && player.getOffhandItem().getItem() instanceof BlockItem && !LanternHold.lantern(player.getOffhandItem())) {
			lines.add(Component.translatable("tooltip.mistinn.heavy_tap").withColor(PLAIN));
		}
		SpecialWeapon special = SpecialWeapon.of(stack);
		if (special == null) {
			return;
		}
		lines.add(Component.translatable("tooltip.mistinn.special." + special.id).withColor(0xFFE0C27A));
		lines.add(Component.translatable("tooltip.mistinn.requires").withColor(PLAIN));
		for (SpecialWeapon.Requirement requirement : special.requirements) {
			boolean met = player != null && requirement.met(player);
			lines.add(Component.literal(met ? "  ✔ " : "  ✘ ").append(requirement.describe()).withColor(met ? MET : UNMET));
		}
		if (player != null && !special.fits(player)) {
			lines.add(Component.translatable("tooltip.mistinn.unfit").withColor(UNMET));
		} else {
			int now = player == null ? 0 : (int) Math.round(special.attunement(player) * 100.0);
			lines.add(Component.translatable("tooltip.mistinn.attuned", Component.translatable(special.leansOn().stat().key()),
				Math.round(SpecialWeapon.ATTUNED * 100.0), Math.round(SpecialWeapon.MOST_ATTUNED * 100.0), now).withColor(now > 0 ? MET : PLAIN));
		}
	}
}
