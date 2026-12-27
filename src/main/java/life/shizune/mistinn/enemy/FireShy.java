package life.shizune.mistinn.enemy;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.elite.Gloomfed;
import life.shizune.mistinn.gear.CarriedLight;
import life.shizune.mistinn.wild.FenGas;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 怕火: a wild beast after a hunter with a bare flame in hand does not come within reach of it. It goes round them just
 * outside the light's heart, growling, and looks for its courage. In time it finds it, and is not held off again for a
 * while; one that was just struck does not wait that long. Struck with the flame itself it catches, and shies afresh.
 */
public final class FireShy extends Goal {
	public static final TagKey<EntityType<?>> SHIES = TagKey.create(Registries.ENTITY_TYPE, Mistinn.id("shies_from_flame"));
	/** How far from the flame it keeps, and how near it comes before it minds. */
	public static final double KEEPS = 5.5;
	public static final double MINDS = 7.5;
	/** How long it is held off, at least and up to how much longer, and how long its courage then lasts, in ticks. */
	public static final int HELD = 160;
	public static final int HELD_MORE = 120;
	public static final int BOLD = 300;
	/** How long one that was struck by the hunter thinks of nothing else. */
	public static final int STUNG = 50;

	/** Until when each has got the better of its fear. */
	private static final Map<Mob, Long> BRAVE = new WeakHashMap<>();
	private static final Set<Mob> SHYING = Collections.newSetFromMap(new WeakHashMap<>());

	private final PathfinderMob mob;
	private @Nullable Player hunter;
	private int left;
	private int growl;
	private int repath;
	private int round;

	private FireShy(final PathfinderMob mob) {
		this.mob = mob;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof PathfinderMob mob && mob.is(SHIES) && mob.getGoalSelector().getAvailableGoals().stream().noneMatch(goal -> goal.getGoal() instanceof FireShy)) {
				mob.getGoalSelector().addGoal(0, new FireShy(mob));
			}
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof Mob mob && mob.is(SHIES) && source.getDirectEntity() instanceof Player hunter && flame(hunter) && FenGas.bare(hunter.getMainHandItem())) {
				mob.igniteForSeconds(2.0F);
				mob.setLastHurtByMob(null);
				BRAVE.remove(mob);
				mob.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 0.5F, 1.5F);
			}
		});
	}

	/** Whether a hunter holds up a bare flame that burns as it should: not one under water, or drunk down to a glimmer. */
	public static boolean flame(final LivingEntity hunter) {
		return !hunter.isInWater() && (FenGas.bare(hunter.getMainHandItem()) || FenGas.bare(hunter.getOffhandItem())) && CarriedLight.bright(hunter) > Gloomfed.GLIMMER;
	}

	/** Whether the creature is being held off by a flame now. */
	public static boolean shying(final Mob mob) {
		return SHYING.contains(mob);
	}

	private boolean minds(final Player who, final double within) {
		return who.isAlive() && flame(who) && this.mob.getTarget() == who && this.mob.distanceToSqr(who) < within * within && !stung()
			&& !this.mob.isInWater() && !StaggerService.staggered(this.mob) && !ExecutionService.holdsMob(this.mob);
	}

	private boolean stung() {
		return this.mob.getLastHurtByMob() instanceof Player && this.mob.tickCount - this.mob.getLastHurtByMobTimestamp() < STUNG;
	}

	@Override
	public boolean canUse() {
		if (!(this.mob.getTarget() instanceof Player who) || WindupService.winding(this.mob) || this.mob.level().getGameTime() < BRAVE.getOrDefault(this.mob, 0L)
			|| !this.minds(who, MINDS)) {
			return false;
		}
		this.hunter = who;
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		return this.left > 0 && this.hunter != null && this.minds(this.hunter, MINDS + 6.0);
	}

	@Override
	public void start() {
		SHYING.add(this.mob);
		this.left = HELD + this.mob.getRandom().nextInt(HELD_MORE);
		this.growl = 0;
		this.repath = 0;
		this.round = this.mob.getRandom().nextBoolean() ? 1 : -1;
	}

	@Override
	public void stop() {
		SHYING.remove(this.mob);
		this.mob.getNavigation().stop();
		if (this.left <= 0) {
			// it has found out that nothing happens
			BRAVE.put(this.mob, this.mob.level().getGameTime() + BOLD);
		}
		this.hunter = null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (this.hunter == null) {
			return;
		}
		this.left--;
		this.mob.getLookControl().setLookAt(this.hunter, 30.0F, 30.0F);
		if (--this.growl <= 0) {
			this.growl = 45 + this.mob.getRandom().nextInt(50);
			this.mob.playAmbientSound();
		}
		if (--this.repath > 0) {
			return;
		}
		this.repath = 8;
		Vec3 out = this.mob.position().subtract(this.hunter.position()).multiply(1.0, 0.0, 1.0);
		double far = out.length();
		double angle = far < 0.1 ? this.mob.getRandom().nextDouble() * Math.PI * 2.0 : Math.atan2(out.z, out.x);
		// straight back first if it is too near, and round them from there
		double next = angle + (far < KEEPS - 1.0 ? 0.15 : 0.5) * this.round;
		Vec3 to = this.hunter.position().add(Math.cos(next) * KEEPS, 0.0, Math.sin(next) * KEEPS);
		if (!this.mob.getNavigation().moveTo(to.x, to.y, to.z, far < KEEPS - 1.5 ? 1.35 : 0.8)) {
			this.round = -this.round;
		}
	}
}
