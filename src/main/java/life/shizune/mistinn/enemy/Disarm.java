package life.shizune.mistinn.enemy;

import java.util.EnumSet;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * 繳械: a guard timed to the blow now and then takes the weapon out of the hand that struck. It lands some way off; the
 * creature fights on with its bare hands only until it can get to it, and goes for it before anything else. Until it is
 * there the weapon is anyone's, if it is one the creature would ever leave behind.
 */
public final class Disarm {
	/** How often a timed guard does it. */
	public static final float CHANCE = 0.35F;
	/** How far off a creature still goes after its weapon, and from how near it takes it up, in blocks. */
	private static final double GOES = 14.0;
	private static final double TAKES = 1.7;
	/** Ticks until anyone can take it up. */
	private static final int LANDS = 24;

	/** A weapon out of its owner's hand, how likely they were to leave it behind, and whether it is only theirs to take. */
	private record Lost(ItemEntity weapon, float drops, boolean theirs) {
	}

	private static final Map<Mob, Lost> LOST = new WeakHashMap<>();

	private Disarm() {
	}

	public static void init() {
		ServerTickEvents.END_LEVEL_TICK.register(Disarm::tick);
	}

	/** Its blow was parried by a hunter that way from it (flat, of length one, from the hunter to it). */
	public static void parried(final Mob mob, final Vec3 away) {
		if (mob.getRandom().nextFloat() < CHANCE) {
			strike(mob, away);
		}
	}

	/** Strikes the weapon out of its hand; returns whether it had one to lose. */
	public static boolean strike(final Mob mob, final Vec3 away) {
		ItemStack held = mob.getMainHandItem();
		if (!blade(held) || !StaggerService.staggers(mob) || !(mob.level() instanceof ServerLevel level)) {
			return false;
		}
		float drops = mob.getDropChances().byEquipment(EquipmentSlot.MAINHAND);
		RandomSource random = mob.getRandom();
		ItemStack flung = held.copy();
		if (drops <= 1.0F && flung.isDamageableItem()) {
			// as worn as one it would have left behind
			int most = flung.getMaxDamage();
			flung.setDamageValue(Math.max(flung.getDamageValue(), most - random.nextInt(1 + random.nextInt(Math.max(most - 3, 1)))));
		}
		mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		ItemEntity weapon = new ItemEntity(level, mob.getX(), mob.getY(0.7), mob.getZ(), flung);
		double side = random.nextBoolean() ? 1.0 : -1.0;
		weapon.setDeltaMovement(away.x * 0.16 - away.z * 0.17 * side, 0.34, away.z * 0.16 + away.x * 0.17 * side);
		weapon.setPickUpDelay(LANDS);
		boolean theirs = drops <= 0.0F;
		if (theirs) {
			weapon.setTarget(mob.getUUID());
		}
		level.addFreshEntity(weapon);
		LOST.put(mob, new Lost(weapon, drops, theirs));
		if (mob.getGoalSelector().getAvailableGoals().stream().noneMatch(goal -> goal.getGoal() instanceof Fetch)) {
			mob.getGoalSelector().addGoal(0, new Fetch(mob));
		}
		level.playSound(null, mob.getX(), mob.getEyeY(), mob.getZ(), SoundEvents.TRIDENT_HIT, SoundSource.HOSTILE, 1.0F, 1.5F);
		return true;
	}

	/** Something swung in one hand, not a bow, a tool of another sort or a torch. */
	private static boolean blade(final ItemStack stack) {
		return stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(ItemTags.SPEARS) || WeaponStyle.of(stack) != null;
	}

	/** One only its owner may take goes with them. */
	private static void tick(final ServerLevel level) {
		LOST.entrySet().removeIf(entry -> {
			Mob mob = entry.getKey();
			Lost lost = entry.getValue();
			if (mob.level() != level) {
				return false;
			}
			if (mob.isAlive() && lost.weapon().isAlive() && mob.getMainHandItem().isEmpty()) {
				return false;
			}
			if (lost.theirs()) {
				lost.weapon().discard();
			}
			return true;
		});
	}

	/** Goes for its weapon, wherever the hunter is. */
	private static final class Fetch extends Goal {
		private final Mob mob;

		private Fetch(final Mob mob) {
			this.mob = mob;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			Lost lost = LOST.get(this.mob);
			return lost != null && lost.weapon().isAlive() && this.mob.getMainHandItem().isEmpty() && this.mob.distanceTo(lost.weapon()) < GOES;
		}

		@Override
		public void stop() {
			this.mob.getNavigation().stop();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			Lost lost = LOST.get(this.mob);
			if (lost == null) {
				return;
			}
			ItemEntity weapon = lost.weapon();
			this.mob.getLookControl().setLookAt(weapon, 30.0F, 30.0F);
			if (this.mob.tickCount % 5 == 0) {
				this.mob.getNavigation().moveTo(weapon, 1.2);
			}
			if (!weapon.hasPickUpDelay() && this.mob.distanceTo(weapon) < TAKES) {
				this.mob.take(weapon, 1);
				this.mob.setItemSlot(EquipmentSlot.MAINHAND, weapon.getItem().copy());
				this.mob.setDropChance(EquipmentSlot.MAINHAND, lost.drops());
				LOST.remove(this.mob);
				weapon.discard();
			}
		}
	}
}
