package life.shizune.mistinn.weapon;

import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.hunt.BeastAilment;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.weapon.bow.BowDraw;
import life.shizune.mistinn.weapon.bow.BowShot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;

/**
 * What an arrow is steeped in, going into what it struck. A great beast takes a little of it with each, the more the
 * harder the shot; anything smaller has all it can take from the first, and a while must pass before it takes more.
 */
public final class ArrowSteep {
	/** Off a bow that is no hunting bow, or a crossbow: what a shot drawn all the way puts in, and one that was not. */
	public static final float DRAWN = 0.8F;
	public static final float SNAPPED = 0.3F;
	/** How long each has a lesser creature, and how long after that it takes no more. */
	public static final int SICK = 160;
	public static final int NUMB = 30;
	public static final int DROWSY = 80;
	public static final int QUIET = 160;

	/** Until when each creature takes no more of what holds it. */
	private static final Map<LivingEntity, Long> SPARED = new WeakHashMap<>();

	private ArrowSteep() {
	}

	/** How much of it this arrow carries in, 1 for one drawn to the second stage of a hunting bow. */
	public static float dose(final AbstractArrow arrow) {
		BowShot shot = BowShot.of(arrow);
		return shot != null ? shot.power() / BowDraw.power(2) : arrow.isCritArrow() ? DRAWN : SNAPPED;
	}

	static void into(final ServerLevel level, final LivingEntity struck, final AbstractArrow arrow, final BeastAilment ailment) {
		ailment.element().trail(level, arrow.position(), 6, 0.15);
		if (struck instanceof GreatBeast beast) {
			beast.ailments().build(level, ailment, dose(arrow), arrow.getOwner() instanceof ServerPlayer hunter ? hunter : null);
			return;
		}
		if (ailment == BeastAilment.POISON) {
			struck.addEffect(new MobEffectInstance(MobEffects.POISON, SICK, 0), arrow.getOwner());
			return;
		}
		long now = level.getGameTime();
		if (SPARED.getOrDefault(struck, 0L) > now) {
			return;
		}
		// a great foe, and a hunter, only feel it
		boolean felt = ParryService.great(struck) || !(struck instanceof Mob);
		int time = ailment == BeastAilment.PARALYSIS ? NUMB : DROWSY;
		SPARED.put(struck, now + time + QUIET);
		struck.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, time, felt ? 0 : ailment == BeastAilment.PARALYSIS ? 9 : 4), arrow.getOwner());
		if (!felt) {
			struck.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, time, 1), arrow.getOwner());
		}
		ailment.element().sound(level, struck.position(), 0.7F);
	}
}
