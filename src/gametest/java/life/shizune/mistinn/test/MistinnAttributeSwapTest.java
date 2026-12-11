package life.shizune.mistinn.test;

import java.lang.reflect.Field;
import life.shizune.mistinn.fix.VanillaFixes;
import life.shizune.mistinn.mixin.LivingEntityInvoker;
import life.shizune.mistinn.mixin.PlayerHeldAccessor;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * A blow sent in the same tick as a change of held item (MC-28289). A player who has held one item long enough to be
 * fully charged switches to another and strikes at once, both packets arriving together as a quick hand sends them.
 * Vanilla struck with the old item's damage at full charge; with the mend the new item strikes from no charge at all,
 * as it would had a tick passed between. Both ways in are tried: the ordinary attack and a spear's thrust.
 */
public final class MistinnAttributeSwapTest {
	/** An axe swapped for a sword in the blow's tick strikes as an uncharged sword. */
	@GameTest(maxTicks = 20)
	public void aSwappedBlowUsesTheNewItem(final GameTestHelper helper) {
		float lost = swing(helper, 1, Items.WOODEN_AXE, Items.WOODEN_SWORD, false);
		helper.assertTrue(lost > 0.0F && lost < 2.0F, "the sword strikes uncharged, not with the axe's full blow (lost " + lost + ")");
		helper.succeed();
	}

	/** A sword swapped for a spear in the thrust's tick has no charge to thrust with. */
	@GameTest(maxTicks = 20)
	public void aSwappedThrustWaitsForItsCharge(final GameTestHelper helper) {
		float lost = swing(helper, 1, Items.WOODEN_SWORD, Items.IRON_SPEAR, true);
		helper.assertTrue(lost == 0.0F, "a spear just taken up cannot thrust yet (lost " + lost + ")");
		helper.succeed();
	}

	/** With the switch off, vanilla's swap comes back: the axe's whole blow through the sword. */
	@GameTest(maxTicks = 20)
	public void theSwitchKeepsVanillasWay(final GameTestHelper helper) {
		VanillaFixes.set(VanillaFixes.ATTRIBUTE_SWAP, false);
		try {
			float lost = swing(helper, 1, Items.WOODEN_AXE, Items.WOODEN_SWORD, false);
			helper.assertTrue(lost > 5.0F, "with the mend off, the axe's blow comes through (lost " + lost + ")");
		} finally {
			VanillaFixes.set(VanillaFixes.ATTRIBUTE_SWAP, true);
		}
		helper.succeed();
	}

	/**
	 * Settles a player on the first item, then sends the swap to the second and the blow in one go; what an iron golem
	 * three blocks ahead lost.
	 */
	private static float swing(final GameTestHelper helper, final int lane, final Item first, final Item second, final boolean thrust) {
		IronGolem golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(lane, 1, 4));
		golem.setSilent(true);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			Vec3 at = helper.absoluteVec(new Vec3(lane + 0.5, 1.0, 1.5));
			player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
			player.lookAt(EntityAnchorArgument.Anchor.EYES, golem.getBoundingBox().getCenter());
			player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
			player.getInventory().setItem(0, new ItemStack(first));
			player.getInventory().setItem(1, new ItemStack(second));
			player.getInventory().setSelectedSlot(0);
			settle(player);
			float before = golem.getHealth();

			player.connection.handleSetCarriedItem(new ServerboundSetCarriedItemPacket(1));
			if (thrust) {
				player.connection.handlePlayerAction(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.STAB, BlockPos.ZERO, Direction.DOWN));
			} else {
				player.connection.handleAttack(new ServerboundAttackPacket(golem.getId()));
			}
			return before - golem.getHealth();
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
	}

	/** What a run of ticks holding the first item leaves behind: its modifiers on, and its charge full. */
	private static void settle(final ServerPlayer player) {
		((LivingEntityInvoker) player).mistinn$detectEquipmentUpdates();
		((PlayerHeldAccessor) player).mistinn$setLastItemInMainHand(player.getMainHandItem().copy());
		try {
			Field ticker = LivingEntity.class.getDeclaredField("attackStrengthTicker");
			ticker.setAccessible(true);
			ticker.setInt(player, 200);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("a player's attack charge could not be set", e);
		}
	}
}
