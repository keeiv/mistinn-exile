package life.shizune.mistinn.comrade;

import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

/** What one of those who come along may be asked to bring. */
public enum ComradeArm {
	BLADE("blade", WeaponStyle.SLASH, 3.4, 11.0F, true),
	GREATSWORD("greatsword", WeaponStyle.CLEAVE, 4.2, 19.0F, false),
	SPEAR("spear", WeaponStyle.THRUST, 4.6, 12.0F, false),
	DAGGER("dagger", WeaponStyle.FLURRY, 2.9, 10.0F, false),
	SCYTHE("scythe", WeaponStyle.REAP, 4.0, 14.0F, false),
	LONGSWORD("longsword", WeaponStyle.DRAW, 3.8, 12.0F, false),
	/** 弒神笛γ: struck with as a hammer is, and blown. */
	HORN("horn", null, 4.0, 19.0F, false),
	/** 獵弓, with arrows that go off where they strike. */
	BOW("bow", null, 22.0, 9.0F, false),
	/** 直刃 in one hand and a shield on the other arm. */
	SHIELD("shield", WeaponStyle.SLASH, 3.2, 11.0F, true);

	private static final ComradeArm[] ALL = values();
	public final String id;
	/** The branch it is of, or null for what no hunter has. */
	public final @Nullable WeaponStyle style;
	/** How far off they like to stand from whatever they strike with it. */
	public final double reach;
	/** What a blow with it takes of their breath, the same as it takes of a hunter's. */
	public final float price;
	/** Whether a blow can be met with it. */
	public final boolean guards;

	ComradeArm(final String id, final @Nullable WeaponStyle style, final double reach, final float price, final boolean guards) {
		this.id = id;
		this.style = style;
		this.reach = reach;
		this.price = price;
		this.guards = guards;
	}

	/** What is in the hand. */
	public @Nullable Item item() {
		return this.style == null ? null : MistinnItems.WEAPONS.get(this.style).get(WeaponMaterial.LIBERATED);
	}

	public static ComradeArm of(final int index) {
		return ALL[Math.clamp(index, 0, ALL.length - 1)];
	}
}
