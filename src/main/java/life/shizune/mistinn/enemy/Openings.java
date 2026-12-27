package life.shizune.mistinn.enemy;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import life.shizune.mistinn.mixin.SpellcasterCastAccessor;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.monster.illager.SpellcasterIllager;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.BreezeWindCharge;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.Vec3;

/**
 * 破綻: the moment a creature of the wild leaves itself open. Any blow of a hunter's that lands in that moment, however
 * light, breaks off what it was doing and staggers it; one caught in the air drops to the ground. A creature caught
 * once is on its guard for a while after.
 */
public final class Openings {
	/** How long a creature that was caught cannot be caught again, in ticks. */
	public static final int WARY = 200;
	private static final double FALL = 1.1;
	/** Ticks into its draw from which a bowstring is tight enough to snap; the arrow is let go at twenty. */
	private static final int DRAWN = 10;
	/** Ticks an enderman takes to find its feet where it has just stepped to. */
	private static final int FINDS_ITS_FEET = 14;
	/** What slows a witch as she drinks. */
	private static final Identifier DRINKING = Identifier.withDefaultNamespace("drinking");

	/** When a blow catches it, for how long it is staggered and how, whether it falls out of the air, and what else is undone. */
	private record Opening(BiPredicate<Mob, DamageSource> caught, int ticks, StaggerService.Way way, boolean falls, Consumer<Mob> undo) {
		Opening(final BiPredicate<Mob, DamageSource> caught, final int ticks, final boolean falls, final Consumer<Mob> undo) {
			this(caught, ticks, StaggerService.Way.ROCKED, falls, undo);
		}
	}

	private static final Map<EntityType<?>, Opening> KINDS = new HashMap<>();
	private static final Map<Mob, Long> CAUGHT = new WeakHashMap<>();
	/** When each that steps from place to place last did. */
	private static final Map<Mob, Long> ARRIVED = new WeakHashMap<>();
	/** Those dropping out of the air. */
	private static final Map<Mob, Boolean> FALLING = new WeakHashMap<>();

	static {
		KINDS.put(EntityTypes.PHANTOM, new Opening((mob, source) -> doing(mob, Swoop.class), 50, true, mob -> { }));
		KINDS.put(EntityTypes.WITCH, new Opening((mob, source) -> mob instanceof Witch witch && witch.isDrinkingPotion(), 40, false, Openings::spill));
		KINDS.put(EntityTypes.EVOKER, new Opening((mob, source) -> mob instanceof SpellcasterIllager caster && caster.isCastingSpell(), 40, false,
			mob -> ((SpellcasterCastAccessor) mob).mistinn$setCasting(0)));
		KINDS.put(EntityTypes.BLAZE, new Opening((mob, source) -> cold(source), 60, true, Openings::hiss));
		KINDS.put(EntityTypes.GHAST, new Opening((mob, source) -> mob instanceof Ghast ghast && ghast.isCharging(), 80, true, mob -> { }));
		KINDS.put(EntityTypes.GUARDIAN, new Opening((mob, source) -> mob instanceof Guardian guardian && guardian.hasActiveAttackTarget(), 50, false, mob -> { }));
		KINDS.put(EntityTypes.PILLAGER, new Opening((mob, source) -> mob instanceof Pillager pillager && pillager.isChargingCrossbow(), 40, false, mob -> { }));
		Opening leaping = new Opening((mob, source) -> !mob.onGround() && doing(mob, LeapAtTargetGoal.class), 60, StaggerService.Way.ON_ITS_BACK, true,
			mob -> { });
		KINDS.put(EntityTypes.SPIDER, leaping);
		KINDS.put(EntityTypes.CAVE_SPIDER, leaping);
		Opening drawn = new Opening((mob, source) -> mob.isUsingItem() && mob.getUseItem().is(Items.BOW) && mob.getTicksUsingItem() >= DRAWN, 40, false, Openings::snap);
		List.of(EntityTypes.SKELETON, EntityTypes.STRAY, EntityTypes.BOGGED, EntityTypes.PARCHED).forEach(type -> KINDS.put(type, drawn));
		KINDS.put(EntityTypes.ENDERMAN, new Opening((mob, source) -> mob.level().getGameTime() - ARRIVED.getOrDefault(mob, -100L) <= FINDS_ITS_FEET, 50, false, mob -> { }));
		KINDS.put(EntityTypes.BREEZE, new Opening((mob, source) -> source.getDirectEntity() instanceof BreezeWindCharge, 80, StaggerService.Way.WINDLESS, true, Openings::blownOut));
		// one more to a line
	}

	private Openings() {
	}

	/** Marks the goal of a creature diving at its quarry. */
	public interface Swoop {
	}

