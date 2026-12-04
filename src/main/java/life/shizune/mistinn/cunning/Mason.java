package life.shizune.mistinn.cunning;

import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.enemy.WindupService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * 搭方塊: a creature with blocks in its other hand sets them down to reach a hunter it cannot walk to, and never breaks
 * one. It does two things only, both of them small. A hunter stood a block or two up out of its reach, close by, it
 * climbs to: it jumps and sets one block under its feet and no more, so with its own jump it gains two blocks; a
 * wall or a pillar three blocks high still keeps it out. A gap of up to three blocks between it and a hunter on its own level it bridges, a
 * block at a time. Each block is shown first (the hand goes up with it a breath before), the first of each climb or
 * bridge waits its turn among the pack's tricks, and every block it lays crumbles in half a minute ({@link Laid}).
 * Nothing is laid in water, where anyone stands, or over a hunter's head.
 */
public final class Mason {
	/** Ticks the hand is shown with a block before it is laid. */
	public static final int SHOW = 10;
	/** How near and how high a hunter it climbs to. */
	public static final double CLIMB_NEAR = 2.5;
	public static final double CLIMB_LOW = 1.5;
	public static final double CLIMB_HIGH = 2.5;
	/** The most blocks it climbs on one hunter: one, and a jump from it reaches a ledge two up, never three. */
	public static final int CLIMB_MOST = 1;
	/** How near a hunter it bridges to, and the widest gap it fills. */
	public static final double BRIDGE_NEAR = 8.0;
	public static final int GAP_MOST = 3;
	/** Ticks into a jump at which the block goes under its feet. */
	public static final int APEX = 4;
	/** Blocks laid so far (for tests). */
	public static int laid;

	/** A block about to be laid: where, how (under its feet after a jump, or ahead), and when the hand went up. */
	private record Work(BlockPos at, boolean climb, long since) {
	}

	private static final Map<Mob, Work> WORK = new WeakHashMap<>();
	/** When each creature last laid a block. */
	private static final Map<Mob, Long> LAST = new WeakHashMap<>();
	/** A block laid within this many ticks of the last goes on with the same climb or bridge. */
	public static final int FOLLOW_ON = 40;

