package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.client.ContentLevel;
import life.shizune.mistinn.client.ledger.Ledger;
import life.shizune.mistinn.client.ledger.LedgerClient;
import life.shizune.mistinn.client.still.StillClient;
import life.shizune.mistinn.still.StillGround;
import life.shizune.mistinn.still.StillService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Standing still: what it takes, that it is earned at every content level and played at one of them only, once; and
 * that however it ends, the hunter is where they stood, with what they had.
 */
@SuppressWarnings("UnstableApiUsage")
public class MistinnStillTest implements FabricClientGameTest {
	private static final int ROOM = 10_000;
	private static final int CROWD = 20_000;
	private static final int BACK = 50_000;

	private record Was(Vec3 at, String level, float health, boolean kept) {
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		ContentLevel before = context.computeOnClient(mc -> ContentLevel.current());
		Path folder;
		try {
			folder = Files.createTempDirectory("mistinn-still");
		} catch (final IOException e) {
			throw new AssertionError(e);
		}
		TestWorldSave save;
		Was stood;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set 18000");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("gamemode survival @a");
			// what the night sends is not what is asked here, only in the place itself
			world.getServer().runCommand("gamerule spawn_monsters false");
			context.runOnClient(mc -> {
				LedgerClient.use(folder.resolve("first.json"));
				ContentLevel.set(ContentLevel.NORMAL);
				StillClient.unwatched = true;
			});
			this.refused(world);

			// with nothing in the hand it never comes
			this.stand(context, world);
			check(!this.earned(world), "it came to a hunter without the tag");

			// below full it is earned, and nothing else happens
			world.getServer().runCommand("item replace entity @a weapon.mainhand with mistinn:hunter_tag");
			context.waitTicks(5);
			this.stand(context, world);
			check(this.earned(world), "not earned at the normal level");
			context.waitTicks(90);
			check(this.at(context) < 0, "the scene played below the full level");

