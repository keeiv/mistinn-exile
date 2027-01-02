package life.shizune.mistinn.hunt;

import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

/**
 * 祖龍種: a beast that there is one of, and that was here before the others were what they are. None of them is ever met by
 * going out to look: it walks in on somebody else's hunt, or it is the beast a letter asks for ({@link Letter}). Who it is
 * here for, and whether it can be brought down by them, is kept in its {@link Summons}.
 */
public interface Firstborn {
	GreatBeast beast();

	Summons summons();

	/** What whoever brought it down by its letter takes home from it, one each. */
	Item keepsake();

	/** It is somewhere out there, and has not been found yet by whoever has come for it. */
	void awaits();

	/** It has come to a hunt that is not its own, after this beast was hurt; {@code again} if it has been here in this hunt already. */
	void visits(GreatBeast quarry, boolean again);

	/** Takes itself off, whatever it was about. */
	void leave();

	/** One of those whose hunt this is has been told that it is here. */
	default void met(final ServerPlayer hunter) {
	}

	/** Whether it has only let on that it is leaving. */
	default boolean shams() {
		return false;
	}

	/** Whether it has had the quarry from under the hunters' hands. */
	default boolean robbed() {
		return false;
	}

	/** Only a hunt opened by its letter can commission a kill. */
	default void commission(final List<ServerPlayer> party) {
		this.summons().commission(party);
	}

	default boolean signed(final UUID hunter) {
		return this.summons().signed(hunter);
	}

	/** Whether nobody has sent for it, and it has come all the same. */
	default boolean visiting() {
		return this.summons().visiting();
	}

	/** Whether it has been made to leave, and has not merely had enough. */
	default boolean repulsed() {
		return this.summons().driven();
	}

	/** What is said of it as it goes: the end of a key of its own. */
	default String parting() {
		return this.repulsed() ? "repelled" : "left";
	}

	static @Nullable Firstborn of(final @Nullable Entity one) {
		return one instanceof Firstborn firstborn ? firstborn : null;
	}
}
