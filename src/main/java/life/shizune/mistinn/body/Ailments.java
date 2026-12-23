package life.shizune.mistinn.body;

import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;

/**
 * 內傷: harm that is no blow. It works in a hunter from within, or is only the want of air, so there is nothing in it to
 * throw oneself clear of, and it finds its way through a body otherwise than a blow does.
 */
public final class Ailments {
	/** What works in a hunter from within, whoever began it. */
	private static final Set<ResourceKey<DamageType>> WITHIN = Set.of(DamageTypes.ON_FIRE, DamageTypes.MAGIC, DamageTypes.WITHER, DamageTypes.STARVE,
		DamageTypes.FREEZE);
	/** The parts that go without air, in the order they give out. */
	private static final List<BodyPart> AIR = List.of(BodyPart.TORSO, BodyPart.HEAD, BodyPart.LEFT_ARM, BodyPart.RIGHT_ARM, BodyPart.LEFT_LEG, BodyPart.RIGHT_LEG);
	/** The most a moment of poison takes from a part in any world. */
	private static final float POISON = BodyService.DAMAGE_SCALE * 1.5F;

	private Ailments() {
	}

	/** Poison, a burn, hunger, cold: what only goes on working in a hunter. */
	public static boolean within(final DamageSource source) {
		return WITHIN.stream().anyMatch(source::is);
	}

	/** Drowning, or buried in a wall. */
	public static boolean airless(final DamageSource source) {
		return source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypes.IN_WALL);
	}

	/** The part the want of air takes next: the chest, then the head, then the limbs, one after another and none of it lost on the way. */
	static BodyPart breathless(final Body body) {
		return AIR.stream().filter(part -> !body.destroyed(part)).findFirst().orElse(BodyPart.TORSO);
	}

	/** Whether this hunter can bear another moment of poison: it wears a body down to its last, as it does any other creature, and never kills. */
	public static boolean bearsPoison(final ServerPlayer hunter) {
		return !BodyService.damage(BodyService.get(hunter), BodyPart.TORSO, POISON).lethal();
	}
}
