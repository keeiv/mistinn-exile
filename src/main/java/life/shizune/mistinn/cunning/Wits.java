package life.shizune.mistinn.cunning;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.WeakHashMap;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.enemy.EnemyRig;
import life.shizune.mistinn.enemy.ExecutionService;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.enemy.WindupService;
import life.shizune.mistinn.medical.TreatmentService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * 心眼: what every creature that fights up close learns from the tenth day, read off what the hunter is doing as a
 * person watching would. A hunter drawing a bow on it is not walked at in a straight line: it weaves as it comes. A
 * hunter who stops to eat, drink or bind a wound is rushed. A hunter running from it is followed a little faster, so
 * the fight cannot be walked away from for ever, though never faster than a hunter can run. The pack learns to strike
 * from more sides at once, and on a normal world to feint and to hold its blow, never more than Rust Anchor already
 * does. All of it grows with the days and stands down on easy worlds by half.
 */
public final class Wits {
	/** How far from its hunter a creature is watched. */
	public static final double RANGE = 24.0;
	/** Nearer than this a hunter drawing a bow is just closed on; further than the range, not weaved at. */
	public static final double WEAVE_NEAR = 5.0;
	/** The least cunning that weaves under a drawn bow. */
	public static final float WEAVES = 0.2F;
	/** Ticks spent on one side of the weave. */
	public static final int WEAVE_TICKS = 12;
	/** How far off a fleeing hunter must be before the creature hurries after them. */
	public static final double FLEEING = 8.0;
	/** The most a rush at a hunter who stopped to eat or mend adds to a creature's pace, at the height of its cunning. */
	public static final float RUSH = 0.2F;
	/** The most a fleeing hunter adds. */
	public static final float FOLLOW = 0.15F;
	/** The most a normal world's feints and held blows come to. */
	public static final float FEINT = 0.15F;
	public static final float HOLD = 0.15F;
	/** From this cunning on, three of a pack go in at once instead of two. */
	public static final float PINCER = 0.6F;

	private static final Identifier PACE = Mistinn.id("cunning_pace");
	/** The creatures whose pace is changed now, so it can be taken off again. */
	private static final Set<Mob> PACED = Collections.newSetFromMap(new WeakHashMap<>());

