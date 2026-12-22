package life.shizune.mistinn.keeper;

import java.util.List;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.hardship.Hardship;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 燈守的喘息: with no living hunter near for a minute, a keeper's wounds begin to close, so it cannot be worn down one fall
 * at a time. What was won stays won: a keeper brought to its second half never closes past where that half began, and on
 * Easy none of them close at all. The time its room stood unloaded counts as well.
 */
final class KeeperRest {
	/** How long the hunters may be gone before the wounds begin to close. */
	static final int GRACE = 20 * 60;
	/** The share of its full health that closes each second. */
	static final float EACH = 0.01F;
	private static final int SECOND = 20;

	private final Keeper keeper;
	/** The game time up to which the wounds are accounted for: a minute ahead while a hunter is near. */
	private long from = -1;
	/** Whether any closed since a hunter was last here to see. */
	private boolean closed;

	KeeperRest(final Keeper keeper) {
		this.keeper = keeper;
	}

	void tick(final ServerLevel level) {
		if (this.keeper.tickCount % SECOND != 1 || DuelService.practice(level)) {
			return;
		}
		long now = level.getGameTime();
		if (this.from < 0) {
			this.from = now + GRACE;
		}
		long seconds = (now - this.from) / SECOND;
		if (seconds > 0) {
			this.from += seconds * SECOND;
			this.close(level, seconds);
		}
		List<ServerPlayer> near = level.getPlayers(player -> player.isAlive() && !player.isSpectator() && player.distanceTo(this.keeper) <= Keeper.BAR_RANGE);
		if (near.isEmpty()) {
			return;
		}
		this.from = now + GRACE;
		if (this.closed) {
			this.closed = false;
			near.forEach(player -> player.sendSystemMessage(Component.translatable("message.mistinn.keeper.rested", this.keeper.getType().getDescription()), true));
		}
	}

	/** Closes what {@code seconds} of quiet are worth, up to where the half it fights in began. */
	void close(final ServerLevel level, final long seconds) {
		float most = this.keeper.getMaxHealth() * (this.keeper.turned() ? this.keeper.turnsAt() : 1.0F);
		float health = this.keeper.getHealth();
		if (Hardship.of(level.getServer()) == Hardship.EASY || this.keeper.isDeadOrDying() || health >= most) {
			return;
		}
		this.keeper.setHealth(Math.min(most, health + this.keeper.getMaxHealth() * EACH * Math.min(seconds, Math.round(1.0F / EACH))));
		this.closed = true;
	}

	void save(final ValueOutput output) {
		output.putLong("KeeperRestFrom", this.from);
	}

	void load(final ValueInput input) {
		this.from = input.getLongOr("KeeperRestFrom", -1);
	}
}
