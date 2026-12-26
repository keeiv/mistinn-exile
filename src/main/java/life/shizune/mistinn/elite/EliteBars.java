package life.shizune.mistinn.elite;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.nemesis.NemesisService;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** The bars at the top of the screen that show an elite's life, for the hunters near it while it fights. */
public final class EliteBars {
	/** Hunters this near an elite that is fighting see its bar. */
	public static final double REACH = 24.0;

	private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();

	private EliteBars() {
	}

	/** Brings the elite's bar up to date. It goes up once the elite is after a hunter or one has struck it. */
	static void show(final ServerLevel level, final Mob mob) {
		boolean fights = mob.getTarget() instanceof Player || mob.getLastHurtByPlayer() != null;
		ServerBossEvent bar = BARS.get(mob.getUUID());
		if (bar == null) {
			if (!fights) {
				return;
			}
			bar = new ServerBossEvent(UUID.randomUUID(), mob.getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
			BARS.put(mob.getUUID(), bar);
		}
		// it may become a hunter's nemesis with its bar already up
		Component tally = NemesisService.tally(mob);
		bar.setName(tally != null ? tally : mob.getDisplayName());
		bar.setColor(tally != null ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
		bar.setProgress(Mth.clamp(mob.getHealth() / mob.getMaxHealth(), 0.0F, 1.0F));
		for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
			if (player.level() != level) {
				bar.removePlayer(player);
			}
		}
		for (ServerPlayer player : level.players()) {
			boolean sees = fights && player.isAlive() && !player.isSpectator() && player.distanceToSqr(mob) < REACH * REACH;
			if (sees && !bar.getPlayers().contains(player)) {
				bar.addPlayer(player);
			} else if (!sees && bar.getPlayers().contains(player)) {
				bar.removePlayer(player);
			}
		}
	}

	/** Takes down the bars of every elite not in {@code fighting}: the dead, the despawned, the unloaded. */
	static void keepOnly(final Set<UUID> fighting) {
		BARS.entrySet().removeIf(entry -> {
			if (fighting.contains(entry.getKey())) {
				return false;
			}
			entry.getValue().removeAllPlayers();
			return true;
		});
	}

	/** Takes down this elite's bar. */
	static void drop(final Mob mob) {
		ServerBossEvent bar = BARS.remove(mob.getUUID());
		if (bar != null) {
			bar.removeAllPlayers();
		}
	}

	/** Takes them all down, as the world closes. */
	static void clear() {
		BARS.values().forEach(ServerBossEvent::removeAllPlayers);
		BARS.clear();
	}

	/** The bar an elite's life shows on, if it has had one, for tests. */
	public static @Nullable ServerBossEvent of(final Mob mob) {
		return BARS.get(mob.getUUID());
	}
}
