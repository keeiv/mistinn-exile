package life.shizune.mistinn.comrade;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.dragon.WhiteDragon;
import org.jspecify.annotations.Nullable;

/** What they see of the dragon: everything of it a little late, and later still with a blow to the head. */
final class ComradeEyes {
	/** What there was to see on one tick. */
	private record Seen(DragonOmen omen, List<DragonOmen.Flight> flights) {
	}

	private final Comrade self;
	private final Deque<Seen> seen = new ArrayDeque<>();

	ComradeEyes(final Comrade self) {
		this.self = self;
	}

	/** One tick looked at. */
	void look(final WhiteDragon dragon) {
		this.seen.addLast(new Seen(DragonOmen.of(dragon), DragonOmen.flights(dragon)));
		while (this.seen.size() > this.self.who().late + this.self.flesh.hurt().late() + 1) {
			this.seen.removeFirst();
		}
	}

	/** What they take it to be about. */
	@Nullable DragonOmen omen() {
		return this.seen.isEmpty() ? null : this.seen.getFirst().omen;
	}

	/** The lamp that is on its way to them and nearest, as far as they have seen one let go. */
	DragonOmen.@Nullable Flight lamp(final WhiteDragon dragon) {
		if (this.seen.isEmpty()) {
			return null;
		}
		List<DragonOmen.Flight> then = this.seen.getFirst().flights;
		DragonOmen.Flight first = null;
		for (DragonOmen.Flight now : DragonOmen.flights(dragon)) {
			if (now.meant() == this.self && then.stream().anyMatch(each -> each.fire() == now.fire()) && (first == null || now.left() < first.left())) {
				first = now;
			}
		}
		return first;
	}
}
