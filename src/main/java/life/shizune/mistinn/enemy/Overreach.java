package life.shizune.mistinn.enemy;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 揮空: a blow let go at a hunter who is no longer there goes on to whatever stands behind them. An axe bites into wood
 * and has to be worked loose, and until it is, whoever swung it is fast to the spot; a heavy beast runs on ({@link Slam}).
 */
public final class Overreach {
	/** How long an axe takes to work loose, in ticks. */
	public static final int STUCK = 60;
	/** How far from the wood one stands who has an axe in it, in blocks, and how far past its reach a blow still bites. */
	private static final double STANDS = 0.78;
	private static final double BITES = 1.6;
	/** Heights the blow is looked for at: a tree or a wall, else a fence or a log lying there. */
	private static final double[] HEIGHTS = {1.35, 0.8};

	/** The wood an axe is in, and where the one who holds it stands. */
	private record Held(BlockPos wood, Vec3 at) {
	}

	private static final Map<Mob, Held> HELD = new WeakHashMap<>();

	private Overreach() {
	}

	public static void init() {
		ServerTickEvents.END_LEVEL_TICK.register(Overreach::tick);
	}

	/** A blow with this much reach went past its hunter, along {@code way} (flat, of length one). */
	static void missed(final ServerLevel level, final Mob mob, final Vec3 way, final double reach) {
		if (mob.isPassenger()) {
			return;
		}
		Slam.charged(mob, way);
		if (!StaggerService.staggers(mob) || !mob.getMainHandItem().is(ItemTags.AXES)) {
			return;
		}
		for (double height : HEIGHTS) {
			Vec3 from = mob.position().add(0.0, height, 0.0);
			BlockHitResult hit = level.clip(new ClipContext(from, from.add(way.scale(reach + BITES)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
			if (hit.getType() != HitResult.Type.MISS) {
				if (wood(level, hit.getBlockPos())) {
					stick(level, mob, way, hit);
				}
				return;
			}
		}
	}

	private static boolean wood(final ServerLevel level, final BlockPos pos) {
		return level.getBlockState(pos).is(BlockTags.MINEABLE_WITH_AXE);
	}

	private static void stick(final ServerLevel level, final Mob mob, final Vec3 way, final BlockHitResult hit) {
		Vec3 face = hit.getLocation();
		float yaw = (float) Math.toDegrees(Mth.atan2(way.z, way.x)) - 90.0F;
		mob.setYRot(yaw);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
		// with both hands to it, not folded
		mob.setAggressive(true);
		StaggerService.stagger(mob, STUCK, way, StaggerService.Way.AXE_STUCK);
		HELD.put(mob, new Held(hit.getBlockPos().immutable(), new Vec3(face.x - way.x * STANDS, mob.getY(), face.z - way.z * STANDS)));
		level.playSound(null, face.x, face.y, face.z, SoundEvents.AXE_STRIP, SoundSource.HOSTILE, 1.3F, 0.6F);
		chips(level, hit.getBlockPos(), face, 14);
	}

	private static void chips(final ServerLevel level, final BlockPos wood, final Vec3 at, final int many) {
		BlockState state = level.getBlockState(wood);
		if (!state.isAir()) {
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, many, 0.12, 0.12, 0.12, 0.05);
		}
	}

	/** Whoever has an axe in the wood stays by it, however hard they are struck, until it comes loose or the wood is gone. */
	private static void tick(final ServerLevel level) {
		for (Iterator<Map.Entry<Mob, Held>> it = HELD.entrySet().iterator(); it.hasNext();) {
			Map.Entry<Mob, Held> entry = it.next();
			Mob mob = entry.getKey();
			Held held = entry.getValue();
			if (mob.level() != level) {
				continue;
			}
			int left = StaggerService.remaining(mob);
			if (!mob.isAlive() || left <= 0) {
				it.remove();
				continue;
			}
			if (left > StaggerService.TICKS && !wood(level, held.wood())) {
				StaggerService.shorten(mob, StaggerService.TICKS);
				it.remove();
				continue;
			}
			Vec3 back = held.at().subtract(mob.position());
			mob.setDeltaMovement(Mth.clamp(back.x * 0.5, -0.4, 0.4), mob.getDeltaMovement().y, Mth.clamp(back.z * 0.5, -0.4, 0.4));
			mob.needsSync = true;
			if (left == 4) {
				Vec3 at = Vec3.atCenterOf(held.wood());
				level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_BREAK, SoundSource.HOSTILE, 1.0F, 1.1F);
				chips(level, held.wood(), held.at().add(Vec3.directionFromRotation(0.0F, mob.getYRot()).scale(STANDS - 0.1)).add(0.0, 1.2, 0.0), 10);
			} else if (left > 8 && left % 14 == 0) {
				level.playSound(null, mob.getX(), mob.getY() + 1.0, mob.getZ(), SoundEvents.WOOD_HIT, SoundSource.HOSTILE, 0.6F, 0.7F);
			}
		}
	}
}
