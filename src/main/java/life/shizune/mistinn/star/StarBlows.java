package life.shizune.mistinn.star;

import life.shizune.mistinn.wits.Act;
import life.shizune.mistinn.wits.Sweep;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** What the starwake's body strikes. */
final class StarBlows extends Sweep {
	private final Starwake star;

	StarBlows(final Starwake star) {
		super(star);
		this.star = star;
	}

	/** Whether what it does is anything to this one: the living, but for its own and whoever is only watching. */
	static boolean hurts(final LivingEntity victim) {
		return victim.isAlive() && !(victim instanceof Starwake) && !(victim instanceof ArmorStand) && !victim.isInvulnerable()
			&& !(victim instanceof Player player && (player.isCreative() || player.isSpectator()));
	}

	@Override
	protected Act doing() {
		return this.star.doing();
	}

	@Override
	protected boolean harms(final LivingEntity victim) {
		return hurts(victim);
	}

	@Override
	protected boolean lacks(final String bone) {
		return bone.startsWith("lance") && this.star.broken(bone.endsWith("_l") ? StarPart.LEFT_BLADES : StarPart.RIGHT_BLADES)
			|| (bone.startsWith("veil") || bone.startsWith("needle")) && this.star.broken(StarPart.TAIL);
	}

	@Override
	protected float weighs() {
		return 1.0F;
	}

	@Override
	protected boolean strikes(final ServerLevel level, final LivingEntity victim, final float harm, final Vec3 from, final boolean felt) {
		return this.star.strikes(level, victim, harm, from, felt);
	}

	@Override
	protected void came(final ServerLevel level, final Vec3 at) {
		this.star.shaken(0.6F);
	}

	@Override
	protected void harmed(final LivingEntity victim) {
		this.star.harmed(victim);
	}
}
