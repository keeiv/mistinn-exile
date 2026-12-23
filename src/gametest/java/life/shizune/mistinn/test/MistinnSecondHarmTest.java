package life.shizune.mistinn.test;

import life.shizune.mistinn.forge.Liberation;
import life.shizune.mistinn.hunt.BeastElement;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** Harm that comes on top of a blow is felt, and not taken for the same blow over again. */
public final class MistinnSecondHarmTest {
	@GameTest
	public void theTenthBlowOfALiberatedBladeBitesDeeper(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.LIBERATED)));
		Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(1, 2, 1));
		float ninth = 0.0F;
		for (int i = 1; i < Liberation.BURST_EVERY; i++) {
			ninth = blow(helper, hunter, golem);
		}
		float tenth = blow(helper, hunter, golem);
		helper.assertTrue(ninth > 0.0F && tenth > ninth * (1.0F + Liberation.BURST_SHARE * 0.9F), "the burst goes into the blow: " + ninth + ", then " + tenth);
		helper.succeed();
	}

	@GameTest
	public void thunderComesOnTopOfTheBlow(final GameTestHelper helper) {
		Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(1, 2, 1));
		golem.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 10.0F);
		float struck = golem.getHealth();
		BeastElement.THUNDER.afflict(helper.getLevel(), golem, null, 0.5F);
		helper.assertTrue(golem.getHealth() < struck, "the lightning is felt after the blow it rode in on");
		helper.succeed();
	}

	private static float blow(final GameTestHelper helper, final ServerPlayer hunter, final Mob on) {
		on.damageCooldownTime = 0;
		float before = on.getHealth();
		on.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(hunter), 4.0F);
		return before - on.getHealth();
	}
}
