package life.shizune.mistinn.wild;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 落堊: the ochre spires shed their chalk. A hunter at the foot of a tall pillar now and then sees grit trickle down out of
 * the air over where they stand, and hears it; a moment later a lump of chalk comes down on the spot and bursts on the
 * grit. Stepping aside when the grit runs is enough. The same trickle runs before a chalk scorpion lets go of its pillar:
 * at the foot of a spire, it is best to move when the grit runs, whatever is about to come down.
 */
public final class ChalkFall {
	/** The odds, each second, that the chalk over a hunter at a pillar's foot comes loose, and how long it trickles first. */
	public static final int ODDS = 12;
	public static final int TRICKLES = 20;
	/** How high over the hunter it comes loose, how hard it hits, and how near the spot it lands it reaches. */
	private static final int HIGH = 7;
	public static final float HITS = 5.0F;
	private static final double REACH = 1.2;
	/** How long a hunter is left be after a fall, and how tall a wall of chalk beside them must stand. */
	private static final int REST = 200;
	private static final int TALL = 5;

	/** Spots grit is trickling onto (ticks left), and lumps on their way down (the spot each will land on). */
	private static final Map<BlockPos, Integer> TRICKLING = new HashMap<>();
	private static final Map<UUID, BlockPos> FALLING = new HashMap<>();
	private static final Map<UUID, Integer> RESTING = new HashMap<>();
	/** For tests: the chalk always comes loose over a hunter at a pillar's foot. */
	public static boolean certain;

	private ChalkFall() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(ChalkFall::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			TRICKLING.clear();
			FALLING.clear();
			RESTING.clear();
		});
	}

	private static void tick(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		RESTING.replaceAll((id, left) -> left - 1);
		RESTING.values().removeIf(left -> left <= 0);
		if (!TRICKLING.isEmpty()) {
			List<BlockPos> loose = new ArrayList<>();
			for (Iterator<Map.Entry<BlockPos, Integer>> it = TRICKLING.entrySet().iterator(); it.hasNext();) {
				Map.Entry<BlockPos, Integer> trickle = it.next();
				trickle(level, trickle.getKey());
				int left = trickle.getValue() - 1;
				if (left <= 0) {
					it.remove();
					loose.add(trickle.getKey());
				} else {
					trickle.setValue(left);
				}
			}
			loose.forEach(spot -> drop(level, spot));
		}
		land(level);
		if (server.getTickCount() % 20 != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.level() != level || player.isSpectator() || player.isCreative() || RESTING.containsKey(player.getUUID())
				|| life.shizune.mistinn.team.DownService.isDown(player)) {
				continue;
			}
			Domain domain = DomainService.at(server, player.getX(), player.getZ());
			if (domain == null || domain.kind() != Domain.Kind.SPIRES || !atFoot(level, player.blockPosition())
				|| !certain && level.getRandom().nextInt(ODDS) != 0) {
				continue;
			}
			RESTING.put(player.getUUID(), REST);
			BlockPos spot = player.blockPosition().immutable();
			TRICKLING.put(spot, TRICKLES);
			level.playSound(null, spot.above(HIGH - 2), SoundEvents.GRAVEL_FALL, SoundSource.BLOCKS, 1.0F, 0.7F);
		}
	}

	/** Whether a wall of chalk stands tall beside this spot, within a couple of steps. */
	public static boolean atFoot(final ServerLevel level, final BlockPos feet) {
		for (BlockPos column : BlockPos.betweenClosed(feet.offset(-2, 0, -2), feet.offset(2, 0, 2))) {
			int chalk = 0;
			for (int y = 2; y <= HIGH + 1; y++) {
				if (chalk(level.getBlockState(column.above(y)))) {
					chalk++;
				}
			}
			if (chalk >= TALL) {
				return true;
			}
		}
		return false;
	}

	private static boolean chalk(final BlockState state) {
		return state.is(MistinnBlocks.CHALK_STONE) || state.is(MistinnBlocks.BANDED_CHALK);
	}

	/** Grit trickles down out of the air over the spot. */
	private static void trickle(final ServerLevel level, final BlockPos spot) {
		BlockParticleOption grit = new BlockParticleOption(ParticleTypes.FALLING_DUST, MistinnBlocks.CHALK_STONE.defaultBlockState());
		level.sendParticles(grit, spot.getX() + 0.5, spot.getY() + HIGH - 1.0, spot.getZ() + 0.5, 3, 0.35, 0.6, 0.35, 0.0);
		if (level.getGameTime() % 7 == 0) {
			level.playSound(null, spot.above(HIGH - 2), SoundEvents.GRAVEL_STEP, SoundSource.BLOCKS, 0.5F, 1.4F);
		}
	}

	/** The lump comes loose and falls. */
	private static void drop(final ServerLevel level, final BlockPos spot) {
		BlockPos from = spot.above(HIGH);
		if (!level.isLoaded(from)) {
			return;
		}
		// a roof, or a branch, over the hunter catches it: nothing comes down on them
		for (int y = 1; y <= HIGH; y++) {
			if (!level.getBlockState(spot.above(y)).getCollisionShape(level, spot.above(y)).isEmpty()) {
				return;
			}
		}
		FallingBlockEntity lump = FallingBlockEntity.fall(level, from, MistinnBlocks.CHALK_STONE.defaultBlockState());
		lump.dropItem = false;
		FALLING.put(lump.getUUID(), spot);
		level.playSound(null, from, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0F, 0.6F);
	}

	/** A lump that has come down bursts where it landed, and hurts whoever is still on the spot. */
	private static void land(final ServerLevel level) {
		for (Iterator<Map.Entry<UUID, BlockPos>> it = FALLING.entrySet().iterator(); it.hasNext();) {
			Map.Entry<UUID, BlockPos> falling = it.next();
			if (level.getEntity(falling.getKey()) instanceof FallingBlockEntity lump && lump.isAlive()) {
				continue;
			}
			it.remove();
			BlockPos spot = falling.getValue();
			if (!level.isLoaded(spot)) {
				continue;
			}
			// the lump set itself down as a block where the hunter stood: it bursts there (one caught higher up stays)
			for (int y = 1; y >= -2; y--) {
				BlockPos at = spot.above(y);
				if (level.getBlockState(at).is(MistinnBlocks.CHALK_STONE) && !level.getBlockState(at.below()).isAir()
					&& level.getBlockState(at.above()).isAir()) {
					level.destroyBlock(at, false);
					break;
				}
			}
			Vec3 centre = Vec3.atBottomCenterOf(spot);
			level.playSound(null, spot, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.4F, 0.5F);
			for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class, new AABB(spot).inflate(REACH, 1.0, REACH),
				e -> e.position().distanceToSqr(centre) <= (REACH + 0.3) * (REACH + 0.3))) {
				if (hit instanceof ServerPlayer player && (player.isCreative() || player.isSpectator())) {
					continue;
				}
				hit.hurtServer(level, level.damageSources().fallingBlock(null), HITS);
			}
		}
	}

	/** Whether grit is trickling onto a spot now (for tests). */
	public static boolean trickling(final BlockPos spot) {
		return TRICKLING.containsKey(spot);
	}

	/** Whether any lump is on its way down (for tests). */
	public static boolean falling() {
		return !FALLING.isEmpty();
	}
}
