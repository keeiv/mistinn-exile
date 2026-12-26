package life.shizune.mistinn.elite;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;

/**
 * 鹽殼: an elite grown over with salt. While the crust is whole, what strikes it loses most of its force. Whatever rocks
 * the creature back on its heels (a full heavy blow, a perfect parry, a salt bomb) cracks it, and until it has grown
 * again every blow goes home.
 */
public final class SaltCrust {
	/** What a blow is worth against the whole crust. */
	public static final float TAKEN = 0.4F;
	/** How long a cracked crust takes to grow again, in ticks. */
	public static final int CRACKED = 160;

	private static final BlockParticleOption CHIPS = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState());

	/** When each cracked crust is whole again, in game time. */
	private static final Map<LivingEntity, Long> WHOLE = new WeakHashMap<>();

	private SaltCrust() {
	}

	/** Whether this creature has a crust, and it is whole now. */
	public static boolean whole(final LivingEntity creature) {
		return EliteService.has(creature, Affix.SALTCRUSTED) && creature.level().getGameTime() >= WHOLE.getOrDefault(creature, 0L);
	}

	/** What is left of a blow on this creature; one nobody struck (a fall, a fire, the void) is not the crust's to turn. */
	public static float met(final LivingEntity creature, final DamageSource source, final float amount) {
		if (source.getEntity() == null || amount <= 0.0F || !whole(creature)) {
			return amount;
		}
		if (creature.level() instanceof ServerLevel level) {
			level.playSound(null, creature.getX(), creature.getY(), creature.getZ(), SoundEvents.CALCITE_HIT, SoundSource.HOSTILE, 1.2F, 0.8F);
			chips(level, creature, 5);
		}
		return amount * TAKEN;
	}

	/** Something rocked it back: a whole crust comes off. */
	public static void crack(final Mob mob) {
		if (!whole(mob) || !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		WHOLE.put(mob, level.getGameTime() + CRACKED);
		level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.CALCITE_BREAK, SoundSource.HOSTILE, 1.6F, 0.6F);
		level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 0.7F, 0.7F);
		chips(level, mob, 45);
	}

	/** Every half second: a whole crust sheds a little, so that it can be told from one that is cracked. */
	static void shed(final ServerLevel level, final Mob mob) {
		if (whole(mob)) {
			chips(level, mob, 2);
		}
	}

	private static void chips(final ServerLevel level, final LivingEntity creature, final int count) {
		level.sendParticles(CHIPS, creature.getX(), creature.getY() + creature.getBbHeight() * 0.6, creature.getZ(), count,
			creature.getBbWidth() * 0.4, creature.getBbHeight() * 0.25, creature.getBbWidth() * 0.4, 0.02);
	}
}
