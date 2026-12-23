package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.Chill;
import life.shizune.mistinn.naval.GunShot;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.weapon.ElementArrow;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What a creature is, the game knows too: the dead feel a blade made for them, neither drown nor sicken, and come on their own feet. */
public final class MistinnCreatureKindsTest {
	private static final List<EntityType<? extends LivingEntity>> DEAD = List.of(MistinnEntities.SALT_CORPSE, MistinnEntities.LAMP_THRALL, MistinnEntities.MIST_SHADE,
		MistinnEntities.RIFT_WALKER);

	@GameTest(maxTicks = 20)
	public void theDeadAreDead(final GameTestHelper helper) {
		for (EntityType<? extends LivingEntity> type : DEAD) {
			LivingEntity dead = type.create(helper.getLevel(), EntitySpawnReason.COMMAND);
			helper.assertTrue(dead.isInvertedHealAndHarm() && dead.canBreatheUnderwater(), type + " is healed by harm, and does not drown");
			helper.assertTrue(!dead.canBeAffected(new MobEffectInstance(MobEffects.POISON, 100)), type + " is past poisoning");
			helper.assertTrue(feels(helper.getLevel(), dead, Enchantments.SMITE), type + " feels smite");
		}
		for (EntityType<? extends LivingEntity> type : List.of(MistinnEntities.CHALK_SCORPION, MistinnEntities.GILT_MOTH, MistinnEntities.RIME_HERMIT)) {
			helper.assertTrue(feels(helper.getLevel(), type.create(helper.getLevel(), EntitySpawnReason.COMMAND), Enchantments.BANE_OF_ARTHROPODS), type + " feels its bane");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void theyComeOnTheirOwnFeet(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (EntityType<? extends LivingEntity> type : DEAD.subList(0, 3)) {
			for (int i = 0; i < 400; i++) {
				Mob mob = (Mob) type.create(level, EntitySpawnReason.NATURAL);
				mob.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2.0, 2.5)));
				mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), i % 2 == 0 ? EntitySpawnReason.NATURAL : EntitySpawnReason.EVENT, null);
				helper.assertTrue(mob.getVehicle() == null && !mob.isBaby(), type + " came riding " + mob.getVehicle());
				if (type == MistinnEntities.MIST_SHADE) {
					for (EquipmentSlot slot : EquipmentSlot.values()) {
						helper.assertTrue(mob.getItemBySlot(slot).isEmpty(), "there is nothing to a shade, but it has " + mob.getItemBySlot(slot));
					}
				}
				mob.discard();
			}
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void aStrongBowDrivesEveryArrow(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		LivingEntity shot = MistinnEntities.SALT_CORPSE.create(level, EntitySpawnReason.COMMAND);
		ItemStack bow = new ItemStack(Items.BOW);
		bow.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.POWER), 5);
		bow.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PUNCH), 2);
		for (ElementArrow.Kind kind : ElementArrow.Kind.values()) {
			DamageSource source = level.damageSources().arrow(new ElementArrow(kind.type(), level, kind), null);
			helper.assertTrue(EnchantmentHelper.modifyDamage(level, bow, shot, source, 2.0F) >= 5.0F, kind + " is driven by power");
			helper.assertTrue(EnchantmentHelper.modifyKnockback(level, bow, shot, source, 0.0F) >= 2.0F, kind + " is driven by punch");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void theGreatOnesRideNothing(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (String name : List.of("salt_corpse", "snuffer", "rust_apostle", "scytheweaver")) {
			EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Mistinn.id(name));
			Entity boat = EntityTypes.OAK_BOAT.create(level, EntitySpawnReason.COMMAND);
			Entity rider = type.create(level, EntitySpawnReason.COMMAND);
			boolean small = type == MistinnEntities.SALT_CORPSE;
			helper.assertTrue(rider.startRiding(boat) == small, type + (small ? " may be rowed off" : " may not be rowed off"));
			rider.stopRiding();
			helper.assertTrue(rider.canUsePortal(false) == small, type + (small ? " may leave by a portal" : " may not leave by a portal"));
		}
		helper.succeed();
	}

	/** What is made of cold is not frozen by any of it, nor whoever goes in leather; and every other body is. */
	@GameTest(maxTicks = 20)
	public void theColdDoesNotFreeze(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (String name : List.of("frostmane", "frostabyss", "rime_hermit", "salt_corpse", "cinderback")) {
			LivingEntity living = (LivingEntity) BuiltInRegistries.ENTITY_TYPE.getValue(Mistinn.id(name)).create(level, EntitySpawnReason.COMMAND);
			boolean warm = name.equals("salt_corpse") || name.equals("cinderback");
			helper.assertTrue(Chill.to(living, 200) == warm && living.isFullyFrozen() == warm, name + (warm ? " freezes" : " does not freeze"));
		}
		LivingEntity clad = MistinnEntities.SALT_CORPSE.create(level, EntitySpawnReason.COMMAND);
		clad.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
		helper.assertTrue(!Chill.further(clad, 200, 200) && clad.getTicksFrozen() == 0, "leather keeps the cold out");
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void aShotSetsAnAnimalRunning(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
		boolean[] ran = new boolean[1];
		Mob pig = new Pig(EntityTypes.PIG, level) {
			@Override
			public void aiStep() {
				super.aiStep();
				ran[0] |= this.goalSelector.getAvailableGoals().stream().anyMatch(goal -> goal.isRunning() && goal.getGoal() instanceof PanicGoal);
			}
		};
		pig.snapTo(helper.absoluteVec(new Vec3(4.5, 2.0, 4.5)));
		level.addFreshEntity(pig);
		helper.runAfterDelay(2, () -> pig.hurtServer(level, GunShot.source(level, null), 1.0F));
		helper.succeedWhen(() -> helper.assertTrue(ran[0], "it runs from the shot"));
	}

	private static boolean feels(final ServerLevel level, final LivingEntity target, final net.minecraft.resources.ResourceKey<Enchantment> key) {
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		sword.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key), 5);
		DamageSource source = level.damageSources().generic();
		return EnchantmentHelper.modifyDamage(level, sword, target, source, 1.0F) > 5.0F;
	}
}
