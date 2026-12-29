package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

/**
 * All that a hunter's records want to know of one great beast brought down: which kind it was, how big against an ordinary
 * one, how long it took in ticks, whether they were alone at it and whether it drew their blood, how frenzied it was, the
 * week of the writ it was the quarry of, and whether it was taken alive. It outlives the beast, so that a hunter who was away has it told when they are back.
 */
public record Kill(String kind, float size, int ticks, boolean solo, boolean scratched, int frenzy, Optional<Integer> writ, boolean caught) {
	public static final Codec<Kill> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("kind").forGetter(Kill::kind),
		Codec.FLOAT.fieldOf("size").forGetter(Kill::size),
		Codec.INT.fieldOf("ticks").forGetter(Kill::ticks),
		Codec.BOOL.optionalFieldOf("solo", false).forGetter(Kill::solo),
		Codec.BOOL.optionalFieldOf("scratched", false).forGetter(Kill::scratched),
		Codec.INT.optionalFieldOf("frenzy", 0).forGetter(Kill::frenzy),
		Codec.INT.optionalFieldOf("writ").forGetter(Kill::writ),
		Codec.BOOL.optionalFieldOf("caught", false).forGetter(Kill::caught)
	).apply(i, Kill::new));

	/** This beast, just down, as it was for one hunter of so many who are paid for it. */
	static Kill of(final GreatBeast beast, final UUID hunter, final int hunters) {
		HuntLog.Trail trail = HuntLog.trail(beast);
		int ticks = (int) Math.clamp(beast.level().getGameTime() - trail.began(), 1L, Integer.MAX_VALUE);
		return new Kill(beast.kind(), beast.size(), ticks, hunters == 1, trail.scratched().contains(hunter), Frenzy.of(beast), Optional.ofNullable(Writ.week(beast)), Capture.taken(beast));
	}

	/** What its kind is called. */
	Component name() {
		return BuiltInRegistries.ENTITY_TYPE.getValue(Mistinn.id(this.kind)).getDescription();
	}
}
