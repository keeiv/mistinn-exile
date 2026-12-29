package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.comrade.Comrade;
import life.shizune.mistinn.comrade.ComradeArm;
import life.shizune.mistinn.comrade.ComradeSpar;
import life.shizune.mistinn.comrade.ComradeWho;
import life.shizune.mistinn.dragon.DragonMove;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.DragonSpar;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** The white dragon's roar takes hold of whoever stands in it and does nothing about it, and of nobody else; and it hurts nobody. */
public final class MistinnDragonRoarTest {
	private static final int BEGINS = 40;
	/** The tick of the roar at which it first breaks out. */
	private static final int BREAKS = 24;
	private static int fields;

	private static synchronized WhiteDragon dragon(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = new BlockPos(-800 + 160 * fields++, 200, -17000);
		DragonSpar.keepsClear(middle);
		MockHunter.force(level, middle, 64, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-40, -1, -40), middle.offset(40, -1, 40))) {
			level.setBlock(each, Blocks.STONE.defaultBlockState(), 2);
		}
		WhiteDragon dragon = DragonEntities.WHITE_DRAGON.create(level, EntitySpawnReason.COMMAND);
		dragon.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(dragon);
		dragon.fate(DragonPhase.WHITE);
		return dragon;
	}

	private static ServerPlayer hunter(final WhiteDragon dragon, final double x, final double z) {
		ServerLevel level = (ServerLevel) dragon.level();
		ServerPlayer hunter = MockHunter.in(level, GameType.SURVIVAL);
		hunter.teleportTo(level, dragon.getX() + x, dragon.getY(), dragon.getZ() + z, Set.of(), 180.0F, 0.0F, true);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON)));
		return hunter;
	}

	private static double driven(final LivingEntity who) {
		return who.getDeltaMovement().horizontalDistance();
	}

	/** Bare to it, behind a guard, behind one timed to it, and too far away. */
	@GameTest(maxTicks = 160)
	public void itTakesHoldOfWhoeverLetsIt(final GameTestHelper helper) {
		WhiteDragon dragon = dragon(helper);
		ServerPlayer bare = hunter(dragon, 0.0, 17.0);
		ServerPlayer guarded = hunter(dragon, 3.0, 17.0);
		ServerPlayer timed = hunter(dragon, -3.0, 17.0);
		ServerPlayer far = hunter(dragon, 0.0, 39.0);
		List<ServerPlayer> all = List.of(bare, guarded, timed, far);
		float[] breath = new float[4];
		helper.runAfterDelay(BEGINS, () -> dragon.perform(DragonMove.ROAR));
		helper.runAfterDelay(BEGINS + BREAKS - 9, () -> ParryService.raise(guarded));
		helper.runAfterDelay(BEGINS + BREAKS - 3, () -> {
			ParryService.raise(timed);
			for (ServerPlayer each : all) {
				each.setDeltaMovement(0.0, 0.0, 0.0);
				breath[all.indexOf(each)] = StaminaService.get(each);
				helper.assertTrue(!each.hasEffect(MobEffects.SLOWNESS), "it takes hold of somebody before it has broken out");
			}
		});
		helper.runAfterDelay(BEGINS + BREAKS + 4, () -> {
			helper.assertTrue(bare.hasEffect(MobEffects.SLOWNESS) && driven(bare) > 0.4, "it goes by somebody who does nothing about it: " + driven(bare));
			helper.assertTrue(StaminaService.get(bare) < breath[0] - 5.0F, "it takes no breath out of them: " + breath[0] + " and then " + StaminaService.get(bare));
			helper.assertTrue(!guarded.hasEffect(MobEffects.SLOWNESS) && driven(guarded) > 0.05 && driven(guarded) < driven(bare) * 0.6, "a guard does not bear most of it: " + driven(guarded));
			helper.assertTrue(!timed.hasEffect(MobEffects.SLOWNESS) && driven(timed) < 0.01, "it comes through a guard that was timed to it: " + driven(timed));
			helper.assertTrue(!far.hasEffect(MobEffects.SLOWNESS) && driven(far) < 0.01, "it goes further than it should: " + driven(far));
			for (ServerPlayer each : all) {
				helper.assertTrue(each.getHealth() >= each.getMaxHealth(), "somebody is hurt by it");
				each.discard();
			}
			MockHunter.force((ServerLevel) dragon.level(), dragon.blockPosition(), 64, false);
			dragon.discard();
			helper.succeed();
		});
	}

	/** Those who came along have seen it draw breath, and stand behind what they have when it comes, or go under it. */
	@GameTest(maxTicks = 160)
	public void theyAreReadyForIt(final GameTestHelper helper) {
		WhiteDragon dragon = dragon(helper);
		ServerPlayer hunter = hunter(dragon, 0.0, 17.0);
		ComradeSpar with = new ComradeSpar(dragon, hunter);
		ServerLevel level = (ServerLevel) dragon.level();
		List<Comrade> came = new ArrayList<>();
		boolean[] up = new boolean[2];
		helper.runAfterDelay(BEGINS, () -> {
			// as it begins, so that neither is in the middle of something else
			came.add(with.joins(level, ComradeWho.APOSTLE, ComradeArm.LONGSWORD));
			came.add(with.joins(level, ComradeWho.MAREN, ComradeArm.SHIELD));
			dragon.perform(DragonMove.ROAR);
		});
		helper.runAfterDelay(BEGINS + BREAKS - 1, () -> {
			for (Comrade each : came) {
				up[came.indexOf(each)] = each.guards() || each.seen() == PlayerAction.ROLL;
			}
		});
		helper.runAfterDelay(BEGINS + BREAKS + 3, () -> {
			for (Comrade each : came) {
				helper.assertTrue(up[came.indexOf(each)] && !each.hasEffect(MobEffects.SLOWNESS), each.who() + " lets it take hold of them, at " + each.move());
			}
			came.forEach(Entity::discard);
			hunter.discard();
			MockHunter.force(level, dragon.blockPosition(), 64, false);
			dragon.discard();
			helper.succeed();
		});
	}
}
