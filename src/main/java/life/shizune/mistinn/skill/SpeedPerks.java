package life.shizune.mistinn.skill;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * The knacks and capstones of the two speed roads. Footwork: 輕身 (rolls cost less), 見切 (a roll's dodge lasts a tick
 * longer), 滑壘 (a slide carries further), 後手 (the cut after a roll that slips a blow goes deeper) and the capstone 流影
 * (a roll that slips a blow costs nothing). Stride: 長跑 (running tires less), 喘息 (breath comes back sooner and
 * faster), 躡足 (the feet are quieter), 霧裡人 (creatures see the hunter from less far) and the capstone 無聲 (crouched,
 * the hunter's own noises carry nowhere).
 */
public final class SpeedPerks {
	public static final String LIGHT = "footwork_light";
	public static final String READ = "footwork_read";
	public static final String SLIDE = "footwork_slide";
	public static final String COUNTER = "footwork_counter";
	public static final String FLOWING = "footwork_capstone";
	public static final String LONG_RUN = "stride_long";
	public static final String BREATH = "stride_breath";
	public static final String SOFT = "stride_soft";
	public static final String MIST = "stride_mist";
	public static final String SILENT = "stride_capstone";

	/** 輕身: of a roll's stamina, what is left. */
	public static final float LIGHT_COST = 0.8F;
	/** 見切: ticks more of dodge. */
	public static final int READ_TICKS = 1;
	/** 滑壘: a slide's reach, of what it was. */
	public static final float SLIDE_REACH = 1.3F;
	/** 後手: more on the cut after a slipped blow, if it comes within {@link #COUNTER_WINDOW} ticks. */
	public static final float COUNTER_BONUS = 0.3F;
	public static final int COUNTER_WINDOW = 30;
	/** 長跑: of running's stamina, what is left. */
	public static final float LONG_RUN_COST = 0.75F;
	/** 喘息: breath back faster, and the wait before it, of what it was. */
	public static final float BREATH_RATE = 1.2F;
	public static final float BREATH_DELAY = 0.75F;
	/** 躡足: how far the feet carry, of what they did. */
	public static final float SOFT_NOISE = 0.7F;
	/** 霧裡人: how far off a creature sees the hunter, of what it did. */
	public static final float MIST_SIGHT = 0.8F;

	/** When the hunter last slipped a blow in a roll, for 後手 and for 流影 once a roll. */
	private static final Map<UUID, Long> SLIPPED = new HashMap<>();
	private static final Map<UUID, Long> REFUNDED = new HashMap<>();

	private SpeedPerks() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			SLIPPED.clear();
			REFUNDED.clear();
		});
	}

	private static boolean has(final Player player, final String id) {
		return SkillService.get(player).has(id);
	}

	// ── Footwork ───────────────────────────────────────────────────

	/** 輕身: a roll's stamina for this hunter (the client asks too, before it rolls). */
	public static float rollCost(final Player player, final float cost) {
		return has(player, LIGHT) ? cost * LIGHT_COST : cost;
	}

	/** 見切: ticks of dodge a roll adds. */
	public static int dodgeTicks(final Player player) {
		return has(player, READ) ? READ_TICKS : 0;
	}

	/** 滑壘: how far a slide carries, of what it did (worked out on the client, which pushes the slide). */
	public static float slideReach(final Player player) {
		return has(player, SLIDE) ? SLIDE_REACH : 1.0F;
	}

	/** A blow passed through the hunter in a roll: 後手 readies, and 流影 hands the roll back, once a roll. */
	public static void slipped(final ServerPlayer player) {
		long now = player.level().getGameTime();
		if (has(player, COUNTER)) {
			SLIPPED.put(player.getUUID(), now);
		}
		if (has(player, FLOWING) && now - REFUNDED.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2) > RollService.COOLDOWN) {
			REFUNDED.put(player.getUUID(), now);
			StaminaService.restore(player, rollCost(player, StaminaService.ROLL));
		}
	}

	/** 後手: what the hunter's next blow gains after a slipped blow, spent as it is asked for. */
	public static float counter(final ServerPlayer player) {
		Long at = SLIPPED.remove(player.getUUID());
		return at != null && player.level().getGameTime() - at <= COUNTER_WINDOW ? COUNTER_BONUS : 0.0F;
	}

	// ── Stride ─────────────────────────────────────────────────────

	/** 長跑: a tick of running's stamina. */
	public static float sprintCost(final Player player, final float cost) {
		return has(player, LONG_RUN) ? cost * LONG_RUN_COST : cost;
	}

	/** 喘息: breath back each tick of recovery. */
	public static float breath(final Player player, final float rate) {
		return has(player, BREATH) ? rate * BREATH_RATE : rate;
	}

	/** 喘息: the wait before breath comes back. */
	public static int breathDelay(final Player player, final int ticks) {
		return has(player, BREATH) ? Math.round(ticks * BREATH_DELAY) : ticks;
	}

	/** 躡足 and 無聲: how far a noise of the hunter's own carries, of what it would. */
	public static double noise(final ServerPlayer hunter, final NoiseService.Noise noise) {
		if (!noise.muffled) {
			return 1.0;
		}
		if (hunter.isShiftKeyDown() && has(hunter, SILENT)) {
			return 0.0;
		}
		boolean feet = noise == NoiseService.Noise.SPRINT || noise == NoiseService.Noise.ROLL || noise == NoiseService.Noise.SLIDE;
		return feet && has(hunter, SOFT) ? SOFT_NOISE : 1.0;
	}

	/** 霧裡人: how far off a creature sees the hunter, of what it would. */
	public static double sight(final Player hunter) {
		return has(hunter, MIST) ? MIST_SIGHT : 1.0;
	}
}
