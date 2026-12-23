package life.shizune.mistinn.body;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;

/**
 * Blows that come up out of the ground (a slam on the floor, a landing that shakes it, crystal
 * bursting up from below): they take a hunter's legs, whoever dealt them and however tall it is.
 */
public final class Blows {
	private Blows() {
	}

	/**
	 * Whether this is a blow of someone's own hand or what is in it: a creature's or a hunter's, and with a vanilla spear
	 * or a falling mace as much as with a fist, though the game names those apart. Not thorns, a beam, a shot or a blast.
	 */
	public static boolean byHand(final DamageSource source) {
		return source.getDirectEntity() != null && source.getDirectEntity() == source.getEntity()
			&& (source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO) || source.is(DamageTypeTags.IS_PLAYER_ATTACK));
	}

	/**
	 * Hurts one on top of the blow they have just taken: the grace that keeps one blow from landing twice would otherwise
	 * swallow whatever is no harder than it. Whether it was hurt.
	 */
	public static boolean again(final ServerLevel level, final LivingEntity hit, final DamageSource source, final float damage) {
		hit.damageCooldownTime = 0;
		return hit.hurtServer(level, source, damage);
	}

	/** Hurts one, at the legs if the blow comes from the ground and it is a hunter; whether it was hurt. */
	public static boolean hurt(final ServerLevel level, final LivingEntity hit, final DamageSource source, final float damage, final boolean fromGround) {
		ServerPlayer hunter = fromGround && hit instanceof ServerPlayer player ? player : null;
		if (hunter != null) {
			BodyService.aim(hunter, BodyService.Hit.LEGS);
		}
		boolean hurt = hit.hurtServer(level, source, damage);
		if (hunter != null && !hurt) {
			// turned aside: the aim must not carry over to whatever strikes next
			BodyService.clearAim(hunter);
		}
		return hurt;
	}
}
