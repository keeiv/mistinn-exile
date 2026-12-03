package life.shizune.mistinn.body;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Blows that come up out of the ground (a slam on the floor, a landing that shakes it, crystal
 * bursting up from below): they take a hunter's legs, whoever dealt them and however tall it is.
 */
public final class Blows {
	private Blows() {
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
