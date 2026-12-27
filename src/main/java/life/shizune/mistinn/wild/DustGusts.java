package life.shizune.mistinn.wild;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 陣風: while a dust storm blows over the ochre spires, the wind does not blow evenly. Now and then a hunter out in it sees a
 * streak of grit come sweeping at them from one side and hears it howl; a second later the gust strikes and shoves them a
 * good few blocks downwind, which on a ledge or a pillar's top can be a long way down. A hunter who crouches as it comes
 * braces against it and is only rocked, and one in the lee of a pillar or a wall is not touched. It never hurts of
 * itself.
 */
public final class DustGusts {
	/** The odds, each second, that a gust comes at a hunter out in a storm, and how long they see it coming. */
	public static final int ODDS = 8;
	public static final int WARNS = 20;
	/** How hard a gust shoves a hunter standing up, and one crouched against it, and how long before the next. */
	public static final double SHOVE = 1.1;
	public static final double BRACED = 0.2;
	private static final int REST = 160;
	/** How far round from the wind a gust may come, in all, in radians. */
	private static final float SLANT = 1.4F;
	/** How far upwind a pillar or wall still keeps the gust off a hunter. */
	private static final double LEE = 2.5;

	/** Hunters a gust is coming at (the way it blows, and ticks left), and those it has just struck (ticks of rest). */
	private static final Map<UUID, Gust> COMING = new HashMap<>();
	private static final Map<UUID, Integer> RESTING = new HashMap<>();
	/** For tests: always send a gust at a hunter out in a storm. */
	public static boolean certain;

	private record Gust(Vec3 way, int left) {
	}

	private DustGusts() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(DustGusts::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			UUID id = handler.getPlayer().getUUID();
			COMING.remove(id);
			RESTING.remove(id);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			COMING.clear();
			RESTING.clear();
		});
	}

	private static void tick(final MinecraftServer server) {
		RESTING.replaceAll((id, left) -> left - 1);
		RESTING.values().removeIf(left -> left <= 0);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!(player.level() instanceof ServerLevel level) || player.isSpectator() || player.isCreative()) {
				continue;
			}
			UUID id = player.getUUID();
			Gust gust = COMING.get(id);
			boolean outside = DustStorm.raging(level, player.getX(), player.getZ()) && level.canSeeSky(net.minecraft.core.BlockPos.containing(player.getEyePosition()));
			if (gust != null && !outside) {
				// gone from the storm, under a roof, or the storm from them: there is nothing left to strike
				COMING.remove(id);
				continue;
			}
			if (gust != null) {
				streak(level, player, gust.way());
				if (gust.left() <= 1) {
					COMING.remove(id);
					strike(level, player, gust.way());
				} else {
					COMING.put(id, new Gust(gust.way(), gust.left() - 1));
				}
				continue;
			}
			if (server.getTickCount() % 20 != 0 || RESTING.containsKey(id) || !outside
				|| !certain && level.getRandom().nextInt(ODDS) != 0) {
				continue;
			}
			// from about where the wind blows
			float angle = Airs.way(level.getGameTime(), 0.0F) + (level.getRandom().nextFloat() - 0.5F) * SLANT;
			Vec3 way = new Vec3(Mth.cos(angle), 0.0, Mth.sin(angle));
			COMING.put(id, new Gust(way, WARNS));
			Vec3 from = player.position().subtract(way.scale(6.0));
			level.playSound(null, from.x, player.getY() + 1.0, from.z, SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, 0.9F, 1.4F);
			player.sendOverlayMessage(Component.translatable("message.mistinn.dust_gust.coming").withStyle(ChatFormatting.GOLD));
		}
	}

	/** A streak of grit sweeps in at the hunter from upwind. */
	private static void streak(final ServerLevel level, final ServerPlayer player, final Vec3 way) {
		BlockParticleOption grit = new BlockParticleOption(ParticleTypes.FALLING_DUST, MistinnBlocks.OCHRE_GRIT.defaultBlockState());
		for (int i = 0; i < 10; i++) {
			double back = 1.5 + level.getRandom().nextDouble() * 7.0;
			double side = (level.getRandom().nextDouble() - 0.5) * 3.0;
			double x = player.getX() - way.x * back - way.z * side;
			double z = player.getZ() - way.z * back + way.x * side;
			double y = player.getY() + 0.1 + level.getRandom().nextDouble() * 1.8;
			level.sendParticles(grit, x, y, z, 2, 0.15, 0.15, 0.15, 0.0);
			level.sendParticles(ParticleTypes.DUST_PLUME, x, y, z, 0, way.x, 0.02, way.z, 0.5);
		}
	}

	/** The gust strikes: a hunter standing up is shoved downwind, one crouched against it only rocked. */
	private static void strike(final ServerLevel level, final ServerPlayer player, final Vec3 way) {
		RESTING.put(player.getUUID(), REST);
		if (sheltered(level, player, way)) {
			// in the lee of a pillar or a wall the gust goes over and round them
			level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.WEATHER,
				0.4F, 0.5F);
			return;
		}
		boolean braced = player.isShiftKeyDown();
		double shove = braced ? BRACED : SHOVE;
		player.push(way.x * shove, braced ? 0.0 : 0.25, way.z * shove);
		player.syncVelocity = true;
		level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.WEATHER,
			0.8F, 0.6F);
	}

	/** Whether something solid stands between a hunter and the wind, within a couple of steps upwind at body height. */
	public static boolean sheltered(final ServerLevel level, final ServerPlayer player, final Vec3 way) {
		for (double back = 0.8; back <= LEE; back += 0.5) {
			BlockPos at = BlockPos.containing(player.getX() - way.x * back, player.getY() + 0.9, player.getZ() - way.z * back);
			if (level.getBlockState(at).isCollisionShapeFullBlock(level, at)) {
				return true;
			}
		}
		return false;
	}

	/** The way the gust coming at a hunter blows, or null if none is coming, for tests. */
	public static @Nullable Vec3 way(final ServerPlayer player) {
		Gust gust = COMING.get(player.getUUID());
		return gust == null ? null : gust.way();
	}

	/** Whether a gust is coming at a hunter now, for tests. */
	public static boolean coming(final ServerPlayer player) {
		return COMING.containsKey(player.getUUID());
	}
}
