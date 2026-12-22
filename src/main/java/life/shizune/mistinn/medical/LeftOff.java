package life.shizune.mistinn.medical;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.hardship.Hardship;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 接著處置: a treatment broken off is not all lost. Taking the same thing up again soon enough goes on from half of what
 * was done, or a quarter in a Rust Anchor world. For this session only; {@link TreatmentService} forgets it with the hunter.
 */
final class LeftOff {
	/** How long the half-done work stays good. */
	static final int GOOD_FOR = 300;
	static final float KEPT = 0.5F;
	static final float KEPT_RUST_ANCHOR = 0.25F;
	/** Work barely begun is not worth remembering. */
	private static final float LEAST = 0.1F;

	private record Work(UUID patient, Item item, ItemStack target, float share, long at) {
	}

	private static final Map<UUID, Work> WORK = new HashMap<>();

	private LeftOff() {
	}

	/** A use of this item was broken off with this share of it done; returns whether any of that is kept. */
	static boolean at(final ServerPlayer player, final UUID patient, final Item item, final ItemStack target, final float done) {
		float share = done * (Hardship.rustAnchor(player) ? KEPT_RUST_ANCHOR : KEPT);
		if (share < LEAST) {
			WORK.remove(player.getUUID());
			return false;
		}
		WORK.put(player.getUUID(), new Work(patient, item, target, share, player.level().getGameTime()));
		return true;
	}

	/** The share already done of a use beginning now; whatever was left off is forgotten either way. */
	static float take(final ServerPlayer player, final UUID patient, final Item item, final ItemStack target) {
		Work work = WORK.remove(player.getUUID());
		boolean same = work != null && work.patient().equals(patient) && work.item() == item && ItemStack.isSameItem(work.target(), target)
			&& player.level().getGameTime() - work.at() <= GOOD_FOR;
		return same ? work.share() : 0.0F;
	}

	static void forget(final UUID hunter) {
		WORK.remove(hunter);
	}

	static void clear() {
		WORK.clear();
	}
}
