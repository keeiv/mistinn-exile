package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import life.shizune.mistinn.client.story.JournalScreen;
import life.shizune.mistinn.client.story.StoryCardScreen;
import life.shizune.mistinn.client.story.StoryClient;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.story.StoryAnchor;
import life.shizune.mistinn.story.StoryEnding;
import life.shizune.mistinn.story.StoryInn;
import life.shizune.mistinn.story.StorySaltRoad;
import life.shizune.mistinn.story.StorySaltWorks;
import life.shizune.mistinn.story.StoryScript;
import life.shizune.mistinn.story.StoryService;
import life.shizune.mistinn.story.StoryStep;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import static life.shizune.mistinn.test.MistinnStoryTest.check;
import static life.shizune.mistinn.test.MistinnStoryTest.places;
import static life.shizune.mistinn.test.MistinnStoryTest.player;
import static life.shizune.mistinn.test.MistinnStoryTest.stand;
import static life.shizune.mistinn.test.MistinnStoryTest.step;
import static life.shizune.mistinn.test.MistinnStoryTest.useRadio;

/** Chapter 5 and the two endings of the story test: the Mist Inn's fire, and The Anchor in a world of its own. */
public final class StoryEndingChecks {
	private StoryEndingChecks() {
	}

	/**
	 * Chapter 5: at the radio the station asks for the salt and another voice asks it not to; the salt thrown into the
	 * Mist Inn's hearth ends the story of this world, Mist Inn. After it the station takes no salt.
	 */
	static void playChapterFive(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			StoryInn inn = server.overworld().getAttached(StoryService.INN);
			check(inn != null, "the Mist Inn was built when the wheel stopped");
			check(server.overworld().getBlockState(inn.hearth()).is(net.minecraft.world.level.block.Blocks.CAMPFIRE), "its hearth burns: "
				+ server.overworld().getBlockState(inn.hearth()));
			check(StoryService.get(player(server)).target().filter(places(server).radio()::equals).isPresent(), "the minimap points at the drop station's radio");
		});
		// ── The call ────────────────────────────────────────────────
		useRadio(world, ItemStack.EMPTY);
		check(step(world) == StoryStep.CHOOSE, "at the radio the station asks for the salt, and another voice asks it not to");
		context.waitTicks(40);
		check(context.computeOnClient(mc -> StoryClient.line() != null), "the call plays as subtitles");
		context.takeScreenshot("story-call");
		world.getServer().runOnServer(server -> {
			check(StoryService.get(player(server)).heard().contains(StoryScript.STATION_CALL), "and is kept for the journal");
			StoryInn inn = server.overworld().getAttached(StoryService.INN);
			check(StoryService.get(player(server)).target().filter(inn.inn()::equals).isPresent(), "the minimap points at the Mist Inn");
		});
		context.runOnClient(mc -> StoryClient.skip());
		context.waitFor(mc -> mc.gui.screen() instanceof StoryCardScreen, 200);
		context.waitTicks(60);
		context.takeScreenshot("story-card-the-call");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitFor(mc -> mc.gui.screen() == null, 100);

		// ── The Mist Inn: the salt into its fire ─────────────────────
		world.getServer().runOnServer(server -> {
			StoryInn inn = server.overworld().getAttached(StoryService.INN);
			// off to the south of its door, looking back at it
			stand(server, inn.inn().offset(5, 0, 12), 160.0F);
		});
		world.getConnection().waitForChunksRender();
		context.waitTicks(30);
		context.takeScreenshot("story-inn");
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			StoryInn inn = server.overworld().getAttached(StoryService.INN);
			ItemStack salt = new ItemStack(MistinnItems.RUST_GOD_SALT);
			player.setItemInHand(InteractionHand.MAIN_HAND, salt);
			player.gameMode.useItemOn(player, server.overworld(), salt, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(inn.hearth()), Direction.UP, inn.hearth(), false));
		});
		check(step(world) == StoryStep.ENDED, "thrown into the Mist Inn's fire, the salt ends the story");
		world.getServer().runOnServer(server -> {
			StoryInn inn = server.overworld().getAttached(StoryService.INN);
			check(StoryAnchor.ending(server) == StoryEnding.INN, "the ending is Mist Inn");
			check(server.overworld().getBlockState(inn.hearth()).is(net.minecraft.world.level.block.Blocks.SOUL_CAMPFIRE), "the fire burns blue");
			check(player(server).getMainHandItem().isEmpty(), "the salt is gone into it");
			check(life.shizune.mistinn.achievement.AchievementService.has(player(server), life.shizune.mistinn.achievement.AchievementService.ENDING_INN),
				"and the ending is an achievement");
		});
		context.waitTicks(40);
		check(context.computeOnClient(mc -> StoryClient.line() != null), "the man from tag 3401 speaks, and the night goes on");
		context.runOnClient(mc -> StoryClient.skip());
		context.waitFor(mc -> mc.gui.screen() instanceof StoryCardScreen, 400);
		context.waitTicks(80);
		context.takeScreenshot("story-card-inn");
		// the inn's last pages come one after another: Esc goes on to the next, until the morning is done
		for (int page = 0; page < 6 && context.computeOnClient(mc -> mc.gui.screen() instanceof StoryCardScreen); page++) {
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(5);
		}
		context.waitFor(mc -> mc.gui.screen() == null, 100);
		// the other way is shut now
		useRadio(world, new ItemStack(MistinnItems.RUST_GOD_SALT));
		check(world.getServer().computeOnServer(server -> player(server).getMainHandItem().is(MistinnItems.RUST_GOD_SALT)), "after the ending the station takes no salt");
		context.runOnClient(mc -> mc.gui.setScreen(new JournalScreen()));
		context.waitTicks(5);
		check(world.getServer().computeOnServer(server -> StoryService.get(player(server)).heard().size() == 13), "the journal heard every sequence, the ending's too");
		context.takeScreenshot("story-journal-chapter-5");
		context.runOnClient(mc -> mc.gui.setScreen(null));
		// home now: falling, the station's voice is gone from the hunter's head, and getting up is going back
		String[] fell = fall(context, world);
		check(fell[0].startsWith("death.mistinn.quote.home.") && fell[1].equals("death.mistinn.return.home"),
			"after the Mist Inn the death screen is the hunter's own: " + fell[0] + " / " + fell[1]);
	}

	/** Falls once, reads the death screen's line and its first choice, and gets up again. */
	private static String[] fall(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("kill @a");
		context.waitFor(mc -> mc.gui.screen() instanceof life.shizune.mistinn.client.death.MissionEndScreen, 400);
		context.waitFor(mc -> life.shizune.mistinn.client.death.DeathScene.seconds() > life.shizune.mistinn.client.death.DeathScene.SCREEN + 1.8F, 400);
		context.waitTicks(5);
		String[] seen = context.computeOnClient(mc -> mc.gui.screen() instanceof life.shizune.mistinn.client.death.MissionEndScreen end
			? new String[] {end.quoteKey(), end.onwardKey()} : new String[] {String.valueOf(mc.gui.screen()), ""});
		context.runOnClient(mc -> mc.player.respawn());
		context.waitFor(mc -> mc.player != null && mc.player.isAlive(), 200);
		context.waitTicks(10);
		return seen;
	}

	/** The other ending, in a world of its own: chapter 5 reached at once, and the salt sent up from the drop station's radio. */
	static void playTheAnchorEnding(final ClientGameTestContext context) {
		WorldMode.choose(WorldMode.STORY);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set noon");
			// the opening card first, out of the way
			context.waitFor(mc -> mc.gui.screen() instanceof StoryCardScreen, 400);
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitFor(mc -> mc.gui.screen() == null, 100);
			world.getServer().runOnServer(server -> {
				player(server).getAbilities().invulnerable = true;
				check(StorySaltRoad.ensureRoad(server) != null && StorySaltWorks.ensureWorks(server) != null && StoryAnchor.ensureInn(server) != null,
					"the later places can be built at once");
				StoryService.advance(player(server), StoryStep.CHOOSE);
				// the radio mended long ago, as it would be by now
				BlockPos radio = places(server).radio();
				server.overworld().setBlockAndUpdate(radio, server.overworld().getBlockState(radio).setValue(life.shizune.mistinn.story.RadioBlock.LIT, true));
			});
			useRadio(world, new ItemStack(MistinnItems.RUST_GOD_SALT));
			check(step(world) == StoryStep.ENDED, "sent up from the radio, the salt ends the story");
			world.getServer().runOnServer(server -> {
				check(StoryAnchor.ending(server) == StoryEnding.ANCHOR, "the ending is The Anchor");
				check(player(server).getMainHandItem().isEmpty(), "the salt went up in the pod");
				check(life.shizune.mistinn.achievement.AchievementService.has(player(server), life.shizune.mistinn.achievement.AchievementService.ENDING_ANCHOR),
					"and the ending is an achievement");
			});
			context.waitTicks(40);
			check(context.computeOnClient(mc -> StoryClient.line() != null), "Helm thanks the hunter");
			context.runOnClient(mc -> StoryClient.skip());
			context.waitFor(mc -> mc.gui.screen() instanceof StoryCardScreen, 400);
			context.waitTicks(80);
			context.takeScreenshot("story-card-anchor");
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitFor(mc -> mc.gui.screen() == null, 100);
			// the Mist Inn's fire takes nothing now
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				StoryInn inn = server.overworld().getAttached(StoryService.INN);
				ItemStack salt = new ItemStack(MistinnItems.RUST_GOD_SALT);
				player.setItemInHand(InteractionHand.MAIN_HAND, salt);
				check(!StoryAnchor.burn(player, inn.hearth(), salt), "after the ending the Mist Inn's fire takes no salt");
				check(server.overworld().getBlockState(inn.hearth()).is(net.minecraft.world.level.block.Blocks.CAMPFIRE), "and stays as it was");
			});
			// the anchor fed: nothing changed, and the station's voice is still the one the hunter hears falling
			String[] fell = fall(context, world);
			check(!fell[0].startsWith("death.mistinn.quote.home.") && fell[1].equals("death.mistinn.return"),
				"after The Anchor the death screen is still the station's: " + fell[0] + " / " + fell[1]);
		}
	}
}
