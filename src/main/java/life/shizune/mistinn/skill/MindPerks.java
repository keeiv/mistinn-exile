package life.shizune.mistinn.skill;

import life.shizune.mistinn.medical.Treatment;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

/**
 * The knacks and capstones of the two intellect roads. Medic: 熟手 (treatments go quicker), 藥理 (painkillers and the
 * injector last longer), 穩手 (the first hit in a treatment does not break it off), 急救 (a downed mate is got up
 * sooner) and the capstone 戰地醫師 (nothing but an attack of one's own breaks a treatment off, and each one done leaves
 * a moment's mending). Craft: 巧手 (repair kits mend more), 遠投 (throws carry further), 省料 (a throw now and then costs
 * nothing), 搜刮 (caches are searched sooner) and the capstone 百工 (a repair never wears a piece down).
 */
public final class MindPerks {
	public static final String QUICK = "medic_quick";
	public static final String DOSE = "medic_dose";
	public static final String STEADY = "medic_steady";
	public static final String AID = "medic_aid";
	public static final String FIELD = "medic_capstone";
	public static final String HANDY = "craft_handy";
	public static final String THROW = "craft_throw";
	public static final String SPARE = "craft_spare";
	public static final String SCAVENGE = "craft_scavenge";
	public static final String MASTER = "craft_capstone";

	/** 熟手: of a treatment's time, what is left. */
	public static final float QUICK_TIME = 0.85F;
	/** 藥理: how much longer the painkillers and the injector last. */
	public static final float DOSE_LASTS = 1.3F;
	/** 戰地醫師: the mending each finished treatment leaves, in ticks. */
	public static final int FIELD_MENDING = 60;
	/** 巧手: what a repair kit mends, against what it would. */
	public static final float HANDY_MENDS = 1.3F;
	/** 遠投: how much faster a throw leaves the hand. */
	public static final float THROW_SPEED = 1.2F;
	/** 省料: the chance a throw costs nothing. */
	public static final float SPARE_CHANCE = 0.2F;
	/** 急救 and 搜刮: how much faster a work a quarter shorter goes, four steps in every three ticks. */
	public static final float QUARTER_SHORTER_PACE = 4.0F / 3.0F;

	private MindPerks() {
	}

	private static boolean has(final Player player, final String id) {
		return SkillService.get(player).has(id);
	}

	/**
	 * 急救 and 搜刮: steps of progress this tick for a work that is a quarter shorter with the knack, one tick in three
	 * counting twice.
	 */
	private static int quarterShorter(final boolean knack, final long now) {
		return knack && now % 3L == 0L ? 2 : 1;
	}

	// ── Medic ──────────────────────────────────────────────────────

	/** 熟手: a treatment's time for this hunter, after intellect. */
	public static int treatmentTicks(final Player player, final int ticks) {
		return has(player, QUICK) ? Math.max(1, Math.round(ticks * QUICK_TIME)) : ticks;
	}

	/** 藥理: how long a painkiller's or the injector's effect lasts for this hunter. */
	public static int lasting(final Player player, final int ticks) {
		return has(player, DOSE) ? Math.round(ticks * DOSE_LASTS) : ticks;
	}

	/** 穩手: whether a hit this hunter takes mid-treatment lets the treatment go on, with {@code shrugged} hits let go already. */
	public static boolean steady(final Player player, final int shrugged) {
		return has(player, FIELD) || has(player, STEADY) && shrugged == 0;
	}

	/** 戰地醫師: whether a roll or slide leaves this hunter's treatment running. */
	public static boolean keepsTreating(final Player player) {
		return has(player, FIELD);
	}

	/** 戰地醫師: a treatment done; mending follows for a moment. Repairs are not treatments. */
	public static void treated(final ServerPlayer player, final ServerPlayer patient, final Treatment treatment) {
		if (treatment.heals()) {
			life.shizune.mistinn.trial.Bouts.mended(patient);
		}
		if (has(player, FIELD) && treatment.heals()) {
			patient.addEffect(new MobEffectInstance(MobEffects.REGENERATION, FIELD_MENDING, 1, false, true));
		}
	}

	/** 急救: steps of progress this tick on getting a downed mate up. */
	public static int rescue(final Player helper, final long now) {
		return quarterShorter(has(helper, AID), now);
	}

	/** 急救: whether this hunter's hands get a downed mate up a quarter sooner. */
	public static boolean quickHands(final Player helper) {
		return has(helper, AID);
	}

	// ── Craft ──────────────────────────────────────────────────────

	/** 巧手: what a repair kit mends for this hunter, out of {@code restore}. */
	public static int mends(final Player player, final int restore) {
		return has(player, HANDY) ? Math.round(restore * HANDY_MENDS) : restore;
	}

	/** 百工: whether this hunter's repairs keep a piece's maximum. */
	public static boolean keepsMax(final Player player) {
		return has(player, MASTER);
	}

	/** 遠投: how fast a throw of this hunter's leaves the hand. */
	public static float throwSpeed(final Player player, final float speed) {
		return has(player, THROW) ? speed * THROW_SPEED : speed;
	}

	/** 省料: whether this throw costs nothing. */
	public static boolean spares(final Player player) {
		return has(player, SPARE) && player.getRandom().nextFloat() < SPARE_CHANCE;
	}

	/** 搜刮: steps of searching this tick for a cache this hunter has open. */
	public static int search(final Player player, final long now) {
		return life.shizune.mistinn.trial.BoonSteps.search(player, quarterShorter(has(player, SCAVENGE), now), now);
	}
}
