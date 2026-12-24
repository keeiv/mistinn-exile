package life.shizune.mistinn.hunt;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jspecify.annotations.Nullable;

/** What makes the beast of a {@link Writ} unlike the rest of its kind. */
public enum WritTwist {
	/** 巨軀: as large as they come, with the health for it. */
	GIANT,
	/** 矮小: as small as they come, and hardly resting. */
	SLIGHT,
	/** 硬皮: hard all over, until a part of it is broken. */
	HARDENED,
	/** 死鬥: it never limps home, and rests less the nearer it is to falling. */
	UNYIELDING;

	/** 巨軀: how much more health. */
	public static final double BULK = 0.2;
	/** 矮小: what is left of its rests. */
	public static final float HASTE = 0.7F;
	/** 硬皮: what is left of a blow on a whole part, and what one on a broken part comes to. */
	public static final float HIDE = 0.8F;
	public static final float SEAM = 1.4F;
	/** 死鬥: the share of its health it begins to hurry at, and what is left of its rests at the very end. */
	public static final float HURRIES = 0.5F;
	public static final float LAST = 0.5F;
	/** How far past a gold crown's size those two are. */
	private static final float PAST = 0.01F;

	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	public Component told() {
		return Component.translatable("writ.mistinn.twist." + this.id());
	}

	/** Makes the beast so, as it comes into the world. */
	void make(final GreatBeast beast) {
		if (this == GIANT) {
			beast.setSize(GreatBeast.GOLD_LARGE + PAST);
			AttributeInstance health = beast.getAttribute(Attributes.MAX_HEALTH);
			if (health != null) {
				health.setBaseValue(health.getBaseValue() * (1.0 + BULK));
				beast.setHealth(beast.getMaxHealth());
			}
		} else if (this == SLIGHT) {
			beast.setSize(GreatBeast.GOLD_SMALL - PAST);
		}
	}

	/** What is left of a blow landing on this part. */
	static float resist(final GreatBeast beast, final @Nullable BeastPart part) {
		return !Writ.twisted(beast, HARDENED) ? 1.0F : part != null && beast.broken(part.id()) ? SEAM : HIDE;
	}

	/** What the rest after one of its blows comes to. */
	static int rest(final GreatBeast beast, final int plain) {
		if (Writ.twisted(beast, SLIGHT)) {
			return Math.round(plain * HASTE);
		}
		return Writ.twisted(beast, UNYIELDING) ? Math.round(plain * hurry(beast.getHealth() / beast.getMaxHealth())) : plain;
	}

	/** 死鬥: what is left of its rests with this share of its health left. */
	public static float hurry(final float left) {
		return left >= HURRIES ? 1.0F : Mth.lerp(Math.max(0.0F, left) / HURRIES, LAST, 1.0F);
	}
}
