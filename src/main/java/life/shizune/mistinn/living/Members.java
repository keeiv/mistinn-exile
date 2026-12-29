package life.shizune.mistinn.living;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.hunt.BeastPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** The parts of a creature with a body in it, where its bones have taken them on this tick. */
final class Members {
	/** How fast whoever stands where a part is, is eased out of it, in blocks a tick. */
	private static final double EASES = 0.06;
	private static final double NEAR = 40.0;
	/** How near the middle of somebody a part comes when it touches them. */
	private static final double WIDE = 0.3;

	private final LivingBeast beast;
	private List<BeastPart> live = List.of();
	private List<AABB> spread = List.of();
	private int at = Integer.MIN_VALUE;
	/** The bone each follows, looked up once. */
	private int @Nullable [] bones;

	Members(final LivingBeast beast) {
		this.beast = beast;
	}

	/** Each part as a box square to the creature, in its own frame and at its ordinary size. */
	List<BeastPart> live() {
		this.follow();
		return this.live;
	}

	/** The room each takes up in the world. */
	List<AABB> spread() {
		this.follow();
		return this.spread;
	}

	private void follow() {
		if (this.at == this.beast.tickCount) {
			return;
		}
		this.at = this.beast.tickCount;
		Body body = this.beast.body();
		List<BeastPart> rest = this.beast.resting();
		if (this.bones == null) {
			this.bones = this.beast.follows(body.pose.bones);
		}
		List<BeastPart> made = new ArrayList<>(rest.size());
		List<AABB> lies = new ArrayList<>(rest.size());
		for (int i = 0; i < rest.size(); i++) {
			made.add(this.moved(body, rest.get(i), this.bones[i], lies));
		}
		this.live = made;
		this.spread = lies;
	}

	/** A part's box, taken where its bone has taken it: the least box square to the creature that holds it, and the least one in the world. */
	private BeastPart moved(final Body body, final BeastPart part, final int bone, final List<AABB> lies) {
		Vector3f rest = new Vector3f();
		Vector3f point = new Vector3f();
		AABB own = null;
		AABB world = null;
		for (int corner = 0; corner < 8; corner++) {
			rest.set((float) ((corner & 1) == 0 ? part.from().x : part.to().x), (float) ((corner & 2) == 0 ? part.from().y : part.to().y),
				(float) ((corner & 4) == 0 ? part.from().z : part.to().z));
			body.pose.point(bone, rest, point);
			AABB one = new AABB(point.x, point.y, point.z, point.x, point.y, point.z);
			world = world == null ? one : world.minmax(one);
			point.rotateY(body.yaw);
			one = new AABB(point.x, point.y, point.z, point.x, point.y, point.z);
			own = own == null ? one : own.minmax(one);
		}
		float scale = this.beast.getScale();
		lies.add(new AABB(world.minX * scale, world.minY * scale, world.minZ * scale, world.maxX * scale, world.maxY * scale, world.maxZ * scale)
			.move(this.beast.position()));
		return new BeastPart(part.id(), new Vec3(own.minX, own.minY, own.minZ), new Vec3(own.maxX, own.maxY, own.maxZ), part.toughness(), part.drops());
	}

	/** Where a line through the world first meets one of them, let out by this much; null for nowhere. */
	@Nullable Vec3 crossed(final Vec3 from, final Vec3 to, final double margin) {
		Vec3 start = BeastPart.toLocal(this.beast, from);
		Vec3 end = BeastPart.toLocal(this.beast, to);
		Vec3 best = null;
		for (BeastPart part : this.live()) {
			AABB box = part.local(this.beast.size()).inflate(margin);
			Vec3 met = box.contains(start) ? start : box.clip(start, end).orElse(null);
			if (met != null && (best == null || met.distanceToSqr(start) < best.distanceToSqr(start))) {
				best = met;
			}
		}
		return best == null ? null : BeastPart.toWorld(this.beast, best);
	}

	/** Whether somebody stands in the part itself, and not only in the square room about it. */
	private boolean inside(final int part, final Player player) {
		Hands hands = this.beast.hands();
		return hands.gap(part, player.position().add(0.0, 0.2, 0.0)) < WIDE || hands.gap(part, player.position().add(0.0, player.getBbHeight() * 0.5, 0.0)) < WIDE
			|| hands.gap(part, player.position().add(0.0, player.getBbHeight() - 0.1, 0.0)) < WIDE;
	}

	/** Whoever is where one of them is, is eased out of it; only they themselves can be moved, so it is done where they are. */
	void ease() {
		for (Player player : this.beast.level().players()) {
			if (!player.isLocalPlayer() || player.isSpectator() || player.distanceToSqr(this.beast) > NEAR * NEAR) {
				continue;
			}
			AABB stands = player.getBoundingBox().deflate(0.05);
			List<AABB> all = this.spread();
			for (int i = 0; i < all.size(); i++) {
				AABB part = all.get(i);
				if (part.intersects(stands) && this.inside(i, player)) {
					Vec3 out = player.position().subtract(part.getCenter()).multiply(1.0, 0.0, 1.0);
					out = out.lengthSqr() < 1.0E-4 ? new Vec3(EASES, 0.0, 0.0) : out.normalize().scale(EASES);
					player.push(out.x, 0.0, out.z);
					return;
				}
			}
		}
	}
}
