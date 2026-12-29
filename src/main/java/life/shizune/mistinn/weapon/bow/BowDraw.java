package life.shizune.mistinn.weapon.bow;

import life.shizune.mistinn.awakening.HeadStart;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.UsableBody;
import life.shizune.mistinn.mixin.UseTimeAccessor;
import life.shizune.mistinn.path.Floored;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.Stat;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 拉弓: a hunting bow is drawn in three stages, each harder and straighter than the one before. Past the last the arms
 * hold for a moment and then begin to pay for it. The numbers of it, the same on both sides.
 */
public final class BowDraw {
	/** The last stage. */
	public static final int FULL = 3;
	/** Ticks a whole hunter with an ordinary bow draws to reach each stage. */
	private static final int[] TICKS = {0, 8, 18, 32};
	/** What an arrow loosed at each stage does, of what the bow does. */
	private static final float[] POWER = {0.0F, 0.45F, 1.0F, 1.7F};
	/** How fast it leaves the string, and how far it strays. */
	private static final float[] SPEED = {0.0F, 2.0F, 2.8F, 3.5F};
	private static final float[] SPREAD = {0.0F, 1.0F, 0.5F, 0.15F};
	/** The breath it takes to let one go. */
	private static final float[] BREATH = {0.0F, 4.0F, 7.0F, 11.0F};
	/** How long a full draw is held for nothing, in ticks, and what each tick after costs. */
	public static final int STEADY = 12;
	public static final float STRAIN = 0.8F;
	/** How far an arm that has begun to shake throws the arrow off, at worst, and after how many ticks of it. */
	public static final float SHAKE = 3.0F;
	public static final int SHAKEN = 60;
	/** Ticks after an arrow before the next can be drawn. */
	public static final int RECOVERY = 6;
	/** What a bow of nothing much does with a second-stage arrow; its material adds to it. */
	private static final double DAMAGE = 5.2;
	/** Between these, in blocks from the hunter, an arrow bites deepest. */
	public static final double NEAR = 7.0;
	public static final double FAR = 14.0;
	public static final float BITE = 1.25F;
	/** Nearer than the first it has not straightened yet, past the second there is little behind it; what it does there. */
	private static final double CRAMPED = 3.5;
	private static final double SPENT = 22.0;
	private static final float SHORT = 0.7F;
	private static final float TIRED = 0.65F;
	/** How far a bow comes back in the saddle, with nothing to set the feet against, and how much wider its arrows stray. */
	private static final int ASTRIDE = 2;
	private static final float UNSTEADY = 2.0F;
	/** What is left of the pace with the worse arm all but gone. */
	private static final float LAMED = 0.55F;

	private BowDraw() {
	}

	/** The ticks of an ordinary draw to this stage. */
	public static int ticks(final int stage) {
		return TICKS[stage];
	}

	public static float power(final int stage) {
		return POWER[stage];
	}

	public static float speed(final int stage) {
		return SPEED[stage];
	}

	public static float breath(final int stage) {
		return BREATH[stage];
	}

	/** What the way it has come makes of an arrow's blow: most at a middling distance, less too near and too far. */
	public static float bite(final double blocks) {
		if (blocks < NEAR) {
			return Mth.clampedLerp((float) ((blocks - CRAMPED) / (NEAR - CRAMPED)), SHORT, BITE);
		}
		return Mth.clampedLerp((float) ((blocks - FAR) / (SPENT - FAR)), BITE, TIRED);
	}

	/** What a second-stage arrow off a bow of this material does. */
	public static double damage(final WeaponMaterial material) {
		return DAMAGE + material.bonus;
	}

	/** How quickly this hunter draws: speed as with any weapon, the worse of the two arms, the bow's own temper, and the silk if it has them. */
	public static float pace(final Player hunter, final ItemStack bow) {
		Body body = UsableBody.of(hunter);
		float arm = Math.min(UsableBody.share(hunter, body, BodyPart.LEFT_ARM), UsableBody.share(hunter, body, BodyPart.RIGHT_ARM));
		return (float) SkillService.swingScale(SkillService.stat(hunter, Stat.SPEED)) * (LAMED + (1.0F - LAMED) * arm) * HuntingBowItem.temper(bow).pace()
			* (BowLeap.aloft(hunter) ? BowLeap.PACE : 1.0F);
	}

	/** Ticks after an arrow before this hunter can take the string again. */
	public static int recovery(final Player hunter) {
		return BowLeap.aloft(hunter) ? BowLeap.RECOVERY : RECOVERY;
	}

	/** Counts what has been drawn so far as {@code factor} times as many ticks: a pace that changes must not move the string. */
	static void keep(final Player hunter, final float factor) {
		if (drawing(hunter)) {
			int whole = hunter.getUseItem().getUseDuration(hunter);
			((UseTimeAccessor) hunter).mistinn$useItemRemaining(whole - Math.round(hunter.getTicksUsingItem() * factor));
		}
	}

	/** Whether this hunter is on the back of something with legs of its own. */
	public static boolean astride(final Player hunter) {
		return hunter.getVehicle() instanceof LivingEntity;
	}

	/** The last stage this hunter's arms get to now. */
	public static int most(final Player hunter) {
		return astride(hunter) ? ASTRIDE : FULL;
	}

	/** How far the bow in this hunter's hands is drawn after {@code held} ticks, in ticks of an ordinary draw. In the saddle it stops short, and is held there for nothing. */
	public static float drawn(final Player hunter, final ItemStack bow, final float held) {
		float drawn = held * pace(hunter, bow) + HeadStart.of(hunter, held) * TICKS[FULL];
		return astride(hunter) ? Math.min(drawn, TICKS[ASTRIDE]) : drawn;
	}

	/** The same for the bow being drawn now, or 0. */
	public static float drawn(final Player hunter, final float partial) {
		return drawing(hunter) ? drawn(hunter, hunter.getUseItem(), hunter.getTicksUsingItem() + partial) : 0.0F;
	}

	public static boolean drawing(final Player hunter) {
		return hunter.isUsingItem() && hunter.getUseItem().getItem() instanceof HuntingBowItem;
	}

	/** How much of a full draw is behind the string now, 0 to 1. */
	public static float share(final Player hunter) {
		return Math.min(1.0F, drawn(hunter, 0.0F) / TICKS[FULL]);
	}

	/** The stage a draw has come to; 0 while there is nothing in it yet. */
	public static int stage(final float drawn) {
		int stage = 0;
		while (stage < FULL && drawn >= TICKS[stage + 1]) {
			stage++;
		}
		return stage;
	}

	/** Ticks a full draw has been held past what the arms bear for nothing, or 0. */
	public static float strained(final ItemStack bow, final float drawn) {
		return Math.max(0.0F, drawn - TICKS[FULL] - STEADY * HuntingBowItem.temper(bow).steady());
	}

	/** How far an arrow strays now, as the game counts it. */
	public static float spread(final Player hunter, final ItemStack bow, final int stage, final float drawn) {
		return (SPREAD[stage] + SHAKE * Math.min(1.0F, strained(bow, drawn) / SHAKEN)) * (astride(hunter) ? UNSTEADY : 1.0F);
	}

	/** Whether the hunter cannot take the string now, whatever is on it. */
	public static boolean refused(final Player hunter) {
		if (Floored.bound(hunter) || BowLeap.spent(hunter)) {
			return true;
		}
		if (!StaminaService.applies(hunter)) {
			return false;
		}
		boolean busy = hunter.level().isClientSide() ? HeavyService.clientBusy.getAsBoolean() : RollService.dodging(hunter);
		return busy || StaminaService.get(hunter) <= 0.0F;
	}
}
