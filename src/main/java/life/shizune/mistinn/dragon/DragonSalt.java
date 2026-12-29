package life.shizune.mistinn.dragon;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.stamina.RollService;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The salt the white dragon has set to burn, and who has been burnt by it. */
final class DragonSalt {
	/** How far inside what is seen to burn somebody has to stand: whoever stands on the edge of it is let off. */
	static final double LETS_OFF = 0.45;

	/** One stretch of it, and whoever it has burnt: it burns nobody twice. */
	private record Stretch(SaltFire fire, Set<UUID> burnt) {
	}

	private final WhiteDragon dragon;
	private final List<Stretch> set = new ArrayList<>();

	DragonSalt(final WhiteDragon dragon) {
		this.dragon = dragon;
	}

	void begin(final SaltFire fire) {
		this.set.add(new Stretch(fire, new HashSet<>()));
		this.tell(new SaltFirePayload(fire, false));
	}

	/** Whatever does not burn yet is not going to. */
	void quench(final long now) {
		for (Iterator<Stretch> left = this.set.iterator(); left.hasNext();) {
			SaltFire fire = left.next().fire();
			if (now - fire.begun() < fire.burns()) {
				left.remove();
				this.tell(new SaltFirePayload(fire, true));
			}
		}
	}

	private void tell(final SaltFirePayload payload) {
		for (ServerPlayer watcher : PlayerLookup.tracking(this.dragon)) {
			ServerPlayNetworking.send(watcher, payload);
		}
	}

	/** All there is of it now, burning or still to burn. */
	List<SaltFire> all() {
		return this.set.stream().map(Stretch::fire).toList();
	}

	void tick(final ServerLevel level) {
		long now = level.getGameTime();
		this.set.removeIf(each -> now - each.fire().begun() > each.fire().over());
		for (Stretch each : this.set) {
			SaltFire fire = each.fire();
			double tick = now - fire.begun();
			if (fire.lights(tick)) {
				this.dragon.fires().litUp(level, fire);
			}
			if (tick < fire.burns()) {
				continue;
			}
			double reach = fire.far();
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(fire.at(), fire.at()).inflate(reach, SaltFire.HIGH + 1.0, reach), DragonBlows::harms)) {
				if (!each.burnt().contains(victim.getUUID()) && this.burns(level, fire, victim, tick)) {
					each.burnt().add(victim.getUUID());
					this.burn(level, fire, victim);
				}
			}
		}
	}

	private boolean burns(final ServerLevel level, final SaltFire fire, final LivingEntity victim, final double tick) {
		double high = victim.getY() - fire.at().y;
		return high < SaltFire.HIGH && high > -2.0 && fire.burns(victim.getX(), victim.getZ(), tick, LETS_OFF) && !(victim instanceof Player player && RollService.dodging(player))
			&& !fire.shaded(level, victim, victim.getX(), victim.getY(), victim.getZ());
	}

	private void burn(final ServerLevel level, final SaltFire fire, final LivingEntity victim) {
		if (Blows.hurt(level, victim, level.damageSources().source(DragonFires.BURNT, this.dragon), fire.shape().harm, true)) {
			Vec3 away = victim.position().subtract(fire.at()).multiply(1.0, 0.0, 1.0);
			away = away.lengthSqr() < 1.0E-3 ? Vec3.ZERO : away.normalize().scale(0.25);
			victim.push(away.x, 0.42, away.z);
			victim.syncVelocity = true;
			this.dragon.harmed(victim);
		}
	}
}
