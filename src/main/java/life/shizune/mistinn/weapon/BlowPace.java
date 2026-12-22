package life.shizune.mistinn.weapon;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import org.jspecify.annotations.Nullable;

/**
 * 各自的節奏: the grace a creature gets after a blow counts against the hunter who dealt it, and no one else. The game
 * gives it half a second in which nothing weaker lands, whoever strikes: every other cut of a dagger was swallowed, and
 * six hunters around a keeper hurt it hardly more than two. Between hunters themselves the game's own rule stands.
 */
public final class BlowPace {
	/** Ticks before the same hunter's next light blow lands on the same creature, as the game has it. */
	public static final int GRACE = 10;
	/** The same for a dagger, just under its own pace: its cuts follow each other faster than the grace. */
	public static final int DAGGER_GRACE = 6;

	/** When each hunter's last blow landed on a creature, in game time. */
	private static final Map<LivingEntity, Map<UUID, Long>> LANDED = new WeakHashMap<>();

	private BlowPace() {
	}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			ServerPlayer hunter = hunter(entity, source);
			if (hunter != null && ready(entity, hunter)) {
				entity.damageCooldownTime = 0;
			}
			return true;
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			ServerPlayer hunter = hunter(entity, source);
			// what lands within the grace only tops the last blow up: the count goes on from that one
			if (hunter != null && ready(entity, hunter)) {
				LANDED.computeIfAbsent(entity, struck -> new HashMap<>()).put(hunter.getUUID(), entity.level().getGameTime());
			}
		});
	}

	private static boolean ready(final LivingEntity entity, final ServerPlayer hunter) {
		Long last = LANDED.getOrDefault(entity, Map.of()).get(hunter.getUUID());
		int grace = WeaponStyle.of(hunter.getMainHandItem()) == WeaponStyle.FLURRY ? DAGGER_GRACE : GRACE;
		return last == null || entity.level().getGameTime() - last >= grace;
	}

	/** The hunter whose own hand struck a creature, or whose shot did; null for anything else. */
	private static @Nullable ServerPlayer hunter(final LivingEntity entity, final DamageSource source) {
		if (entity instanceof Player || !(source.getEntity() instanceof ServerPlayer player)) {
			return null;
		}
		return source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() == player || source.getDirectEntity() instanceof Projectile ? player : null;
	}
}
