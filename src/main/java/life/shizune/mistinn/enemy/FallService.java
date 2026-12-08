package life.shizune.mistinn.enemy;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** 倒下: which way a killing blow throws the creature it kills, told to everyone watching, so the body goes down along the blow and not always on the same side. */
public final class FallService {
	/** The way it falls, as a yaw in degrees. */
	public static final AttachmentType<Float> FALL = Synced.of(AttachmentRegistry.<Float>builder()
		.syncWith(ByteBufCodecs.FLOAT, AttachmentSyncPredicate.all())
		.buildAndRegister(Mistinn.id("fall")), ByteBufCodecs.FLOAT, Synced.Reach.ALL);

	private FallService() {
	}

	public static void init() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (falls(entity)) {
				entity.setAttached(FALL, way(entity, source));
			}
		});
	}

	/** Whether this creature goes down as a body does: it walks on two legs, and has no death of its own. */
	public static boolean falls(final LivingEntity entity) {
		EnemyRig rig = EnemyRig.of(entity.getType());
		return rig != null && switch (rig) {
			case UNDEAD, HUSK, DROWNED, SKELETON, ILLAGER, PIGLIN, ENDERMAN -> true;
			default -> false;
		};
	}

	/** Away from where the blow came; with nowhere to come from (poison, a fall), the way it was going, or else onto its face. */
	private static float way(final LivingEntity entity, final DamageSource source) {
		Vec3 from = source.getSourcePosition();
		Vec3 push = from == null ? entity.getDeltaMovement() : entity.position().subtract(from);
		return push.horizontalDistanceSqr() < 1.0E-3 ? entity.getYRot() : (float) Math.toDegrees(Mth.atan2(-push.x, push.z));
	}
}