			// at full it plays from end to end, and the hunter is back as they were
			this.walk(context);
			context.runOnClient(mc -> ContentLevel.set(ContentLevel.FULL));
			stood = this.was(world);
			this.stand(context, world);
			this.reach(context, 0);
			context.getInput().holdKeyFor(options -> options.keyUp, 10);
			check(this.was(world).at().distanceTo(stood.at()) < 0.01, "the hunter walked while the scene had the keys");
			this.reach(context, ROOM);
			check(this.was(world).level().equals(StillGround.KEY.identifier().toString()), "the hunter is not in the room");
			this.hurt(world);
			// nothing lives there, neither by itself nor sent
			world.getServer().runCommand("gamerule spawn_monsters true");
			this.reach(context, CROWD);
			context.waitTicks(100);
			world.getServer().runCommand("gamerule spawn_monsters false");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				EntityTypes.ZOMBIE.spawn(player.level(), player.blockPosition().offset(4, 0, 0), EntitySpawnReason.EVENT);
			});
			context.waitTicks(5);
			world.getServer().runOnServer(server -> {
				for (Entity each : server.getLevel(StillGround.KEY).getAllEntities()) {
					check(!(each instanceof Mob), "something lives there: " + each);
				}
			});
			this.reach(context, BACK);
			// back in the open at night, and in the dark for a moment: nothing may touch them yet
			this.hurt(world);
			check(this.was(world).health() >= stood.health(), "hurt before they could see");
			// and their hands are their own before that is over
			context.waitTicks(35);
			check(this.at(context) >= BACK, "the last part is over too soon to tell");
			Vec3 here = this.was(world).at();
			context.getInput().holdKeyFor(options -> options.keyUp, 6);
			context.waitTicks(3);
			check(this.was(world).at().distanceTo(here) > 0.3, "the hunter cannot walk while the last part ends");
			context.waitFor(mc -> StillClient.at() < 0, 400);
			stood = new Was(this.was(world).at(), stood.level(), stood.health(), false);
			this.home(context, world, stood, "at the end");

			// once is all, by the ledger
			this.walk(context);
			this.stand(context, world);
			context.waitTicks(90);
			check(this.at(context) < 0, "it played twice on one ledger");

			// left waiting in the opening until nothing keeps them any more: the room is still to be had
			context.runOnClient(mc -> LedgerClient.use(folder.resolve("waited.json")));
			this.walk(context);
			stood = this.was(world);
			this.stand(context, world);
			this.reach(context, 0);
			world.getServer().runOnServer(server -> StillService.tire(server.getPlayerList().getPlayers().getFirst()));
			context.waitTicks(5);
			this.reach(context, ROOM);
			context.runOnClient(mc -> ContentLevel.set(ContentLevel.LIGHT));
			this.home(context, world, stood, "after a long wait");
			context.runOnClient(mc -> ContentLevel.set(ContentLevel.FULL));

			// Esc held leaves from the middle of it
			context.runOnClient(mc -> LedgerClient.use(folder.resolve("second.json")));
			this.walk(context);
			stood = this.was(world);
			this.stand(context, world);
			this.reach(context, ROOM);
			context.getInput().holdKey(InputConstants.KEY_ESCAPE);
			context.waitFor(mc -> StillClient.at() < 0, 400);
			context.getInput().releaseKey(InputConstants.KEY_ESCAPE);
			this.home(context, world, stood, "after Esc");

			// and so does the level, turned down in the middle of it
			context.runOnClient(mc -> LedgerClient.use(folder.resolve("third.json")));
			this.walk(context);
			stood = this.was(world);
			this.stand(context, world);
			this.reach(context, CROWD);
			context.runOnClient(mc -> ContentLevel.set(ContentLevel.LIGHT));
			context.waitTicks(3);
			check(this.at(context) < 0, "it went on after the level was turned down");
			this.home(context, world, stood, "after the level was turned down");
			context.runOnClient(mc -> ContentLevel.set(ContentLevel.FULL));

			// the game is shut in the middle of it
			context.runOnClient(mc -> LedgerClient.use(folder.resolve("fourth.json")));
			this.walk(context);
			stood = this.was(world);
			this.stand(context, world);
			this.reach(context, ROOM);
			save = world.getWorldSave();
		}
		try (TestSingleplayerContext world = save.open()) {
			world.getConnection().waitForChunksRender();
			context.waitTicks(20);
			this.home(context, world, stood, "after the world was left");
		} finally {
			context.runOnClient(mc -> {
				LedgerClient.use(Ledger.defaultFile());
				ContentLevel.set(before);
				StillClient.unwatched = false;
			});
		}
	}

	/** The place is unknown to a command, and nothing that lists places names it. */
	private void refused(final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			String place = StillGround.KEY.identifier().toString();
			CommandDispatcher<CommandSourceStack> dispatcher = server.getCommands().getDispatcher();
			try {
				dispatcher.execute("execute in " + place + " run seed", server.createCommandSourceStack());
				throw new AssertionError("a command reached the place");
			} catch (final CommandSyntaxException e) {
				check(e.getMessage().contains(place), "refused with: " + e.getMessage());
			}
			ParseResults<CommandSourceStack> typed = dispatcher.parse("execute in mistinn:", server.createCommandSourceStack());
			check(dispatcher.getCompletionSuggestions(typed).join().getList().stream().noneMatch(each -> each.getText().equals(place)), "the place is offered to a command");
		});
	}

	private void hurt(final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.hurtServer(player.level(), player.damageSources().generic(), 5.0F);
		});
	}

	/** Stood long enough, and then a move of the mouse. */
	private void stand(final ClientGameTestContext context, final TestSingleplayerContext world) {
		context.waitTicks(10);
		world.getServer().runOnServer(server -> StillService.hurry(server.getPlayerList().getPlayers().getFirst()));
		context.waitTicks(6);
		context.getInput().moveCursor(2, 0);
		context.waitTicks(6);
	}

	/** A few steps, so that the server begins its count anew. */
	private void walk(final ClientGameTestContext context) {
		context.getInput().holdKeyFor(options -> options.keyDown, 22);
		context.waitTicks(15);
	}

	private void reach(final ClientGameTestContext context, final int part) {
		for (int waited = 0; waited < 900; waited++) {
			int at = this.at(context);
			if (at >= part + 5 && at % 10_000 != 9_999) {
				return;
			}
			if (at >= 0 && at < part) {
				context.runOnClient(mc -> StillClient.skip());
			}
			context.waitTick();
		}
		throw new AssertionError("still at " + this.at(context) + ", never at " + part);
	}

	private void home(final ClientGameTestContext context, final TestSingleplayerContext world, final Was stood, final String when) {
		context.waitTicks(30);
		Was now = this.was(world);
		check(now.level().equals(stood.level()) && now.at().distanceTo(stood.at()) < 0.05, "not back " + when + ": " + now + ", stood " + stood);
		check(now.health() >= stood.health(), "hurt " + when);
		check(!now.kept(), "still held as away " + when);
		context.runOnClient(mc -> {
			check(mc.options.getCameraType() == CameraType.FIRST_PERSON, "the view was not given back " + when);
			check(mc.gui.screen() == null, "a screen was left open " + when);
			check(!StillClient.bare() && StillClient.walks() < 0.0F, "the game was not given back " + when);
		});
	}

	private Was was(final TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			return new Was(player.position(), player.level().dimension().identifier().toString(), player.getHealth(), StillService.stood(player) != null);
		});
	}

	private boolean earned(final TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> AchievementService.has(server.getPlayerList().getPlayers().getFirst(), Achievement.STILL));
	}

	private int at(final ClientGameTestContext context) {
		return context.computeOnClient(mc -> StillClient.at());
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
	}
}
