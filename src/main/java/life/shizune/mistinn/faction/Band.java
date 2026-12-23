package life.shizune.mistinn.faction;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

/** A band: whose, who is in it, where it is bound, and the square it is fighting for, if any. */
final class Band {
	/** Seconds without a hunter in sight before sighting one is called out again. */
	static final int QUIET = 30;

	final Faction faction;
	final List<Mob> people = new ArrayList<>();
	BlockPos bound;
	Clashes.@Nullable Clash clash;
	int stood;
	/** The nearest its leader has been to where it is bound, and the seconds gone since it last got nearer. */
	double nearest = Double.MAX_VALUE;
	int halted;
	/** Seconds since any of them had a hunter in their eye; they call out when one comes into it after a while without. */
	int unseen = QUIET;

	Band(final Faction faction, final BlockPos bound) {
		this.faction = faction;
		this.bound = bound;
	}
}
