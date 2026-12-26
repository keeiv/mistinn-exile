package life.shizune.mistinn.salt;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import life.shizune.mistinn.trial.Boon;
import life.shizune.mistinn.trial.Boons;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * 分鹽: a creature's salt goes to every hunter who drew its blood, not to whoever happened to strike last. The pot grows
 * with the hands that earned it, by less than a share each, so hunting together pays each hunter a little less a kill and
 * all of them more a night.
 */
public final class Spoils {
	/** How long after a blow the hunter who gave it still has a share: a minute. */
	public static final long REMEMBERED = 1200L;
	/** How near they must still be, in blocks. */
	public static final double NEAR = 64.0;
	/** How much the pot grows for each hunter past the first. */
	public static final float EACH = 0.5F;

	/** 鹹風: what a share is worth to whoever has it. */
	public static final float SALT_WIND = 1.3F;

	/** Who hurt each creature, and when they last did, in game time. */
	private static final Map<LivingEntity, Map<UUID, Long>> BLED = new WeakHashMap<>();

	private Spoils() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (taken > 0.0F && !(entity instanceof Player) && source.getEntity() instanceof ServerPlayer hunter) {
				BLED.computeIfAbsent(entity, struck -> new HashMap<>()).put(hunter.getUUID(), entity.level().getGameTime());
			}
		});
	}

	/** Pays every hunter with a share in this creature; {@code killer} always has one. */
	public static void pay(final ServerPlayer killer, final LivingEntity victim) {
		List<ServerPlayer> hunters = sharers(killer, victim, 0.0);
		int each = share(SaltService.rewardFor(victim), hunters.size());
		for (ServerPlayer hunter : hunters) {
			SaltService.reward(hunter, victim, Boons.has(hunter, Boon.SALT_WIND) ? Math.round(each * SALT_WIND) : each);
		}
	}

	/**
	 * Splits a prize of {@code whole} salt for this creature among those with a share in it and those within {@code beside}
	 * blocks of it, who may have held it off or kept the others standing; returns them all, {@code killer} first.
	 */
	public static List<ServerPlayer> split(final ServerPlayer killer, final LivingEntity victim, final int whole, final double beside) {
		List<ServerPlayer> hunters = sharers(killer, victim, beside);
		int each = share(whole, hunters.size());
		for (ServerPlayer hunter : hunters) {
			SaltService.add(hunter, each);
		}
		return hunters;
	}

	/** Leaves a thing where this creature fell, unless the world lets creatures leave nothing. */
	public static void leave(final ServerLevel level, final LivingEntity victim, final ItemStack stack) {
		if (level.getGameRules().get(GameRules.MOB_DROPS)) {
			victim.spawnAtLocation(level, stack);
		}
	}

	/** What each of {@code hunters} gets of what one hunter alone would. */
	public static int share(final int whole, final int hunters) {
		return Math.max(1, Math.round(whole * (1.0F + EACH * (hunters - 1)) / hunters));
	}

	/** Everyone who drew its blood lately and is still near, and anyone else within {@code beside} blocks of it; {@code killer} first. */
	public static List<ServerPlayer> sharers(final ServerPlayer killer, final LivingEntity victim, final double beside) {
		List<ServerPlayer> hunters = new ArrayList<>(List.of(killer));
		if (!(victim.level() instanceof ServerLevel level)) {
			return hunters;
		}
		Map<UUID, Long> blows = BLED.getOrDefault(victim, Map.of());
		for (ServerPlayer hunter : level.players()) {
			Long struck = blows.get(hunter.getUUID());
			double away = hunter.distanceToSqr(victim);
			boolean bled = struck != null && level.getGameTime() - struck <= REMEMBERED && away <= NEAR * NEAR;
			if (hunter != killer && hunter.isAlive() && !hunter.isSpectator() && (bled || away < beside * beside)) {
				hunters.add(hunter);
			}
		}
		return hunters;
	}
}
