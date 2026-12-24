package life.shizune.mistinn.cunning;

import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.enemy.WindupService;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponItem;
import life.shizune.mistinn.weapon.flow.FlowService;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 舉盾: a creature with a shield in its other hand raises it at what it sees coming from in front: a heavy blow drawn
 * back, a bow drawn on it, a blade swung at it. The shield is the game's own, so it stops what comes from in front and
 * nothing from the side or behind; while it is up the creature walks slowly and strikes at nothing, and it lowers it to
 * strike. It is never up for long, and not raised again at once.
 *
 * <p>The answers are the ones a hunter would expect: go round it, wait for it to come down, or break it. An axe or a
 * charged heavy blow on the raised shield knocks it aside and rocks the creature back, and it cannot raise it again for
 * a while.
 */
public final class Guard {
	/** How near the hunter must be for the creature to raise its shield at them. */
	public static final double NEAR = 6.0;
	/** The longest the shield stays up, and how long after it comes down before it may go up again. */
	public static final int HELD = 40;
	public static final int REST = 30;
	/** How long a broken guard keeps the shield down. */
	public static final int BROKEN = 100;
	/** How much slower a creature walks behind its shield. */
	public static final double BEHIND = -0.5;
	/** The chance it raises the shield at something it sees coming, early and at the height of its cunning. */
	public static final float LEAST = 0.4F;
	public static final float MOST = 0.85F;

	private static final Identifier SLOW = Mistinn.id("cunning_guard_slow");
	/** For each creature with a shield: when it raised it, and when it may raise it again. */
	private static final Map<Mob, Long> RAISED = new WeakHashMap<>();
	private static final Map<Mob, Long> NEXT = new WeakHashMap<>();
	/** What each creature last weighed raising its shield at, so it decides once for each thing it sees. */
	private static final Map<Mob, Long> WEIGHED = new WeakHashMap<>();
	private static @Nullable Boolean forced;

