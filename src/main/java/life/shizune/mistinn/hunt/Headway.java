package life.shizune.mistinn.hunt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * How a great beast keeps coming at its quarry when something stands between them. It goes straight at them for as long
 * as that gets it anywhere. Held up, it hauls itself over what it can reach the top of, and looks for a way round
 * anything higher. Somebody with a roof over them it does not climb after: a house or a cave is still somewhere to be
 * out of its way. Nor does it climb trees.
 */
public final class Headway {
	/** The move it is making while it climbs, the same for every kind. */
	static final int CLIMB = 90;
	/** How long it pushes on before it asks itself whether it is getting anywhere, and how far it should have come by then. */
	private static final int ASKS = 10;
	private static final double ANYWHERE = 0.4;
	/** What is this near in front of it is in its way. Its body is felt about with this much smaller than it is, or the wall it leans on would hold it. */
	private static final double NEAR = 1.0;
	private static final double SLACK = 0.05;
	/** It rears up against what is in its way first; then how fast it rises and goes forward, a tick, and how long it may take. */
	private static final int REARS = 6;
	private static final double RISES = 0.3;
	private static final double FORWARD = 0.35;
	private static final int OVER = 30;
	private static final int SCRABBLES = 4;
	private static final float TURNS = 15.0F;
	/** The highest thing it climbs: this far over its own height, and no higher than this. */
	private static final double REACHES = 1.6;
	private static final double HIGHEST = 6.0;
	private static final double STEP = 0.5;
	/** It feels for a way round this far at a time and no farther than that, and for a gap this many times as deep. */
	private static final double FEELS = 1.5;
	private static final double FARTHEST = 27.0;
	private static final int THROUGH = 3;
	/** How long it keeps to a way round before it goes straight at them again, and how near is there. */
	private static final int ROUND = 200;
	private static final double THERE = 0.4;
	/** How much sky has to reach somebody for it to climb after them. */
	private static final int OPEN = 10;
	/**
	 * How far over someone it can stand and still strike them; for how long it tries to get down to them, as long as that
	 * gets it anywhere, and for how long it strikes from where it is before it tries again.
	 */
	private static final double DOWN = 2.0;
	private static final int GETS_DOWN = 200;
	private static final int STRIKES = 60;

	private final GreatBeast beast;
	private Vec3 from = Vec3.ZERO;
	private int pushed;
	private int round;
	private @Nullable Vec3 corner;
	private Vec3 past = Vec3.ZERO;
	private int high;
	private Vec3 up = Vec3.ZERO;
	private double top;
	private BlockState hold = Blocks.STONE.defaultBlockState();

	Headway(final GreatBeast beast) {
		this.beast = beast;
	}

	/** Whether somebody has no roof over them, of a house or of a cave, and can be come at over whatever is round them. */
	public static boolean inTheOpen(final LivingEntity target) {
		return target.level().getBrightness(LightLayer.SKY, BlockPos.containing(target.getEyePosition())) >= OPEN;
	}

	/** Whether it is hauling itself over something just now. */
	public static boolean climbing(final GreatBeast beast) {
		return beast.move() == CLIMB;
	}

	/** How far its legs are to go this tick: they work as hard going up as going along. */
	static float stride(final GreatBeast beast, final float distance) {
		return climbing(beast) ? Math.max(distance, 0.2F) : distance;
	}

	/** One tick of coming at them: {@code straight} is how it does so with nothing in the way. */
	void toward(final ServerLevel level, final LivingEntity target, final Runnable straight) {
		if (++this.pushed >= ASKS) {
			boolean held = this.from.closerThan(this.beast.position(), ANYWHERE);
			this.pushed = 0;
			this.from = this.beast.position();
			Vec3 on = target.position().subtract(this.from).horizontal().normalize();
			if (held && this.high > 0) {
				this.high = Math.max(this.high, GETS_DOWN);
			}
			AABB body = this.beast.getBoundingBox().deflate(SLACK);
			if (held && on.lengthSqr() > 0.5 && !level.noCollision(this.beast, body.move(on.scale(NEAR)))) {
				this.round = 0;
				if (this.climbs(level, target, body, on) || this.goesRound(level, body, on)) {
					return;
				}
			}
		}
		if (this.round > 0) {
			this.rounds();
		} else {
			straight.run();
		}
	}

	/** On a way round that will bring it to them: a blow from here would only meet what it is going round. */
	boolean goingRound() {
		return this.round > 0;
	}

	/** Stood on something too far over them to strike, as after a climb: it has still to come down. Asked once a tick. */
	boolean above(final LivingEntity target) {
		if (!this.beast.onGround() || this.beast.getY() - target.getY() <= DOWN) {
			this.high = 0;
			return false;
		}
		this.high = this.high >= GETS_DOWN + STRIKES ? 0 : this.high + 1;
		return this.high <= GETS_DOWN;
	}

