package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.ItemSizes;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * An item takes as many cells as it is big: a whole block the 2x2 square and a slab half of it, a post or a pane a
 * column of two, a lantern or a carpet one cell; a boat, a minecart, an armour stand and horse armour as big as they are.
 * And what grew since a save was made, lying where it no longer fits, finds a place that does.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnItemSizesTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			// what an item carries is only known once a world is open
			world.getServer().runOnServer(server -> sizes());
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				// a save from when a boat took one cell: it lay in a pocket, and the safe kept a stone
				GridInventory old = GridService.get(player).with(Area.POCKETS, List.of(new Placed(0, 0, 0, false, new ItemStack(Items.OAK_BOAT))))
					.with(Area.SAFE, List.of(new Placed(0, 0, 0, false, new ItemStack(Items.STONE, 12))));
				GridService.set(player, old);
				int moved = GridService.refit(player);
				GridInventory now = GridService.get(player);
				check(moved == 1, "one thing no longer fits where it lay: " + moved);
				check(now.items(Area.POCKETS).isEmpty(), "the boat is out of the pocket");
				check(player.getInventory().contains(new ItemStack(Items.OAK_BOAT)) || now.items(Area.BACKPACK).stream().anyMatch(p -> p.stack().is(Items.OAK_BOAT))
					|| now.items(Area.RIG).stream().anyMatch(p -> p.stack().is(Items.OAK_BOAT)), "and kept, not lost");
				check(now.items(Area.SAFE).size() == 1 && now.items(Area.SAFE).getFirst().stack().is(Items.STONE), "what still fits stays where it was");
				check(GridService.refit(player) == 0, "and a second look finds nothing to move");
			});
		}
	}

	private static void sizes() {
		size(Items.STONE, 2, 2, "a whole block");
		size(Items.STONE_SLAB, 2, 1, "a slab, half of it");
		size(Items.OAK_STAIRS, 2, 2, "stairs, nearly a block");
		size(Items.CHEST, 2, 2, "a chest");
		size(Items.CAMPFIRE, 2, 1, "a campfire, low");
		size(Items.OAK_TRAPDOOR, 2, 1, "a trapdoor, a board");
		size(Items.OAK_FENCE, 1, 2, "a fence, a post");
		size(Items.GLASS_PANE, 1, 2, "a pane");
		size(Items.LADDER, 1, 2, "a ladder");
		size(Items.LANTERN, 1, 1, "a lantern");
		size(Items.CARPET.white(), 1, 1, "a carpet");
		size(Items.CANDLE, 1, 1, "a candle");
		size(Items.SKELETON_SKULL, 1, 1, "a skull");
		size(Items.TORCH, 1, 1, "a torch");
		size(Items.OAK_DOOR, 1, 2, "a door");
		size(Items.BED.red(), 2, 2, "a bed");
		size(Items.BANNER.white(), 1, 2, "a banner");
		size(Items.CARVED_PUMPKIN, 2, 2, "a pumpkin, worn or not");
		size(Items.OAK_BOAT, 2, 3, "a boat");
		size(Items.MINECART, 2, 2, "a minecart");
		size(Items.ARMOR_STAND, 1, 3, "an armour stand");
		size(Items.IRON_LEGGINGS, 2, 3, "leggings, as long as the station's own");
		size(Items.IRON_HORSE_ARMOR, 2, 2, "horse armour");
		size(Items.SADDLE, 2, 1, "a saddle");
		size(Items.SHEARS, 1, 2, "shears, small for a tool");
		size(Items.IRON_PICKAXE, 1, 3, "a pickaxe, as before");
		size(MistinnItems.MASKS.get(0), 2, 1, "a face wrap over half the face");
		size(MistinnItems.MASKS.get(6), 2, 2, "a mask over all of it");
	}

	private static void size(final Item item, final int width, final int height, final String what) {
		int[] size = ItemSizes.of(new ItemStack(item));
		check(size[0] == width && size[1] == height, what + ": " + size[0] + "x" + size[1]);
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn item sizes] ok: {}", what);
	}
}
