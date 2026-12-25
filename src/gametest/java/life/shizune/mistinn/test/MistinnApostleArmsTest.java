package life.shizune.mistinn.test;

import life.shizune.mistinn.forge.Liberation;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * What 3412 comes to a head-on fight in: the liberated arms and chestplate and the case, worn to be seen and turning no more of a blow
 * than the terms say; on the road, the station's own arms and nothing over them. A blade ready to let its heat go shows it,
 * and the armour gives a shell back once.
 */
public final class MistinnApostleArmsTest {
	@GameTest(maxTicks = 20)
	public void whatTheyWearTurnsNothing(final GameTestHelper helper) {
		RustApostle road = one(helper, 1.5);
		helper.assertTrue(road.getMainHandItem().is(MistinnItems.WEAPONS.get(WeaponStyle.DRAW).get(WeaponMaterial.NETHERITE))
			&& road.getItemBySlot(EquipmentSlot.CHEST).isEmpty() && !road.hasAttached(MistinnAttachments.WORN_CASE), "on the road they have the station's arms alone");
		RustApostle spars = one(helper, 4.5);
		ServerPlayer hunter = MockHunter.in(helper);
		spars.spar(hunter, 1.0F, 0.5F, Ferocity.MADE, null, false);
		helper.assertTrue(spars.getItemBySlot(EquipmentSlot.CHEST).is(HuntItems.LIBERATED_ARMOR.get(1)) && Liberation.pieces(spars, HuntItems.LIBERATED_ARMOR) == 1,
			"head on they wear the set's chestplate, and nothing else of it");
		helper.assertTrue(spars.getMainHandItem().is(MistinnItems.WEAPONS.get(WeaponStyle.DRAW).get(WeaponMaterial.LIBERATED)), "and carry the long sword of the set");
		helper.assertTrue(spars.getAttachedOrElse(MistinnAttachments.WORN_CASE, -1) == SkytowService.BUGS, "the case is at their hip, both bugs home");
		helper.assertTrue(spars.getArmorValue() == 0 && spars.getAttributeValue(Attributes.ARMOR_TOUGHNESS) == 0.0, "none of it turns a blow: " + spars.getArmorValue());
		for (ApostleMove move : new ApostleMove[] {ApostleMove.SPEAR_TRIPLE, ApostleMove.REAPER_SPIN, ApostleMove.DAGGER_DANCE, ApostleMove.SPIN_CLEAVE, ApostleMove.CROSS_CUT}) {
			spars.perform(move);
			helper.assertTrue(spars.getMainHandItem().is(MistinnItems.WEAPONS.get(move.style).get(WeaponMaterial.LIBERATED)), move.id + " is done with the set's own arm");
		}
		float before = spars.getHealth();
		spars.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(hunter), 10.0F);
		helper.assertTrue(Math.abs(before - spars.getHealth() - 10.0F) < 0.01F, "a blow of ten takes ten: " + (before - spars.getHealth()));
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void theShellComesOnce(final GameTestHelper helper) {
		RustApostle spars = one(helper, 1.5);
		ServerPlayer hunter = MockHunter.in(helper);
		spars.spar(hunter, 1.0F, 0.5F, Ferocity.MADE, null, false);
		spars.setHealth(spars.getMaxHealth() * Liberation.UNBOWED_AT + 1.0F);
		spars.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(hunter), 5.0F);
		float shell = spars.getAbsorptionAmount();
		helper.assertTrue(shell > 0.0F && shell < spars.getMaxHealth() * 0.08F, "brought under a quarter, the armour gives a little back: " + shell);
		spars.removeAllEffects();
		spars.setAbsorptionAmount(0.0F);
		spars.setInvulnerableTime(0);
		spars.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(hunter), 5.0F);
		helper.assertTrue(spars.getAbsorptionAmount() == 0.0F, "and only once");
		helper.succeed();
	}

	private static RustApostle one(final GameTestHelper helper, final double x) {
		Vec3 at = helper.absoluteVec(new Vec3(x, 1.0, 1.5));
		RustApostle apostle = MistinnEntities.RUST_APOSTLE.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		helper.assertTrue(apostle != null, "one of them can be made");
		apostle.snapTo(at.x, at.y, at.z, 180.0F, 0.0F);
		apostle.setNoAi(true);
		helper.getLevel().addFreshEntity(apostle);
		return apostle;
	}
}
