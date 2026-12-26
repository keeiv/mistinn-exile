package life.shizune.mistinn.skill;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.enemy.Foes;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.keeper.Keeper;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The knacks and capstones of the two strength roads. The blade road: 快刀 (light hits cost less stamina), 斬鐵 (weapons
 * wear slower), 破綻 (a staggered foe takes more), 收刀 (a kill gives breath back) and the capstone 連刃 (light hits on
 * one foe in a row go in deeper and deeper). The heavy road: 蓄勢 (a heavy blow charges sooner), 餘勁 (a heavy blow that
 * lands gives breath back), 崩山 (a full charge staggers longer), 破甲 (heavy blows go past some armour) and the capstone
 * 斷嶽 (a full charge rocks the foes round the one it hits).
 *
 * The bonuses to damage share one bucket and add, so they never multiply into each other; 後手 from the footwork road
 * joins the same bucket.
 */
public final class StrengthPerks {
	public static final String QUICK = "blade_quick";
	public static final String KEEN = "blade_keen";
	public static final String OPENING = "blade_opening";
	public static final String RECOVER = "blade_recover";
	public static final String CHAIN = "blade_capstone";
	public static final String WIND_UP = "heavy_wind_up";
	public static final String REBOUND = "heavy_rebound";
	public static final String AVALANCHE = "heavy_avalanche";
	public static final String ARMOUR_BREAK = "heavy_armour_break";
	public static final String SPLITTER = "heavy_capstone";

	/** 快刀: of a light hit's stamina, what is left. */
	public static final float QUICK_COST = 0.75F;
	/** 斬鐵: of a weapon's wear, what is left. */
	public static final float KEEN_WEAR = 0.7F;
	/** 破綻: more on a staggered foe. */
	public static final float OPENING_BONUS = 0.2F;
	/** 收刀: stamina back for a kill. */
	public static final float RECOVER_STAMINA = 8.0F;
	/** 連刃: more for each light hit in a row, up to {@link #CHAIN_MAX}; the row breaks after {@link #CHAIN_GAP} ticks. */
	public static final float CHAIN_STEP = 0.08F;
	public static final float CHAIN_MAX = 0.4F;
	public static final int CHAIN_GAP = 40;
	/** 蓄勢: of a heavy blow's charge time, what is left. */
	public static final float WIND_UP_TIME = 0.85F;
	/** 餘勁: stamina back when a heavy blow lands. */
	public static final float REBOUND_STAMINA = 6.0F;
	/** 崩山: a full charge's stagger, of what it was. */
	public static final float AVALANCHE_STAGGER = 1.5F;
	/** 破甲: the share of the foe's armour a heavy blow goes past. */
	public static final float ARMOUR_IGNORED = 0.25F;
	/** 斷嶽: how far round the struck foe others are rocked, and for how long. */
	public static final double SPLITTER_REACH = 3.0;
	public static final int SPLITTER_STAGGER = 8;

	/** A light hit in a row: on whom, how many so far, and when the last landed. */
	private record Chain(UUID target, int count, long at) {
	}

	private static final Map<UUID, Chain> CHAINS = new HashMap<>();
	/** Set while a heavy blow is landing, so it is not counted as a light hit. */
	private static final ThreadLocal<Boolean> HEAVY = ThreadLocal.withInitial(() -> false);

