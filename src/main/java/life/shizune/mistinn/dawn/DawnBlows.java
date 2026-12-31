package life.shizune.mistinn.dawn;

import life.shizune.mistinn.wits.Act;
import life.shizune.mistinn.wits.Sweep;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** What the dawnmane's body strikes, and how much more there is in it while it burns. */
final class DawnBlows extends Sweep {
	/** How much more there is in a blow while it burns. */
	private static final float ABLAZE = 1.2F;

	private final Dawnmane dawn;

	DawnBlows(final Dawnmane dawn) {
		super(dawn);
		this.dawn = dawn;
	}

	/** Whether what it does is anything to this one: the living, but for its own and whoever is only watching. */
	static boolean hurts(final LivingEntity victim) {
		return victim.isAlive() && !(victim instanceof Dawnmane) && !(victim instanceof DawnShade) && !(victim instanceof DawnPrint) && !(victim instanceof ArmorStand) && !victim.isInvulnerable()
			&& !(victim instanceof Player player && (player.isCreative() || player.isSpectator()));
	}

	@Override
	protected Act doing() {
		return this.dawn.doing();
	}

	@Override
	protected boolean harms(final LivingEntity victim) {
		return hurts(victim);
	}

	@Override
	protected boolean lacks(final String bone) {
		return bone.equals("blade") && this.dawn.broken(DawnPart.TAIL);
	}

	@Override
	protected float weighs() {
		return this.dawn.burning() ? ABLAZE : 1.0F;
	}

	@Override
	protected boolean strikes(final ServerLevel level, final LivingEntity victim, final float harm, final Vec3 from, final boolean felt) {
		return this.dawn.strikes(level, victim, harm, from, felt);
	}

	@Override
	protected void came(final ServerLevel level, final Vec3 at) {
		this.dawn.will().came(at);
	}

	@Override
	protected void harmed(final LivingEntity victim) {
		this.dawn.harmed(victim);
	}
}
