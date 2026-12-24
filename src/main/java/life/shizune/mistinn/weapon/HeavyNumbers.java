package life.shizune.mistinn.weapon;

import life.shizune.mistinn.awakening.HeadStart;
import life.shizune.mistinn.body.UsableBody;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.SlideService;
import life.shizune.mistinn.skill.Stat;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import static life.shizune.mistinn.weapon.HeavyService.BURST;
import static life.shizune.mistinn.weapon.HeavyService.CLEAVE;
import static life.shizune.mistinn.weapon.HeavyService.FLURRY;
import static life.shizune.mistinn.weapon.HeavyService.REAP;
import static life.shizune.mistinn.weapon.HeavyService.Refusal;
import static life.shizune.mistinn.weapon.HeavyService.SLASH;
import static life.shizune.mistinn.weapon.HeavyService.SMASH;
import static life.shizune.mistinn.weapon.HeavyService.STRENGTH_PER_POINT;
import static life.shizune.mistinn.weapon.HeavyService.Shape;
import static life.shizune.mistinn.weapon.HeavyService.THRUST;
import static life.shizune.mistinn.weapon.HeavyService.TOLL;
import static life.shizune.mistinn.weapon.HeavyService.clientBusy;

/** A heavy blow's numbers: its shape, how long it charges, what it deals and costs, and why it may be refused. */
public final class HeavyNumbers {
	private HeavyNumbers() {
	}

	public static Shape shape(final WeaponStyle style, final @Nullable SpecialWeapon special) {
		if (special == SpecialWeapon.LANTERN_STAFF) {
			return BURST;
		}
		if (special == SpecialWeapon.TIDE_MAUL) {
			return TOLL;
		}
		return switch (style) {
			case FLURRY -> FLURRY;
			case SLASH -> SLASH;
			case THRUST -> THRUST;
			case REAP -> REAP;
			case SMASH -> SMASH;
			case CLEAVE -> CLEAVE;
			// it is never charged; what asks all the same is told what its nearest kin does
			case DRAW -> SLASH;
		};
	}

	/** Ticks to a full charge for this hunter: speed makes it quicker, as it does every swing. */
	public static int chargeTicks(final Player player, final WeaponStyle style) {
		float ticks = style.chargeTicks / (float) SkillService.swingScale(SkillService.stat(player, Stat.SPEED));
		return Math.max(4, Math.round(life.shizune.mistinn.skill.StrengthPerks.chargeTime(player, ticks)));
	}

	/** Share of a full charge after holding for {@code ticks}. */
	public static float charge(final Player player, final WeaponStyle style, final float ticks) {
		return Mth.clamp(ticks / chargeTicks(player, style) + HeadStart.of(player, ticks), 0.0F, 1.0F);
	}

	/** Ticks this hunter has to hold the charge they are in until it is full: fewer with a head start. */
	public static int fullAt(final Player player, final WeaponStyle style) {
		return Math.max(1, Mth.ceil(chargeTicks(player, style) * (1.0F - HeadStart.of(player, player.getTicksUsingItem()))));
	}

	public static double heavyScale(final int strength) {
		return 1.0 + STRENGTH_PER_POINT * strength;
	}

	/** A heavy blow's damage from the hunter's attack (weapon and strength included). */
	public static double damage(final double attack, final float charge, final int strength) {
		return attack * (1.0 + charge) * heavyScale(strength);
	}

	/** 霧燈杖: the burst burns with the mind, not the arm. */
	public static double burstDamage(final int intellect, final float charge) {
		return (6.0 + intellect) * (1.0 + charge);
	}

	/** Stamina a heavy blow costs: the swing's, and as much again at a full charge. */
	public static float cost(final ItemStack stack, final float charge) {
		return StaminaService.swingCost(stack) * (1.0F + charge);
	}

	public static Refusal refusal(final Player player, final ItemStack stack) {
		WeaponStyle style = WeaponStyle.of(stack);
		if (style == null || style == WeaponStyle.DRAW) {
			// a long sword's own moves are never charged
			return Refusal.NOT_A_WEAPON;
		}
		// a hunter on the ground, or held in a finisher, cannot swing at all
		if (life.shizune.mistinn.path.Floored.bound(player)) {
			return Refusal.BUSY;
		}
		SpecialWeapon special = SpecialWeapon.of(stack);
		if (special != null && !special.fits(player)) {
			return Refusal.UNFIT;
		}
		if (!StaminaService.applies(player)) {
			return Refusal.NONE;
		}
		if (StaminaService.get(player) <= 0.0F) {
			return Refusal.NO_STAMINA;
		}
		boolean busy = player.level().isClientSide() ? clientBusy.getAsBoolean() : RollService.dodging(player) || SlideService.sliding(player);
		if (busy) {
			return Refusal.BUSY;
		}
		if (!UsableBody.swings(player)) {
			return Refusal.NO_ARMS;
		}
		return Refusal.NONE;
	}
}