	private StrengthPerks() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> CHAINS.clear());
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			ServerPlayer player = meleeHunter(source);
			if (player != null && entity != player && has(player, RECOVER)) {
				StaminaService.restore(player, RECOVER_STAMINA);
			}
		});
	}

	private static boolean has(final Player player, final String id) {
		return SkillService.get(player).has(id);
	}

	/** The hunter behind a blow of their own hand, or null for anything else (an arrow, a fall, another's blow). */
	private static @org.jspecify.annotations.Nullable ServerPlayer meleeHunter(final DamageSource source) {
		if (Blows.byHand(source) && source.getEntity() instanceof ServerPlayer player) {
			return player;
		}
		return null;
	}

	// ── The blade road ─────────────────────────────────────────────

	/** 快刀: a light swing's stamina for this hunter. */
	public static float swingCost(final Player player, final float cost) {
		return has(player, QUICK) ? cost * QUICK_COST : cost;
	}

	/** 斬鐵: wear a weapon takes in this hunter's hands, a share of it rounded by chance. */
	public static int weaponWear(final ServerPlayer player, final ItemStack stack, final int amount) {
		if (amount <= 0 || WeaponStyle.of(stack) == null || !has(player, KEEN)) {
			return amount;
		}
		return Masteries.units(amount * KEEN_WEAR, player.getRandom().nextFloat());
	}

	/** Whether the foe is rocked back on its heels: a staggered creature, a keeper broken out of its guard, or a great beast down. */
	public static boolean staggered(final LivingEntity target) {
		if (target instanceof Keeper keeper) {
			return keeper.staggered();
		}
		if (target instanceof life.shizune.mistinn.hunt.GreatBeast beast) {
			return life.shizune.mistinn.hunt.BeastTrips.tripped(beast);
		}
		return target instanceof Mob mob && StaggerService.staggered(mob);
	}

	/**
	 * A blow of the hunter's own hand about to land: 破綻 on a staggered foe, and 連刃 for a light hit in a row, in one
	 * bucket that adds. Counts the row as it goes.
	 */
	public static float blow(final LivingEntity target, final DamageSource source, final float amount) {
		ServerPlayer player = meleeHunter(source);
		if (amount <= 0.0F || player == null || target == player || SlideService.kicking()
			|| life.shizune.mistinn.forge.Liberation.letting()) {
			return amount;
		}
		float bonus = 0.0F;
		if (has(player, OPENING) && staggered(target)) {
			bonus += OPENING_BONUS;
		}
		if (!HEAVY.get() && has(player, CHAIN)) {
			bonus += chain(player, target);
		}
		// 後手, from the footwork road: the cut after a slipped blow
		bonus += SpeedPerks.counter(player);
		// 熱血, from the blood road: with the body nearly spent
		bonus += BodyPerks.fury(player);
		// and what the hardest challenges taught
		bonus += life.shizune.mistinn.trial.BoonBlows.bonus(player, target);
		return amount * (1.0F + bonus);
	}

	/** 連刃: counts a light hit on {@code target} and gives what the row it is in adds. */
	private static float chain(final ServerPlayer player, final LivingEntity target) {
		long now = player.level().getGameTime();
		Chain before = CHAINS.get(player.getUUID());
		if (before != null && before.at() == now && !before.target().equals(target.getUUID())) {
			// the same swing still, sweeping over whoever stands close: the row goes on with the one it was meant for
			return 0.0F;
		}
		int count = before != null && before.target().equals(target.getUUID()) && now - before.at() <= CHAIN_GAP ? before.count() + 1 : 0;
		CHAINS.put(player.getUUID(), new Chain(target.getUUID(), count, now));
		return Math.min(CHAIN_MAX, CHAIN_STEP * count);
	}

	/** How many light hits in a row the hunter has on their current foe (for tests); 0 for the first. */
	public static int chainCount(final ServerPlayer player) {
		Chain chain = CHAINS.get(player.getUUID());
		return chain == null || player.level().getGameTime() - chain.at() > CHAIN_GAP ? 0 : chain.count();
	}

	// ── The heavy road ─────────────────────────────────────────────

	/** 蓄勢: a heavy blow's charge time for this hunter. */
	public static float chargeTime(final Player player, final float ticks) {
		return has(player, WIND_UP) ? ticks * WIND_UP_TIME : ticks;
	}

	/** Runs a heavy blow's landing, so its hits are not taken for light ones. */
	public static boolean heavy(final java.util.function.BooleanSupplier landing) {
		HEAVY.set(true);
		try {
			return landing.getAsBoolean();
		} finally {
			HEAVY.set(false);
		}
	}

	/** Whether what is landing now is a heavy blow. */
	public static boolean heavying() {
		return HEAVY.get();
	}

	/** 崩山: how long a full charge staggers, for this hunter. */
	public static int staggerTicks(final Player player, final int ticks) {
		return has(player, AVALANCHE) ? Math.round(ticks * AVALANCHE_STAGGER) : ticks;
	}

	/** 破甲: a heavy blow's damage, raised by what the armour it goes past would have taken. */
	public static float armourBreak(final ServerPlayer player, final LivingEntity target, final DamageSource source, final float amount) {
		if (amount <= 0.0F || !has(player, ARMOUR_BREAK)) {
			return amount;
		}
		float armour = target.getArmorValue();
		if (armour <= 0.0F) {
			return amount;
		}
		float toughness = (float) target.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
		float through = CombatRules.getDamageAfterAbsorb(target, amount, source, armour, toughness);
		float lighter = CombatRules.getDamageAfterAbsorb(target, amount, source, armour * (1.0F - ARMOUR_IGNORED), toughness);
		return through <= 0.0F ? amount : amount * lighter / through;
	}

	/** 餘勁: a heavy blow landed on something. */
	public static void landed(final ServerPlayer player) {
		if (has(player, REBOUND)) {
			StaminaService.restore(player, REBOUND_STAMINA);
		}
	}

	/** 斷嶽: a full charge struck {@code target}; the other creatures round it are rocked back too, away from it. */
	public static int split(final ServerPlayer player, final LivingEntity target) {
		if (!has(player, SPLITTER) || !(player.level() instanceof ServerLevel level)) {
			return 0;
		}
		int rocked = 0;
		for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(target.position(), target.position()).inflate(SPLITTER_REACH, 1.5, SPLITTER_REACH),
			mob -> mob != target && mob.isAlive() && Foes.is(mob) && StaggerService.staggers(mob)
				&& mob.distanceTo(target) <= SPLITTER_REACH)) {
			Vec3 away = mob.position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
			StaggerService.stagger(mob, SPLITTER_STAGGER, away.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : away.normalize());
			rocked++;
		}
		return rocked;
	}
}
