package life.shizune.mistinn.awakening;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.fix.Fleeting;
import net.minecraft.server.level.ServerPlayer;

/** The short while a trait gives a hunter to make something of a moment: opened by what they did, spent once or run out. */
final class TraitMoments {
	private static final Map<UUID, Map<Trait, Long>> OPEN = Fleeting.byHunter();

	private TraitMoments() {
	}

	/** Opens the trait's moment for this many ticks, if the hunter's weapon has it. */
	static void open(final ServerPlayer hunter, final Trait trait, final int ticks) {
		if (Awakening.works(hunter, trait)) {
			OPEN.computeIfAbsent(hunter.getUUID(), id -> new EnumMap<>(Trait.class)).put(trait, hunter.level().getGameTime() + ticks);
		}
	}

	static boolean isOpen(final ServerPlayer hunter, final Trait trait) {
		Long until = OPEN.getOrDefault(hunter.getUUID(), Map.of()).get(trait);
		return until != null && hunter.level().getGameTime() <= until && Awakening.works(hunter, trait);
	}

	/** Spends the trait's moment; whether there was one. */
	static boolean take(final ServerPlayer hunter, final Trait trait) {
		boolean open = isOpen(hunter, trait);
		OPEN.getOrDefault(hunter.getUUID(), new EnumMap<>(Trait.class)).remove(trait);
		return open;
	}
}
