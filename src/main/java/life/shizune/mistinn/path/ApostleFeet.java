package life.shizune.mistinn.path;

import life.shizune.mistinn.boss.PlayerAction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where 3412's feet go between blows. Not one steady circle: they circle, stop a moment, shift from side to side under an
 * arm that is ready, step in to where its swing just falls short and out again before it comes, each for as long as it
 * lasts and no set time. Hands busy with a wound or food are run at. Never into a wall, never off an edge.
 */
public final class ApostleFeet {
	/** Beyond this they walk up rather than circle. */
	private static final double WALKS_UP = 9.0;
	private static final double PACE = 1.25;
	/** How fast they run at busy hands, as the walk is told it. */
	private static final double RUN = 1.6;

	/** How far a roll, a step aside and a step back carry them, in blocks. */
	private static final double ROLL_FAR = 3.0;
	private static final double STEP_FAR = 1.8;
	static final double BACK_FAR = 2.4;

	/** What the feet are doing. */
	public enum Way {
		/** Round them, just past their reach. */
		CIRCLE,
		/** From side to side, a step or two each way. */
		SHIFT,
		/** Still for a moment, watching. */
		STAND,
		/** In to the very edge of their reach, to draw the swing that falls short. */
		IN,
		/** Out a step further than need be. */
		GIVE
	}

	private final RustApostle self;
	private Way way = Way.CIRCLE;
	private int left;
	private int side = 1;
	private int sideLeft;

	ApostleFeet(final RustApostle self) {
		this.self = self;
	}

	/** What the feet do next, for the other as last seen: under a ready arm nobody stands still or steps in. */
	public static Way choose(final ApostleChoice.Situation s, final RandomSource random) {
		float roll = random.nextFloat();
		boolean armed = s.facing() && s.sinceSwing() >= s.cooldown() - 2;
		if (armed && s.distance() <= s.reach() + 1.2) {
			return roll < 0.45F ? Way.SHIFT : roll < 0.7F ? Way.GIVE : Way.CIRCLE;
		}
		if (armed) {
			return roll < 0.4F ? Way.CIRCLE : roll < 0.65F ? Way.SHIFT : roll < 0.85F ? Way.IN : Way.STAND;
		}
		return roll < 0.4F ? Way.IN : roll < 0.8F ? Way.CIRCLE : Way.STAND;
	}

	/** How long that lasts, in ticks. */
	private static int lasts(final Way way, final RandomSource random) {
		return switch (way) {
			case CIRCLE -> 14 + random.nextInt(28);
			case SHIFT -> 12 + random.nextInt(14);
			case STAND -> 4 + random.nextInt(7);
			case IN -> 8 + random.nextInt(8);
			case GIVE -> 7 + random.nextInt(7);
		};
	}

	/** One tick on their feet, with no blow to make. */
	void walk(final ServerPlayer target, final ApostleChoice.Situation s) {
		double distance = this.self.distanceTo(target);
		boolean busy = s.action() == PlayerAction.TREAT && distance > ApostleChoice.INSIDE;
		if (distance > WALKS_UP || busy) {
			this.self.getNavigation().moveTo(target, busy ? RUN : PACE);
			return;
		}
		this.self.getNavigation().stop();
		RandomSource random = this.self.getRandom();
		if (--this.left <= 0 || (this.way == Way.IN || this.way == Way.STAND) && s.ready()) {
			// a step in is over the moment their arm could answer it
			this.way = choose(s, random);
			this.left = lasts(this.way, random);
			this.sideLeft = 0;
		}
		if (--this.sideLeft <= 0) {
			this.side = this.way == Way.SHIFT ? -this.side : random.nextInt(3) == 0 ? -this.side : this.side;
			this.sideLeft = this.way == Way.SHIFT ? 4 + random.nextInt(5) : this.left;
		}
		Vec3 forward = Vec3.directionFromRotation(0.0F, this.self.getYRot());
		Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
		if (!this.free(right.scale(this.side), 1.0)) {
			this.side = -this.side;
		}
		double keep = switch (this.way) {
			case IN -> s.reach() + 0.1;
			case GIVE -> ApostleChoice.keep(s) + 0.9;
			default -> ApostleChoice.keep(s);
		};
		double across = switch (this.way) {
			case CIRCLE -> 0.42;
			case SHIFT -> 0.5;
			case STAND -> 0.0;
			case IN, GIVE -> 0.25;
		};
		double advance = Math.clamp((distance - keep) * 0.5, -0.6, 0.6);
		if (this.way == Way.STAND && Math.abs(distance - keep) < 1.2) {
			advance = 0.0;
		}
		if (advance < 0.0 && !this.free(forward.scale(-1.0), 0.8)) {
			// nothing behind to give: out along the side instead
			advance = 0.0;
			across = 0.6;
		}
		this.self.getMoveControl().strafe((float) advance, (float) across * this.side);
	}