	private Wits() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(Wits::tick);
	}

	/** The chance this creature's windup is a feint: a normal world's grows with the days, never past what the world already rolls. */
	public static float feint(final Mob mob, final float made) {
		return Math.max(made, Cunning.level(mob) * FEINT);
	}

	/** The chance this creature holds a blow past its windup. */
	public static float hold(final Mob mob, final float made) {
		return Math.max(made, Cunning.level(mob) * HOLD);
	}

	/** How many of a pack go in at once at this hunter. */
	public static int strikers(final ServerPlayer hunter, final int made) {
		return Cunning.level(hunter) >= PINCER ? Math.max(made, 3) : made;
	}

	/** Whether the hunter is drawing a bow or a crossbow. */
	public static boolean drawing(final ServerPlayer hunter) {
		if (!hunter.isUsingItem()) {
			return false;
		}
		ItemStack using = hunter.getUseItem();
		return using.getItem() instanceof BowItem || using.getItem() instanceof CrossbowItem;
	}

	/** Whether the hunter has stopped to eat, drink or bind a wound. */
	public static boolean mending(final ServerPlayer hunter) {
		return TreatmentService.active(hunter) || hunter.isUsingItem() && hunter.getUseItem().has(DataComponents.CONSUMABLE);
	}

	/** Whether the hunter is looking at this creature, near enough to aim. */
	public static boolean aimedAt(final ServerPlayer hunter, final Mob mob) {
		Vec3 to = mob.getEyePosition().subtract(hunter.getEyePosition()).normalize();
		return hunter.getLookAngle().dot(to) > 0.9 && hunter.hasLineOfSight(mob);
	}

	/** A creature that fights this hunter up close, free to move as it likes now. */
	static boolean closeFighter(final Mob mob, final ServerPlayer hunter) {
		EnemyRig rig = EnemyRig.of(mob.getType());
		return mob instanceof Enemy && mob.isAlive() && !mob.isNoAi() && mob.getTarget() == hunter && rig != null && rig.windupTicks() > 0
			&& !mob.isPassenger() && !WindupService.winding(mob) && !StaggerService.staggered(mob) && !ExecutionService.holdsMob(mob);
	}

	private static void tick(final ServerLevel level) {
		float world = Cunning.level(level);
		if (world <= 0.0F && PACED.isEmpty()) {
			return;
		}
		Set<Mob> seen = new HashSet<>();
		if (world > 0.0F) {
			long now = level.getGameTime();
			for (ServerPlayer hunter : level.players()) {
				if (!BodyService.applies(hunter) || !hunter.isAlive()) {
					continue;
				}
				float cunning = Cunning.level(hunter);
				boolean drawing = drawing(hunter);
				boolean mending = mending(hunter);
				for (Mob mob : level.getEntitiesOfClass(Mob.class, hunter.getBoundingBox().inflate(RANGE), m -> closeFighter(m, hunter))) {
					seen.add(mob);
					double distance = mob.distanceTo(hunter);
					if (now % 5 == 0) {
						pace(mob, mending ? RUSH * cunning : fleeing(mob, hunter, distance) ? FOLLOW * cunning : 0.0F);
					}
					if (drawing && cunning >= WEAVES && distance > WEAVE_NEAR && mob.onGround() && aimedAt(hunter, mob)) {
						weave(mob, hunter, cunning, now);
					}
				}
			}
		}
		// a creature no longer hunting near anyone goes back to its own pace
		PACED.removeIf(mob -> {
			if (seen.contains(mob) && mob.level() == level) {
				return false;
			}
			if (mob.level() == level || mob.isRemoved()) {
				// taken off here, not through pace(): that would take the creature out of the set being gone through
				unpace(mob);
				return true;
			}
			return false;
		});
	}

	/** Whether the hunter is getting away from the creature, far enough off to be worth hurrying after. */
	private static boolean fleeing(final Mob mob, final ServerPlayer hunter, final double distance) {
		if (distance < FLEEING) {
			return false;
		}
		Vec3 away = hunter.position().subtract(mob.position()).multiply(1.0, 0.0, 1.0).normalize();
		return hunter.getKnownMovement().multiply(1.0, 0.0, 1.0).dot(away) > 0.05;
	}

	/** Gives a creature its own pace back, leaving the list of paced creatures alone. */
	private static void unpace(final Mob mob) {
		AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed != null) {
			speed.removeModifier(PACE);
		}
	}

	/** Sets how much faster than its own pace the creature goes now: 0 takes the change off. */
	private static void pace(final Mob mob, final float share) {
		AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed == null) {
			return;
		}
		if (share <= 0.0F) {
			speed.removeModifier(PACE);
			PACED.remove(mob);
			return;
		}
		speed.addOrUpdateTransientModifier(new AttributeModifier(PACE, share, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		PACED.add(mob);
	}

	/** A step to one side, then the other, as it comes on: a creature walked at by a drawn bow is hard to line up. */
	private static void weave(final Mob mob, final ServerPlayer hunter, final float cunning, final long now) {
		Vec3 toward = hunter.position().subtract(mob.position()).multiply(1.0, 0.0, 1.0);
		if (toward.lengthSqr() < 1.0E-6) {
			return;
		}
		Vec3 side = new Vec3(-toward.z, 0.0, toward.x).normalize();
		int beat = (int) ((now + mob.getId() * 7L) / WEAVE_TICKS);
		double push = 0.02 + 0.05 * cunning;
		mob.setDeltaMovement(mob.getDeltaMovement().add(side.scale(beat % 2 == 0 ? push : -push)));
		mob.syncVelocity = true;
	}
}
