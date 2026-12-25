package life.shizune.mistinn.test;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Putting on with the use key: a backpack, a rig and a piece for either half of the face held in the hand go on as armour does, and
 * what was worn there before comes back into the hand. A whole-face mask waits for the mouth to be bare, and stays in the hand.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnWearHandTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				GridService.set(player, GridService.get(player).withBackpack(ItemStack.EMPTY).withRig(ItemStack.EMPTY)
					.withMask(ItemStack.EMPTY).withMouth(ItemStack.EMPTY));
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.BACKPACKS.getFirst()));
			});
			use(context);
			check(world.getServer().computeOnServer(s -> GridService.get(player(s)).backpack().is(MistinnItems.BACKPACKS.getFirst())
				&& player(s).getMainHandItem().isEmpty()), "the use key puts a held backpack on");

			// a better bag swaps for the one worn, as armour does
			Item bigger = MistinnItems.BACKPACKS.get(1);
			hold(world, bigger);
			use(context);
			check(world.getServer().computeOnServer(s -> GridService.get(player(s)).backpack().is(bigger)
				&& player(s).getMainHandItem().is(MistinnItems.BACKPACKS.getFirst())), "and swaps it for the one worn, which comes back to the hand");

			hold(world, MistinnItems.RIGS.getFirst());
			use(context);
			check(world.getServer().computeOnServer(s -> GridService.get(player(s)).rig().is(MistinnItems.RIGS.getFirst())), "a rig goes on");

			hold(world, MistinnItems.NIGHT_VISION);
			use(context);
			hold(world, MistinnItems.MOUTH_PLATE);
			use(context);
			check(world.getServer().computeOnServer(s -> {
				GridInventory inv = GridService.get(player(s));
				return inv.mask().is(MistinnItems.NIGHT_VISION) && inv.mouth().is(MistinnItems.MOUTH_PLATE);
			}), "goggles over the eyes and the plate over the mouth");

			hold(world, MistinnItems.SKYTOW_CASE);
			use(context);
			check(world.getServer().computeOnServer(s -> player(s).getMainHandItem().isEmpty()), "the case goes on the belt, freeing the hand");
			BeltChecks.run(context, world);

			world.getServer().runOnServer(server -> GridService.set(player(server), GridService.get(player(server)).with(life.shizune.mistinn.grid.Area.POCKETS, java.util.List.of())));
			hold(world, MistinnItems.SCABBARDS.get(life.shizune.mistinn.weapon.WeaponMaterial.IRON));
			use(context);
			ScabbardSlotChecks.run(context, world);

			// a whole-face mask with the mouth covered stays in the hand
			Item whole = MistinnItems.MASKS.get(6);
			hold(world, whole);
			use(context);
			check(world.getServer().computeOnServer(s -> player(s).getMainHandItem().is(whole) && GridService.get(player(s)).mask().is(MistinnItems.NIGHT_VISION)),
				"a whole-face mask waits for the mouth to be bare");
		}
	}

	private static void hold(final TestSingleplayerContext world, final Item item) {
		world.getServer().runOnServer(server -> player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item)));
	}

	/** The use key, pressed as a player presses it. */
	private static void use(final ClientGameTestContext context) {
		// at the sky, so no block in front takes the press
		context.runOnClient(mc -> mc.player.setXRot(-80.0F));
		context.waitTicks(5);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn wear hand] ok: {}", what);
	}
}
