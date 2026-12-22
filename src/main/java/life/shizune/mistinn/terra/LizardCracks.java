package life.shizune.mistinn.terra;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 裂開: a companion lizard brought down does not go to pieces at once. It cracks and lies dull where it fell, nothing
 * goes for it, and for three minutes its hunter (or one of their team) may bind it up again with crystal grit.
 */
public final class LizardCracks {
	/** How long a cracked companion holds together. It only runs down while its hunter is about in the same world. */
	public static final int HOLDS = 20 * 60 * 3;
	/** How much grit binds one up again. */
	public static final int GRIT = 2;
	/** How much of its health it gets up with. */
	public static final float RISES_WITH = 0.5F;

	private LizardCracks() {
	}

	/** A companion is brought down: it cracks where it fell, and its hunter is told. */
	static void crack(final ServerLevel level, final CrystalLizard lizard) {
		lizard.setHealth(1.0F);
		lizard.setTarget(null);
		lizard.setCracked(HOLDS);
		lizard.lieStill(CrystalLizard.STILL_MAX);
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, MistinnBlocks.LATTICE_CRYSTAL.defaultBlockState()),
			lizard.getX(), lizard.getY() + 0.3, lizard.getZ(), 12, 0.3, 0.1, 0.3, 0.1);
		level.playSound(null, lizard.getX(), lizard.getY(), lizard.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.NEUTRAL, 1.0F, 0.7F);
		if (lizard.owner() instanceof ServerPlayer hunter) {
			hunter.sendSystemMessage(Component.translatable("message.mistinn.lizard.cracked", GRIT, lizard.getBlockX(), lizard.getBlockZ()).withStyle(ChatFormatting.GOLD));
		}
	}

	/** One tick of lying cracked: left too long, it goes to pieces. */
	static void tick(final ServerLevel level, final CrystalLizard lizard) {
		if (!lizard.isStill()) {
			lizard.lieStill(CrystalLizard.STILL_MAX);
		}
		if (lizard.owner() == null) {
			return;
		}
		int left = lizard.crackedFor() - 1;
		if (left <= 0) {
			lizard.setHealth(0.0F);
			lizard.die(level.damageSources().generic());
			return;
		}
		lizard.setCracked(left);
		if (left % 20 == 0) {
			// a thread of light over it, to find it by
			level.sendParticles(ParticleTypes.END_ROD, lizard.getX(), lizard.getY() + 0.8, lizard.getZ(), 2, 0.05, 0.4, 0.05, 0.0);
		}
	}

	/** Grit held out to a cracked companion by its hunter or one of their team. */
	static void bind(final ServerLevel level, final CrystalLizard lizard, final ServerPlayer hunter, final ItemStack held) {
		if (!held.is(MistinnItems.CRYSTAL_DUST) || !hunter.isCreative() && held.getCount() < GRIT) {
			hunter.sendSystemMessage(Component.translatable("message.mistinn.lizard.needs_grit", GRIT), true);
			return;
		}
		held.consume(GRIT, hunter);
		lizard.setCracked(0);
		lizard.setHealth(lizard.getMaxHealth() * RISES_WITH);
		lizard.lieStill(lizard.staying() ? CrystalLizard.STILL_MAX : 0);
		level.sendParticles(ParticleTypes.HEART, lizard.getX(), lizard.getY() + 0.6, lizard.getZ(), 4, 0.3, 0.2, 0.3, 0.0);
		level.playSound(null, lizard.getX(), lizard.getY(), lizard.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 1.0F, 1.6F);
		hunter.sendSystemMessage(Component.translatable("message.mistinn.lizard.bound"), true);
	}

	/** Whether this hunter may see to it: its own, or one of theirs. */
	static boolean mayBind(final CrystalLizard lizard, final Player player) {
		Player owner = lizard.owner();
		return player.getUUID().equals(lizard.ownerId()) || owner != null && player.isAlliedTo(owner);
	}
}
