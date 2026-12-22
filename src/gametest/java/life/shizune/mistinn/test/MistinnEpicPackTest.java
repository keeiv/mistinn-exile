package life.shizune.mistinn.test;

import life.shizune.mistinn.epic.LegacyService;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** The epic's pack opens once in a world: sealed again and brought back, it gives only what it has not given yet. */
public final class MistinnEpicPackTest {
	@GameTest(maxTicks = 40)
	public void oneOfEachKind(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		player.getInventory().clearContent();
		player.removeAttached(MistinnAttachments.PACK_OPENED);
		ItemStack blade = new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.NETHERITE));
		helper.assertTrue(LegacyService.give(player, blade).isEmpty(), "the first of its kind is theirs");
		helper.assertTrue(LegacyService.give(player, blade).equals("epic.mistinn.legacy.already"), "a second, from the pack sealed again, is not");
		helper.assertTrue(LegacyService.give(player, new ItemStack(Items.BOW)).isEmpty(), "another kind still is");
		helper.assertTrue(player.getAttached(MistinnAttachments.PACK_OPENED).size() == 2, "and both are written down");
		helper.succeed();
	}
}
