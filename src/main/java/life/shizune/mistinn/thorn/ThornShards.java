package life.shizune.mistinn.thorn;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What comes off the thorncrown when something of its goes to pieces. */
final class ThornShards {
	private static final BlockParticleOption PALE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState());
	private static final BlockParticleOption BLACK = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState());
	static final DustParticleOptions HEAT = new DustParticleOptions(0x8E5BD6, 1.4F);

	private ThornShards() {
	}

	/** A little of it, where a blade has gone in. */
	static void chips(final ServerLevel level, final Vec3 at, final boolean black) {
		level.sendParticles(black ? BLACK : PALE, at.x, at.y, at.z, 10, 0.25, 0.5, 0.25, 0.1);
	}

	/** Something of its has gone to pieces here. */
	static void goes(final Thorncrown crown, final Vec3 at, final boolean black) {
		if (crown.level() instanceof ServerLevel level) {
			fly(level, at, black);
			level.playSound(null, at.x, at.y, at.z, (black ? ThornSay.SHATTERS : ThornSay.SPLINTERS).sound, SoundSource.HOSTILE, 1.0F, 1.0F);
		}
	}

	static void fly(final ServerLevel level, final Vec3 at, final boolean black) {
		level.sendParticles(black ? BLACK : PALE, at.x, at.y, at.z, black ? 70 : 40, 0.9, 0.9, 0.9, 0.25);
		if (black) {
			level.sendParticles(HEAT, at.x, at.y, at.z, 24, 1.0, 1.0, 1.0, 0.0);
			level.sendParticles(PALE, at.x, at.y, at.z, 18, 0.6, 0.6, 0.6, 0.3);
		}
	}
}
