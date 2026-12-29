package life.shizune.mistinn.hunt;

import java.util.List;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.living.LivingBeast;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One part of a great beast that can be broken: where it sits on the beast (a box in the beast's own frame, blocks at its
 * ordinary size, +Z ahead and +Y up from its feet), how much it takes to break, and what breaking it leaves.
 *
 * @see GreatBeast
 */
public record BeastPart(String id, Vec3 from, Vec3 to, float toughness, List<Drop> drops) {
	/** What a broken part drops: so many of an item, with this chance (1 for always). */
	public record Drop(Item item, int count, float chance) {
	}

	/** Leaves what it was made of at this point (nothing on the practice ground). */
	void drop(final ServerLevel level, final Vec3 at, final RandomSource random) {
		for (Drop drop : this.drops) {
			if (random.nextFloat() < drop.chance() && !DuelService.practice(level)) {
				ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(drop.item(), drop.count()));
				item.setDefaultPickUpDelay();
				level.addFreshEntity(item);
			}
		}
	}

	/** The box in the beast's own frame, at its size. */
	public AABB local(final float scale) {
		return new AABB(this.from.scale(scale), this.to.scale(scale));
	}

	/** Where this part's middle is in the world. */
	public Vec3 centre(final Entity beast, final float scale) {
		return toWorld(beast, this.from.add(this.to).scale(0.5 * scale));
	}

	/** A point in the beast's own frame, in the world. */
	public static Vec3 toWorld(final Entity beast, final Vec3 local) {
		float yaw = beast.getYRot() * Mth.DEG_TO_RAD;
		double sin = Mth.sin(yaw);
		double cos = Mth.cos(yaw);
		// the beast faces -sin, +cos (Minecraft's yaw); its own +X is to its left as it looks
		double x = local.x * cos - local.z * sin;
		double z = local.x * sin + local.z * cos;
		return beast.position().add(x, local.y - BeastTraps.sunk(beast), z);
	}

	/** A point in the world, in the beast's own frame. */
	public static Vec3 toLocal(final Entity beast, final Vec3 world) {
		float yaw = beast.getYRot() * Mth.DEG_TO_RAD;
		double sin = Mth.sin(yaw);
		double cos = Mth.cos(yaw);
		Vec3 d = world.subtract(beast.position());
		return new Vec3(d.x * cos + d.z * sin, d.y + BeastTraps.sunk(beast), -d.x * sin + d.z * cos);
	}

	/** The first part box a line from {@code eye} along {@code look} meets within {@code reach} blocks; null for none. */
	public static @Nullable BeastPart reached(final Entity beast, final float scale, final List<BeastPart> parts, final Vec3 eye, final Vec3 look,
		final double reach) {
		Vec3 start = toLocal(beast, eye);
		Vec3 end = toLocal(beast, eye.add(look.normalize().scale(reach)));
		BeastPart best = null;
		double nearest = Double.MAX_VALUE;
		for (BeastPart part : parts) {
			var hit = part.local(scale).inflate(0.15).clip(start, end);
			if (hit.isPresent() && hit.get().distanceToSqr(start) < nearest) {
				nearest = hit.get().distanceToSqr(start);
				best = part;
			}
		}
		return best;
	}

	/** How far along a line from {@code eye} the first part box lies, within {@code reach}; past reach for none. */
	public static double reachedAt(final Entity beast, final float scale, final List<BeastPart> parts, final Vec3 eye, final Vec3 look,
		final double reach) {
		Vec3 start = toLocal(beast, eye);
		Vec3 end = toLocal(beast, eye.add(look.normalize().scale(reach)));
		double nearest = Double.MAX_VALUE;
		for (BeastPart part : parts) {
			var hit = part.local(scale).inflate(0.15).clip(start, end);
			if (hit.isPresent()) {
				nearest = Math.min(nearest, hit.get().distanceTo(start));
			}
		}
		return nearest;
	}

	/**
	 * Which part a blow from {@code eye} along {@code look} lands on: the first part box the line meets within reach, or
	 * else the part nearest the point of the blow ({@code at}, such as where a shot struck). Null for none listed.
	 */
	public static @Nullable BeastPart struck(final Entity beast, final float scale, final List<BeastPart> parts, final @Nullable Vec3 eye,
		final @Nullable Vec3 look, final Vec3 at) {
		if (eye != null && look != null) {
			if (beast instanceof LivingBeast living) {
				return living.hands().struck(eye, look);
			}
			BeastPart best = reached(beast, scale, parts, eye, look, 8.0);
			if (best != null) {
				return best;
			}
		}
		Vec3 point = toLocal(beast, at);
		BeastPart best = null;
		double nearest = Double.MAX_VALUE;
		for (BeastPart part : parts) {
			AABB box = part.local(scale);
			double dx = Math.max(0.0, Math.max(box.minX - point.x, point.x - box.maxX));
			double dy = Math.max(0.0, Math.max(box.minY - point.y, point.y - box.maxY));
			double dz = Math.max(0.0, Math.max(box.minZ - point.z, point.z - box.maxZ));
			double d = dx * dx + dy * dy + dz * dz;
			if (d < nearest) {
				nearest = d;
				best = part;
			}
		}
		return best;
	}
}
