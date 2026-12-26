package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.gear.WishArmor;
import life.shizune.mistinn.registry.HuntItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** What the seventh tier's four pieces do for a body of six parts, wherever on it a blow lands. */
public final class MistinnWishArmorTest {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	/** Every place a blow can land, the two halves of the face and both legs at once among them. */
	private static final List<BodyService.Hit> PLACES = List.of(BodyService.Hit.on(BodyPart.HEAD, false), BodyService.Hit.face(true), BodyService.Hit.face(false),
		BodyService.Hit.on(BodyPart.TORSO, false), BodyService.Hit.on(BodyPart.LEFT_ARM, false), BodyService.Hit.on(BodyPart.RIGHT_ARM, false),
		BodyService.Hit.on(BodyPart.LEFT_LEG, false), BodyService.Hit.LEGS, BodyService.Hit.WHOLE);
	/** A mock hunter cannot be hurt for its first ticks in the world. */
	private static final int SETTLED = 70;

	private static ServerPlayer hunter(final GameTestHelper helper, final int... pieces) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
		for (int piece : pieces) {
			hunter.setItemSlot(SLOTS[piece], new ItemStack(HuntItems.MELLOW_WISH_ARMOR.get(piece)));
		}
		return hunter;
	}

	/** What one blow this hard, landing there, takes from a whole hunter. */
	private static float lost(final GameTestHelper helper, final ServerPlayer hunter, final BodyService.Hit place, final float damage) {
		BodyService.restoreAll(hunter);
		LivingEntity foe = helper.spawn(EntityTypes.IRON_GOLEM, 2, 2, 2);
		BodyService.aim(hunter, place);
		BodyService.hurt(hunter, helper.getLevel(), helper.getLevel().damageSources().mobAttack(foe), damage);
		foe.discard();
		return BodyService.max(hunter) * BodyPart.values().length - BodyService.get(hunter).total();
	}

	@GameTest(maxTicks = 200)
	public void noPlaceIsLeftOpen(final GameTestHelper helper) {
		ServerPlayer worn = hunter(helper, 0, 1, 2, 3);
		ServerPlayer bare = hunter(helper);
		helper.runAfterDelay(SETTLED, () -> {
			for (BodyService.Hit place : PLACES) {
				for (float damage : new float[] {6.0F, 40.0F, 400.0F}) {
					// few of the hardest: each of those wears the pieces as well, and one worn through is off
					for (int i = 0; i < (damage > 100.0F ? 2 : 20); i++) {
						float lost = lost(helper, worn, place, damage);
						helper.assertTrue(lost > 0.0F && lost <= WishArmor.MOST + 0.01F, "a blow of " + damage + " at " + place + " takes " + lost);
						helper.assertTrue(!WoundService.get(worn).any(), "and opens nothing: " + place);
					}
				}
				helper.assertTrue(lost(helper, bare, place, 40.0F) > 5.0F * lost(helper, worn, place, 40.0F), "with nothing on it is another matter: " + place);
			}
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void eachPieceMindsItsOwn(final GameTestHelper helper) {
		ServerPlayer chest = hunter(helper, 1);
		ServerPlayer boots = hunter(helper, 3);
		ServerPlayer bare = hunter(helper);
		helper.runAfterDelay(SETTLED, () -> {
			BodyService.Hit arm = BodyService.Hit.on(BodyPart.LEFT_ARM, false);
			BodyService.Hit leg = BodyService.Hit.on(BodyPart.LEFT_LEG, false);
			BodyService.Hit head = BodyService.Hit.on(BodyPart.HEAD, false);
			float open = lost(helper, bare, arm, 8.0F);
			helper.assertTrue(Math.abs(lost(helper, chest, arm, 8.0F) - open * 0.25F) < 0.1F, "the chestplate minds the arms");
			helper.assertTrue(Math.abs(lost(helper, chest, head, 8.0F) - open) < 0.1F, "and not the head");
			float half = lost(helper, boots, leg, 8.0F);
			helper.assertTrue(half < open * 0.625F && half > open * 0.05F, "boots alone mind half a leg: " + half + " of " + open);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void whatWasTakenComesBack(final GameTestHelper helper) {
		ServerPlayer worn = hunter(helper, 0, 1, 2, 3);
		ServerPlayer three = hunter(helper, 0, 1, 2);
		Body hurt = Body.whole(40.0F).with(BodyPart.LEFT_ARM, 0.0F);
		BodyService.set(worn, hurt);
		BodyService.set(three, hurt);
		helper.runAfterDelay(SETTLED, () -> {
			float back = BodyService.get(worn).get(BodyPart.TORSO) - 40.0F;
			float slow = BodyService.get(three).get(BodyPart.TORSO) - 40.0F;
			helper.assertTrue(back >= 3 * WishArmor.MENDS && back > slow, "it mends by itself: " + back + " against " + slow);
			helper.assertTrue(BodyService.get(worn).destroyed(BodyPart.LEFT_ARM), "what is gone stays gone");
			helper.succeed();
		});
	}
}