	/**
	 * Feels along what is in its way, to the left and the right at once, for the nearest gap its body goes through. The
	 * game's own search for a way takes a body this size longer than a whole tick when there is none to be found.
	 */
	private boolean goesRound(final ServerLevel level, final AABB body, final Vec3 on) {
		Vec3 aside = new Vec3(on.z, 0.0, -on.x);
		AABB[] along = {body, body};
		for (double far = FEELS; far <= FARTHEST; far += FEELS) {
			for (int side = 0; side < 2; side++) {
				along[side] = this.fits(level, along[side], aside.scale(side == 0 ? FEELS : -FEELS));
				AABB through = along[side];
				for (int i = 0; i < THROUGH && through != null; i++) {
					through = this.fits(level, through, on.scale(FEELS));
				}
				if (through != null) {
					this.corner = along[side].getBottomCenter();
					this.past = through.getBottomCenter();
					this.round = ROUND;
					return true;
				}
			}
		}
		return false;
	}

	/** That body moved on by this much, stepped up if it has to be; null if it does not go there. */
	private @Nullable AABB fits(final ServerLevel level, final @Nullable AABB body, final Vec3 by) {
		for (double rise = 0.0; body != null && rise <= this.beast.maxUpStep(); rise += STEP) {
			AABB moved = body.move(by.x, rise, by.z);
			if (level.noCollision(this.beast, moved)) {
				return moved;
			}
		}
		return null;
	}

	/** One tick of going round: to the corner first, then through. */
	private void rounds() {
		Vec3 to = this.corner != null ? this.corner : this.past;
		if (to.subtract(this.beast.position()).horizontalDistanceSqr() < THERE * THERE) {
			if (this.corner == null) {
				this.round = 0;
				return;
			}
			this.corner = null;
			to = this.past;
		}
		this.round--;
		this.beast.getNavigation().stop();
		this.beast.getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.0);
	}

	/** Starts up whatever is right in front of it, if there is room over it for a body this size. */
	private boolean climbs(final ServerLevel level, final LivingEntity target, final AABB here, final Vec3 on) {
		if (!inTheOpen(target)) {
			return false;
		}
		AABB ahead = here.move(on.scale(NEAR));
		if (level.getBlockStates(ahead).anyMatch(each -> each.is(BlockTags.LOGS))) {
			return false;
		}
		for (double rise = STEP; rise <= Math.min(HIGHEST, this.beast.getBbHeight() + REACHES); rise += STEP) {
			if (!level.noCollision(this.beast, here.expandTowards(0.0, rise, 0.0))) {
				return false;
			}
			if (level.noCollision(this.beast, ahead.move(0.0, rise, 0.0))) {
				this.up = on;
				this.top = this.beast.getY() + rise;
				this.hold = level.getBlockStates(ahead).filter(each -> !each.isAir()).findFirst().orElse(this.hold);
				this.beast.getNavigation().stop();
				this.beast.setMove(CLIMB);
				this.beast.moveTimer = REARS + (int) (rise / RISES) + OVER;
				return true;
			}
		}
		return false;
	}

	/** One tick of the climb: reared up against it, then up, then forward until there is ground under it again. */
	void climb(final ServerLevel level) {
		int left = --this.beast.moveTimer;
		boolean over = this.beast.getY() >= this.top;
		if (left <= 0 || over && this.beast.onGround()) {
			this.beast.setMove(0);
			this.pushed = 0;
			this.from = Vec3.ZERO;
			return;
		}
		float yaw = Mth.approachDegrees(this.beast.getYRot(), (float) (Mth.atan2(this.up.z, this.up.x) * Mth.RAD_TO_DEG) - 90.0F, TURNS);
		this.beast.setYRot(yaw);
		this.beast.yBodyRot = yaw;
		this.beast.yHeadRot = yaw;
		if (this.beast.moveAge(0.0F) < REARS) {
			this.beast.setDeltaMovement(0.0, this.beast.getDeltaMovement().y, 0.0);
			return;
		}
		if (!over && left % SCRABBLES == 0) {
			// its claws tearing at what it climbs
			Vec3 at = this.beast.position().add(this.up.scale(this.beast.getBbWidth() * 0.5));
			this.beast.playSound(this.hold.getSoundType().getBreakSound(), 2.0F, 0.6F);
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, this.hold), at.x, at.y + 1.0, at.z, 16, 0.8, 0.8, 0.8, 0.1);
		}
		this.beast.setDeltaMovement(this.up.x * FORWARD, over ? Math.min(0.0, this.beast.getDeltaMovement().y) : RISES, this.up.z * FORWARD);
	}
}
