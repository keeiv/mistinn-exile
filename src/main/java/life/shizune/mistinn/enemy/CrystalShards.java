package life.shizune.mistinn.enemy;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.rift.RiftTouched;
import life.shizune.mistinn.terra.CrystalDrake;
import life.shizune.mistinn.terra.CrystalElder;
import life.shizune.mistinn.terra.CrystalLizard;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Crystal bodies chip where they are struck. A hunter's blow (or shot) that lands on one of the rift's creatures or on one
 * of Terra's creatures of living crystal throws off a spray of shards from the place it struck, red from the rift's, teal
 * from Terra's, more of them the harder the blow; a heavy blow cracks off a piece with a sharp break.
 */
public final class CrystalShards {
	/** How much a blow must take to crack a piece off, rather than only chip. */
	public static final float CRACKS = 6.0F;
	private static int sprays;

	private CrystalShards() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (!blocked && taken > 0.0F && entity.level() instanceof ServerLevel level) {
				chip(level, entity, source, taken);
			}
		});
	}

	/** The crystal a body is made of, or null if it is not crystal. */
	public static @Nullable BlockState crystal(final LivingEntity body) {
		if (body instanceof RiftTouched) {
			return MistinnBlocks.RIFT_CRYSTAL_BLOCK.defaultBlockState();
		}
		if (body instanceof CrystalDrake || body instanceof CrystalElder || body instanceof CrystalLizard) {
			return MistinnBlocks.TERRA_CRYSTAL_BLOCK.defaultBlockState();
		}
		return null;
	}

	private static void chip(final ServerLevel level, final LivingEntity body, final DamageSource source, final float taken) {
		BlockState crystal = crystal(body);
		if (crystal == null || !(source.getEntity() instanceof Player)) {
			return;
		}
		// the side it was struck from: towards whatever dealt the blow
		Vec3 from = source.getDirectEntity() != null ? source.getDirectEntity().position() : source.getEntity().position();
		Vec3 centre = body.position().add(0.0, body.getBbHeight() * 0.6, 0.0);
		Vec3 toward = from.subtract(centre).multiply(1.0, 0.0, 1.0);
		Vec3 at = toward.lengthSqr() < 1.0E-4 ? centre : centre.add(toward.normalize().scale(body.getBbWidth() * 0.5));
		int count = Math.min(24, 6 + (int) (taken * 2.0F));
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, crystal), at.x, at.y, at.z, count, 0.15, 0.2, 0.15, 0.25);
		if (taken >= CRACKS) {
			level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 8, 0.2, 0.2, 0.2, 0.3);
			level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.0F, 0.6F);
		}
		sprays++;
	}

	/** How many sprays of shards there have been, for tests. */
	public static int sprays() {
		return sprays;
	}
}
