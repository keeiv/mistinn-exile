package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.LinkedHashSet;
import java.util.Set;
import life.shizune.mistinn.client.guide.HunterGuideScreen;
import life.shizune.mistinn.client.guide.SkillChartScreen;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.SkillTree;
import life.shizune.mistinn.skill.Skills;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * The chart on screen: its key opens it, and so does the guide book's skills page; two clicks buy a node, two right
 * clicks forget it for half its salt; the wheel zooms about the pointer. Pictures of the chart close up and from afar.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnSkillChartScreenTest implements FabricClientGameTest {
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
				SkillService.set(player(server), new Skills(Set.of(SkillTree.ROOT)));
				// the first skill pays salt as an achievement: earned before counting
				life.shizune.mistinn.achievement.AchievementService.learned(player(server));
				SaltService.set(player(server), 1000);
			});
			context.waitTicks(5);

			// the key opens it, and closes it
			context.getInput().pressKey(options -> java.util.Arrays.stream(options.keyMappings).filter(k -> k.getName().equals("key.mistinn.skill_chart")).findFirst().orElseThrow());
			context.waitForScreen(SkillChartScreen.class);
			SkillChartScreen chart = context.computeOnClient(mc -> (SkillChartScreen) mc.gui.screen());

			// two clicks buy, two right clicks forget
			double[] first = context.computeOnClient(mc -> chart.nodeCentre("strength_1"));
			click(context, first, InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTicks(5);
			check(!learned(world, "strength_1"), "one click only chooses the node");
			click(context, first, InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTicks(10);
			check(learned(world, "strength_1") && salt(world) == 800, "the second learns it, for 200 salt: " + salt(world));
			click(context, first, InputConstants.MOUSE_BUTTON_RIGHT);
			context.waitTicks(5);
			check(learned(world, "strength_1"), "one right click only chooses it to forget");
			click(context, first, InputConstants.MOUSE_BUTTON_RIGHT);
			context.waitTicks(10);
			check(!learned(world, "strength_1") && salt(world) == 900, "the second forgets it and gives half back: " + salt(world));

			// the wheel keeps the point under the pointer where it was
			double[] before = context.computeOnClient(mc -> chart.nodeCentre("speed_3"));
			pointAt(context, before);
			context.getInput().scroll(-1.0);
			context.waitTicks(2);
			double[] after = context.computeOnClient(mc -> chart.nodeCentre("speed_3"));
			check(Math.abs(after[0] - before[0]) < 1.0 && Math.abs(after[1] - before[1]) < 1.0, "zooming out keeps the node under the pointer in place");

			// a hunter some way along, for the pictures
			world.getServer().runOnServer(server -> SkillService.set(player(server), walked()));
			context.getInput().setCursorPos(0.0, 0.0);
			context.waitTicks(5);
			context.takeScreenshot(TestScreenshotOptions.of("skill-chart-far").disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("guide")));
			context.runOnClient(mc -> {
				chart.centreOn("speed_4");
				chart.mouseScrolled(chart.width / 2.0, chart.height / 2.0, 0.0, 1.0);
				chart.mouseScrolled(chart.width / 2.0, chart.height / 2.0, 0.0, 1.0);
			});
			pointAt(context, context.computeOnClient(mc -> chart.nodeCentre("speed_4")));
			context.waitTicks(5);
			context.takeScreenshot(TestScreenshotOptions.of("skill-chart-near").disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("guide")));
			context.getInput().pressKey(options -> java.util.Arrays.stream(options.keyMappings).filter(k -> k.getName().equals("key.mistinn.skill_chart")).findFirst().orElseThrow());
			context.waitTicks(3);
			check(context.computeOnClient(mc -> mc.gui.screen() == null), "and its key closes it again");

			// the guide's skills page leads to it
			context.runOnClient(mc -> mc.gui.setScreen(new HunterGuideScreen()));
			context.waitForScreen(HunterGuideScreen.class);
			HunterGuideScreen guide = context.computeOnClient(mc -> (HunterGuideScreen) mc.gui.screen());
			click(context, context.computeOnClient(mc -> guide.tabCentre(HunterGuideScreen.Tab.SKILLS)), InputConstants.MOUSE_BUTTON_LEFT);
			click(context, context.computeOnClient(mc -> guide.chartLinkCentre()), InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTicks(3);
			check(context.computeOnClient(mc -> mc.gui.screen() instanceof SkillChartScreen), "the guide's skills page opens the chart");
			context.runOnClient(mc -> mc.gui.setScreen(null));
			world.getServer().runOnServer(server -> SkillService.set(player(server), Skills.EMPTY));
		}
	}

	/** The slide, the heavy road to its eighth node, the footwork road to its fourth, crossed by the ring between them. */
	private static Skills walked() {
		Set<String> ids = new LinkedHashSet<>();
		ids.add(SkillTree.ROOT);
		for (int i = 1; i <= 8; i++) {
			ids.add("strength_" + i);
		}
		for (int i = 1; i <= 4; i++) {
			ids.add("speed_" + i);
		}
		ids.add("strength_14");
		ids.add("strength_15");
		ids.add(SkillTree.THOUSAND_WEIGHT);
		return new Skills(ids);
	}

	private static boolean learned(final TestSingleplayerContext world, final String id) {
		return world.getServer().computeOnServer(server -> SkillService.get(player(server)).has(id));
	}

	private static int salt(final TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> SaltService.get(player(server)));
	}

	private static void pointAt(final ClientGameTestContext context, final double[] gui) {
		double scale = context.computeOnClient(mc -> mc.getWindow().getGuiScale());
		context.getInput().setCursorPos(gui[0] * scale, gui[1] * scale);
		context.waitTicks(2);
	}

	/** Clicks at a point given in GUI pixels. */
	private static void click(final ClientGameTestContext context, final double[] gui, final int button) {
		pointAt(context, gui);
		context.getInput().pressMouse(button);
		context.waitTicks(2);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn chart] ok: " + what);
	}
}
