package life.shizune.mistinn.rouge;

import life.shizune.mistinn.wits.Act;
import life.shizune.mistinn.wits.Sweep;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** What the rougeveil's body strikes, and how much more there is in it while all of it stands open. */
final class RougeBlows extends Sweep {
	private static final float OPEN = 1.18F;

	private final Rougeveil rouge;

	RougeBlows(final Rougeveil rouge) {
		super(rouge);
		this.rouge = rouge;
	}

	/** Whether what it does is anything to this one: the living, but for its own and whoever is only watching. */
	static boolean hurts(final LivingEntity victim) {
		return victim.isAlive() && !(victim instanceof Rougeveil) && !(victim instanceof RougeHollow) && !(victim instanceof ArmorStand) && !victim.isInvulnerable()
			&& !(victim instanceof Player player && (player.isCreative() || player.isSpectator()));
	}

	@Override
	protected Act doing() {
		return this.rouge.doing();
	}

	@Override
	protected boolean harms(final LivingEntity victim) {
		return hurts(victim);
	}

	@Override
	protected boolean lacks(final String bone) {
		return bone.startsWith("plume") && this.rouge.broken(RougePart.TAIL);
	}

	@Override
	protected float weighs() {
		return this.rouge.open() ? OPEN : 1.0F;
	}

	@Override
	protected boolean strikes(final ServerLevel level, final LivingEntity victim, final float harm, final Vec3 from, final boolean felt) {
		return this.rouge.strikes(level, victim, harm, from, felt);
	}

	@Override
	protected void came(final ServerLevel level, final Vec3 at) {
		this.rouge.shaken(0.5F);
	}

	@Override
	protected void harmed(final LivingEntity victim) {
		this.rouge.harmed(victim);
	}
}