	private Guard() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(Guard::tick);
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (entity instanceof Mob mob) {
				breaks(mob, source);
			}
			return true;
		});
	}

	/** Test hook: every chance to raise the shield is taken (true), never (false), or rolled (null). */
	public static void force(final @Nullable Boolean always) {
		forced = always;
	}

	/** Whether the creature has its shield up. */
	public static boolean guarding(final Mob mob) {
		return RAISED.containsKey(mob) && mob.isUsingItem();
	}

	/** Puts the shield down: to strike, when it has been up long enough, or when it is knocked aside. */
	public static void lower(final Mob mob, final int rest) {
		if (RAISED.remove(mob) != null) {
			mob.stopUsingItem();
			slow(mob, false);
			NEXT.put(mob, mob.level().getGameTime() + rest);
		}
	}

	private static void raise(final Mob mob) {
		mob.startUsingItem(InteractionHand.OFF_HAND);
		RAISED.put(mob, mob.level().getGameTime());
		slow(mob, true);
	}

	private static void slow(final Mob mob, final boolean on) {
		AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed == null) {
			return;
		}
		if (on) {
			speed.addOrUpdateTransientModifier(new AttributeModifier(SLOW, BEHIND, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		} else {
			speed.removeModifier(SLOW);
		}
	}

	private static void tick(final ServerLevel level) {
		long now = level.getGameTime();
		// a shield that has been up its time, or whose creature has turned to something else, comes down
		RAISED.entrySet().removeIf(entry -> {
			Mob mob = entry.getKey();
			if (mob.level() != level) {
				return false;
			}
			boolean done = !mob.isAlive() || now - entry.getValue() >= HELD || !mob.isUsingItem() || WindupService.winding(mob)
				|| !(mob.getTarget() instanceof ServerPlayer hunter) || threat(mob, hunter, now) == null && now - entry.getValue() >= 10;
			if (done) {
				mob.stopUsingItem();
				slow(mob, false);
				NEXT.put(mob, now + REST);
			}
			return done;
		});
		if (Cunning.level(level) <= 0.0F && forced == null) {
			return;
		}
		for (ServerPlayer hunter : level.players()) {
			if (!BodyService.applies(hunter) || !hunter.isAlive()) {
				continue;
			}
			for (Mob mob : level.getEntitiesOfClass(Mob.class, hunter.getBoundingBox().inflate(NEAR + 2.0),
				m -> m.getTarget() == hunter && m.isAlive() && Arming.held(m) == Arming.Craft.SHIELD && !RAISED.containsKey(m))) {
				Long threat = threat(mob, hunter, now);
				if (threat == null || threat.equals(WEIGHED.get(mob)) || now < NEXT.getOrDefault(mob, Long.MIN_VALUE)
					|| WindupService.winding(mob) || StaggerService.staggered(mob) || Moves.rolling(mob)) {
					continue;
				}
				WEIGHED.put(mob, threat);
				boolean takes = forced != null ? forced : mob.getRandom().nextFloat() < Mth.lerp(Cunning.level(hunter), LEAST, MOST);
				if (takes) {
					raise(mob);
				}
			}
		}
	}

	/**
	 * Something in front the creature would raise its shield at, named so it is weighed once: a heavy blow drawn back
	 * or a bow drawn on it (by when the hunter began), or a blade swung at it (by when). Null when there is none near, or
	 * the creature has not had time to take it in.
	 */
	private static @Nullable Long threat(final Mob mob, final ServerPlayer hunter, final long now) {
		if (mob.distanceTo(hunter) > NEAR || !inFront(mob, hunter)) {
			return null;
		}
		int reaction = Cunning.reaction(Cunning.level(mob));
		// a heavy blow, a bow, or something held ready to throw, its pin out
		boolean drawing = hunter.isUsingItem() && (hunter.getUseItem().getItem() instanceof WeaponItem || Wits.drawing(hunter)
			|| life.shizune.mistinn.tool.ThrowableToolItem.primed(hunter));
		if (drawing && hunter.getTicksUsingItem() >= reaction && Wits.aimedAt(hunter, mob)) {
			return now - hunter.getTicksUsingItem();
		}
		Long looms = FlowService.looms(hunter);
		if (looms != null && now - looms >= reaction && Wits.aimedAt(hunter, mob)) {
			return looms;
		}
		int cutting = FlowService.swinging(hunter);
		if ((hunter.isSwinging() && hunter.getSwingAnimation(0.0F) < 0.35F || cutting >= 0 && cutting < 35) && mob.distanceTo(hunter) <= 4.0) {
			// one swing is weighed once: a swing lasts about six ticks
			return now / 6L;
		}
		return null;
	}

	/** Whether the hunter stands before the creature, where its shield faces. */
	private static boolean inFront(final Mob mob, final ServerPlayer hunter) {
		Vec3 facing = Vec3.directionFromRotation(0.0F, mob.getYHeadRot());
		Vec3 to = hunter.position().subtract(mob.position()).multiply(1.0, 0.0, 1.0).normalize();
		return facing.dot(to) > 0.5;
	}

	/**
	 * An axe or a charged heavy blow, landing on a raised shield from in front, knocks it aside before the game weighs
	 * the block: the blow lands whole, the creature is rocked back, and the shield stays down a while.
	 */
	private static void breaks(final Mob mob, final DamageSource source) {
		if (!guarding(mob) || !(source.getEntity() instanceof ServerPlayer hunter) || !inFront(mob, hunter)) {
			return;
		}
		Weapon weapon = hunter.getMainHandItem().get(DataComponents.WEAPON);
		boolean axe = source.getDirectEntity() == hunter && weapon != null && weapon.disableBlockingForSeconds() > 0.0F;
		if (!axe && HeavyService.landing() == null) {
			return;
		}
		lower(mob, BROKEN);
		Vec3 blow = mob.position().subtract(hunter.position()).multiply(1.0, 0.0, 1.0);
		StaggerService.stagger(mob, StaggerService.TICKS, blow.lengthSqr() < 1.0E-6 ? Vec3.ZERO : blow.normalize());
		mob.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.SHIELD_BREAK.value(), SoundSource.HOSTILE, 1.0F, 0.9F);
	}

	/** Test hook. */
	public static void forgetAll() {
		RAISED.clear();
		NEXT.clear();
		WEIGHED.clear();
	}
}
