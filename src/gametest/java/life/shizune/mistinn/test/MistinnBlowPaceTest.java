package life.shizune.mistinn.test;

import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Every blow a hunter earns lands: a dagger's cuts at the dagger's own pace, and each hunter's whatever the others are
 * doing. The grace is still there for one hunter hammering the attack key.
 */
public final class MistinnBlowPaceTest {
	private static final float BLOW = 4.0F;

	/** Three cuts at 2.6 a second, eight ticks apart, all go in; a blade that comes back as soon does not. */
	@GameTest(maxTicks = 60)
	public void daggersOwnPace(final GameTestHelper helper) {
		ServerPlayer dagger = armed(helper, WeaponStyle.FLURRY);
		ServerPlayer blade = armed(helper, WeaponStyle.SLASH);
		Husk cut = foe(helper, 1);
		Husk slashed = foe(helper, 3);
		for (int i = 0; i < 3; i++) {
			helper.runAfterDelay(1 + i * 8L, () -> {
				strike(cut, dagger);
				strike(slashed, blade);
			});
		}
		helper.runAfterDelay(20L, () -> {
			helper.assertTrue(lost(cut) == 3.0F * BLOW, "all three of the dagger's cuts land: " + lost(cut));
			helper.assertTrue(lost(slashed) == 2.0F * BLOW, "a blade struck too soon is still swallowed: " + lost(slashed));
			helper.succeed();
		});
	}

	/** Two hunters striking in the same moment both hurt it, and neither can strike twice for it. */
	@GameTest(maxTicks = 60)
	public void eachHunterCounts(final GameTestHelper helper) {
		ServerPlayer one = armed(helper, WeaponStyle.CLEAVE);
		ServerPlayer other = armed(helper, WeaponStyle.SMASH);
		Husk foe = foe(helper, 1);
		helper.runAfterDelay(1L, () -> {
			strike(foe, one);
			strike(foe, other);
			strike(foe, one);
			helper.assertTrue(lost(foe) == 2.0F * BLOW, "one blow each, and no more: " + lost(foe));
		});
		helper.runAfterDelay(4L, () -> {
			strike(foe, other);
			helper.assertTrue(lost(foe) == 2.0F * BLOW, "nor by taking turns: " + lost(foe));
			helper.succeed();
		});
	}

	/** Two hunters' arrows striking together both go in; one hunter's second, on the heels of the first, does not. */
	@GameTest(maxTicks = 60)
	public void shotsCountToo(final GameTestHelper helper) {
		ServerPlayer one = MockHunter.in(helper);
		ServerPlayer other = MockHunter.in(helper);
		Husk foe = foe(helper, 1);
		helper.runAfterDelay(1L, () -> {
			for (ServerPlayer archer : new ServerPlayer[] {one, other, one}) {
				Arrow arrow = new Arrow(helper.getLevel(), archer, new ItemStack(Items.ARROW), null);
				foe.hurtServer(helper.getLevel(), helper.getLevel().damageSources().arrow(arrow, archer), BLOW);
			}
			helper.assertTrue(lost(foe) == 2.0F * BLOW, "an arrow each: " + lost(foe));
			helper.succeed();
		});
	}

	private static ServerPlayer armed(final GameTestHelper helper, final WeaponStyle style) {
		ServerPlayer player = MockHunter.in(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(style).get(WeaponMaterial.IRON)));
		return player;
	}

	private static Husk foe(final GameTestHelper helper, final int x) {
		Husk husk = helper.spawn(EntityTypes.HUSK, new BlockPos(x, 2, 1));
		husk.setNoAi(true);
		husk.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0);
		husk.setHealth(100.0F);
		return husk;
	}

	private static float lost(final Husk husk) {
		return 100.0F - husk.getHealth();
	}

	private static void strike(final Husk husk, final ServerPlayer player) {
		husk.hurtServer(player.level(), player.damageSources().playerAttack(player), BLOW);
	}
}
