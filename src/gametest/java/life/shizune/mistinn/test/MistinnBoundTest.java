package life.shizune.mistinn.test;

import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.enemy.ExecutionMove;
import life.shizune.mistinn.enemy.ExecutionService;
import life.shizune.mistinn.gear.Detector;
import life.shizune.mistinn.gear.NightVision;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.weapon.HeavyNumbers;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.ParryService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * A hunter whose body is not their own to move. Held in a finisher they neither roll, guard, cast nor charge; put down in
 * the saddle they come out of it; and a heavy blow lands with the weapon it was let go with, or not at all once they fall.
 */
public final class MistinnBoundTest {
	@GameTest(maxTicks = 40)
	public void heldInAFinisher(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.BELL_GREATSWORD));
		hunter.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
		SkytowService.keepNow(hunter);
		Vec3 far = hunter.position().add(0.0, 4.0, 8.0);
		ItemStack sword = hunter.getMainHandItem();
		helper.assertTrue(SkytowService.free(hunter) && HeavyNumbers.refusal(hunter, sword) == HeavyService.Refusal.NONE, "on their feet they may do as they like");
		hunter.setAttached(ExecutionService.SEQUENCE, new ExecutionService.Sequence(-1, helper.getLevel().getGameTime(), 0.0F, false, false, ExecutionMove.values()[0].ordinal()));
		helper.assertFalse(SkytowService.request(hunter, SkytowService.Kind.PULL, far), "a line does not pull them out of a finisher");
		helper.assertFalse(ParryService.raise(hunter), "nor does a guard go up in it");
		helper.assertTrue(HeavyNumbers.refusal(hunter, sword) == HeavyService.Refusal.BUSY, "nor is a heavy blow charged in it");
		RollService.request(hunter, 0.0F);
		helper.assertFalse(RollService.dodging(hunter), "nor do they roll out of it");
		hunter.removeAttached(ExecutionService.SEQUENCE);
		gone(hunter);
		helper.succeed();
	}

	/** Down, they raise no hand to what they wear on their face; back on their feet they do. */
	@GameTest(maxTicks = 40)
	public void nothingTouchedFromTheGround(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper);
		GridService.set(hunter, GridService.get(hunter).withMask(new ItemStack(MistinnItems.NIGHT_VISION)));
		DownService.knockDown(hunter);
		boolean flicked = NightVision.flick(hunter);
		boolean stalked = NightVision.stalk(hunter);
		GridService.set(hunter, GridService.get(hunter).withMask(new ItemStack(MistinnItems.DETECTOR)));
		boolean touched = Detector.touch(hunter);
		DownService.revive(hunter, null);
		boolean after = Detector.touch(hunter);
		GridService.set(hunter, GridService.get(hunter).withMask(new ItemStack(MistinnItems.NIGHT_VISION)));
		boolean hidden = NightVision.stalk(hunter);
		gone(hunter);
		helper.assertFalse(flicked, "down, they do not flick their goggles");
		helper.assertFalse(stalked, "nor slip out of sight with them");
		helper.assertFalse(touched, "nor touch a detector");
		helper.assertTrue(after && hidden, "on their feet again they may");
		helper.succeed();
	}

	/** A roll towards no direction at all is no roll: nothing is spent on it, and nobody is told to draw it. */
	@GameTest(maxTicks = 40)
	public void nowhereToRoll(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper);
		RollService.request(hunter, Float.NaN);
		boolean nowhere = RollService.dodging(hunter);
		RollService.request(hunter, 0.0F);
		boolean somewhere = RollService.dodging(hunter);
		gone(hunter);
		helper.assertFalse(nowhere, "no direction, no roll");
		helper.assertTrue(somewhere, "one with a direction goes");
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void outOfTheSaddle(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper);
		Entity boat = EntityTypes.OAK_BOAT.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		boat.snapTo(hunter.getX(), hunter.getY(), hunter.getZ());
		helper.getLevel().addFreshEntity(boat);
		helper.assertTrue(hunter.startRiding(boat, true, false), "the hunter is in the boat");
		DownService.knockDown(hunter);
		boolean stayed = hunter.isPassenger();
		hunter.startRiding(boat, true, false);
		DownService.tick(hunter);
		boolean back = hunter.isPassenger();
		boat.discard();
		DownService.revive(hunter, null);
		gone(hunter);
		helper.assertFalse(stayed, "put down, they are out of the boat");
		helper.assertFalse(back, "one who comes back into the world in the saddle is taken out of it too");
		helper.succeed();
	}

	/** A blow let go with a plain greatsword, another with sharpness drawn before it lands: it takes what the plain one takes. */
	@GameTest(maxTicks = 80)
	public void theBladeItWasLetGoWith(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper);
		Mob target = stood(helper, hunter);
		float whole = target.getHealth();
		release(helper, hunter);
		helper.runAfterDelay(12, () -> {
			float plain = whole - target.getHealth();
			target.setHealth(whole);
			release(helper, hunter);
			ItemStack keen = new ItemStack(MistinnItems.BELL_GREATSWORD);
			keen.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 5);
			hunter.setItemInHand(InteractionHand.MAIN_HAND, keen);
			helper.runAfterDelay(12, () -> {
				float swapped = whole - target.getHealth();
				target.discard();
				gone(hunter);
				helper.assertTrue(plain > 1.0F && Math.abs(swapped - plain) < 0.05F, "a blade drawn after adds nothing: " + swapped + " against " + plain);
				helper.succeed();
			});
		});
	}

	/** Put down between letting go and landing, the hunter's blow goes with them. */
	@GameTest(maxTicks = 60)
	public void fallsWithThem(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper);
		Mob target = stood(helper, hunter);
		float whole = target.getHealth();
		release(helper, hunter);
		DownService.knockDown(hunter);
		helper.runAfterDelay(12, () -> {
			float dealt = whole - target.getHealth();
			target.discard();
			DownService.revive(hunter, null);
			gone(hunter);
			helper.assertTrue(dealt == 0.0F, "a heavy blow does not land from the ground: " + dealt);
			helper.succeed();
		});
	}

	private static void release(final GameTestHelper helper, final ServerPlayer hunter) {
		ItemStack plain = new ItemStack(MistinnItems.BELL_GREATSWORD);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, plain);
		helper.assertTrue(HeavyService.release(hunter, plain, 200), "a full charge is let go");
	}

	private static Mob stood(final GameTestHelper helper, final ServerPlayer hunter) {
		ServerLevel level = helper.getLevel();
		Mob target = EntityTypes.IRON_GOLEM.create(level, EntitySpawnReason.COMMAND);
		target.setNoAi(true);
		target.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
		target.snapTo(hunter.getX(), hunter.getY(), hunter.getZ() + 2.0);
		level.addFreshEntity(target);
		return target;
	}

	private static ServerPlayer beside(final GameTestHelper helper) {
		for (int x = 0; x < 6; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(new BlockPos(x, 1, z), net.minecraft.world.level.block.Blocks.STONE);
			}
		}
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 feet = helper.absoluteVec(new Vec3(2.5, 2.0, 1.5));
		player.snapTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		helper.assertFalse(BodyService.get(player).destroyed(BodyPart.LEFT_ARM), "the hunter is whole");
		return player;
	}

	private static void gone(final ServerPlayer hunter) {
		hunter.level().getServer().getPlayerList().remove(hunter);
	}
}
