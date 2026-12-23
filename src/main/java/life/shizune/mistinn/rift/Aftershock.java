package life.shizune.mistinn.rift;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.wild.WildWeather;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 裂隙餘震: a sealed rift never quite heals. Now and then after dark the scar shudders and the sky over it tears a
 * little way open again: for a few minutes the rift strikes the ground round any hunter on the scar, each strike marked
 * a moment before by a ring of red light (step out of it), and walkers come down beams of light onto the scar near them.
 * It passes at the latest at dawn, and a scar keeps still a good while after.
 */
public final class Aftershock {
	public static final WildWeather WEATHER = new WildWeather(new WildWeather.Spec("aftershock", Domain.Kind.RIFT, 200, 1800, 3000,
		24000, 900, true, ChatFormatting.DARK_RED, MistinnSounds.AFTERSHOCK_RUMBLE), "aftershocks", "aftershock_sky",
		domain -> domain.phase() == Domain.Phase.SCAR);

	/** How long a ring burns before the strike, how far a strike reaches and how hard it hits. */
	public static final int MARKED = 30;
	public static final double REACH = 2.0;
	public static final float DAMAGE = 6.0F;
	/** The odds, each second, that the rift strikes near a hunter on the scar, and how many rings may burn round one at once. */
	public static final int STRIKE_ODDS = 3;
	private static final int RINGS = 2;
	/** How many walkers come down round each hunter as it breaks, and the most that may roam round one after. */
	public static final int FIRST_WALKERS = 2;
	public static final int MOST_WALKERS = 4;
	/** How often (in seconds) another walker may come down while it lasts. */
	private static final int WALKER_EVERY = 30;
	private static final DustParticleOptions MARK = new DustParticleOptions(0xE03A1E, 1.4F);
	private static final DustParticleOptions BEAM = new DustParticleOptions(0xFF5A2A, 2.0F);

	/** One ring burning on the ground: where, and in how many ticks the rift strikes it. */
	private static final class Ring {
		private final Vec3 at;
		private final UUID near;
		private int left;

		private Ring(final Vec3 at, final UUID near) {
			this.at = at;
			this.near = near;
			this.left = MARKED;
		}
	}

	private static final List<Ring> RINGS_BURNING = new ArrayList<>();
	/** The hunters it has already sent the first walkers after, this time it breaks (by the domain it broke over). */
	private static final Map<UUID, Integer> MET = new HashMap<>();

	private Aftershock() {
	}

	/** Sets the aftershocks going: the weather itself, and the strikes and walkers while it lasts. */
	public static void start() {
		WEATHER.start();
		ServerTickEvents.END_SERVER_TICK.register(Aftershock::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> MET.remove(handler.getPlayer().getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			RINGS_BURNING.clear();
			MET.clear();
		});
	}