	/** Stands square in front of them and does not move: a look that leaves them an opening, to draw the blow. */
	void stand() {
		this.self.getNavigation().stop();
		this.self.getMoveControl().strafe(0.0F, 0.0F);
	}

	/** The move that carries out an answer, by where there is room to go; null for none. */
	@Nullable ApostleMove defence(final ApostleChoice.Answer answer) {
		Vec3 forward = Vec3.directionFromRotation(0.0F, this.self.getYRot());
		Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
		Vec3 back = forward.scale(-1.0);
		if (this.self.arms.sword.foresees(answer, this.free(back, BACK_FAR))) {
			return ApostleMove.FORESIGHT;
		}
		switch (answer) {
			case NONE -> {
				return null;
			}
			case GUARD -> {
				return ApostleMove.GUARD;
			}
			case LINE -> {
				return ApostleMove.TOW_OUT;
			}
			case OUT -> {
				if (this.free(back, BACK_FAR)) {
					return ApostleMove.BACKSTEP;
				}
			}
			case STEP -> {
				int side = this.side(right, right.scale(-1.0), STEP_FAR);
				if (side != 0) {
					return side > 0 ? ApostleMove.STEP_RIGHT : ApostleMove.STEP_LEFT;
				}
			}
			default -> {
			}
		}
		if (this.self.flesh.hurt().roll() <= 0.15) {
			// no legs to roll on: stand and take it on the guard
			return ApostleMove.GUARD;
		}
		// a roll goes to the side and a little back
		int side = this.side(right.scale(0.85).add(back.scale(0.45)).normalize(), right.scale(-0.85).add(back.scale(0.45)).normalize(), ROLL_FAR);
		if (side != 0) {
			return side > 0 ? ApostleMove.ROLL_RIGHT : ApostleMove.ROLL_LEFT;
		}
		// no room either way: stand and take it on the guard
		return ApostleMove.GUARD;
	}

	/** Which side to go to, 1 for the right and -1 for the left, the way they are circling first; 0 when neither has room. */
	int side(final Vec3 toRight, final Vec3 toLeft, final double far) {
		int first = this.self.getRandom().nextFloat() < 0.65F ? this.side : -this.side;
		for (int way : new int[] {first, -first}) {
			if (this.free(way > 0 ? toRight : toLeft, far)) {
				return way;
			}
		}
		return 0;
	}

	/** Whether there is room to go {@code far} that way: nothing in the way there or half way, and a floor at the end of it. */
	boolean free(final Vec3 way, final double far) {
		AABB body = this.self.getBoundingBox();
		AABB there = body.move(way.scale(far));
		return this.self.level().noCollision(this.self, body.move(way.scale(far / 2.0)).deflate(0.05)) && this.self.level().noCollision(this.self, there.deflate(0.05))
			&& !this.self.level().noCollision(this.self, there.move(0.0, -1.2, 0.0));
	}
}
