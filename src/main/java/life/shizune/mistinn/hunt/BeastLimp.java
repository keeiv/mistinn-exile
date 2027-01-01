package life.shizune.mistinn.hunt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A great beast's way home, once it is worn down: the walk to its lair, and whether it gets there. */
final class BeastLimp {
	/** Ticks it limps before it is asked whether it is getting anywhere. */
	private static final int ASKED = 160;

	private final BeastWay way = new BeastWay();
	/** Where it was when that was last asked. */
	private @Nullable Vec3 from;

	/** One tick of the way: true when it lies down now, at its lair, or where it is if it can get no nearer. */
	boolean there(final ServerLevel level, final GreatBeast beast, final BlockPos lair) {
		boolean stuck = false;
		if (beast.tickCount % ASKED == 0) {
			stuck = this.from != null && this.from.distanceTo(beast.position()) < 2.0;
			this.from = beast.position();
		}
		if (stuck || beast.blockPosition().closerThan(lair, 3.0 + beast.getBbWidth())) {
			this.from = null;
			return true;
		}
		if (beast.tickCount % 20 == 0) {
			this.way.toward(beast, Vec3.atBottomCenterOf(lair), 0.7);
		}
		if (beast.tickCount % 12 == 0) {
			level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, beast.getX(), beast.getY() + beast.getBbHeight() * 0.6, beast.getZ(), 2, 0.6, 0.3, 0.6, 0.0);
		}
		return false;
	}
}
