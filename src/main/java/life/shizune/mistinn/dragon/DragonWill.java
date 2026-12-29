package life.shizune.mistinn.dragon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/** All of it that decides: what it does next, what that is meant for, and what comes of it. It holds on the server alone. */
final class DragonWill {
	private final WhiteDragon dragon;
	final DragonSalt salt;
	final DragonPeril peril;
	final DragonDeeds deeds;
	final DragonTurns turns;
	final DragonMind mind;
	private DragonField field;
	/** Those who have come with the hunter. */
	final DragonCrowd crowd = new DragonCrowd();
	/** What can be told of the move it is in. */
	@Nullable DragonOmen omen;
	/** The lamps of the ground it is on, if it has any. */
	@Nullable DragonGlims glims;

	DragonWill(final WhiteDragon dragon) {
		this.dragon = dragon;
		this.salt = new DragonSalt(dragon);
		this.peril = new DragonPeril(dragon);
		this.deeds = new DragonDeeds(dragon, this.peril, this.salt);
		this.turns = new DragonTurns(dragon);
		this.mind = new DragonMind(dragon, this);
	}

	/** The ground it is on. */
	DragonField field() {
		if (this.field == null) {
			this.field = DragonField.open(this.dragon.position());
		}
		return this.field;
	}

	void on(final DragonField ground) {
		this.field = ground;
	}

	/** Begins on what it has made up its mind to do. */
	void begins(final DragonAct act) {
		this.deeds.means(act);
		this.dragon.perform(act.move());
		this.dragon.goes(act.stride(), act.swing());
		this.omen = new DragonOmen(this.dragon, act);
		if (act.meant() != null) {
			this.crowd.begins(act.move(), act.meant());
			this.peril.plan(act.sends(), act.meant());
		}
	}

	void tick(final ServerLevel level) {
		this.crowd.tick();
		this.mind.tick(level);
		this.peril.tick();
		this.turns.tick(level);
		this.deeds.tick(level);
		this.salt.tick(level);
	}

	/** Its body has struck somebody. */
	void struck(final LivingEntity victim) {
		DragonMove move = this.dragon.doing();
		boolean bites = move == DragonMove.BITES || move == DragonMove.SIDE_BITE_LEFT || move == DragonMove.SIDE_BITE_RIGHT || move == DragonMove.LOOK_BACK_LEFT
			|| move == DragonMove.LOOK_BACK_RIGHT;
		if (bites && DragonBlows.hunter(victim) && !this.dragon.broken(DragonQuarter.CHEST)) {
			this.deeds.feeds(true);
		}
	}
}
