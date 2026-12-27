package life.shizune.mistinn.wendrake;

import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What comes of one being ridden, for the world about it: the noise of it, its wings and claws, and the draught it leaves behind it. */
final class Ridden {
	/** How far a run carries, as so many times a hunter's own, at least and with all its way on. */
	private static final double HEARD = 1.1;
	private static final double LOUDER = 0.9;
	/** 尾流: how far behind it, how wide, and from how much way on. */
	private static final double DRAUGHT = 9.0;
	private static final double WIDE = 3.0;
	private static final float FULL = 0.85F;

	private Ridden() {
	}

	static void tick(final Wendrake self, final ServerPlayer rider, final ServerLevel level) {
		if (self.getControllingPassenger() != rider) {
			return;
		}
		boolean glided = self.showsWings();
		self.gait().seen(rider.getLastClientInput().jump());
		if (self.gait().rose() > 0.45 && self.tickCount - self.leapt > 8) {
			self.leapt = self.tickCount;
			level.playSound(null, self, MistinnSounds.WENDRAKE_LEAP, self.getSoundSource(), 0.7F, 0.95F + self.getRandom().nextFloat() * 0.1F);
		}
		if (!glided && self.showsWings()) {
			level.playSound(null, self, MistinnSounds.WENDRAKE_WINGS, self.getSoundSource(), 0.8F, 1.0F);
		}
		if (self.onGround() && self.gait().went() > 0.35 && self.tickCount % 10 == 0) {
			NoiseService.emit(rider, NoiseService.Noise.SPRINT, HEARD + LOUDER * self.gait().way());
		}
		if (self.gait().way() >= FULL && self.tickCount % 5 == 0) {
			draw(self, rider, level);
		}
	}

	/** Those afoot behind it, going its way, are drawn along. */
	private static void draw(final Wendrake self, final ServerPlayer rider, final ServerLevel level) {
		Vec3 back = Vec3.directionFromRotation(0.0F, self.getYRot()).scale(-1.0);
		AABB about = self.getBoundingBox().inflate(DRAUGHT, 3.0, DRAUGHT);
		for (ServerPlayer mate : level.getEntitiesOfClass(ServerPlayer.class, about, p -> p != rider && p.isAlive() && !p.isPassenger() && !p.isSpectator())) {
			Vec3 off = mate.position().subtract(self.position());
			double along = off.dot(back);
			if (along > 0.0 && along < DRAUGHT && off.subtract(back.scale(along)).horizontalDistance() < WIDE) {
				mate.addEffect(new MobEffectInstance(MobEffects.SPEED, 25, 1, true, false, true));
			}
		}
	}
}
