package life.shizune.mistinn.test;

import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.hunt.HuntPlaqueRenderer;
import life.shizune.mistinn.client.hunt.HuntPlaqueScreen;
import life.shizune.mistinn.client.hunt.HuntersLedgerScreen;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntPlaque;
import life.shizune.mistinn.hunt.HuntPlaqueBlockEntity;
import life.shizune.mistinn.hunt.HuntSpawns;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnComponents;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** 狩獵銘牌 to look at: a wall of them, one read close to, and one cut at the ledger; every kind has its likeness and room for its name. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnPlaqueScreenTest implements FabricClientGameTest {
	private static final List<String> HUNG = List.of("cinderback", "stormhide_mist", "drumbelly_jade", "grindmaw", "scytheweaver_silver", "frostabyss");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(mc -> {
			for (HuntSpawns.Rule rule : HuntSpawns.rules()) {
				String kind = EntityType.getKey(rule.type()).getPath();
				check(mc.getResourceManager().getResource(HuntPlaqueRenderer.likeness(kind)).isPresent(), "a likeness of " + kind);
				for (String code : Languages.codes(mc)) {
					String name = ClientLanguage.loadFrom(mc.getResourceManager(), List.of(code), false).getOrDefault(rule.type().getDescriptionId());
					check(mc.font.width(name) <= HuntPlaqueScreen.HEAD, code + " fits beside it: " + name);
				}
			}
		});
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("time set 6000");
			BlockPos ledger = world.getServer().computeOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				hunter.setGameMode(GameType.CREATIVE);
				hunter.connection.teleport(hunter.getBlockX() + 0.5, hunter.getY(), hunter.getBlockZ() + 0.5, 180.0F, 0.0F);
				BlockPos wall = hunter.blockPosition().offset(-1, 1, -4);
				for (int i = 0; i < HUNG.size(); i++) {
					BlockPos at = wall.offset(i % 3, 1 - i / 3, 1);
					hunter.level().setBlockAndUpdate(at.north(), Blocks.SPRUCE_PLANKS.defaultBlockState());
					hunter.level().setBlockAndUpdate(at, HuntBlocks.HUNT_PLAQUE.defaultBlockState().setValue(life.shizune.mistinn.forge.FacingBlock.FACING, Direction.SOUTH));
					ItemStack stack = new ItemStack(HuntItems.HUNT_PLAQUE);
					stack.set(MistinnComponents.HUNT_PLAQUE, new HuntPlaque(HUNG.get(i), MistinnPlaqueTest.MARKED, 9.0F, "Player0", 20446));
					((HuntPlaqueBlockEntity) hunter.level().getBlockEntity(at)).applyComponentsFromItemStack(stack);
				}
				hunter.setAttached(HuntLog.LOG, new HuntLog.Log(Map.of("cinderback", MistinnPlaqueTest.MARKED)));
				BlockPos table = hunter.blockPosition().offset(2, 0, 0);
				hunter.level().setBlockAndUpdate(table, HuntBlocks.HUNTERS_LEDGER.defaultBlockState());
				return table;
			});
			context.waitTicks(20);
			context.takeScreenshot("mistinn-plaque-wall");
			context.getInput().holdKeyFor(options -> options.keyUp, 6);
			context.waitTicks(20);
			context.takeScreenshot("mistinn-plaque-near");
			context.runOnClient(mc -> mc.gui.setScreen(new HuntPlaqueScreen(new HuntPlaque("cinderback", MistinnPlaqueTest.MARKED, 9.0F, "Player0", 20446))));
			context.waitTicks(5);
			context.takeScreenshot("mistinn-plaque-read");
			context.runOnClient(mc -> mc.gui.setScreen(new HuntersLedgerScreen(ledger, 0, 0)));
			context.waitTicks(5);
			context.takeScreenshot("mistinn-plaque-ledger");
			context.runOnClient(mc -> ((HuntersLedgerScreen) mc.gui.screen()).plaque());
			context.waitTicks(10);
			check(world.getServer().computeOnServer(server -> Carried.count(server.getPlayerList().getPlayers().getFirst(), HuntItems.HUNT_PLAQUE)) == 1, "one cut at the ledger");
			context.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
			context.waitTicks(5);
			context.takeScreenshot("mistinn-plaque-bag");
		}
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError("failed: " + message);
		}
		System.out.println("[" + Mistinn.MOD_ID + " plaque] ok: " + message);
	}
}
