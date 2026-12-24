package life.shizune.mistinn.client.flow;

import life.shizune.mistinn.weapon.flow.Flow;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 步法: where the long sword's moves carry the hunter's own body, which is theirs to move and not the server's. */
final class FlowSteps {
	/** Blocks a push of 1 along the ground comes to before friction has eaten it. */
	private static final double COMES_TO = 2.2;
	/** How near a step ends before whoever is in the way. */
	private static final double SHORT = 0.4;
	/** The leap over a foe: up, a hang at the top, and down. */
	private static final double RISES = 0.72;
	private static final int HANGS = 9;
	private static final int FALLS = 14;
	private static final double DOWN = -1.25;

	private FlowSteps() {
	}

	/** This tick's part of the move: every tick of it since {@code flow.seen}, for the world's clock may be put right by one or two. */
	static void carry(final LocalPlayer player, final Flow flow, final int age) {
		switch (flow.move) {
			case SPIRIT_1, SPIRIT_2 -> step(player, flow.passes(2, age), 0.26);
			case SPIRIT_3 -> step(player, flow.passes(6, age), 0.42);
			case WHIRL -> step(player, flow.passes(5, age), 0.55);
			case FALTER -> step(player, flow.passes(3, age), 0.15);
			case IAI -> step(player, flow.passes(1, age), 0.6);
			case IAI_SPIRIT -> step(player, flow.passes(3, age), 0.75);
			case THRUST -> step(player, flow.passes(3, age), 0.85);
			case FADE -> away(player, flow, flow.passes(1, age), 0.8);
			case BACKSTEP -> away(player, flow, flow.passes(1, age), 0.95);
			case FORESIGHT -> {
				away(player, flow, flow.passes(1, age), 0.7);
				step(player, flow.passes(9, age), 1.05);
			}
			case FALL, SILK_FALL -> leap(player, flow, age);
			default -> {
			}
		}
	}

	private static Vec3 ahead(final LocalPlayer player) {
		return Vec3.directionFromRotation(0.0F, player.getYRot());
	}

	/** A step in, no further than whoever is there. */
	private static void step(final LocalPlayer player, final boolean now, final double push) {
		if (!now || !player.onGround()) {
			return;
		}
		Vec3 way = ahead(player);
		double far = push * COMES_TO;
		AABB path = player.getBoundingBox().expandTowards(way.scale(far + SHORT));
		for (LivingEntity other : player.level().getEntitiesOfClass(LivingEntity.class, path, e -> e != player && e.isAlive() && !e.isSpectator())) {
			far = Math.min(far, Math.sqrt(other.getBoundingBox().distanceToSqr(player.position())) - SHORT - player.getBbWidth() / 2.0);
		}
		if (far > 0.0) {
			push(player, way.scale(far / COMES_TO));
		}
	}

	private static void away(final LocalPlayer player, final Flow flow, final boolean now, final double push) {
		if (!now || !player.onGround()) {
			return;
		}
		Vec3 ahead = ahead(player);
		Vec3 way = switch (flow.way) {
			case Flow.LEFT -> new Vec3(ahead.z, 0.0, -ahead.x);
			case Flow.RIGHT -> new Vec3(-ahead.z, 0.0, ahead.x);
			default -> ahead.scale(-1.0);
		};
		push(player, way.scale(push));
	}

	private static void push(final LocalPlayer player, final Vec3 along) {
		player.setDeltaMovement(along.x, player.getDeltaMovement().y, along.z);
	}

	private static void leap(final LocalPlayer player, final Flow flow, final int age) {
		Vec3 now = player.getDeltaMovement();
		if (flow.passes(1, age)) {
			player.setDeltaMovement(now.x * 0.3, RISES, now.z * 0.3);
		} else if (age >= HANGS && age < FALLS) {
			player.setDeltaMovement(now.x * 0.5, Math.max(now.y, 0.04), now.z * 0.5);
		} else if (age >= FALLS && !player.onGround()) {
			player.setDeltaMovement(now.x * 0.5, DOWN, now.z * 0.5);
		}
		player.resetFallDistance();
	}
}
