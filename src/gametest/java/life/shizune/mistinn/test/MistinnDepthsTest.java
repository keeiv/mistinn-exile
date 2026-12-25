package life.shizune.mistinn.test;

import static life.shizune.mistinn.test.MistinnStoryTest.places;
import static life.shizune.mistinn.test.MistinnStoryTest.player;
import static life.shizune.mistinn.test.MistinnStoryTest.step;
import static life.shizune.mistinn.test.MistinnStoryTest.useRadio;

import com.mojang.blaze3d.platform.InputConstants;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.client.story.SapphireStarScreen;
import life.shizune.mistinn.client.story.StoryCardScreen;
import life.shizune.mistinn.client.story.StoryClient;
import life.shizune.mistinn.deep.DeepPlaces;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.story.StoryAnchor;
import life.shizune.mistinn.story.StoryDeep;
import life.shizune.mistinn.story.StoryDepths;
import life.shizune.mistinn.story.StoryObjectives;
import life.shizune.mistinn.story.StorySaltRoad;
import life.shizune.mistinn.story.StorySaltWorks;
import life.shizune.mistinn.story.StoryService;
import life.shizune.mistinn.story.StoryStep;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Chapters 6 and 7: after the ending The Anchor, a rest at a golden bell opens the shaft beside the salt works; down it
 * and into the Nether the salt vein is built, its keepers climb out, and its heart gives salt; then into the End, where
 * the anchor stands beside the landing, the dragon is brought down, and the salt given back ends the story again.
 */
