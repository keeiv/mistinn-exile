package life.shizune.mistinn.weapon;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.faction.FactionFighter;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.hunt.BeastReach;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.living.LivingBeast;
import life.shizune.mistinn.living.Shots;
import life.shizune.mistinn.station.StationHand;
import life.shizune.mistinn.terra.Tiller;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static life.shizune.mistinn.weapon.HeavyService.BURST;
import static life.shizune.mistinn.weapon.HeavyService.BURST_AHEAD;
import static life.shizune.mistinn.weapon.HeavyService.Kind;
import static life.shizune.mistinn.weapon.HeavyService.Shape;

/** Which creatures a heavy blow covers: its arc, its reach, and who may be struck. */
public final class HeavyReach {
	/** How far a great beast's parts may stick out past the box in the middle of it. */
	private static final double LONGEST = 26.0;
	/** How far beside its own line a thrust still catches a living body, in degrees, and how near one is to be seen whatever hides its middle. */
	private static final double THRUST_WIDE = 12.0;
	private static final double SEEN = 8.0;

	private HeavyReach() {
	}

	/**
	 * Every creature this heavy blow would hit, from where the hunter stands and looks now. Those who only stand by
	 * ({@link #bystander}) are passed over, unless the blow reaches no one else and the hunter looks straight at them.
	 */
	public static List<LivingEntity> targets(final ServerPlayer player, final Shape shape) {
		List<LivingEntity> reached = reached(player, shape);
		List<LivingEntity> meant = reached.stream().filter(target -> !bystander(player, target)).toList();
		return meant.isEmpty() ? reached.stream().filter(target -> aimedAt(player, target, player.entityInteractionRange() + shape.reach())).toList() : meant;
	}

