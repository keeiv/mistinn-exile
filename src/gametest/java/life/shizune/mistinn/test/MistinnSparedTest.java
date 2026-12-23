package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.weapon.HeavyReach;
import life.shizune.mistinn.weapon.HeavyService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** A blow that takes in several at once goes past those who only stand by, and past the beasts hunters keep. */
public final class MistinnSparedTest {
	private static final HeavyService.Shape RING = new HeavyService.Shape(HeavyService.Kind.RING, 360.0F, 4.0, 0.0, 1, 1.0, 0.0,
		0.0, 0.0, 10, 0.5F);

	@GameTest
	public void aSweepPassesByThoseWhoStandBy(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		Mob guard = still(helper, MistinnEntities.MILITIA, 3, 1);
		Mob villager = still(helper, EntityTypes.VILLAGER, 1, 3);
		Mob husk = still(helper, EntityTypes.HUSK, 3, 3);
		List<LivingEntity> hit = HeavyReach.targets(hunter, RING);
		helper.assertTrue(hit.contains(husk) && !hit.contains(guard) && !hit.contains(villager), "only the dead one is struck: " + hit);
		guard.setTarget(hunter);
		helper.assertTrue(HeavyReach.targets(hunter, RING).contains(guard), "one who has come for the hunter is no bystander");
		guard.setTarget(null);
		husk.discard();
		look(hunter, guard);
		hit = HeavyReach.targets(hunter, RING);
		helper.assertTrue(hit.contains(guard) && !hit.contains(villager), "with no one else there, whoever is looked straight at: " + hit);
		helper.succeed();
	}

	@GameTest
	public void aHorseUnderItsHunterIsLeftAlone(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		Horse mine = still(helper, EntityTypes.HORSE, 3, 1);
		Horse wild = still(helper, EntityTypes.HORSE, 1, 3);
		mine.setOwner(hunter);
		List<LivingEntity> hit = HeavyReach.targets(hunter, RING);
		helper.assertTrue(hit.contains(wild) && !hit.contains(mine), "a hunter's own horse is passed over, a wild one is not: " + hit);
		hunter.startRiding(wild, true, false);
		helper.assertFalse(HeavyReach.attackable(hunter, wild), "nor the one being ridden, whoever's it is");
		helper.succeed();
	}

	/** The light blow's own sweep keeps to the same rule. */
	@GameTest
	public void aLightSweepDoesToo(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
		hunter.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(100.0);
		Mob struck = still(helper, EntityTypes.HUSK, 3, 1);
		Mob other = still(helper, EntityTypes.HUSK, 3, 2);
		Mob guard = still(helper, MistinnEntities.MILITIA, 2, 1);
		helper.runAfterDelay(20, () -> {
			hunter.setOnGround(true);
			hunter.attack(struck);
			helper.assertTrue(struck.getHealth() < struck.getMaxHealth() && other.getHealth() < other.getMaxHealth(), "the dead ones are swept");
			helper.assertTrue(guard.getHealth() == guard.getMaxHealth(), "the militia beside them is not");
			helper.succeed();
		});
	}

	private static ServerPlayer hunter(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
		hunter.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		return hunter;
	}

	private static <T extends Mob> T still(final GameTestHelper helper, final net.minecraft.world.entity.EntityType<T> type, final int x, final int z) {
		T mob = helper.spawn(type, new BlockPos(x, 1, z));
		mob.setNoAi(true);
		return mob;
	}

	private static void look(final ServerPlayer hunter, final LivingEntity at) {
		hunter.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, new Vec3(at.getX(), at.getY(0.6), at.getZ()));
	}
}
