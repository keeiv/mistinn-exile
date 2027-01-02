package life.shizune.mistinn.hunt;

import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.trial.Trials;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

/**
 * The letters that nobody has signed, folded into the hunters' ledger for whoever has done all of the hardest challenges. Each
 * asks for one of the 祖龍種 ({@link Firstborn}), and there is no other way to go after those: they are kept out of the wild and
 * out of the ledger's own list, so that none of them is ever needed for what opens its letter.
 */
public enum Letter {
	THORNCROWN(HuntEntities.THORNCROWN),
	/** The answer to the other. */
	DAWNMANE(HuntEntities.DAWNMANE),
	/** The one that came the morning after. */
	ROUGEVEIL(HuntEntities.ROUGEVEIL);

	private static final Letter[] ALL = values();
	private final EntityType<? extends GreatBeast> beast;

	Letter(final EntityType<? extends GreatBeast> beast) {
		this.beast = beast;
	}

	/** What its beast is called by, in a departure and in the keys of its words. */
	public String kind() {
		return EntityType.getKey(this.beast).getPath();
	}

	/** Whether the letters are there for this hunter. */
	public static boolean open(final ServerPlayer hunter) {
		return WorldMode.of(hunter.level().getServer()) == WorldMode.STORY && Trials.complete(hunter);
	}

	static @Nullable Letter of(final String kind) {
		for (Letter each : ALL) {
			if (each.kind().equals(kind)) {
				return each;
			}
		}
		return null;
	}

	static @Nullable Letter of(final EntityType<?> beast) {
		for (Letter each : ALL) {
			if (each.beast == beast) {
				return each;
			}
		}
		return null;
	}

	Departure.Result accept(final ServerPlayer hunter, final BlockPos ledger, final int level, final boolean chain) {
		if (level != 0 || chain || !open(hunter)) {
			return Departure.Result.CLOSED;
		}
		if (HuntTrip.on(hunter)) {
			return Departure.Result.BUSY;
		}
		HuntTrip.begin(hunter, ledger, new HuntSpawns.Rule(this.beast, (world, player) -> false, HuntSpawns.Arrival.ROAM), 0, 0, false);
		return Departure.Result.GONE;
	}
}
