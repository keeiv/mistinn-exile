package life.shizune.mistinn.hunt;

import java.util.List;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.thorn.ThornMove;
import life.shizune.mistinn.thorn.Thorncrown;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;

/** A fixed first roll brings a visitor to the test hunt. Only the long wait before it arrives is skipped. */
public final class ThornChecks {
	private final ThornVisit visit = new ThornVisit();
	private GreatBeast prey;

	public Thorncrown arrive(final ServerLevel level, final ServerPlayer hunter) {
		GreatBeast prey = HuntEntities.CINDERBACK.create(level, EntitySpawnReason.EVENT);
		this.prey = prey;
		prey.setPos(hunter.position());
		this.visit.roll(level, List.of(hunter), prey, RandomSource.create(0L));
		for (int i = 0; i < 500; i++) {
			this.visit.tick(level, List.of(hunter), prey);
		}
		if (hunter.hasAttached(ThornLetter.PURSUIT)) {
			throw new AssertionError("a visit before the first blow");
		}
		prey.setHealth(prey.getMaxHealth() - 1.0F);
		for (int i = 0; i < 500; i++) {
			this.visit.tick(level, List.of(hunter), prey);
		}
		List<? extends Thorncrown> guests = level.getEntities(HuntEntities.THORNCROWN, beast -> true);
		if (guests.size() != 1 || !prey.isAlive()) {
			throw new AssertionError("expected a single extra beast, found " + guests.size());
		}
		return guests.getFirst();
	}

	/** The beast it came for is gone, and nothing of its own keeps it. */
	public void gone() {
		this.prey.discard();
	}

	/** What there is to be had for the beast it came for, on its back. */
	public void loads(final Thorncrown crown) {
		crown.errand().shows(this.prey.rewards().stream().map(each -> new ItemStack(each.item())).toList());
	}

	public void settle(final ServerPlayer hunter) {
		this.visit.tick(hunter.level(), List.of(hunter), null);
		if (hunter.hasAttached(ThornLetter.PURSUIT)) {
			throw new AssertionError("the music survived the visitor");
		}
	}

	/** It is made to let go of what it has taken from a hunter; whether every bit of that is with them again. */
	public static boolean returns(final ServerPlayer hunter) {
		List<ItemStack> held = ThornSpoils.held(hunter).stream().map(ItemStack::copy).toList();
		ThornSpoils.gives(hunter.level(), hunter.getUUID());
		return !held.isEmpty() && ThornSpoils.held(hunter).isEmpty() && held.stream().allMatch(each -> hunter.getInventory().countItem(each.getItem()) >= each.getCount());
	}

	public static void show(final Thorncrown crown, final ThornMove move) {
		crown.perform(move);
	}
}
