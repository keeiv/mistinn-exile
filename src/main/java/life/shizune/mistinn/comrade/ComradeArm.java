package life.shizune.mistinn.comrade;

import life.shizune.mistinn.registry.BowItems;
import life.shizune.mistinn.registry.ComradeItems;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

/** What one of those who come along may be asked to bring. */
public enum ComradeArm {
	BLADE("blade", WeaponStyle.SLASH, 3.4, true),
	GREATSWORD("greatsword", WeaponStyle.CLEAVE, 4.2, false),
	SPEAR("spear", WeaponStyle.THRUST, 4.6, false),
	DAGGER("dagger", WeaponStyle.FLURRY, 2.9, false),
	SCYTHE("scythe", WeaponStyle.REAP, 4.0, false),
	LONGSWORD("longsword", WeaponStyle.DRAW, 3.8, false),
	/** 弒神笛γ: struck with as a hammer is, and blown. */
	HORN("horn", null, 4.0, true),
	/** 獵弓, with arrows that go off where they strike. */
	BOW("bow", null, 22.0, false),
	/** 直刃 in one hand and a shield on the other arm. */
	SHIELD("shield", WeaponStyle.SLASH, 3.2, true);

	private static final ComradeArm[] ALL = values();
	public final String id;
	/** The branch it is of, or null for what no hunter has. */
	public final @Nullable WeaponStyle style;
	/** How far off they like to stand from whatever they strike with it. */
	public final double reach;
	/** Whether a blow can be met with it. */
	public final boolean guards;

	ComradeArm(final String id, final @Nullable WeaponStyle style, final double reach, final boolean guards) {
		this.id = id;
		this.style = style;
		this.reach = reach;
		this.guards = guards;
	}

	/** What is in the hand. */
	public Item item() {
		return switch (this) {
			case HORN -> ComradeItems.GODFELL_HORN;
			case BOW -> BowItems.HUNTING_BOWS.get(WeaponMaterial.LIBERATED);
			default -> MistinnItems.WEAPONS.get(this.style).get(WeaponMaterial.LIBERATED);
		};
	}

	public static ComradeArm of(final int index) {
		return ALL[Math.clamp(index, 0, ALL.length - 1)];
	}
}
