package life.shizune.mistinn.path;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/**
 * The terms {@link RustApostle} fights on: sent for the thing that cannot win, as the Helm who means to and can be
 * brought down, or in a practice fight between equals. They decide whether a blow can bring them down, how much of
 * it they take, and whose lines they say to themself, each once round before any comes again.
 */
public final class ApostleTerms {
	/** What a blow takes from the Helm and from one sparring, of what it would take, and how many things each says to themself. */
	public static final float HELM_TAKEN = 0.6F;
	public static final int HELM_MUTTERINGS = 8;
	public static final float SPAR_TAKEN = 0.8F;
	public static final int SPAR_MUTTERINGS = 6;
	/** Whether they can be brought down, and what a blow takes from them of what it would take. */
	boolean mortal;
	float taken = RustApostle.TAKEN;
	private String voice = "apostle";
	private int lines = RustApostle.MUTTERINGS;
	/** The share of their health under which they fight in earnest. */
	float earnest = 0.5F;
	private final List<Integer> order = new ArrayList<>();

	/** Changes the terms to ones on which they can fall, in earnest once their health is under this share of it. */
	void fair(final float share, final String speaker, final int said, final float inEarnest) {
		this.mortal = true;
		this.earnest = inEarnest;
		this.taken = share;
		this.voice = speaker;
		this.lines = said;
		this.order.clear();
	}

	/** The line said when the fight turns in earnest. */
	String serious() {
		return this.voice + "_serious";
	}

	/** The next thing they say to themself: every one of them in a shuffled round, then round again. */
	String mutter(final RandomSource random) {
		if (this.order.isEmpty()) {
			for (int i = 0; i < this.lines; i++) {
				this.order.add(i);
			}
			Collections.shuffle(this.order, new Random(random.nextLong()));
		}
		return this.voice + "_mutter_" + this.order.removeFirst();
	}

	/** A raised guard turns a blow aside: the ring of it, the sparks, and the one who struck slowed and pushed off. */
	static boolean turnedAside(final ServerLevel level, final RustApostle apostle, final ServerPlayer hitter, final boolean close) {
		level.playSound(null, apostle.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.HOSTILE, 1.0F, 1.5F);
		level.playSound(null, apostle.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.4F, 1.9F);
		Vec3 at = apostle.getEyePosition().add(Vec3.directionFromRotation(0.0F, apostle.getYRot()).scale(0.8));
		level.sendParticles(ParticleTypes.CRIT, at.x, at.y - 0.3, at.z, 14, 0.15, 0.15, 0.15, 0.4);
		if (!close) {
			return false;
		}
		hitter.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 24, 3));
		Vec3 push = hitter.position().subtract(apostle.position()).multiply(1.0, 0.0, 1.0).normalize().scale(0.7);
		hitter.setDeltaMovement(push.x, 0.2, push.z);
		hitter.syncVelocity = true;
		return close;
	}

	/** Whether another stands in front of them, where a guard would meet their blow. */
	static boolean inFront(final RustApostle apostle, final net.minecraft.world.entity.LivingEntity other) {
		Vec3 look = Vec3.directionFromRotation(0.0F, apostle.getYRot());
		Vec3 to = other.position().subtract(apostle.position()).multiply(1.0, 0.0, 1.0);
		return to.lengthSqr() > 1.0E-6 && look.dot(to.normalize()) > 0.2;
	}
}
