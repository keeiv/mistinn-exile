package life.shizune.mistinn.cunning;

import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.enemy.WindupService;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.Vec3;

/**
 * 釣竿: a creature with a rod in its other hand reels in a hunter who keeps out of its reach: one stood up out of it on
 * higher ground, one drawing a bow on it from a distance, one running from it. It raises the rod for a long breath
 * before the cast, with the line's whistle, so a hunter who sees it coming can step out of line, roll under the hook or
 * take it on a guard; caught, they have another breath to roll free before they are reeled in (see {@link RodHook}).
 * A rod is cast at one hunter now and then, never twice in quick succession, and never while the pack is using another
 * trick on them.
 */
public final class Rod {
	/** How near and how far the hunter must be. */
	public static final double NEAR = 6.0;
	public static final double FAR = 16.0;
	/** How much higher a hunter must stand to be out of its reach, and the highest it reels one down from. */
	public static final double ABOVE = 2.0;
	public static final double HIGHEST = 4.0;
	/** Ticks after a reel in which the hunter's fall is forgiven: the line pulls them down, it does not drop them. */
	public static final int FORGIVEN = 40;
	/** Ticks the rod is raised before the cast. */
	public static final int RAISE = 12;
	/** Ticks between two casts. */
	public static final int REST = 200;
	/** Ticks the pack's other tricks wait after a cast: the pull, and a breath after it. */
	public static final int AFTER = 40;
	/** Casts so far (for tests). */
	public static int casts;

	/** For each creature raising its rod, when it began; and when each may cast again. */
	private static final Map<Mob, Long> RAISING = new WeakHashMap<>();
	private static final Map<Mob, Long> NEXT = new WeakHashMap<>();
	private static final Map<ServerPlayer, Long> FALLS = new WeakHashMap<>();

	private Rod() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(Rod::tick);
	}

	/** Whether the creature is raising its rod for a cast. */
	public static boolean raising(final Mob mob) {
		return RAISING.containsKey(mob);
	}

	/** Runs after the creature's own AI each tick: it plants its feet while it raises the rod. */
	public static void holdStance(final Mob mob) {
		if (RAISING.containsKey(mob)) {
			mob.getNavigation().stop();
			mob.setZza(0.0F);
			mob.setXxa(0.0F);
		}
	}

	/** Whether this hunter is keeping out of the creature's reach in a way a rod answers. */
	public static boolean outOfReach(final Mob mob, final ServerPlayer hunter) {
		double distance = mob.distanceTo(hunter);
		if (distance < NEAR || distance > FAR || !mob.hasLineOfSight(hunter)) {
			return false;
		}
		double up = hunter.getY() - mob.getY();
		if (up >= ABOVE && up <= HIGHEST || Wits.drawing(hunter)) {
			return true;
		}
		Vec3 away = hunter.position().subtract(mob.position()).multiply(1.0, 0.0, 1.0).normalize();
		return hunter.getKnownMovement().multiply(1.0, 0.0, 1.0).dot(away) > 0.1;
	}

	/** A hunter just reeled in: no fall counts against them for a little while. */
	static void forgive(final ServerPlayer hunter) {
		hunter.resetFallDistance();
		FALLS.put(hunter, hunter.level().getGameTime() + FORGIVEN);
	}

	private static void tick(final ServerLevel level) {
		long now = level.getGameTime();
		FALLS.entrySet().removeIf(entry -> {
			if (entry.getKey().level() != level) {
				return false;
			}
			entry.getKey().resetFallDistance();
			return now >= entry.getValue();
		});
		RAISING.entrySet().removeIf(entry -> {
			Mob mob = entry.getKey();
			if (mob.level() != level) {
				return false;
			}
			if (!mob.isAlive() || StaggerService.staggered(mob) || Moves.rolling(mob) || !(mob.getTarget() instanceof ServerPlayer hunter)) {
				// knocked out of it, or it lost its quarry: the cast never comes
				Tell.clear(mob, Tell.CAST);
				return true;
			}
			mob.getNavigation().stop();
			mob.getLookControl().setLookAt(hunter, 30.0F, 30.0F);
			if (now - entry.getValue() < RAISE) {
				return false;
			}
			cast(level, mob, hunter);
			return true;
		});
		if (!Cunning.reached(level, Cunning.OFF_HAND)) {
			return;
		}
		for (ServerPlayer hunter : level.players()) {
			if (!BodyService.applies(hunter) || !hunter.isAlive() || !Budget.open(hunter)) {
				continue;
			}
			for (Mob mob : level.getEntitiesOfClass(Mob.class, hunter.getBoundingBox().inflate(FAR),
				m -> m.getTarget() == hunter && m.isAlive() && Arming.held(m) == Arming.Craft.ROD && !RAISING.containsKey(m))) {
				if (now < NEXT.getOrDefault(mob, Long.MIN_VALUE) || WindupService.winding(mob) || StaggerService.staggered(mob) || Moves.rolling(mob)
					|| !outOfReach(mob, hunter) || !Budget.take(hunter, RAISE + AFTER)) {
					continue;
				}
				RAISING.put(mob, now);
				NEXT.put(mob, now + REST);
				Tell.show(mob, Tell.CAST, RAISE, 0.0F);
				level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.HOSTILE, 0.9F, 0.6F);
				break;
			}
		}
	}

	/** Throws the hook from the creature's hand. */
	private static void cast(final ServerLevel level, final Mob mob, final ServerPlayer hunter) {
		Tell.clear(mob, Tell.CAST);
		RodHook hook = MistinnEntities.ROD_HOOK.create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
		if (hook == null) {
			return;
		}
		float yaw = mob.getYRot() * Mth.DEG_TO_RAD;
		// the other hand is the left: yaw 0 faces south, and the creature's left is to the east
		Vec3 hand = mob.position().add(Mth.cos(yaw) * 0.35, mob.getBbHeight() * 0.75, Mth.sin(yaw) * 0.35);
		hook.setPos(hand);
		hook.cast(mob, hunter);
		level.addFreshEntity(hook);
		mob.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT, false);
		level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.HOSTILE, 1.0F, 0.9F);
		casts++;
	}

	/** Test hook. */
	public static void forgetAll() {
		RAISING.clear();
		NEXT.clear();
		FALLS.clear();
		casts = 0;
		RodHook.reels = 0;
	}
}
