package life.shizune.mistinn.weapon;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static life.shizune.mistinn.weapon.HeavyService.BURST;
import static life.shizune.mistinn.weapon.HeavyService.BURST_AHEAD;
import static life.shizune.mistinn.weapon.HeavyService.Kind;
import static life.shizune.mistinn.weapon.HeavyService.Shape;

/** Which creatures a heavy blow covers: its arc, its reach, and who may be struck. */
public final class HeavyReach {
	private HeavyReach() {
	}

	/** Every creature this heavy blow would hit, from where the hunter stands and looks now. */
	public static List<LivingEntity> targets(final ServerPlayer player, final Shape shape) {
		ServerLevel level = player.level();
		double reach = player.entityInteractionRange();
		double radius = switch (shape.kind()) {
			case ARC, LINE -> reach + shape.reach();
			case RING -> shape.reach();
			case BURST -> shape.reach() + BURST_AHEAD;
		};
		if (shape.kind() == Kind.LINE) {
			return thrust(player, radius, shape.width() / 2.0);
		}
		List<LivingEntity> found = new ArrayList<>();
		Set<LivingEntity> seen = new HashSet<>();
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius + 1.0), e -> attackable(player, e))) {
			if (seen.add(target) && covers(player, shape, target, reach)) {
				found.add(target);
			}
		}
		return found;
	}

	/** Clip the whole shaft against each body, including a corner a quarter-block step could skip. */
	private static List<LivingEntity> thrust(final ServerPlayer player, final double length, final double halfWidth) {
		Vec3 eye = player.getEyePosition();
		Vec3 tip = eye.add(player.getLookAngle().scale(length));
		return player.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, tip).inflate(halfWidth), target -> {
			AABB box = target.getBoundingBox().inflate(halfWidth);
			return (box.contains(eye) || box.contains(tip) || box.clip(eye, tip).isPresent()) && attackable(player, target);
		});
	}

	private static boolean covers(final ServerPlayer player, final Shape shape, final LivingEntity target, final double reach) {
		AABB box = target.getBoundingBox();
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
		Vec3 to = flat(target.position().subtract(player.position()));
		double radius = shape.kind() == Kind.RING ? shape.reach() : reach + shape.reach();
		double distance = to.length() - target.getBbWidth() / 2.0;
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

	/** Who a heavy blow may hit: the living, not the hunter, not their pets, not other hunters unless the server allows it. */
	public static boolean attackable(final ServerPlayer player, final LivingEntity target) {
		if (target == player || !target.isAlive() || target.isSpectator() || target instanceof ArmorStand || target.isInvulnerable()) {
			return false;
		}
		if (target instanceof Player other && !player.canHarmPlayer(other)) {
			return false;
		}
		if (target instanceof TamableAnimal pet && pet.isOwnedBy(player)) {
			return false;
		}
		return player.hasLineOfSight(target);
	}

	static Vec3 flatLook(final Player player) {
		return Vec3.directionFromRotation(0.0F, player.getYRot());
	}

	static Vec3 flat(final Vec3 v) {
		return new Vec3(v.x, 0.0, v.z);
	}
}
