package life.shizune.mistinn.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.enemy.NoiseService;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What a breaching cask does as it goes off. Everything near is thrown back and hurt, the less the farther off it is,
 * hunters no less than others, and no block is touched. A great beast takes the whole of it wherever in reach it is, in
 * the part nearest to the cask, which it wears down twice over.
 */
public final class CaskBlast {
	public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Mistinn.id("breaching_cask"));
	/** How far it reaches from the middle of the cask, in blocks. */
	public static final double REACH = 4.5;
	/** What it does to a great beast, before its hide; to any other creature right beside it; and to a hunter there. */
	public static final float ON_GREAT = 50.0F;
	public static final float ON_OTHERS = 40.0F;
	public static final float ON_HUNTERS = 18.0F;
	/** How far it is heard by creatures listening. */
	private static final double HEARD = 40.0;
	private static final double SHOVE = 1.1;

	/** Its harm: of nobody's hand, though somebody's doing, and from where the cask stood. */
	private static final class Burst extends DamageSource {
		private final Vec3 at;

		private Burst(final Holder<DamageType> type, final @Nullable ServerPlayer by, final Vec3 at) {
			super(type, null, by);
			this.at = at;
		}

		@Override
		public Vec3 getSourcePosition() {
			return this.at;
		}
	}

	private CaskBlast() {
	}

	/** One goes off here, by the hand of {@code by}. */
	public static void burst(final ServerLevel level, final Vec3 at, final @Nullable ServerPlayer by) {
		level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.4, at.z, 1, 0.0, 0.0, 0.0, 0.0);
		level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.3, at.z, 60, 0.6, 0.6, 0.6, 0.22);
		level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.6, at.z, 26, 1.1, 0.7, 1.1, 0.03);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 5.0F, 0.75F);
		NoiseService.hear(level, at, HEARD);
		DamageSource source = new Burst(level.damageSources().damageTypes.getOrThrow(DAMAGE), by, at);
		for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(REACH), LivingEntity::isAlive)) {
			double off = Math.sqrt(near.getBoundingBox().distanceToSqr(at));
			if (off > REACH) {
				continue;
			}
			if (near instanceof GreatBeast beast) {
				great(level, beast, source, at);
			} else {
				other(level, near, source, at, (float) (1.0 - off / REACH));
			}
		}
	}

	private static void great(final ServerLevel level, final GreatBeast beast, final DamageSource source, final Vec3 at) {
		float before = beast.getHealth();
		if (beast.hurtServer(level, source, ON_GREAT) && beast.isAlive()) {
			BeastPart part = BeastPart.struck(beast, beast.size(), beast.parts(), null, null, at);
			if (part != null) {
				// a blow of a hunter's has worn it down once already
				beast.partBlow(level, part, before - beast.getHealth());
			}
		}
	}

	private static void other(final ServerLevel level, final LivingEntity near, final DamageSource source, final Vec3 at, final float share) {
		if (!near.hurtServer(level, source, (near instanceof ServerPlayer ? ON_HUNTERS : ON_OTHERS) * (0.35F + 0.65F * share))) {
			return;
		}
		Vec3 away = near.position().subtract(at).multiply(1.0, 0.0, 1.0);
		Vec3 thrown = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize().scale(SHOVE * (0.3 + 0.7 * share));
		near.push(thrown.x, 0.3 + 0.25 * share, thrown.z);
		near.syncVelocity = true;
	}
}
