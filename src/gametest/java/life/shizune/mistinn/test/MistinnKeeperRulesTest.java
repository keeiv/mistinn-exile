package life.shizune.mistinn.test;

import life.shizune.mistinn.duel.DuelKit;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.QuickUse;
import life.shizune.mistinn.keeper.Snuffer;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** The rules every Lighthouse Keeper shares, whichever moves it has. */
public final class MistinnKeeperRulesTest {
	@GameTest(maxTicks = 60)
	public void aVeteranKeepsItsName(final GameTestHelper helper) {
		Snuffer keeper = helper.spawn(MistinnEntities.SNUFFER, 4, 2, 4);
		keeper.veteran();
		String named = keeper.barName().getString();
		helper.runAfterDelay(10, () -> {
			Component bar = keeper.barName();
			helper.assertTrue(bar.getContents() instanceof TranslatableContents words && words.getKey().equals("duel.mistinn.veteran.name"),
				"its bar still says who it is: " + bar.getString() + ", was " + named);
			keeper.discard();
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void leftAloneItsWoundsClose(final GameTestHelper helper) {
		Snuffer keeper = helper.spawn(MistinnEntities.SNUFFER, 4, 2, 4);
		float full = keeper.getMaxHealth();
		keeper.setHealth(full * 0.7F);
		keeper.leftAlone(helper.getLevel(), 10);
		helper.assertTrue(Math.abs(keeper.getHealth() - full * 0.8F) < 0.5F, "ten seconds close a tenth: " + keeper.getHealth() + " of " + full);
		keeper.leftAlone(helper.getLevel(), 3600);
		helper.assertTrue(keeper.getHealth() == full, "an hour closes them all: " + keeper.getHealth());

		// once the dark has come it never closes past where the dark began
		keeper.setHealth(full * 0.3F);
		helper.runAfterDelay(5, () -> {
			keeper.leftAlone(helper.getLevel(), 3600);
			// other tests' hunters close by make it a harder one meanwhile: half of what it has now
			float half = keeper.getMaxHealth() * 0.5F;
			helper.assertTrue(Math.abs(keeper.getHealth() - half) < 0.5F, "the first half stays won: " + keeper.getHealth() + " of " + keeper.getMaxHealth());
			keeper.discard();
			helper.succeed();
		});
	}

	/** The medicine of a head-on fight, and the whetstone, lie where the quick-use wheel reaches it, whichever rig it is packed in. */
	@GameTest(maxTicks = 20)
	public void theKitsMedicineIsOnTheWheel(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		DuelKit.equip(player);
		GridInventory standard = GridService.get(player);
		boolean inRig = holds(standard, Area.RIG, MistinnItems.TOURNIQUET) && holds(standard, Area.RIG, MistinnItems.SPLINT) && holds(standard, Area.RIG, MistinnItems.SURGERY_KIT)
			&& holds(standard, Area.RIG, MistinnItems.ARMOR_REPAIR_KITS.getFirst()) && holds(standard, Area.RIG, MistinnItems.WHETSTONE);
		String missed = "";
		for (Item rig : MistinnItems.RIGS) {
			GridService.set(player, GridInventory.EMPTY.withBackpack(standard.backpack()).withRig(new ItemStack(rig)));
			DuelKit.stowAll(player);
			for (Item medicine : new Item[] {MistinnItems.TOURNIQUET, MistinnItems.SPLINT, MistinnItems.SURGERY_KIT, MistinnItems.WHETSTONE}) {
				if (QuickUse.spots(player).stream().noneMatch(spot -> QuickUse.at(player, spot).is(medicine))) {
					missed += rig + " " + medicine + "; ";
				}
			}
		}
		player.level().getServer().getPlayerList().remove(player);
		helper.assertTrue(inRig, "the standard rig holds all of it");
		helper.assertTrue(missed.isEmpty(), "and every other rig keeps the medicine in reach: " + missed);
		helper.succeed();
	}

	private static boolean holds(final GridInventory grid, final Area area, final Item item) {
		return grid.items(area).stream().anyMatch(placed -> placed.stack().is(item));
	}
}