public final class MistinnDepthsTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		WorldMode.choose(WorldMode.STORY);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set noon");
			context.waitFor(mc -> mc.gui.screen() instanceof StoryCardScreen, 400);
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitFor(mc -> mc.gui.screen() == null, 100);

			// ── The story ended, as The Anchor ──────────────────────
			world.getServer().runOnServer(server -> {
				player(server).getAbilities().invulnerable = true;
				check(StorySaltRoad.ensureRoad(server) != null && StorySaltWorks.ensureWorks(server) != null && StoryAnchor.ensureInn(server) != null,
					"the earlier places can be built at once");
				StoryService.advance(player(server), StoryStep.CHOOSE);
				BlockPos radio = places(server).radio();
				server.overworld().setBlockAndUpdate(radio, server.overworld().getBlockState(radio).setValue(life.shizune.mistinn.story.RadioBlock.LIT, true));
			});
			useRadio(world, new ItemStack(MistinnItems.RUST_GOD_SALT));
			check(step(world) == StoryStep.ENDED, "the salt sent up ends the story");
			dismiss(context);

			// ── Chapter 6: a rest at a bell, and the shaft ──────────
			world.getServer().runOnServer(server -> StoryObjectives.rested(player(server)));
			check(step(world) == StoryStep.SHAFT, "after the ending, a rest at a golden bell opens chapter 6");
			world.getServer().runOnServer(server -> {
				StoryDepths depths = StoryDeep.depths(server);
				check(depths != null, "the shaft was built");
				ServerLevel level = server.overworld();
				check(level.getBlockState(depths.shaft().below()).is(Blocks.OBSIDIAN), "its gate stands at the foot: " + level.getBlockState(depths.shaft().below()));
				check(StoryService.get(player(server)).target().filter(depths.shaft()::equals).isPresent(), "the minimap points at the gate");
				check(StoryDeep.dimension(StoryStep.SHAFT) == Level.OVERWORLD && StoryDeep.dimension(StoryStep.VEIN) == Level.NETHER
					&& StoryDeep.dimension(StoryStep.LAST_SALT) == Level.END, "each step's marker belongs to its own world");
			});
			context.waitTicks(40);
			check(context.computeOnClient(mc -> StoryClient.line() != null), "the deep sound plays as subtitles");
			context.runOnClient(mc -> StoryClient.skip());
			context.waitFor(mc -> mc.gui.screen() instanceof StoryCardScreen, 400);
			context.waitTicks(60);
			context.takeScreenshot("depths-card-vein");
			dismiss(context);

			BlockPos shaft = world.getServer().computeOnServer(server -> StoryDeep.depths(server).shaft());
			world.getServer().runCommand("tp @a " + (shaft.getX() - 4) + " " + shaft.getY() + " " + shaft.getZ() + " -90 0");
			world.getConnection().waitForChunksRender();
			context.waitTicks(30);
			check(step(world) == StoryStep.DESCEND, "at the foot of the shaft: light the gate");
			context.takeScreenshot("depths-shaft");

			// ── The Nether: the vein ────────────────────────────────
			world.getServer().runCommand("execute in minecraft:the_nether run tp @a 0 70 0");
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.NETHER, 400);
			context.waitTicks(30);
			check(step(world) == StoryStep.EMBERS, "in the Nether: cross to the Salt Embers");
			BlockPos heart = world.getServer().computeOnServer(server -> {
				StoryDepths depths = StoryDeep.depths(server);
				check(depths.vein().isPresent(), "the vein was built");
				ServerLevel nether = server.getLevel(Level.NETHER);
				check(nether.getBlockState(depths.vein().get()).is(Blocks.SEA_LANTERN), "its heart glows on its pedestal");
				check(nether.getBiome(depths.vein().get()).is(DeepPlaces.SALT_EMBERS) || DeepPlaces.at(server.overworld().getSeed(), Level.NETHER,
					depths.vein().get().getX(), depths.vein().get().getZ()) != null, "under the middle of the Salt Embers");
				check(StoryService.get(player(server)).target().equals(depths.vein()), "the minimap points at it");
				return depths.vein().get();
			});
			world.getServer().runCommand("execute in minecraft:the_nether run tp @a " + (heart.getX() - 6) + " " + (heart.getY() - 1) + " " + heart.getZ() + " -90 10");
			world.getConnection().waitForChunksRender();
			// into the Salt Embers, then at the vein: two steps, a check or two apart
			for (int second = 0; second < 15 && step(world) != StoryStep.KEEPERS; second++) {
				context.waitTicks(20);
			}
			check(step(world) == StoryStep.KEEPERS, "into the Salt Embers and at the vein, its keepers wake");
			check(world.getServer().computeOnServer(server -> StoryDeep.keepers(server.getLevel(Level.NETHER), heart).size()) == StoryDeep.KEEPERS,
				"six salt corpses climbed out of the walls");
			context.takeScreenshot("depths-vein");
			context.runOnClient(mc -> StoryClient.skip());
			world.getServer().runCommand("kill @e[tag=" + StoryDeep.KEEPER + "]");
			context.waitTicks(30);
			check(step(world) == StoryStep.HEART, "the keepers down: touch the heart");
			world.getServer().runOnServer(server -> use(server, server.getLevel(Level.NETHER), heart, ItemStack.EMPTY));
			check(step(world) == StoryStep.STRONGHOLD, "the heart gives salt, and the chains point to the stronghold");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(AchievementService.has(player, "vein"), "and the vein is an achievement");
				boolean carried = player.getInventory().countItem(MistinnItems.RUST_GOD_SALT) > 0;
				for (life.shizune.mistinn.grid.Area area : life.shizune.mistinn.grid.Area.values()) {
					carried |= life.shizune.mistinn.grid.GridService.get(player).items(area).stream().anyMatch(p -> p.stack().is(MistinnItems.RUST_GOD_SALT));
				}
				check(carried, "the hunter carries the Rust God's salt");
			});
			context.waitTicks(40);
			context.runOnClient(mc -> StoryClient.skip());
			context.waitFor(mc -> mc.gui.screen() instanceof StoryCardScreen, 400);
			context.waitTicks(60);
			context.takeScreenshot("depths-card-chain");
			dismiss(context);

			// ── The End: the anchor ─────────────────────────────────
			world.getServer().runCommand("execute in minecraft:the_end run tp @a 100 49 0 90 0");
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.END, 400);
			context.waitTicks(30);
			check(step(world) == StoryStep.ANCHOR_SIGHT, "in the End: walk out to the anchor");
			world.getServer().runCommand("execute in minecraft:the_end run tp @a 116 49 0 -90 -10");
			world.getConnection().waitForChunksRender();
			context.waitTicks(30);
			check(step(world) == StoryStep.DRAGON, "the anchor seen; the dragon still coils about its chain");
			check(world.getServer().computeOnServer(server -> server.getLevel(Level.END).getBlockState(new BlockPos(124, 49, 0)).is(MistinnBlocks.ANCHOR_IRON)),
				"the anchor stands on its platform");
			context.takeScreenshot("depths-anchor");
			context.runOnClient(mc -> StoryClient.skip());
			world.getServer().runCommand("kill @e[type=minecraft:ender_dragon]");
			// the dragon's death takes its time; the step is read from the server, so it is asked for once a second
			for (int second = 0; second < 60 && step(world) != StoryStep.LAST_SALT; second++) {
				context.waitTicks(20);
			}
			check(step(world) == StoryStep.LAST_SALT, "the dragon down: give the salt back to the anchor");
			world.getServer().runOnServer(server -> use(server, server.getLevel(Level.END), new BlockPos(124, 52, 0), new ItemStack(MistinnItems.RUST_GOD_SALT)));
			check(step(world) == StoryStep.AFTER, "the salt given back to the anchor ends the story a second time");
			world.getServer().runOnServer(server -> {
				check(AchievementService.has(player(server), "anchor_chain"), "and the anchor chain is an achievement");
				check(player(server).getMainHandItem().isEmpty(), "the salt is gone into the void");
			});
			context.waitTicks(40);
			context.runOnClient(mc -> StoryClient.skip());
			context.waitFor(mc -> mc.gui.screen() instanceof StoryCardScreen, 400);
			context.waitTicks(80);
			context.takeScreenshot("depths-card-chain-end");
			// the last page turned: the star, its wish, and the lamps along the shore
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitForScreen(SapphireStarScreen.class);
			for (int shot = 1; shot <= 4; shot++) {
				context.waitTicks(55);
				context.takeScreenshot("depths-star-" + shot);
			}
			context.runOnClient(mc -> ((SapphireStarScreen) mc.gui.screen()).advance());
			context.waitFor(mc -> mc.gui.screen() == null, 100);
		}
	}

	/** The hunter uses a block with {@code stack} in hand. */
	private static void use(final MinecraftServer server, final ServerLevel level, final BlockPos at, final ItemStack stack) {
		ServerPlayer player = player(server);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
	}

	/** Closes the story card on screen, if one is. */
	private static void dismiss(final ClientGameTestContext context) {
		for (int page = 0; page < 6 && context.computeOnClient(mc -> mc.gui.screen() instanceof StoryCardScreen); page++) {
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(5);
		}
		context.waitFor(mc -> mc.gui.screen() == null, 100);
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
	}
}
