package life.shizune.mistinn.enemy;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * 掩護: what the world itself takes off a hunter's noise and their scent. Rain drums on leaves, roofs and ground, and a
 * step or a blow under it carries less far; in a thunderstorm less again. It is heard under a roof and a little way
 * into the ground too, and no deeper. Falling on the hunter, it washes the smell of blood off them. What they go on
 * tells as well: moss, snow, wool and a hide on the floor swallow a step, gravel, iron, glass and shallow water give it
 * away. Mud rubbed on hides the smell of them ({@link Mud}).
 *
 * <p>However much of this comes together, a noise still carries at least a share of its own reach ({@link #LEAST}): the
 * world helps a careful hunter, it does not make them silent. The one thing that does is thunder: while a clap rolls over
 * them, nothing a hunter does is heard, but for a bell.
 */
public final class Cover {
	/** What is left of a noise in the rain, and in a thunderstorm's. */
	public static final double RAIN = 0.65;
	public static final double STORM = 0.5;
	/** How far under the open sky the rain is still heard, in blocks. */
	public static final int RAIN_DEPTH = 8;
	/** What is left of the smell of blood on a hunter the rain falls on. */
	public static final double WASHED = 0.5;
	/** How long a clap of thunder rolls, how far from where the lightning struck, and how deep under the sky it still drowns things out. */
	public static final int ROLLS = 50;
	public static final double THUNDER_REACH = 160.0;
	public static final int THUNDER_DEPTH = 24;
	/** What is left of a step, a roll or a slide on soft ground, and how much louder it is on what rings, crunches or splashes. */
	public static final double SOFT = 0.6;
	public static final double LOUD = 1.35;
	public static final TagKey<Block> QUIET_GROUND = TagKey.create(Registries.BLOCK, Mistinn.id("quiet_ground"));
	public static final TagKey<Block> LOUD_GROUND = TagKey.create(Registries.BLOCK, Mistinn.id("loud_ground"));
	/** However well covered, a noise carries at least this share of its own reach. */
	public static final double LEAST = 0.3;

	/** A clap of thunder still rolling. */
	private record Clap(ResourceKey<Level> dimension, Vec3 at, long until) {
	}

	private static final List<Clap> CLAPS = new ArrayList<>();

	private Cover() {
	}

	static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof LightningBolt && !entity.isSilent()) {
				long now = level.getGameTime();
				CLAPS.removeIf(clap -> clap.dimension().equals(level.dimension()) && clap.until() < now);
				CLAPS.add(new Clap(level.dimension(), entity.position(), now + ROLLS));
			}
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> CLAPS.clear());
	}

	/** How far a noise that would carry this far from this hunter still carries, for what covers it. */
	static double noise(final ServerPlayer hunter, final NoiseService.Noise noise, final double bare, final double ears) {
		if (thunder(hunter.level(), hunter.position())) {
			return 0.0;
		}
		// what the hunter's own quiet already took is theirs to keep, the floor is only for what the world adds to it
		return Math.max(Math.min(bare, noise.radius * ears * LEAST), bare * rain(hunter.level(), hunter.blockPosition()) * (feet(noise) ? ground(hunter) : 1.0));
	}

	/** Whether it is a noise of the hunter's feet or body on the ground. */
	public static boolean feet(final NoiseService.Noise noise) {
		return switch (noise) {
			case SPRINT, ROLL, SLIDE, LANDING -> true;
			default -> false;
		};
	}

	/** What the ground under the hunter makes of their steps. */
	public static double ground(final ServerPlayer hunter) {
		if (hunter.isInWater()) {
			return hunter.isUnderWater() ? SOFT : LOUD;
		}
		// a thin thing lying on the ground is what the foot meets
		BlockState lying = hunter.level().getBlockState(hunter.blockPosition());
		double on = ground(lying);
		return on != 1.0 ? on : ground(hunter.level().getBlockState(hunter.getOnPos()));
	}

	/** What a kind of ground makes of a step. */
	public static double ground(final BlockState state) {
		return state.is(QUIET_GROUND) ? SOFT : state.is(LOUD_GROUND) ? LOUD : 1.0;
	}

	/** How much of the scent of a bleeding hunter is left where they stand. */
	static double scent(final ServerPlayer hunter) {
		return hunter.level().isRainingAt(BlockPos.containing(hunter.getEyePosition())) ? WASHED : Mud.left(hunter) > 0L ? Mud.SCENT : 1.0;
	}

	/** Whether a clap of thunder is rolling over this place. */
	public static boolean thunder(final ServerLevel level, final Vec3 at) {
		if (CLAPS.isEmpty() || level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(at.x), Mth.floor(at.z)) - at.y > THUNDER_DEPTH) {
			return false;
		}
		long now = level.getGameTime();
		return CLAPS.stream().anyMatch(clap -> clap.dimension().equals(level.dimension()) && now <= clap.until() && clap.at().closerThan(at, THUNDER_REACH));
	}

	/** What the rain leaves of a noise made here: all of it where none falls, or too deep to hear it. */
	public static double rain(final ServerLevel level, final BlockPos at) {
		if (!level.isRaining() || level.getBiome(at).value().getPrecipitationAt(at, level.getSeaLevel()) != Biome.Precipitation.RAIN
			|| level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) - at.getY() > RAIN_DEPTH) {
			return 1.0;
		}
		return level.isThundering() ? STORM : RAIN;
	}
}
