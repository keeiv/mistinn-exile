package life.shizune.mistinn.terra;

import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** What a hunter's companion lizards do together at their hunter's word: go for a marked quarry, and come along home. */
public final class LizardOrders {
	private LizardOrders() {
	}

	/** Its hunter has marked a quarry: up and at it, those near enough (even one told to stay). */
	public static void sic(final ServerPlayer hunter, final LivingEntity quarry) {
		if (CrystalLizard.companion(quarry) || quarry instanceof Player) {
			return;
		}
		for (CrystalLizard lizard : CrystalLizard.companionsOf(hunter, CrystalLizard.ORDERS, true)) {
			lizard.lieStill(0);
			lizard.setTarget(quarry);
			lizard.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F, 1.8F);
		}
	}

	/** Its hunter has gone home along the way: those that kept with them come too, round their feet. */
	public static void bring(final ServerPlayer hunter, final List<CrystalLizard> lizards) {
		for (int i = 0; i < lizards.size(); i++) {
			CrystalLizard lizard = lizards.get(i);
			double angle = i * Math.PI * 2.0 / Math.max(1, lizards.size());
			lizard.teleportTo(hunter.level(), hunter.getX() + Math.cos(angle) * 1.5, hunter.getY(), hunter.getZ() + Math.sin(angle) * 1.5, Set.of(),
				lizard.getYRot(), lizard.getXRot(), true);
			lizard.getNavigation().stop();
			lizard.setTarget(null);
		}
	}
}
