package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Path;
import life.shizune.mistinn.bounty.BountyService;
import life.shizune.mistinn.client.worldmap.ExploredMapScreen;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.residue.DeathMark;
import life.shizune.mistinn.residue.OldStones;
import life.shizune.mistinn.supply.SupplyService;
import life.shizune.mistinn.terra.Settlements;
import life.shizune.mistinn.terra.TerraService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The hunter's map in the station's frame, and the hunger bar beside AppleSkin. M opens the map on the hunter with a
 * homestead, a bounty, a supply drop and two gravestones marked; a drag moves it away and Space glides it back; M closes it. The hunger
 * bar is photographed half full with food in hand; with AppleSkin in the game (-PwithAppleSkin) its icons are the
 * station's, drawn from the mod rather than from AppleSkin itself.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnHunterMapTest implements FabricClientGameTest {
	private static final Path PHOTOS = Path.of("photos", "hunter-map");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		this.appleSkin(context);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty peaceful");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("time set day");
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100000, 4, false, false));
				BlockPos column = player.blockPosition().offset(48, 0, 24);
				level.getChunk(column.getX() >> 4, column.getZ() >> 4);
				Domain domain = TerraService.settleAt(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column), 60);
				Settlements.Settlement built = Settlements.buildNow(level, domain);
				check(built != null && Settlements.light(level, built.hub(), player), "a homestead stands near, awake");
				player.setAttached(BountyService.MARK, player.blockPosition().offset(-70, 0, 40));
				long now = level.getGameTime();
				player.setAttached(SupplyService.DROP, new SupplyService.Drop(player.blockPosition().offset(30, 0, -50), now + 600, now + 6000));
				// the newest stone, and one from the fall before with things still in it
				DeathMark old = new DeathMark(GlobalPos.of(level.dimension(), player.blockPosition().offset(-24, 0, -36)), 1, 0);
				DeathMark newest = new DeathMark(GlobalPos.of(level.dimension(), player.blockPosition().offset(-40, 0, -10)), 2, 140);
				player.setAttached(OldStones.STONES, java.util.List.of(old, newest));
				player.setAttached(MistinnAttachments.DEATH_MARK, newest);
				// half fed, bread in hand, so AppleSkin (when there) shows what it would give
				player.getFoodData().setFoodLevel(11);
				player.getFoodData().setSaturation(5.0F);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 4));
			});
			context.waitTicks(80);
			context.takeScreenshot(TestScreenshotOptions.of("hunger-bar").disableCounterPrefix().withDestinationDir(PHOTOS));

			// M opens the map, on the hunter
			context.getInput().pressKey(InputConstants.KEY_M);
			context.waitForScreen(ExploredMapScreen.class);
			context.waitTicks(20);
			check(this.offCentre(context) < 2.0, "the map opens on the hunter");
			check(context.computeOnClient(mc -> OldStones.of(mc.player).size()) == 1, "the client knows the old stone from the newest");
			context.takeScreenshot(TestScreenshotOptions.of("hunter-map").disableCounterPrefix().withDestinationDir(PHOTOS));

			// dragged away, then Space glides back to the hunter
			context.runOnClient(mc -> {
				ExploredMapScreen map = (ExploredMapScreen) mc.gui.screen();
				map.mouseDragged(new net.minecraft.client.input.MouseButtonEvent(map.width / 2.0, map.height / 2.0,
					new net.minecraft.client.input.MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), 120.0, 60.0);
			});
			check(this.offCentre(context) > 60.0, "a drag moves the map off the hunter: " + this.offCentre(context));
			context.getInput().pressKey(InputConstants.KEY_SPACE);
			context.waitTicks(2);
			check(context.computeOnClient(mc -> ((ExploredMapScreen) mc.gui.screen()).gliding()), "Space sets the map gliding home");
			context.waitTicks(30);
			check(this.offCentre(context) < 1.0, "and it comes to rest on the hunter: " + this.offCentre(context));

			// a larger window, zoomed in, for the frame at full size
			int[] window = context.computeOnClient(mc -> new int[] {mc.getWindow().getWidth(), mc.getWindow().getHeight()});
			context.getInput().resizeWindow(1280, 720);
			context.waitTicks(5);
			context.runOnClient(mc -> mc.gui.screen().mouseScrolled(mc.gui.screen().width / 2.0, mc.gui.screen().height / 2.0, 0.0, 1.0));
			context.getInput().setCursorPos(900, 300);
			context.waitTicks(10);
			// at the usual scale the map is too narrow to spare the legend: a chip offers it, and Tab opens it
			check(!context.computeOnClient(mc -> ((ExploredMapScreen) mc.gui.screen()).legendShown()), "a narrow map keeps its legend folded");
			context.getInput().pressKey(InputConstants.KEY_TAB);
			context.waitTicks(2);
			check(context.computeOnClient(mc -> ((ExploredMapScreen) mc.gui.screen()).legendShown()), "Tab opens the legend");
			context.takeScreenshot(TestScreenshotOptions.of("hunter-map-large").disableCounterPrefix().withDestinationDir(PHOTOS));
			context.getInput().pressKey(InputConstants.KEY_TAB);
			context.waitTicks(2);
			check(!context.computeOnClient(mc -> ((ExploredMapScreen) mc.gui.screen()).legendShown()), "and Tab folds it away again");
			context.getInput().resizeWindow(window[0], window[1]);
			context.waitTicks(5);

			// in Traditional Chinese, as most hunters read it
			boolean[] reloaded = {false};
			context.runOnClient(mc -> {
				mc.options.languageCode = "zh_tw";
				mc.getLanguageManager().setSelected("zh_tw");
				mc.reloadResourcePacks().thenRun(() -> reloaded[0] = true);
			});
			context.waitFor(mc -> reloaded[0], 1200);
			context.waitTicks(40);
			context.takeScreenshot(TestScreenshotOptions.of("hunter-map-zh").disableCounterPrefix().withDestinationDir(PHOTOS));

			// and M closes it again
			context.getInput().pressKey(InputConstants.KEY_M);
			context.waitTicks(3);
			check(context.computeOnClient(mc -> mc.gui.screen() == null), "M closes the map again");
		}
	}

	/** How far, in screen units, the hunter is from the middle of the map. */
	private double offCentre(final ClientGameTestContext context) {
		return context.computeOnClient(mc -> {
			ExploredMapScreen map = (ExploredMapScreen) mc.gui.screen();
			double[] at = map.toScreen(mc.player.getX(), mc.player.getZ());
			return Math.hypot(at[0] - map.width / 2.0, at[1] - map.height / 2.0);
		});
	}

	/** With AppleSkin in the game, its icons come from the mod, drawn in the station's look. */
	private void appleSkin(final ClientGameTestContext context) {
		boolean loaded = FabricLoader.getInstance().isModLoaded("appleskin");
		String[] source = context.computeOnClient(mc -> {
			String[] found = new String[2];
			int i = 0;
			for (String path : new String[] {"textures/icons.png", "textures/gui/sprites/tooltip_hunger_outline.png"}) {
				Resource resource = mc.getResourceManager().getResource(Identifier.fromNamespaceAndPath("appleskin", path)).orElse(null);
				found[i++] = resource == null ? "none" : resource.sourcePackId();
			}
			return found;
		});
		for (String pack : source) {
			check(pack.contains("mistinn"), "AppleSkin's icons are the mod's" + (loaded ? ", over AppleSkin's own" : "") + ": " + pack);
		}
		System.out.println("[mistinn hunter map] AppleSkin " + (loaded ? "loaded" : "not loaded") + "; icons from " + source[0]);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn hunter map] ok: " + what);
	}
}