	private static List<LivingEntity> reached(final ServerPlayer player, final Shape shape) {
		ServerLevel level = player.level();
		double reach = player.entityInteractionRange();
		double radius = switch (shape.kind()) {
			case ARC, LINE -> reach + shape.reach();
			case RING -> shape.reach();
			case BURST -> shape.reach() + BURST_AHEAD;
		};
		List<LivingEntity> found = new ArrayList<>();
		if (shape.kind() == Kind.LINE) {
			found.addAll(thrust(player, radius, shape.width() / 2.0));
			outstretched(player, radius, THRUST_WIDE, found);
			return found;
		}
		Set<LivingEntity> seen = new HashSet<>();
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius + 1.0), e -> attackable(player, e))) {
			if (seen.add(target) && covers(player, shape, target, reach)) {
				found.add(target);
			}
		}
		for (LivingBeast beast : Shots.in(level)) {
			if (attackable(player, beast) && seen.add(beast) && covers(player, shape, beast, reach)) {
				found.add(beast);
			}
		}
		if (shape.kind() == Kind.ARC) {
			outstretched(player, radius, shape.arc() / 2.0, found);
		}
		return found;
	}

	/** Adds each great beast whose head, tail or limb the hunter looks at within reach, past the box in the middle of it; one with a living body in it, so many degrees beside that as well. */
	private static void outstretched(final ServerPlayer player, final double reach, final double wide, final List<LivingEntity> found) {
		for (GreatBeast beast : player.level().getEntitiesOfClass(GreatBeast.class, player.getBoundingBox().inflate(reach + LONGEST), each -> !found.contains(each))) {
			boolean met = beast instanceof LivingBeast living ? living.hands().reached(player.getEyePosition(), player.getLookAngle(), reach, wide) != null
				: BeastPart.reachedAt(beast, beast.size(), beast.boxes(), player.getEyePosition(), player.getLookAngle(), reach) <= reach;
			if (met && attackable(player, beast)) {
				found.add(beast);
			}
		}
	}

	/** Clip the whole shaft against each body, including a corner a quarter-block step could skip. */
	private static List<LivingEntity> thrust(final ServerPlayer player, final double length, final double halfWidth) {
		Vec3 eye = player.getEyePosition();
		Vec3 tip = eye.add(player.getLookAngle().scale(length));
		return player.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, tip).inflate(halfWidth), target -> {
			if (target instanceof LivingBeast) {
				// there is room to stand under it: only its parts are met
				return false;
			}
			AABB box = target.getBoundingBox().inflate(halfWidth);
			return (box.contains(eye) || box.contains(tip) || box.clip(eye, tip).isPresent()) && attackable(player, target);
		});
	}

	private static boolean covers(final ServerPlayer player, final Shape shape, final LivingEntity target, final double reach) {
		return target instanceof LivingBeast beast ? beast.spread().stream().anyMatch(part -> covers(player, shape, part, reach))
			: covers(player, shape, target.getBoundingBox(), reach);
	}

	private static boolean covers(final ServerPlayer player, final Shape shape, final AABB box, final double reach) {
		if (shape.kind() == Kind.BURST) {
			Vec3 centre = burstCentre(player);
			double dx = Math.max(Math.max(box.minX - centre.x, 0.0), centre.x - box.maxX);
			double dy = Math.max(Math.max(box.minY - centre.y, 0.0), centre.y - box.maxY);
			double dz = Math.max(Math.max(box.minZ - centre.z, 0.0), centre.z - box.maxZ);
			return dx * dx + dy * dy + dz * dz <= shape.reach() * shape.reach();
		}
		// arcs and rings: within reach on the ground, roughly level with the hunter
		if (box.minY > player.getY() + 2.5 || box.maxY < player.getY() - 1.0) {
			return false;
		}
		Vec3 to = flat(box.getCenter().subtract(player.position()));
		double radius = shape.kind() == Kind.RING ? shape.reach() : reach + shape.reach();
		double distance = to.length() - box.getXsize() / 2.0;
		if (distance > radius) {
			return false;
		}
		if (shape.kind() == Kind.RING || to.length() < 0.8) {
			return true;
		}
		double cos = to.normalize().dot(flatLook(player));
		return cos >= Math.cos(Math.toRadians(shape.arc() / 2.0));
	}

	static Vec3 burstCentre(final Player player) {
		return player.getEyePosition().add(player.getLookAngle().scale(BURST_AHEAD));
	}

	private static boolean aimedAt(final ServerPlayer player, final LivingEntity target, final double length) {
		Vec3 eye = player.getEyePosition();
		AABB box = target.getBoundingBox().inflate(target.getPickRadius());
		return box.contains(eye) || box.clip(eye, eye.add(player.getLookAngle().scale(length))).isPresent();
	}

	/**
	 * One who minds their own business, or the hunter's: a villager, their golems, the militia and the patrol, a hand of the
	 * station, a crystal tiller. No longer once they come for the hunter.
	 */
	public static boolean bystander(final Player player, final Entity target) {
		return (target instanceof AbstractVillager || target instanceof IronGolem || target instanceof SnowGolem || target instanceof Tiller
			|| target instanceof StationHand || target instanceof FactionFighter && !(target instanceof Enemy)) && ((Mob) target).getTarget() != player;
	}

	/** Whether this is a beast the hunter keeps or rides, or one of another hunter they cannot hurt. */
	public static boolean kept(final Player player, final Entity target) {
		if (target instanceof OwnableEntity beast && beast.getOwner() instanceof Player owner && spared(player, owner)) {
			return true;
		}
		for (Entity rider : target.getIndirectPassengers()) {
			if (rider instanceof Player other && spared(player, other)) {
				return true;
			}
		}
		return false;
	}

	private static boolean spared(final Player player, final Player other) {
		return other == player || !player.canHarmPlayer(other);
	}

	/** Who a heavy blow may hit: the living, not the hunter, not other hunters unless the server allows it, nor the beasts of either. */
	public static boolean attackable(final ServerPlayer player, final LivingEntity target) {
		if (target == player || !target.isAlive() || target.isSpectator() || target instanceof ArmorStand || target.isInvulnerable()) {
			return false;
		}
		if (target instanceof Player other && !player.canHarmPlayer(other)) {
			return false;
		}
		if (kept(player, target)) {
			return false;
		}
		return player.hasLineOfSight(target) || target instanceof LivingBeast beast && BeastReach.before(player, beast, SEEN);
	}

	static Vec3 flatLook(final Player player) {
		return Vec3.directionFromRotation(0.0F, player.getYRot());
	}

	static Vec3 flat(final Vec3 v) {
		return new Vec3(v.x, 0.0, v.z);
	}
}
