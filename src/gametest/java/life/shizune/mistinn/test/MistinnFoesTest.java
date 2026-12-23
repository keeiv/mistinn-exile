package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.Foes;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.terra.CrystalLizard;
import life.shizune.mistinn.tool.ThrowService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Hunters' tools work on whatever is out for a hunter, of a hostile kind or not. */
public final class MistinnFoesTest {
	@GameTest
	public void whatHuntsAHunterIsAFoe(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Mob shark = helper.spawn(MistinnEntities.LAND_SHARK, new BlockPos(1, 1, 1));
		Mob bear = helper.spawn(EntityTypes.POLAR_BEAR, new BlockPos(3, 1, 3));
		shark.setNoAi(true);
		bear.setNoAi(true);
		shark.setTarget(hunter);
		helper.assertTrue(Foes.is(shark) && !Foes.is(bear), "the shark out for the hunter is a foe, the bear minding its own is not");
		BlockPos at = helper.absolutePos(new BlockPos(2, 1, 2));
		ThrowService.land(helper.getLevel(), ThrowService.Kind.SALT_BOMB, Vec3.atBottomCenterOf(at), at, null, hunter);
		helper.assertTrue(shark.getHealth() < shark.getMaxHealth(), "a salt bomb hurts the one");
		helper.assertTrue(bear.getHealth() == bear.getMaxHealth(), "and not the other");
		bear.setTarget(hunter);
		helper.assertTrue(Foes.is(bear), "until it comes for them");
		helper.succeed();
	}

	@GameTest
	public void aTamedLizardIsNone(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		CrystalLizard lizard = helper.spawn(MistinnEntities.CRYSTAL_LIZARD, new BlockPos(1, 1, 1));
		helper.assertTrue(Foes.is(lizard), "a wild one is");
		lizard.tame(helper.getLevel(), hunter);
		helper.assertFalse(Foes.is(lizard), "a hunter's own is not");
		helper.succeed();
	}
}
