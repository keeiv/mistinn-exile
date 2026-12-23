package life.shizune.mistinn.rift;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 疤晶共鳴: by night the rift's crystal on a scar is not quite still. A hunter who walks within a few steps of a cluster
 * wakes it: it hums, rising, and a red light climbs it; a moment later it bursts, and shards fly from it at whoever is
 * still near. Backing off in time is enough. A hunter who goes crouching, slow and quiet, can creep past without waking
 * it; by day the crystal sleeps.
 */
public final class ScarCrystals {
	/** How near a walking hunter wakes a cluster, how long it hums before it bursts, and how far the shards fly. */
	public static final double WAKES = 3.0;
	public static final int HUMS = 30;
	public static final double BURSTS = 2.5;
	/** How hard the shards hit, and how long a burst cluster rests before it can wake again. */
	public static final float SHARDS = 4.0F;
	public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Mistinn.id("crystal_shards"));
	private static final int RESTS = 400;
	private static final DustParticleOptions GLOW = new DustParticleOptions(0xE03A1E, 1.0F);

	/** Clusters humming now (ticks left), and those resting after a burst (ticks left). */
	private static final Map<BlockPos, Integer> HUMMING = new HashMap<>();
	private static final Map<BlockPos, Integer> RESTING = new HashMap<>();

	private ScarCrystals() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(ScarCrystals::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			HUMMING.clear();
			RESTING.clear();
		});
	}

	private static void tick(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		RESTING.replaceAll((pos, left) -> left - 1);
		RESTING.values().removeIf(left -> left <= 0);
		for (Iterator<Map.Entry<BlockPos, Integer>> it = HUMMING.entrySet().iterator(); it.hasNext();) {
			Map.Entry<BlockPos, Integer> humming = it.next();
			BlockPos pos = humming.getKey();
			if (!level.isLoaded(pos) || !crystal(level.getBlockState(pos))) {
				// unloaded or broken while it hummed: nothing to burst
				it.remove();
				continue;
			}
			int left = humming.getValue() - 1;
			hum(level, pos, 1.0F - left / (float) HUMS);
			if (left <= 0) {
				it.remove();
				burst(level, pos);
			} else {
				humming.setValue(left);
			}
		}
		if (server.getTickCount() % 5 != 0 || level.isBrightOutside()) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.level() != level || player.isSpectator() || player.isCreative() || player.isShiftKeyDown()) {
				continue;
			}
			Domain domain = DomainService.at(server, player.getX(), player.getZ());
			if (domain == null || domain.kind() != Domain.Kind.RIFT || domain.phase() != Domain.Phase.SCAR) {
				continue;
			}
			BlockPos near = nearest(level, player);
			if (near != null) {
				wake(level, near, player);
			}
		}
	}

	/** The nearest sleeping cluster within waking reach of a hunter, or null. */
	private static BlockPos nearest(final Level level, final ServerPlayer player) {
		BlockPos feet = player.blockPosition();
		int reach = (int) Math.ceil(WAKES);
		BlockPos best = null;
		double bestDistance = WAKES * WAKES;
		for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-reach, -2, -reach), feet.offset(reach, 2, reach))) {
			if (!crystal(level.getBlockState(pos)) || HUMMING.containsKey(pos) || RESTING.containsKey(pos)) {
				continue;
			}
			double distance = player.distanceToSqr(Vec3.atCenterOf(pos));
			if (distance <= bestDistance) {
				bestDistance = distance;
				best = pos.immutable();
			}
		}
		return best;
	}

	private static boolean crystal(final BlockState state) {
		return state.is(MistinnBlocks.RIFT_CRYSTAL_CLUSTER) || state.is(MistinnBlocks.RIFT_CRYSTAL_BUD);
	}

	/** A hunter's step wakes a cluster: it starts to hum. */
	public static void wake(final ServerLevel level, final BlockPos pos, final ServerPlayer player) {
		HUMMING.put(pos.immutable(), HUMS);
		level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.2F, 0.6F);
		player.sendOverlayMessage(Component.translatable("message.mistinn.scar_crystal.hums").withStyle(ChatFormatting.RED));
	}

	/** The hum rises, and the light climbs the crystal. */
	private static void hum(final ServerLevel level, final BlockPos pos, final float progress) {
		Vec3 at = Vec3.atBottomCenterOf(pos);
		level.sendParticles(GLOW, at.x, at.y + progress * 0.9, at.z, 2, 0.15, 0.05, 0.15, 0.0);
		if (level.getGameTime() % 6 == 0) {
			level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 0.6F + progress * 1.2F);
		}
	}

	/** It bursts: shards fly at whoever is near (not at the rift's own creatures). */
	private static void burst(final ServerLevel level, final BlockPos pos) {
		RESTING.put(pos, RESTS);
		Vec3 at = Vec3.atCenterOf(pos);
		level.sendParticles(GLOW, at.x, at.y, at.z, 30, 0.8, 0.6, 0.8, 0.0);
		level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 24, 0.4, 0.4, 0.4, 0.6);
		level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 1.4F, 0.5F);
		level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.8F, 0.7F);
		DamageSource shards = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE), at);
		for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(BURSTS), e -> !(e instanceof RiftTouched)
			&& e.distanceToSqr(at) <= BURSTS * BURSTS)) {
			if (hit instanceof ServerPlayer player && (player.isCreative() || player.isSpectator())) {
				continue;
			}
			hit.hurtServer(level, shards, SHARDS);
			Vec3 away = hit.position().subtract(at).multiply(1.0, 0.0, 1.0).normalize().scale(0.5);
			hit.push(away.x, 0.25, away.z);
			if (hit instanceof ServerPlayer player) {
				player.syncVelocity = true;
			}
		}
	}

	/** Whether this cluster hums now (for tests). */
	public static boolean humming(final BlockPos pos) {
		return HUMMING.containsKey(pos);
	}

	/** Forgets every hum and rest (for tests). */
	public static void reset() {
		HUMMING.clear();
		RESTING.clear();
	}
}
