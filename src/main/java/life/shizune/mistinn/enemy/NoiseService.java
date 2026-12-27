package life.shizune.mistinn.enemy;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.sound.LoadedBlocks;
import life.shizune.mistinn.sound.SoundRays;
import life.shizune.mistinn.terra.CrystalLizard;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 聽覺與嗅覺: what a hunter does makes noise, and the hostile creatures that hear it come to look.
 * Hearing is not seeing: a creature with nothing to chase walks to where the sound was, looks
 * about, and gives up if it finds nothing; only once it sees the hunter does the vanilla targeting
 * take over. Crouching muffles most of it. A bleeding hunter leaves a scent that carries further.
 *
 * <p>A creature hears through the same world the hunter does ({@link SoundRays}, as the client's acoustics hear it):
 * every block of stone between a noise and its ears cuts how far the noise carries, wool more, a closed door less, and a
 * noise finds its way round through a doorway or past a corner. A hunter crouched behind a thick wall is near silent; one
 * sprinting past an open door is not. A scent is no sound: it drifts by distance alone; and a golden bell's toll, meant
 * to call the whole shore from inside a lighthouse, carries past any wall. What the world itself drowns out or washes
 * off (the rain) is {@link Cover}'s to say.
 *
 * <p>Light gives a hunter away, and the dark hides one who keeps low. In the dark (the place's own light, not what they
 * carry; in a world with a sky), a hunter crouched with no light in hand is seen from only a share of a creature's usual
 * reach ({@link #IN_THE_DARK}); one walking upright is seen as ever; one with a lantern, a torch or a flare is seen as ever,
 * and from further: every listening creature with nothing to chase that has them in its line of sight, out to a reach
 * that grows with the light, comes to look where the light is. The night-vision goggles' stalking mode hides the light
 * too.
 */
public final class NoiseService {
	/** The sounds a hunter makes, and how far each carries in blocks. */
	public enum Noise {
		SWING(10.0, true, false),
		HEAVY(18.0, true, false),
		ROLL(10.0, true, false),
		SLIDE(12.0, true, false),
		SPRINT(12.0, true, false),
		/** Coming down hard, from a fall just long enough to count; a longer one carries further ({@link Clatter}). */
		LANDING(8.0, true, false),
		/** A door, a gate or a lid opened or shut by hand ({@link Clatter}). */
		DOOR(8.0, true, false),
		/** Tearing a kit open, a syringe cap: treatment is never quiet. */
		TREATMENT(16.0, false, false),
		/** A golden bell calls whatever walks the shore: rung inside a lighthouse's stone, it is meant to carry past it. */
		BELL(24.0, false, true),
		/** The smell of a bleeding hunter, given off every {@link #SCENT_INTERVAL} ticks. */
		BLOOD(20.0, false, true);

		public final double radius;
		/** Whether crouching halves how far it carries. */
		public final boolean muffled;
		/** Whether walls take nothing off it: a bell's toll, a scent. */
		public final boolean throughWalls;

		Noise(final double radius, final boolean muffled, final boolean throughWalls) {
			this.radius = radius;
			this.muffled = muffled;
			this.throughWalls = throughWalls;
		}
	}

	/** Where a creature heard something, and until when it keeps looking. */
	public record Heard(Vec3 at, long since, long until) {
	}

	/** A hunter makes the same kind of noise at most this often, in ticks. */
	public static final int REPEAT = 10;
	public static final int SCENT_INTERVAL = 40;
	/** Each destroyed part makes the blood smell this much further, in blocks. */
	public static final double SCENT_PER_DEAD_PART = 4.0;
	/** How long a creature keeps looking for what it heard, in ticks. */
	public static final int SEARCH = 160;

	/** How often a carried light is looked at, how bright it must be to give a hunter away, how dark the place must be, and how far each step of its brightness is seen. */
	public static final int LIGHT_EVERY = 20;
	public static final int LIGHT_SEEN = 8;
	public static final int DARK = 6;
	public static final double SEEN_PER_LIGHT = 1.6;
	/** How much of its usual reach a creature sees a hunter from, crouched in the dark with no light. */
	public static final double IN_THE_DARK = 0.4;
	/** How far off a hunter shining with gilt dust (or anything that makes them glow) is seen, dark or not. */
	public static final double SHINING_SEEN = 14.0;

	/** Nearer than this to its quarry, no noise draws a creature off. */
	public static final double UPON = 5.0;
	/** How much of a noise's reach is left past one solid block in its way; each further block takes as much again. */
	public static final double THROUGH_A_BLOCK = 0.58;
	/** The server's own walker of lines, for the creatures' ears; on the server thread only. */
	private static final SoundRays RAYS = new SoundRays();

	private static final Map<Mob, Heard> HEARD = new WeakHashMap<>();
	private static final Map<UUID, long[]> LAST = new HashMap<>();

	private NoiseService() {
	}

	/** Whether this creature hunts by ear: hostile, not merely provoked, steered by goals, not a boss. */
	public static boolean listens(final Mob mob) {
		return mob instanceof Enemy && !CrystalLizard.companion(mob) && !(mob instanceof NeutralMob) && mob instanceof PathfinderMob
			&& !(mob instanceof life.shizune.mistinn.keeper.Keeper) && !(mob instanceof WitherBoss) && !(mob instanceof EnderDragon)
			&& !mob.getGoalSelector().getAvailableGoals().isEmpty();
	}

	/** How far this noise carries from this hunter now. */
	public static double radius(final ServerPlayer hunter, final Noise noise) {
		// a Rust Anchor shore listens harder
		double ears = life.shizune.mistinn.hardship.Ferocity.of(hunter.level()).hearing();
		if (noise == Noise.BLOOD) {
			return (noise.radius + SCENT_PER_DEAD_PART * BodyService.get(hunter).destroyedCount()) * ears * Cover.scent(hunter);
		}
		// what the hunter wears rattles or keeps quiet
		double bare = (noise.muffled && hunter.isShiftKeyDown() ? noise.radius / 2.0 : noise.radius) * ears * life.shizune.mistinn.gear.GearBurden.noise(hunter)
			* life.shizune.mistinn.skill.SpeedPerks.noise(hunter, noise);
		// a bell is meant to be heard over anything
		return noise.throughWalls ? bare : Cover.noise(hunter, noise, bare, ears);
	}

	/** The hunter made this noise where they stand. */
	public static void emit(final ServerPlayer hunter, final Noise noise) {
		emit(hunter, noise, 1.0);
	}

	/** As {@link #emit(ServerPlayer, Noise)}, {@code louder} times as far as such a noise usually carries. */
	public static void emit(final ServerPlayer hunter, final Noise noise, final double louder) {
		if (!BodyService.applies(hunter) || hunter.isSpectator() || hunter.isDeadOrDying() || life.shizune.mistinn.team.DownService.isDown(hunter)) {
			return;
		}
		// in the night-vision goggles' stalking mode the hunter's own movements make no sound (treatment and bells still do)
		if (noise.muffled && life.shizune.mistinn.gear.NightVision.stalking(hunter)) {
			return;
		}
		long now = hunter.level().getGameTime();
		long[] last = LAST.computeIfAbsent(hunter.getUUID(), id -> new long[Noise.values().length]);
		if (now - last[noise.ordinal()] < REPEAT && last[noise.ordinal()] != 0L) {
			return;
		}
		last[noise.ordinal()] = now;
		double carries = radius(hunter, noise) * louder;
		reach(hunter.level(), hunter.position(), carries, !noise.throughWalls, mob -> true, null);
		// what the hunter does with their hands, or a bell, frightens no animal
		if (noise.muffled) {
			BoltGoal.startle(hunter.level(), hunter.position(), carries);
		}
	}

	/** Every listening creature in range with nothing to chase, and no wall too thick between, comes to look. */
	public static int hear(final ServerLevel level, final Vec3 at, final double radius) {
		return hear(level, at, radius, null);
	}

	/** As {@link #hear(ServerLevel, Vec3, double)}, telling {@code each} of every creature that comes. */
	public static int hear(final ServerLevel level, final Vec3 at, final double radius, final java.util.function.@Nullable Consumer<Mob> each) {
		BoltGoal.startle(level, at, radius);
		return reach(level, at, radius, true, mob -> true, each);
	}

	/**
	 * Every listening creature in range that chases a hunter it cannot see, and is not right upon, lets them go: for a
	 * noise so plain (a bell ringing on the ground) that it seems the likelier place to look.
	 */
	public static void distract(final ServerLevel level, final Vec3 at, final double radius) {
		for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(radius),
			m -> m.isAlive() && !m.isNoAi() && m.getTarget() instanceof ServerPlayer && !(m instanceof GreatBeast) && listens(m))) {
			if (mob.distanceTo(mob.getTarget()) > UPON && !mob.hasLineOfSight(mob.getTarget()) && !ExecutionService.holdsMob(mob) && carries(level, at, radius, mob)) {
				mob.setTarget(null);
				mob.getNavigation().stop();
			}
		}
	}

	/** Every listening creature in range with nothing to chase comes after a scent, whatever stands between. */
	public static int smell(final ServerLevel level, final Vec3 at, final double radius) {
		return smell(level, at, radius, mob -> true);
	}

	/** As {@link #smell(ServerLevel, Vec3, double)}, only for the creatures {@code whose} noses it can reach. */
	public static int smell(final ServerLevel level, final Vec3 at, final double radius, final java.util.function.Predicate<Mob> whose) {
		return reach(level, at, radius, false, whose, null);
	}

	/** How much of a noise's reach is left with a depth of solid blocks in its way. */
	public static double carry(final float depth) {
		return Math.pow(THROUGH_A_BLOCK, Math.max(0.0F, depth));
	}

	/** Whether a noise at a point carries to a creature's ears, by its reach and whatever stands between. */
	public static boolean carries(final ServerLevel level, final Vec3 at, final double radius, final Mob mob) {
		double far = mob.position().distanceTo(at);
		if (far > radius) {
			return false;
		}
		return carries(new LoadedBlocks(level), at, radius, far, mob);
	}

	private static boolean carries(final LoadedBlocks blocks, final Vec3 at, final double radius, final double far, final Mob mob) {
		// how far is measured as it always was, from where the creature stands; the ear is only where the line ends
		Vec3 ear = mob.getEyePosition();
		// straight through first: most noises are heard or not without looking round any corner
		if (far <= radius * carry(RAYS.through(blocks, at, ear))) {
			return true;
		}
		return far <= radius * carry(RAYS.around(blocks, at, ear));
	}

	private static int reach(final ServerLevel level, final Vec3 at, final double radius, final boolean walls, final java.util.function.Predicate<Mob> whose,
		final java.util.function.@Nullable Consumer<Mob> each) {
		long now = level.getGameTime();
		double radiusSq = radius * radius;
		LoadedBlocks blocks = walls ? new LoadedBlocks(level) : null;
		int heard = 0;
		for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(radius),
			m -> m.isAlive() && !m.isNoAi() && m.getTarget() == null && listens(m) && whose.test(m))) {
			double distSq = mob.position().distanceToSqr(at);
			if (distSq > radiusSq || ExecutionService.holdsMob(mob)) {
				continue;
			}
			if (blocks != null && !carries(blocks, at, radius, Math.sqrt(distSq), mob)) {
				continue;
			}
			// not exactly the spot: an ear gives a direction and a rough distance
			Vec3 near = at.add((mob.getRandom().nextDouble() - 0.5) * 3.0, 0.0, (mob.getRandom().nextDouble() - 0.5) * 3.0);
			HEARD.put(mob, new Heard(near, now, now + SEARCH));
			if (each != null) {
				each.accept(mob);
			}
			heard++;
		}
		return heard;
	}

	/** What this creature is going to look into, or null. */
	public static @Nullable Heard heard(final Mob mob) {
		Heard heard = HEARD.get(mob);
		if (heard != null && mob.level().getGameTime() > heard.until()) {
			HEARD.remove(mob);
			return null;
		}
		return heard;
	}

	public static void forget(final Mob mob) {
		HEARD.remove(mob);
	}

	/** Whether the dark hides this hunter: crouched, no light in hand, not shining, in a place dark of itself under a sky. */
	public static boolean hidden(final ServerPlayer hunter) {
		return BodyService.applies(hunter) && hunter.isShiftKeyDown() && !shining(hunter) && hunter.level().dimensionType().hasSkyLight()
			&& life.shizune.mistinn.gear.CarriedLight.bright(hunter) < LIGHT_SEEN && dark(hunter);
	}

	private static boolean dark(final ServerPlayer hunter) {
		return hunter.level().getMaxLocalRawBrightness(net.minecraft.core.BlockPos.containing(hunter.getEyePosition())) <= DARK;
	}

	/** How far off a hunter is seen by the light they carry, in the dark; nought if they are not. */
	public static double seen(final ServerPlayer hunter) {
		if (!BodyService.applies(hunter) || hunter.isSpectator() || hunter.isCreative() || hunter.isDeadOrDying() || life.shizune.mistinn.team.DownService.isDown(hunter)
			|| life.shizune.mistinn.gear.NightVision.stalking(hunter)) {
			return 0.0;
		}
		double hearing = life.shizune.mistinn.hardship.Ferocity.of(hunter.level()).hearing();
		// dusted gold by a gilt moth, they shine through the fog, light or no light
		double shine = shining(hunter) ? SHINING_SEEN * hearing : 0.0;
		int light = life.shizune.mistinn.gear.CarriedLight.bright(hunter);
		if (light < LIGHT_SEEN || !dark(hunter)) {
			return shine;
		}
		return Math.max(shine, light * SEEN_PER_LIGHT * hearing);
	}

	/** Whether a hunter shines where they stand, dusted gold or otherwise glowing, for anything looking to see. */
	public static boolean shining(final ServerPlayer hunter) {
		return hunter.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING);
	}

	/** Every listening creature with nothing to chase that has the hunter in sight, within a reach, comes to look at the light. */
	public static int see(final ServerPlayer hunter, final double reach) {
		ServerLevel level = hunter.level();
		long now = level.getGameTime();
		int saw = 0;
		for (Mob mob : level.getEntitiesOfClass(Mob.class, hunter.getBoundingBox().inflate(reach), m -> m.isAlive() && !m.isNoAi() && listens(m))) {
			if (mob.getTarget() != null || ExecutionService.holdsMob(mob) || mob.distanceTo(hunter) > reach || !mob.hasLineOfSight(hunter)) {
				continue;
			}
			Vec3 near = hunter.position().add((mob.getRandom().nextDouble() - 0.5) * 2.0, 0.0, (mob.getRandom().nextDouble() - 0.5) * 2.0);
			HEARD.put(mob, new Heard(near, now, now + SEARCH));
			saw++;
		}
		return saw;
	}

	/** Bleeding hunters give off their scent; lit ones in the dark are seen. */
	public static void tick(final MinecraftServer server) {
		if (server.getTickCount() % LIGHT_EVERY == 0) {
			for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
				double reach = seen(hunter);
				if (reach > 0.0) {
					see(hunter, reach);
				}
			}
		}
		for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
			BloodInWater.tick(hunter, server.getTickCount());
		}
		if (server.getTickCount() % SCENT_INTERVAL != 0) {
			return;
		}
		for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
			if (bleeding(hunter) && !BloodInWater.smell(hunter, radius(hunter, Noise.BLOOD))) {
				smell(hunter.level(), hunter.position(), radius(hunter, Noise.BLOOD));
			}
		}
	}

	public static boolean bleeding(final ServerPlayer hunter) {
		if (!BodyService.applies(hunter) || hunter.isDeadOrDying() || life.shizune.mistinn.team.DownService.isDown(hunter)) {
			return false;
		}
		for (BodyPart part : BodyPart.values()) {
			if (WoundService.drains(hunter, part)) {
				return true;
			}
		}
		return false;
	}

	public static void register() {
		Cover.register();
		BoltGoal.register();
		life.shizune.mistinn.wild.DozeGoal.register();
		Mud.register();
		ServerTickEvents.END_SERVER_TICK.register(NoiseService::tick);
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof PathfinderMob mob && listens(mob) && mob.getGoalSelector().getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof InvestigateGoal)) {
				// below the attack goals (they run only with a target), above wandering about
				mob.getGoalSelector().addGoal(4, new InvestigateGoal(mob));
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			LAST.remove(handler.getPlayer().getUUID());
			BloodInWater.forget(handler.getPlayer().getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			BloodInWater.clear();
			LAST.clear();
			HEARD.clear();
		});
	}

	/** Test hook: forgets every noise heard and made. */
	public static void forgetAll() {
		LAST.clear();
		HEARD.clear();
	}
}