	private static void tick(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		burn(level);
		if (server.getTickCount() % 20 != 0) {
			return;
		}
		RandomSource random = level.getRandom();
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator() || player.isCreative() || !player.isAlive()) {
				continue;
			}
			Domain over = WEATHER.ragingOver(level, player.getX(), player.getZ());
			if (over == null) {
				MET.remove(player.getUUID());
				continue;
			}
			Integer met = MET.get(player.getUUID());
			if (met == null || met != over.id()) {
				MET.put(player.getUUID(), over.id());
				for (int i = 0; i < FIRST_WALKERS && walkers(level, player) < MOST_WALKERS; i++) {
					walker(level, player, random);
				}
			} else if (random.nextInt(WALKER_EVERY) == 0 && walkers(level, player) < MOST_WALKERS) {
				walker(level, player, random);
			}
			if (random.nextInt(STRIKE_ODDS) == 0 && burning(player) < RINGS) {
				mark(level, player, random);
			}
		}
	}

	/** A ring of red light on the ground: right under the hunter as often as not, or a little way off. */
	public static void mark(final ServerLevel level, final ServerPlayer player, final RandomSource random) {
		Vec3 at = player.position();
		if (random.nextBoolean()) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double reach = 2.0 + random.nextDouble() * 4.0;
			at = at.add(Math.cos(angle) * reach, 0.0, Math.sin(angle) * reach);
		}
		BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(at));
		if (top.getY() - at.y >= 6.0) {
			// deep under the scar, or under a mountain of roof: it does not reach down there
			return;
		}
		Vec3 ground = new Vec3(at.x, Math.abs(top.getY() - at.y) < 6.0 ? top.getY() : at.y, at.z);
		RINGS_BURNING.add(new Ring(ground, player.getUUID()));
		level.playSound(null, ground.x, ground.y, ground.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.2F, 0.7F);
	}

	private static int burning(final ServerPlayer player) {
		int n = 0;
		for (Ring ring : RINGS_BURNING) {
			if (ring.near.equals(player.getUUID())) {
				n++;
			}
		}
		return n;
	}

	/** The rings burn, a little brighter as the strike comes, and the rift strikes each in its turn. */
	private static void burn(final ServerLevel level) {
		if (RINGS_BURNING.isEmpty()) {
			return;
		}
		List<Ring> struck = new ArrayList<>();
		for (Ring ring : RINGS_BURNING) {
			ring.left--;
			if (ring.left <= 0) {
				strike(level, ring.at);
				struck.add(ring);
			} else if (ring.left % 3 == 0) {
				int points = ring.left < MARKED / 3 ? 16 : 10;
				for (int i = 0; i < points; i++) {
					double angle = i * Math.PI * 2.0 / points;
					level.sendParticles(MARK, ring.at.x + Math.cos(angle) * REACH, ring.at.y + 0.15, ring.at.z + Math.sin(angle) * REACH,
						1, 0.0, 0.0, 0.0, 0.0);
				}
			}
		}
		RINGS_BURNING.removeAll(struck);
	}

	private static void strike(final ServerLevel level, final Vec3 at) {
		LightningBolt bolt = net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
		if (bolt != null) {
			bolt.snapTo(at);
			bolt.setVisualOnly(true);
			level.addFreshEntity(bolt);
		}
		for (int y = 0; y < 24; y += 2) {
			level.sendParticles(BEAM, true, true, at.x, at.y + y, at.z, 2, 0.15, 0.8, 0.15, 0.0);
		}
		level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, 1, 0.0, 0.0, 0.0, 0.0);
		for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(REACH, 3.0, REACH),
			e -> e.isAlive() && !(e instanceof RiftTouched) && e.position().distanceTo(at) <= REACH + 0.5)) {
			hit.hurtServer(level, level.damageSources().lightningBolt(), DAMAGE);
		}
	}

	private static int walkers(final ServerLevel level, final ServerPlayer player) {
		return level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32.0, 16.0, 32.0), mob -> mob instanceof RiftTouched).size();
	}

	/** A walker comes down a beam of light onto the scar, a little way off from a hunter. */
	private static void walker(final ServerLevel level, final ServerPlayer player, final RandomSource random) {
		for (int i = 0; i < 10; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double reach = 9.0 + random.nextDouble() * 7.0;
			BlockPos column = BlockPos.containing(player.getX() + Math.cos(angle) * reach, 0, player.getZ() + Math.sin(angle) * reach);
			if (!level.isLoaded(column)) {
				continue;
			}
			BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
			if (Math.abs(at.getY() - player.getY()) > 8.0 || !level.getFluidState(at).isEmpty() || !level.getFluidState(at.below()).isEmpty()) {
				continue;
			}
			RiftWalker walker = MistinnEntities.RIFT_WALKER.spawn(level, at, EntitySpawnReason.EVENT);
			if (walker == null) {
				continue;
			}
			walker.setTarget(player);
			for (int y = 0; y < 40; y += 2) {
				level.sendParticles(BEAM, true, true, at.getX() + 0.5, at.getY() + y, at.getZ() + 0.5, 1, 0.08, 0.6, 0.08, 0.0);
			}
			level.playSound(null, at, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 2.0F, 0.5F);
			return;
		}
	}

	/** Where the rift will strike next, for tests. */
	public static List<Vec3> rings() {
		List<Vec3> all = new ArrayList<>();
		for (Ring ring : RINGS_BURNING) {
			all.add(ring.at);
		}
		return all;
	}
}
