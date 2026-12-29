package life.shizune.mistinn.dragon;

import java.util.List;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.comrade.ComradeSongs;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.ParryService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What its roar does to whoever stands in it. Nobody is hurt by it. It drives them back, takes some of the breath out of
 * them and makes their legs heavy for a moment. A guard held up towards its head bears most of it and one timed to it all
 * of it, and a roll goes under it.
 */
enum DragonRoar {
	/** The first of the great roar, and what comes after the bell in it has broken off, which is lower and does not go so far. */
	FIRST(1.2F, 22.0, 0.95, 26, 14.0F),
	AGAIN(4.12F, 13.0, 0.7, 18, 10.0F),
	/** The short one, over its shoulder. */
	SHORT(0.74F, 11.0, 0.55, 12, 8.0F);

	/** What is left of it behind a guard that is only up. */
	private static final double BORNE = 0.35;
	/** How much weaker it is at the far end than under its jaw. */
	private static final double FADES = 0.55;
	private static final double LIFTS = 0.1;
	/** How far before its feet its head is, at most. */
	private static final double HEAD = 8.0;
	private static final List<DragonRoar> GREAT = List.of(FIRST, AGAIN);
	private static final List<DragonRoar> OVER = List.of(SHORT);

	/** When in its move it breaks out, in seconds. */
	final float at;
	private final double reach;
	private final double hard;
	private final int slowed;
	private final float breath;

	DragonRoar(final float at, final double reach, final double hard, final int slowed, final float breath) {
		this.at = at;
		this.reach = reach;
		this.hard = hard;
		this.slowed = slowed;
		this.breath = breath;
	}

	/** Those there are in this move, one after the other. */
	static List<DragonRoar> of(final DragonMove move) {
		return switch (move) {
			case ROAR -> GREAT;
			case CRY -> OVER;
			default -> List.of();
		};
	}

	/** Whether somebody here has to reckon with it, as far as can be told from where the dragon stands. */
	boolean reaches(final Vec3 dragon, final Vec3 at) {
		return at.subtract(dragon).horizontalDistance() < this.reach + HEAD;
	}

	/** It breaks out over everybody near enough. */
	void out(final ServerLevel level, final WhiteDragon dragon) {
		Vec3 head = dragon.where("head");
		for (LivingEntity each : level.getEntitiesOfClass(LivingEntity.class, new AABB(head, head).inflate(this.reach, 24.0, this.reach), DragonBlows::harms)) {
			Vec3 away = each.position().subtract(dragon.position()).multiply(1.0, 0.0, 1.0);
			double far = each.position().subtract(head).horizontalDistance();
			if (far > this.reach || passes(each) || ComradeSongs.stands(each)) {
				continue;
			}
			double share = borne(each, head) * (1.0 - FADES * far / this.reach);
			if (share <= 0.0) {
				continue;
			}
			away = away.lengthSqr() < 0.04 ? SaltFire.from(Vec3.ZERO, dragon.getYRot(), 0.0, 1.0) : away.normalize();
			each.push(away.x * this.hard * share, LIFTS, away.z * this.hard * share);
			each.syncVelocity = true;
			if (share > BORNE) {
				this.shaken(each);
			}
		}
	}

	/** Whether it goes over this one. */
	private static boolean passes(final LivingEntity who) {
		return who instanceof ServerPlayer player ? RollService.dodging(player) : who instanceof DragonAlly ally && (ally.fallen() || ally.seen() == PlayerAction.ROLL);
	}

	/** The share of it that comes through to this one, from nothing to all of it. */
	private static double borne(final LivingEntity who, final Vec3 head) {
		if (who instanceof ServerPlayer player) {
			return switch (ParryService.thrown(player, head)) {
				case ParryService.PARRIED -> 0.0;
				case ParryService.BLOCKED_BLOW -> BORNE;
				default -> 1.0;
			};
		}
		return who instanceof DragonAlly ally && ally.guards() ? BORNE : 1.0;
	}

	/** The breath goes out of them and their legs are heavy, for a moment. */
	private void shaken(final LivingEntity who) {
		who.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, this.slowed, 2, false, false, false));
		if (who instanceof ServerPlayer player) {
			StaminaService.spend(player, this.breath);
		} else if (who instanceof DragonAlly ally) {
			ally.winded(this.breath);
		}
	}
}
