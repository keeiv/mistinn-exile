package life.shizune.mistinn.elite;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.weapon.HeavyService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 裂身: brought down by an ordinary blow, the elite comes apart into two of its kind, small and quick and with little life
 * in them. A full heavy blow breaks it too thoroughly for that, and one that dies burning has nothing left to come apart.
 */
public final class Cloven {
	/** How long after it falls the two get up, in ticks. */
	public static final int AFTER = 14;
	/** Beside their kind: how large they are, how much life they have, how hard they hit and how fast they are. */
	public static final double SIZE = -0.4;
	public static final double LIFE = -0.6;
	public static final double BLOW = -0.4;
	public static final double SPEED = 0.15;

	/** One that has fallen and is about to come apart. */
	private record Fallen(ServerLevel level, Mob mob, Map<EquipmentSlot, Item> worn, @Nullable LivingEntity after, long when) {
	}

	private static final List<Fallen> FALLEN = new ArrayList<>();

	private Cloven() {
	}

	/** It fell: whether it is going to come apart. */
	static boolean fell(final ServerLevel level, final Mob elite) {
		if (!EliteService.has(elite, Affix.CLOVEN) || elite.isOnFire() || HeavyService.landingFull()) {
			return false;
		}
		// by the time it comes apart what it wore may lie on the ground
		Map<EquipmentSlot, Item> worn = new EnumMap<>(EquipmentSlot.class);
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			if (!elite.getItemBySlot(slot).isEmpty()) {
				worn.put(slot, elite.getItemBySlot(slot).getItem());
			}
		}
		FALLEN.add(new Fallen(level, elite, worn, elite.getTarget() != null ? elite.getTarget() : elite.getLastHurtByMob(), level.getGameTime() + AFTER));
		level.playSound(null, elite.getX(), elite.getY(0.5), elite.getZ(), SoundEvents.BONE_BLOCK_BREAK, SoundSource.HOSTILE, 1.4F, 0.5F);
		return true;
	}

	static void tick() {
		for (Fallen fallen : List.copyOf(FALLEN)) {
			if (fallen.level().getGameTime() >= fallen.when()) {
				FALLEN.remove(fallen);
				part(fallen);
			}
		}
	}

	private static void part(final Fallen fallen) {
		ServerLevel level = fallen.level();
		Mob whole = fallen.mob();
		Map<EquipmentSlot, Item> worn = fallen.worn();
		Vec3 side = Vec3.directionFromRotation(0.0F, whole.yBodyRot + 90.0F);
		for (int way = -1; way <= 1; way += 2) {
			// made after the one that fell, not as a new arrival: those may come as a leader with many lives, or on a chicken
			if (!(whole.getType().create(level, EntitySpawnReason.REINFORCEMENT) instanceof Mob half)) {
				continue;
			}
			EliteService.modify(half, Attributes.SCALE, Mistinn.id("cloven_size"), SIZE, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
			EliteService.modify(half, Attributes.MAX_HEALTH, Mistinn.id("cloven_life"), LIFE, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
			EliteService.modify(half, Attributes.ATTACK_DAMAGE, Mistinn.id("cloven_blow"), BLOW, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
			EliteService.modify(half, Attributes.MOVEMENT_SPEED, Mistinn.id("cloven_speed"), SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
			half.setHealth(half.getMaxHealth());
			// each holds and wears the like of what it did, plain, and leaves none of it: that fell with the whole
			for (EquipmentSlot slot : EquipmentSlot.values()) {
				half.setItemSlot(slot, worn.containsKey(slot) ? new ItemStack(worn.get(slot)) : ItemStack.EMPTY);
				half.setDropChance(slot, 0.0F);
			}
			half.snapTo(whole.getX() + side.x * 0.15 * way, whole.getY() + 0.1, whole.getZ() + side.z * 0.15 * way, whole.yBodyRot + 40.0F * way, 0.0F);
			level.addFreshEntityWithPassengers(half);
			half.setDeltaMovement(side.x * 0.26 * way, 0.3, side.z * 0.26 * way);
			half.syncVelocity = true;
			if (fallen.after() != null && fallen.after().isAlive() && half.canAttack(fallen.after())) {
				half.setTarget(fallen.after());
			}
		}
		double wide = whole.getBbWidth();
		level.sendParticles(ParticleTypes.CLOUD, whole.getX(), whole.getY() + 0.4, whole.getZ(), 26, wide * 0.6, 0.3, wide * 0.6, 0.04);
		level.playSound(null, whole.getX(), whole.getY(), whole.getZ(), SoundEvents.HONEY_BLOCK_BREAK, SoundSource.HOSTILE, 1.5F, 0.5F);
		level.playSound(null, whole.getX(), whole.getY(), whole.getZ(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.2F, 0.6F);
	}

	static void clear() {
		FALLEN.clear();
	}
}
