package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.client.hunt.HuntersLedgerScreen;
import life.shizune.mistinn.client.hunt.ThornLetterScreen;
import life.shizune.mistinn.client.music.ThornMusic;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.hunt.Departure;
import life.shizune.mistinn.hunt.HuntTrip;
import life.shizune.mistinn.hunt.ThornChecks;
import life.shizune.mistinn.hunt.Letter;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.thorn.ThornHand;
import life.shizune.mistinn.thorn.ThornMove;
import life.shizune.mistinn.thorn.ThornPart;
import life.shizune.mistinn.thorn.Thorncrown;
import life.shizune.mistinn.trial.Trial;
import life.shizune.mistinn.trial.Trials;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** A letter in the story, the crown that cannot be killed and its shape in the world. */
public final class MistinnThornTest implements FabricClientGameTest {
	private final ThornChecks visit = new ThornChecks();
	private Thorncrown visitor;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		String language = context.computeOnClient(mc -> mc.getLanguageManager().getSelected());
		this.language(context, "zh_tw");
		boolean hidden = context.computeOnClient(mc -> mc.gui.hud.isHidden());
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String command : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false",
				"gamemode spectator @a", "difficulty normal", "weather clear", "time set 1800", "tp @a 8 200.2 21 facing 0 205.5 2"}) {
				world.getServer().runCommand(command);
			}
			context.waitTicks(50);
			world.getServer().runCommand("fill -64 199 -64 64 199 64 mistinn:salt_crust");
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				level.setAttached(WorldMode.ATTACHMENT, WorldMode.STORY);
				check(Departure.ask(hunter, BlockPos.ZERO, Letter.THORNCROWN.kind(), 0, false) == Departure.Result.CLOSED, "early letter");
				this.visitor = this.visit.arrive(level, hunter);
				this.visitor.snapTo(0.0, 200.0, 0.0, 0.0F, 0.0F);
				this.visitor.setNoAi(true);
			});
			world.getServer().runCommand("summon minecraft:armor_stand 4 200 13");
			context.waitTicks(32);
			context.runOnClient(mc -> {
				check(ThornMusic.current() == ThornMusic.NEAR, "no change of score");
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			this.shot(context, "thorn-hunter");
			world.getServer().runOnServer(server -> ThornChecks.show(this.visitor, ThornMove.ROAR));
			context.waitTicks(38);
			this.shot(context, "thorn-roar");
			world.getServer().runOnServer(server -> ThornChecks.show(this.visitor, ThornMove.NONE));
			context.waitTicks(30);
			this.view(context, world, "0.0 201.0 23 facing 0 205.5 0", "thorn-front");
			this.view(context, world, "23 204 -2 facing 0 205 -3", "thorn-side");
			this.view(context, world, "-14 210 -25 facing 0 204.5 -3", "thorn-back");
			world.getServer().runCommand("tp @a 9 200.5 19 facing 1 205.5 2");
			world.getServer().runOnServer(server -> ThornChecks.show(this.visitor, ThornMove.SLAM_LEFT));
			context.waitTicks(19);
			this.shot(context, "thorn-display");
			this.watches(context, world);
			this.black(context, world);
			world.getServer().runOnServer(server -> {
				this.visitor.breaks(ThornPart.LEFT);
				this.visitor.breaks(ThornPart.TAIL);
				ThornChecks.show(this.visitor, ThornMove.NONE);
			});
			context.waitTicks(40);
			this.shot(context, "thorn-broken");
			world.getServer().runOnServer(server -> {
				this.visitor.hurtServer(server.overworld(), this.visitor.damageSources().genericKill(), 100000.0F);
				check(this.visitor.repulsed() && this.visitor.isAlive(), "lethal hit killed the visitor");
			});
			context.waitTicks(100);
			world.getServer().runOnServer(server -> {
				check(this.visitor.isRemoved() && !this.visitor.isDeadOrDying(), "visitor did not withdraw");
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				this.visit.settle(hunter);
			});
			context.waitTicks(6);
			context.runOnClient(mc -> check(ThornMusic.current() == null, "repelled visitor score"));
			world.getServer().runOnServer(server -> {
				this.visitor = this.visit.arrive(server.overworld(), server.getPlayerList().getPlayers().getFirst());
				this.visitor.tickCount = Thorncrown.STAY;
				this.visit.gone();
			});
			context.waitTicks(100);
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				check(this.visitor.isRemoved() && !this.visitor.repulsed(), "visitor did not leave of its own accord");
				this.visit.settle(hunter);
				for (Trial trial : Trial.values()) {
					if (trial != Trial.MELLOW_WISH) {
						Trials.give(hunter, trial, false);
					}
				}
				check(Letter.open(hunter), "all wishes left the seal closed");
				check(Departure.ask(hunter, BlockPos.ZERO, Letter.THORNCROWN.kind(), 1, false) == Departure.Result.CLOSED, "frenzy");
				check(Departure.ask(hunter, BlockPos.ZERO, Letter.THORNCROWN.kind(), 0, true) == Departure.Result.CLOSED, "chain");
				server.overworld().setAttached(WorldMode.ATTACHMENT, WorldMode.FREE);
				check(!Letter.open(hunter), "outside the story");
			});
			context.waitTicks(6);
			context.runOnClient(mc -> {
				check(ThornMusic.current() == null, "music lingered");
				mc.gui.setScreen(new ThornLetterScreen(new HuntersLedgerScreen(BlockPos.ZERO, 1, 0, true), BlockPos.ZERO));
			});
			context.waitTicks(6);
			this.shot(context, "thorn-letter");
			context.runOnClient(mc -> ((ThornLetterScreen) mc.gui.screen()).turn());
			context.waitTicks(6);
			this.shot(context, "thorn-second");
			context.runOnClient(mc -> mc.gui.setScreen(null));
			this.commission(context, world);
		} finally {
			this.language(context, language);
			context.runOnClient(mc -> {
				if (mc.gui.hud.isHidden() != hidden) {
					mc.gui.hud.toggle();
				}
			});
		}
	}

	/** Lying off to one side of somebody's hunt, with what it has had off the last one on its back. */
	private void watches(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			this.visit.loads(this.visitor);
			ThornChecks.show(this.visitor, ThornMove.WATCH);
		});
		context.waitTicks(60);
		this.view(context, world, "9 202 20 facing 0 203 2", "thorn-watches");
		this.view(context, world, "13 209 -14 facing 0 205 -1", "thorn-load");
		world.getServer().runOnServer(server -> ThornChecks.show(this.visitor, ThornMove.NONE));
		context.waitTicks(20);
		this.view(context, world, "9 200.5 19 facing 1 205.5 2", "thorn-stands");
	}

	/** By night, with every thorn of it gone hard. */
	private void black(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("time set 18000");
		world.getServer().runOnServer(server -> {
			ThornHand.harden(this.visitor);
			ThornChecks.show(this.visitor, ThornMove.ROAR);
		});
		context.waitTicks(38);
		this.shot(context, "thorn-black");
		world.getServer().runCommand("time set 1800");
		context.waitTicks(30);
	}

	private void language(final ClientGameTestContext context, final String code) {
		context.runOnClient(mc -> {
			mc.getLanguageManager().setSelected(code);
			mc.reloadResourcePacks();
		});
		context.waitTicks(20);
		context.waitFor(mc -> mc.gui.overlay() == null, 1200);
	}

	private void commission(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			server.overworld().setAttached(WorldMode.ATTACHMENT, WorldMode.STORY);
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.setGameMode(GameType.CREATIVE);
			check(Departure.ask(player, player.blockPosition(), Letter.THORNCROWN.kind(), 0, false) == Departure.Result.GONE, "signed hunt");
			check(Departure.ask(player, player.blockPosition(), Letter.THORNCROWN.kind(), 0, false) == Departure.Result.BUSY, "second letter");
		});
		for (int i = 0; i < 90 && world.getServer().computeOnServer(server -> HuntTrip.quarry(server.getPlayerList().getPlayers().getFirst()) == null); i++) {
			context.waitTicks(10);
		}
		context.waitTicks(5);
		context.runOnClient(mc -> check(ThornMusic.current() == ThornMusic.NEAR, "no music on commissioned hunt"));
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.setGameMode(GameType.SPECTATOR);
			Vec3 at = HuntTrip.quarry(player).position();
			Vec3 from = at.add(Vec3.directionFromRotation(0.0F, HuntTrip.quarry(player).getYRot() + 18.0F).scale(27.0)).add(0.0, 7.0, 0.0);
			player.teleportTo(player.level(), from.x, from.y, from.z, Set.of(), 0.0F, 0.0F, true);
			player.lookAt(EntityAnchorArgument.Anchor.EYES, at.add(0.0, 3.0, 0.0));
		});
		context.waitTicks(80);
		this.shot(context, "thorn-mourns");
		world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setGameMode(GameType.CREATIVE));
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			Thorncrown beast = (Thorncrown) HuntTrip.quarry(player);
			check(beast != null, "letter led nowhere");
			beast.hurtServer(server.overworld(), player.damageSources().playerAttack(player), 100000.0F);
			check(beast.isDeadOrDying(), "the commissioned beast escaped");
			check(GridService.get(player).pockets().stream().anyMatch(slot -> slot.stack().is(HuntItems.TWIN_THORN))
				|| player.getInventory().countItem(HuntItems.TWIN_THORN) == 1, "no keepsake");
		});
		context.waitTicks(12);
		context.runOnClient(mc -> check(ThornMusic.current() == ThornMusic.REQUIEM, "nothing is played over it"));
		context.waitTicks(150);
		this.shot(context, "thorn-lies");
	}

	private void view(final ClientGameTestContext context, final TestSingleplayerContext world, final String at, final String name) {
		world.getServer().runCommand("tp @a " + at);
		context.waitTicks(10);
		this.shot(context, name);
	}

	private void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("thorn-shots")));
	}

	private static void check(final boolean result, final String what) {
		if (!result) {
			throw new AssertionError(what);
		}
	}
}