	public static void init() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof Mob mob && mob.isAlive() && taken > 0.0F && source.getEntity() instanceof ServerPlayer hunter) {
				struck(mob, source, hunter);
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(Openings::fall);
	}

	/** Whether the creature was caught lately, and is on its guard. */
	public static boolean wary(final Mob mob) {
		Long at = CAUGHT.get(mob);
		return at != null && mob.level().getGameTime() - at < WARY;
	}

	/** An enderman has just stepped somewhere else. */
	public static void arrived(final Mob mob) {
		ARRIVED.put(mob, mob.level().getGameTime());
	}

	private static void struck(final Mob mob, final DamageSource source, final ServerPlayer hunter) {
		Opening opening = KINDS.get(mob.getType());
		if (opening == null || wary(mob) || !(mob.level() instanceof ServerLevel level) || !opening.caught().test(mob, source)) {
			return;
		}
		CAUGHT.put(mob, level.getGameTime());
		for (WrappedGoal goal : mob.getGoalSelector().getAvailableGoals()) {
			if (goal.isRunning()) {
				goal.stop();
			}
		}
		opening.undo().accept(mob);
		Vec3 away = mob.position().subtract(hunter.position()).multiply(1.0, 0.0, 1.0);
		StaggerService.stagger(mob, opening.ticks(), away.lengthSqr() < 1.0E-4 ? hunter.getLookAngle() : away.normalize(), opening.way());
		if (opening.falls() && !mob.onGround()) {
			FALLING.put(mob, true);
		}
		level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.HOSTILE, 1.2F, 0.7F);
		level.sendParticles(ParticleTypes.CRIT, mob.getX(), mob.getY(0.6), mob.getZ(), 16, 0.3, 0.3, 0.3, 0.3);
	}

	/** Whether the creature is in the middle of a goal of this kind. */
	private static boolean doing(final Mob mob, final Class<?> kind) {
		for (WrappedGoal goal : mob.getGoalSelector().getAvailableGoals()) {
			if (goal.isRunning() && kind.isInstance(goal.getGoal())) {
				return true;
			}
		}
		return false;
	}

	/** The bottle at a witch's lips breaks, and what was in it does her no good. */
	private static void spill(final Mob mob) {
		((Witch) mob).setUsingItem(false);
		mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed != null) {
			speed.removeModifier(DRINKING);
		}
		mob.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.HOSTILE, 1.0F, 1.0F);
	}

	/** Its bowstring goes, and the bow with it: from now on it has only its bare hands. */
	private static void snap(final Mob mob) {
		InteractionHand hand = mob.getUsedItemHand();
		ItemStack bow = mob.getItemInHand(hand).copy();
		mob.stopUsingItem();
		mob.setItemInHand(hand, ItemStack.EMPTY);
		if (mob.level() instanceof ServerLevel level) {
			level.playSound(null, mob.getX(), mob.getEyeY(), mob.getZ(), SoundEvents.ITEM_BREAK.value(), SoundSource.HOSTILE, 1.0F, 1.5F);
			level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(bow)), mob.getX(), mob.getEyeY() - 0.2, mob.getZ(), 10, 0.2, 0.2, 0.2, 0.08);
			mob.spawnAtLocation(level, Items.STRING);
		}
	}

	/** Whether it was a snowball, or a splash of plain water. */
	private static boolean cold(final DamageSource source) {
		return source.getDirectEntity() instanceof Snowball || source.getDirectEntity() instanceof AbstractThrownPotion bottle
			&& bottle.getItem().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER);
	}

	/** Its fire goes out in a cloud of steam. */
	private static void hiss(final Mob mob) {
		mob.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.4F, 0.8F);
		if (mob.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.CLOUD, mob.getX(), mob.getY(0.5), mob.getZ(), 20, 0.3, 0.5, 0.3, 0.03);
		}
	}

	/** Its own wind blows out the one that carries it. */
	private static void blownOut(final Mob mob) {
		mob.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.BREEZE_HURT, SoundSource.HOSTILE, 1.4F, 0.6F);
	}

	/** Whatever keeps it up is no use to it: it drops until it lands or has its wits back. */
	private static void fall(final ServerLevel level) {
		for (Iterator<Mob> it = FALLING.keySet().iterator(); it.hasNext();) {
			Mob mob = it.next();
			if (mob.level() != level) {
				continue;
			}
			if (mob.isRemoved() || !StaggerService.staggered(mob)) {
				it.remove();
			} else if (mob.onGround()) {
				level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.HOSTILE_BIG_FALL, SoundSource.HOSTILE, 1.0F, 0.8F);
				level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY(), mob.getZ(), 10, 0.5, 0.05, 0.5, 0.02);
				it.remove();
			} else {
				Vec3 move = mob.getDeltaMovement();
				mob.setDeltaMovement(move.x * 0.7, Math.max(move.y - 0.15, -FALL), move.z * 0.7);
			}
		}
	}
}
