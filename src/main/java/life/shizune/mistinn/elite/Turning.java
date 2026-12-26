package life.shizune.mistinn.elite;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.bounty.BountyService;
import life.shizune.mistinn.epic.EpicHunts;
import life.shizune.mistinn.nemesis.NemesisService;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * An elite that turns into another kind of creature. The game makes a new creature when a zombie drowns, a husk is
 * soaked, a skeleton freezes or a zombie villager is cured, and gives it the old one's name and nothing else of what an
 * elite is. One that turns into another fighter stays the elite it was, wounds and all, and whoever is after it (the
 * bounty board, an epic hunter) is after what it has become; a cured villager keeps nothing of it, not even the name.
 */
public final class Turning {
	private Turning() {
	}

	public static void register() {
		// fired before the new creature comes into the world, so nothing takes it for one left behind
		ServerLivingEntityEvents.MOB_CONVERSION.register((from, to, params) -> {
			if (EliteService.isElite(from) && !EliteService.isElite(to)) {
				turned(from, to);
			}
		});
	}

	private static void turned(final Mob from, final Mob to) {
		List<Affix> affixes = EliteService.affixes(from);
		boolean titled = EliteService.name(from.getType(), affixes).equals(from.getCustomName());
		if (!EliteService.fights(to)) {
			if (titled) {
				to.setCustomName(null);
			}
			return;
		}
		float share = from.getHealth() / Math.max(1.0F, from.getMaxHealth());
		Component name = to.getCustomName();
		EliteService.make(to, affixes);
		if (!titled) {
			to.setCustomName(name);
		}
		inherit(from, to);
		to.setHealth(Math.max(1.0F, to.getMaxHealth() * share));
		BountyService.turned(from, to);
		EpicHunts.turned(from, to);
		NemesisService.turned(from, to);
	}

	/** What the mod laid on the old body lasts on the new one: a bounty's or a quarry's own life on top of an elite's. */
	private static void inherit(final Mob from, final Mob to) {
		BuiltInRegistries.ATTRIBUTE.listElements().forEach(attribute -> {
			AttributeInstance had = from.getAttribute(attribute);
			AttributeInstance has = to.getAttribute(attribute);
			if (had == null || has == null) {
				return;
			}
			for (AttributeModifier modifier : had.getPermanentModifiers()) {
				if (modifier.id().getNamespace().equals(Mistinn.MOD_ID) && !has.hasModifier(modifier.id())) {
					has.addPermanentModifier(modifier);
				}
			}
		});
	}
}
