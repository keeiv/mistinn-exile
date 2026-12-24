package life.shizune.mistinn.skytow;

import life.shizune.mistinn.skill.Masteries;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.HeavyNumbers;
import life.shizune.mistinn.weapon.HeavyService.Kind;
import life.shizune.mistinn.weapon.HeavyService.Shape;
import life.shizune.mistinn.weapon.SpecialWeapon;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A full heavy blow guided by one or two skytow bugs. The silk changes where the weapon reaches, keeping the
 * weight of the blow and the moment the weapon meets its mark. A relic with a heavy blow of its own keeps it.
 */
public enum SilkArt {
	/** 剪雨: a wide sweep that cuts incoming arrows as well. */
	SHEAR(WeaponStyle.SLASH, 1, 7, Kind.ARC, 220, 1.0, 0.0, 0.95, 0.0, 0.0, 0.0),
	/** 垂錨: two bugs carry the fall of the blade, shaking the ground under its tip. */
	ANCHOR(WeaponStyle.CLEAVE, 2, 12, Kind.ARC, 60, 2.0, 0.0, 1.2, 0.0, 0.0, 2.4),
	/** 穿霧: a long straight stitch, scarcely wider than the spear. */
	PIERCE(WeaponStyle.THRUST, 1, 9, Kind.LINE, 0, 5.0, 0.9, 1.0, 0.0, 0.0, 0.0),
	/** 折燕: the second cut draws the hunter back out of reach. */
	RETURN(WeaponStyle.FLURRY, 1, 6, Kind.ARC, 120, 1.0, 0.0, 0.65, 0.0, 0.0, 0.0),
	/** 震灘: the hammer sends a ring out past the hunter's back. */
	BREAKER(WeaponStyle.SMASH, 2, 11, Kind.RING, 360, 4.8, 0.0, 0.9, 0.0, 1.0, 0.0),
	/** 攬潮: a net ahead that draws the far ranks to the hook. */
	GATHER(WeaponStyle.REAP, 2, 10, Kind.ARC, 150, 3.0, 0.0, 0.95, 4.6, 0.0, 0.0);

	private final WeaponStyle style;
	private final int bugs;
	private final int seconds;
	private final Shape shape;
	private final String key;

	SilkArt(final WeaponStyle style, final int bugs, final int seconds, final Kind kind, final int arc, final double reach,
		final double width, final double share, final double pull, final double knockback, final double impact) {
		this.style = style;
		this.bugs = bugs;
		this.seconds = seconds;
		Shape plain = HeavyNumbers.shape(style, null);
		this.shape = new Shape(kind, arc, reach, width, plain.hits(), share, pull, knockback, impact, plain.strikeTicks(), plain.contact());
		this.key = "skytow.mistinn.art." + style.id;
	}

	public int bugs() {
		return this.bugs;
	}

	public int seconds() {
		return this.seconds;
	}

	public Shape shape() {
		return this.shape;
	}

	public String key() {
		return this.key;
	}

	public WeaponStyle style() {
		return this.style;
	}

	/** The full heavy blow must be paid for. A movement pull's cheaper cost does not apply. */
	public static boolean rested(final Player hunter) {
		return StaminaService.has(hunter, HeavyNumbers.cost(hunter.getMainHandItem(), 1.0F) * Masteries.heavyCost(hunter));
	}

	/** The art the hunter is winding up, whether or not the case has enough bugs yet. */
	public static @Nullable SilkArt winding(final Player hunter) {
		if (!hunter.isUsingItem() || hunter.getUsedItemHand() != InteractionHand.MAIN_HAND || !hunter.onGround() || hunter.isShiftKeyDown()) {
			return null;
		}
		ItemStack weapon = hunter.getMainHandItem();
		if (!ItemStack.isSameItemSameComponents(hunter.getUseItem(), weapon) || hunter.getCooldowns().isOnCooldown(weapon)) {
			return null;
		}
		return of(weapon);
	}

	public static @Nullable SilkArt of(final ItemStack weapon) {
		WeaponStyle style = WeaponStyle.of(weapon);
		if (style == null || SpecialWeapon.of(weapon) != null) {
			return null;
		}
		return switch (style) {
			case SLASH -> SHEAR;
			case CLEAVE -> ANCHOR;
			case THRUST -> PIERCE;
			case FLURRY -> RETURN;
			case SMASH -> BREAKER;
			case REAP -> GATHER;
			// its own is drawn out of the scabbard, not out of a charge
			case DRAW -> null;
		};
	}
}