	private Mason() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(Mason::tick);
	}

	/** Whether the creature has a block in hand to lay. */
	public static boolean carries(final Mob mob) {
		return Arming.held(mob) == Arming.Craft.BLOCKS && !mob.getOffhandItem().isEmpty();
	}

	private static void tick(final ServerLevel level) {
		long now = level.getGameTime();
		WORK.entrySet().removeIf(entry -> entry.getKey().level() == level && step(level, entry.getKey(), entry.getValue(), now));
		if (!Cunning.reached(level, Cunning.OFF_HAND) || now % 5 != 0) {
			return;
		}
		for (ServerPlayer hunter : level.players()) {
			// where the hunter may not build (an expedition's grounds), neither may the dead
			if (!BodyService.applies(hunter) || !hunter.isAlive() || !hunter.getAbilities().mayBuild) {
				continue;
			}
			for (Mob mob : level.getEntitiesOfClass(Mob.class, hunter.getBoundingBox().inflate(BRIDGE_NEAR + 2.0),
				m -> m.getTarget() == hunter && m.isAlive() && carries(m) && !WORK.containsKey(m))) {
				if (!mob.onGround() || WindupService.winding(mob) || StaggerService.staggered(mob) || Moves.rolling(mob) || Rod.raising(mob)) {
					continue;
				}
				Work work = plan(level, mob, hunter, now);
				if (work == null) {
					continue;
				}
				// the first block of a climb or a bridge waits its turn among the pack's tricks; the rest follow on
				boolean going = now - LAST.getOrDefault(mob, Long.MIN_VALUE / 2) < FOLLOW_ON;
				if (!going && !Budget.take(hunter, SHOW)) {
					continue;
				}
				WORK.put(mob, work);
				mob.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT, false);
			}
		}
	}

	/** What the creature would lay to reach this hunter now, or null when it can walk there or nothing it may lay helps. */
	private static @Nullable Work plan(final ServerLevel level, final Mob mob, final ServerPlayer hunter, final long now) {
		double across = Math.sqrt(mob.distanceToSqr(hunter.getX(), mob.getY(), hunter.getZ()));
		double up = hunter.getY() - mob.getY();
		if (across > BRIDGE_NEAR) {
			return null;
		}
		BlockPos feet = mob.blockPosition();
		if (across <= CLIMB_NEAR && up >= CLIMB_LOW && up <= CLIMB_HIGH) {
			// never on top of a laid block, its own or another's: two of them together still rise one block, not two
			if (Laid.laid(level, feet.below()) || !open(level, feet.above(2)) || !open(level, feet.above(3)) || !layable(level, feet, mob)
				|| reaches(mob, hunter)) {
				return null;
			}
			return new Work(feet, true, now);
		}
		if (Math.abs(up) > 1.5) {
			return null;
		}
		Direction way = Direction.getApproximateNearest(hunter.getX() - mob.getX(), 0.0, hunter.getZ() - mob.getZ());
		int gap = 0;
		while (gap <= GAP_MOST && layable(level, feet.relative(way, gap + 1).below(), mob)) {
			gap++;
		}
		BlockPos first = feet.relative(way).below();
		if (gap < 1 || gap > GAP_MOST || !open(level, first.above()) || !open(level, first.above(2)) || reaches(mob, hunter)) {
			return null;
		}
		return new Work(first, false, now);
	}

	/** Whether the creature can walk to the hunter as things are. */
	private static boolean reaches(final Mob mob, final ServerPlayer hunter) {
		Path path = mob.getNavigation().createPath(hunter, 1);
		return path != null && path.canReach();
	}

	/** Whether a creature could stand in this block: nothing solid in it. */
	private static boolean open(final ServerLevel level, final BlockPos pos) {
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	/** Whether a block may be laid here: room for it, no water, and no one in it but the creature itself. */
	private static boolean layable(final ServerLevel level, final BlockPos pos, final Mob mob) {
		BlockState state = level.getBlockState(pos);
		return state.canBeReplaced() && level.getFluidState(pos).isEmpty()
			&& level.getEntitiesOfClass(LivingEntity.class, new AABB(pos), e -> e != mob).isEmpty();
	}

	/** Carries a block's work on a tick; returns whether it is done (laid, or given up). */
	private static boolean step(final ServerLevel level, final Mob mob, final Work work, final long now) {
		if (!mob.isAlive() || !carries(mob) || StaggerService.staggered(mob) || Moves.rolling(mob)) {
			return true;
		}
		long into = now - work.since();
		if (!work.climb()) {
			if (into < SHOW) {
				return false;
			}
			lay(level, mob, work.at());
			return true;
		}
		if (into < SHOW) {
			return false;
		}
		if (into == SHOW) {
			mob.getJumpControl().jump();
			mob.setDeltaMovement(mob.getDeltaMovement().x * 0.2, 0.42, mob.getDeltaMovement().z * 0.2);
			mob.syncVelocity = true;
			return false;
		}
		if (into < SHOW + APEX) {
			return false;
		}
		// at the top of the jump the block goes under its feet; a jump that fell short lays nothing
		if (mob.getY() >= work.at().getY() + 0.9) {
			lay(level, mob, work.at());
		}
		return true;
	}

	private static void lay(final ServerLevel level, final Mob mob, final BlockPos pos) {
		ItemStack stack = mob.getOffhandItem();
		if (!(stack.getItem() instanceof BlockItem item) || !layable(level, pos, mob) || mob.getBoundingBox().intersects(new AABB(pos))) {
			return;
		}
		BlockState state = item.getBlock().defaultBlockState();
		level.setBlockAndUpdate(pos, state);
		level.playSound(null, pos, state.getSoundType().getPlaceSound(), SoundSource.HOSTILE, 1.0F, 0.8F);
		stack.shrink(1);
		Laid.add(level, pos);
		LAST.put(mob, level.getGameTime());
		laid++;
	}

	/** Test hook. */
	public static void forgetAll() {
		WORK.clear();
		LAST.clear();
		laid = 0;
	}
}
