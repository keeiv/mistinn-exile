package life.shizune.mistinn.thorn;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.hunt.ThornPursuit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** What is played to those it is about, by what it is about. */
public enum ThornScore {
	/** It is somewhere near, and has not made up its mind to anything. */
	NEAR,
	FIGHT,
	/** Its thorns are black. */
	FURY,
	/** It is down. */
	REQUIEM;

	/** How far off it is still heard, and in how many places it has to be black for the third of them. */
	private static final double HEARD = 110.0;
	private static final int BLACK = 3;
	private static final ThornScore[] ALL = values();

	public static @Nullable ThornScore of(final int number) {
		return number >= 0 && number < ALL.length ? ALL[number] : null;
	}

	/** Who has it in their ears because of one of them, and what of it. */
	static final class Ears {
		private final Thorncrown crown;
		private final Set<UUID> hear = new HashSet<>();
		private @Nullable ThornScore now;

		Ears(final Thorncrown crown) {
			this.crown = crown;
		}

		@Nullable ThornScore now() {
			return this.now;
		}

		private @Nullable ThornScore next() {
			if (!this.crown.isAlive()) {
				return REQUIEM;
			}
			if (this.crown.leaving()) {
				return null;
			}
			if (this.crown.will().errand().bides()) {
				return NEAR;
			}
			int black = this.crown.hardened();
			// once it has come to that, it goes on till there is nothing black left on it
			return black >= BLACK || black > 0 && this.now == FURY || this.crown.doing() == ThornMove.FUNERAL ? FURY : FIGHT;
		}

		void tick(final ServerLevel level) {
			this.now = this.next();
			this.hear.removeIf(each -> this.gone(level, each));
			for (ServerPlayer each : level.players()) {
				boolean hears = this.now != null && this.crown.minds(each) && each.distanceTo(this.crown) < HEARD;
				if (hears) {
					this.hear.add(each.getUUID());
					if (each.getAttachedOrElse(ThornPursuit.PURSUIT, -1) != this.now.ordinal()) {
						each.setAttached(ThornPursuit.PURSUIT, this.now.ordinal());
					}
				} else if (this.hear.remove(each.getUUID())) {
					each.removeAttached(ThornPursuit.PURSUIT);
				}
			}
		}

		/** Whether this hunter is in the game no longer, or in some other world, where it is not to follow them. */
		private boolean gone(final ServerLevel level, final UUID who) {
			ServerPlayer hunter = level.getServer().getPlayerList().getPlayer(who);
			if (hunter != null && hunter.level() == level) {
				return false;
			}
			if (hunter != null) {
				hunter.removeAttached(ThornPursuit.PURSUIT);
			}
			return true;
		}

		/** It is gone, and that with it. */
		void still(final ServerLevel level) {
			this.now = null;
			for (UUID each : this.hear) {
				ServerPlayer hunter = level.getServer().getPlayerList().getPlayer(each);
				if (hunter != null) {
					hunter.removeAttached(ThornPursuit.PURSUIT);
				}
			}
			this.hear.clear();
		}
	}
}
