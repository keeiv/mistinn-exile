package life.shizune.mistinn.rift;

import java.util.HashSet;
import java.util.Set;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;

/**
 * 血池: the pools a rift leaves on its scar are its blood, and its creatures know it. One of them standing in a pool of
 * a scar mends, a little each second, and the water round it gives up a red light as it does. A walker or hound brought
 * low that reaches a pool comes back out of it whole, given time: a hunter does best to fight them away from the water,
 * or keep them from it.
 */
public final class BloodPools {
	/** How much a creature mends each second in a pool, and how far round each hunter the pools are watched. */
	public static final float MENDS = 1.0F;
	private static final double WATCHED = 48.0;
	private static final DustParticleOptions LIGHT = new DustParticleOptions(0xB0141A, 1.2F);

	private BloodPools() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(BloodPools::tick);
	}

	private static void tick(final MinecraftServer server) {
		if (server.getTickCount() % 20 != 0) {
			return;
		}
		ServerLevel level = server.overworld();
		Set<Mob> seen = new HashSet<>();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.level() != level) {
				continue;
			}
			for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(WATCHED),
				m -> m instanceof RiftTouched && m.isInWater() && m.isAlive() && m.getHealth() < m.getMaxHealth())) {
				if (seen.add(mob) && scarred(server, mob)) {
					mend(level, mob);
				}
			}
		}
	}

	/** Whether a creature stands on a rift's scar. */
	private static boolean scarred(final MinecraftServer server, final Mob mob) {
		Domain domain = DomainService.at(server, mob.getX(), mob.getZ());
		return domain != null && domain.kind() == Domain.Kind.RIFT && domain.phase() == Domain.Phase.SCAR;
	}

	/** It mends, and the water round it lights red. */
	private static void mend(final ServerLevel level, final Mob mob) {
		mob.heal(MENDS);
		level.sendParticles(LIGHT, mob.getX(), mob.getY() + 0.2, mob.getZ(), 8, mob.getBbWidth() * 0.6, 0.1, mob.getBbWidth() * 0.6, 0.0);
		if (level.getRandom().nextInt(4) == 0) {
			level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.HOSTILE, 0.5F, 0.5F);
		}
	}
}
