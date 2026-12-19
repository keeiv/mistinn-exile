package life.shizune.mistinn.test;

import static life.shizune.mistinn.test.MistinnDuelTest.check;
import static life.shizune.mistinn.test.MistinnDuelTest.onServer;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Set;
import life.shizune.mistinn.client.duel.DuelClient;
import life.shizune.mistinn.client.duel.DuelSelectScreen;
import life.shizune.mistinn.client.station.StationTalkScreen;
import life.shizune.mistinn.duel.DuelGround;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.duel.DuelVillage;
import life.shizune.mistinn.duel.VillageParcels;
import life.shizune.mistinn.duel.VillagePeople;
import life.shizune.mistinn.duel.VillagePurse;
import life.shizune.mistinn.station.StaffRole;
import life.shizune.mistinn.station.StationBarks;
import life.shizune.mistinn.station.StationHand;
import life.shizune.mistinn.station.StationTalk;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 神火村: a head-on world opens on the road into it with nothing asked of the hunter, who is free to walk it.
 * Everyone of the village is at their place, once. The hills round it are not the hunter's: going up them brings
 * them back to the road. A fight is asked for at the board, the drum sends the hunter out and no sooner, and a
 * fight won brings them back to the square before the drum. The village is looked at from every side on the way,
 * the hills too: nothing but hill and sky is to be seen from it.
 */
public class MistinnVillageTest implements FabricClientGameTest {
	/** Where each picture is taken from, from the square's middle, and which way it looks. */
	private record View(String name, double x, double y, double z, float yaw, float pitch) {
	}

	private static final View[] VIEWS = {
		new View("02-road", 0.5, 1.0, 72.5, 180.0F, -6.0F),
		new View("02b-door", 0.5, 1.0, 76.5, 0.0F, -4.0F),
		new View("03-market", 0.5, 1.0, 48.5, 180.0F, -4.0F),
		new View("04-gate", 0.5, 1.0, 37.5, 180.0F, -8.0F),
		new View("05-street", 0.5, 1.0, 31.5, 180.0F, -8.0F),
		new View("06-tea", 1.5, 1.0, 21.5, 90.0F, 0.0F),
		new View("07-store", -1.5, 1.0, 21.5, -90.0F, 0.0F),
		new View("08-square", 0.5, 1.0, 8.5, 180.0F, -12.0F),
		new View("09-board", -3.5, 1.0, 1.5, 150.0F, -4.0F),
		new View("10-drum", 3.5, 1.0, 1.5, -150.0F, -8.0F),
		new View("11-hall", -14.5, 1.0, -0.5, 90.0F, 0.0F),
		new View("12-smithy", 13.5, 1.0, 3.5, -130.0F, 0.0F),
		new View("13-steps", 0.5, 1.0, -6.5, 180.0F, -18.0F),
		new View("14-furnace", 0.5, 4.0, -18.5, 180.0F, -6.0F),
		new View("15-pegs", -31.5, 1.0, 1.5, -90.0F, 0.0F),
		new View("16-stone", -13.5, 4.0, -25.5, 180.0F, 4.0F),
		new View("17-yard", 17.5, 1.0, 12.5, -90.0F, 0.0F),
		new View("18-pond", 31.5, 4.0, -20.5, -90.0F, -12.0F),
		new View("19-paddies", -31.5, 1.0, 2.5, 90.0F, 4.0F),
		new View("20-well", -11.5, 1.0, 27.5, 110.0F, 0.0F),
		new View("21-hills-west", 0.5, 1.0, 2.5, 90.0F, -22.0F),
		new View("22-hills-east", 0.5, 1.0, 2.5, -90.0F, -22.0F),
		new View("23-hills-south", 0.5, 4.0, -13.5, 0.0F, -14.0F),
		new View("24-tower-south", 24.5, 13.0, -24.5, 20.0F, 8.0F),
		new View("25-tower-north", 24.5, 13.0, -24.5, 180.0F, 0.0F),
		new View("26-tower-east", 24.5, 13.0, -24.5, -90.0F, 0.0F),
		new View("27-over", 6.5, 46.0, 58.5, 180.0F, 38.0F),
		new View("28-back", -24.5, 22.0, -30.5, -40.0F, 24.0F)};

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.getInput().resizeWindow(1280, 720);
		context.runOnClient(mc -> {
			mc.options.languageCode = "zh_tw";
			mc.getLanguageManager().setSelected("zh_tw");
			mc.reloadResourcePacks();
		});
		context.waitTicks(200);
		context.runOnClient(DuelClient::createWorld);
		context.waitFor(mc -> mc.player != null && mc.level != null, 2400);
		context.waitFor(mc -> mc.player.hasAttached(DuelService.STATE) && mc.level.dimension().equals(DuelGround.KEY), 600);
		context.waitTicks(60);
		onServer(context, server -> {
			check(DuelService.raised(), "the village went up as the world opened");
			return null;
		});
		check(context.computeOnClient(mc -> mc.gui.screen() == null), "nothing is put up over the village: the hunter is left to walk it");
		shot(context, "01-arrival");

		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			ServerLevel ground = (ServerLevel) player.level();
			check(DuelService.state(player).phase() == DuelService.SELECT, "in the village no fight is asked for yet");
			check(player.distanceToSqr(Vec3.atBottomCenterOf(DuelGround.QUAY)) < 4.0, "the hunter comes in on the road");
			Vec3 middle = Vec3.atCenterOf(DuelVillage.ORIGIN);
			java.util.List<StationHand> people = ground.getEntitiesOfClass(StationHand.class, new AABB(middle, middle).inflate(140.0),
				each -> each.entityTags().contains(VillagePeople.TAG));
			Set<StaffRole> roles = new java.util.HashSet<>();
			for (StationHand each : people) {
				check(each.role().id.startsWith("godfire_folk_") || roles.add(each.role()), "nobody with a name is in the village twice: " + each.role().id);
				check(each.role().id.startsWith("godfire_"), "and everyone in it is of it: " + each.role().id);
				check(!StationTalk.topics(each.role()).isEmpty(), each.role().id + " has something to say");
				BlockPos under = each.blockPosition().below();
				check(!ground.getBlockState(under).isAir() || !ground.getBlockState(under.below()).isAir(), each.role().id + " stands on something");
			}
			for (int side : new int[] {-1, 1}) {
				check(ground.isEmptyBlock(DuelVillage.ORIGIN.offset(side * 3, 4, 20)), "no old lantern frame in front of the shops");
				BlockPos awning = DuelVillage.ORIGIN.offset(side * 6, 4, 37);
				check(ground.getBlockState(awning).isSolidRender(), "the market roof sits directly on the posts and holds its lantern");
				for (int z = 19; z <= 23; z++) {
					BlockPos sill = DuelVillage.ORIGIN.offset(side * 6, 1, z);
					check(!ground.getBlockState(sill).isAir(), "the shop has a counter");
					check(ground.isEmptyBlock(sill.above()) && ground.isEmptyBlock(sill.above(2)), "no posts across the serving window");
				}
				for (int x = 3; x <= 7; x++) {
					BlockPos eye = DuelVillage.ORIGIN.offset(side * x, 2, 21);
					check(ground.isEmptyBlock(eye), "clear sight from the street to the shopkeeper");
					check(x == 6 || ground.isEmptyBlock(eye.below()), "clear approach and standing room");
				}
			}
			// a standing lantern needs a base, a hanging one a chain or a beam
			for (BlockPos at : BlockPos.betweenClosed(DuelVillage.ORIGIN.offset(-36, 1, -35), DuelVillage.ORIGIN.offset(36, 24, 46))) {
				BlockState state = ground.getBlockState(at);
				if (state.is(Blocks.LANTERN)) {
					BlockPos anchor = state.getValue(LanternBlock.HANGING) ? at.above() : at.below();
					check(!ground.isEmptyBlock(anchor), "unsupported lantern at " + at.subtract(DuelVillage.ORIGIN));
				}
			}
			check(people.size() == 44 && roles.size() == 20, "the twenty with names and the crowd are at their places, not " + people.size());
			// a second settling puts nobody in again
			VillagePeople.settle(ground);
			check(ground.getEntitiesOfClass(StationHand.class, new AABB(middle, middle).inflate(140.0), each -> each.entityTags().contains(VillagePeople.TAG)).size() == 44,
				"a village is peopled once");
			return null;
		});

		context.runOnClient(mc -> {
			if (!mc.gui.hud.isHidden()) {
				mc.gui.hud.toggle();
			}
		});
		for (View view : VIEWS) {
			onServer(context, server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.setNoGravity(true);
				player.teleportTo((ServerLevel) player.level(), DuelVillage.ORIGIN.getX() + view.x, DuelVillage.ORIGIN.getY() + view.y, DuelVillage.ORIGIN.getZ() + view.z,
					Set.of(), view.yaw, view.pitch, true);
				return null;
			});
			context.waitTicks(view.name.startsWith("02") ? 120 : 14);
			shot(context, view.name);
			check(onServer(context, server -> DuelService.state(server.getPlayerList().getPlayers().getFirst()).phase() == DuelService.SELECT
				&& DuelVillage.holds(server.getPlayerList().getPlayers().getFirst().position())), "the hunter is let stand at " + view.name);
		}
		context.runOnClient(mc -> {
			if (mc.gui.hud.isHidden()) {
				mc.gui.hud.toggle();
			}
		});

		// the hills are not the hunter's
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.setNoGravity(false);
			player.teleportTo((ServerLevel) player.level(), DuelVillage.ORIGIN.getX() + 70.5, DuelVillage.ORIGIN.getY() + 3.0, DuelVillage.ORIGIN.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			return null;
		});
		context.waitTicks(5);
		check(onServer(context, server -> server.getPlayerList().getPlayers().getFirst().distanceToSqr(Vec3.atBottomCenterOf(DuelGround.QUAY)) < 4.0),
			"a hunter who goes up into the hills is back on the road in");

		// the people call out as the hunter passes, and the line comes down again
		int crier = onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			ServerLevel ground = (ServerLevel) player.level();
			StationBarks.forgetAll();
			Vec3 middle = Vec3.atCenterOf(DuelVillage.ORIGIN);
			StationHand trainee = ground.getEntitiesOfClass(StationHand.class, new AABB(middle, middle).inflate(140.0), each -> each.role() == StaffRole.GODFIRE_TRAINEE).getFirst();
			player.teleportTo(ground, trainee.getX() + 2.0, trainee.getY(), trainee.getZ(), Set.of(), 90.0F, 0.0F, true);
			return trainee.getId();
		});
		context.waitFor(mc -> said(mc, crier) != null, 60);
		String called = context.computeOnClient(mc -> said(mc, crier));
		check(context.computeOnClient(mc -> Language.getInstance().has(called)), "the line called out in the village is written: " + called);
		context.waitTicks(StationBarks.SHOWN + 10);
		check(context.computeOnClient(mc -> said(mc, crier) == null), "and it comes down after a while");

		check("village".equals(context.computeOnClient(mc -> life.shizune.mistinn.client.duel.DuelMusic.wanted())), "walking the village, its own tune is wanted");
		// the one at the board is asked, and turns it to the hunter
		int quest = onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			ServerLevel ground = (ServerLevel) player.level();
			Vec3 middle = Vec3.atCenterOf(DuelVillage.ORIGIN);
			StationHand keeper = ground.getEntitiesOfClass(StationHand.class, new AABB(middle, middle).inflate(140.0), each -> each.role() == StaffRole.GODFIRE_QUEST).getFirst();
			player.teleportTo(ground, keeper.getX(), keeper.getY(), keeper.getZ() + 2.0, Set.of(), 180.0F, 0.0F, true);
			StationTalk.open(player, keeper);
			return keeper.getId();
		});
		context.waitForScreen(StationTalkScreen.class);
		context.waitTicks(30);
		shot(context, "30-asked");
		check(quest >= 0 && context.computeOnClient(mc -> DuelClient.board(mc, StaffRole.GODFIRE_QUEST, "hunt")), "asked for a hunt, the keeper of the board turns it to the hunter");
		context.waitForScreen(DuelSelectScreen.class);
		context.waitTicks(3);
		check("list".equals(context.computeOnClient(mc -> life.shizune.mistinn.client.duel.DuelMusic.wanted())), "with the board's list up, the list's quieter one");
		check(context.computeOnClient(mc -> ((DuelSelectScreen) mc.gui.screen()).duel().stage != null), "the board in the square opens on the beasts");
		context.waitTicks(20);
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(3);
		check(context.computeOnClient(mc -> mc.gui.screen() == null), "the list put down, the hunter is in the village again");
		DuelBoard.list(context);
		context.getInput().pressKey(InputConstants.KEY_RETURN);

		// the drum sends them out, and no sooner
		context.waitFor(mc -> {
			check(!"village".equals(life.shizune.mistinn.client.duel.DuelMusic.wanted()), "the village's tune is not started in the moment before the drum");
			return mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() == DuelService.DEPART;
		}, 100);
		long asked = context.computeOnClient(mc -> mc.level.getGameTime());
		context.waitTicks(24);
		check(context.computeOnClient(mc -> mc.gui.screen() == null), "the list is down while the hunter is seen off");
		check(onServer(context, server -> DuelVillage.holds(server.getPlayerList().getPlayers().getFirst().position())), "and the hunter is still in the village as the drum is struck");
		shot(context, "31-sent-off");
		context.waitFor(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() != DuelService.DEPART, 200);
		long gone = context.computeOnClient(mc -> mc.level.getGameTime());
		check(gone - asked >= DuelService.DEPART_TICKS - 30, "the hunter goes when the drum has done, not before: " + (gone - asked));
		context.waitFor(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() == DuelService.INTRO, 300);
		context.waitTicks(20);
		context.runOnClient(mc -> ClientPlayNetworking.send(new DuelService.PassPayload(DuelService.INTRO)));
		context.waitFor(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() == DuelService.FIGHT, 200);
		context.waitTicks(10);

		// won: back to the square, before the drum
		int[] purse = new int[2];
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			// the village's book for this test, empty, beside the worlds and not in a player's own settings
			java.nio.file.Path book = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize().resolveSibling("parcels-test.json");
			try {
				java.nio.file.Files.deleteIfExists(book);
			} catch (java.io.IOException e) {
				throw new AssertionError(e);
			}
			VillageParcels.keepAt(book);
			VillagePurse.show(player);
			purse[0] = VillagePurse.held(player);
			DuelService.State fight = DuelService.state(player);
			purse[1] = VillagePurse.worth(life.shizune.mistinn.duel.Duel.values()[fight.duel()], fight.level());
			ServerLevel ground = (ServerLevel) player.level();
			if (ground.getEntity(DuelService.state(player).foe()) instanceof Mob foe) {
				foe.kill(ground);
			}
			return null;
		});
		context.waitFor(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() == DuelService.RESULT, 200);
		context.waitFor(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() == DuelService.SELECT, DuelService.RESULT_TICKS + 100);
		context.waitTicks(12);
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(player.distanceToSqr(DuelVillage.SQUARE) < 9.0, "a fight won brings the hunter back to the square");
			check(DuelService.state(player).outcome() == DuelService.WON, "and the village knows how it went");
			return null;
		});
		check(context.computeOnClient(mc -> mc.gui.screen() == null), "back in the square nothing is put up either");
		shot(context, "32-welcomed");
		tallies(context, purse[0], purse[1]);

		net.minecraft.client.server.IntegratedServer previous = context.computeOnClient(Minecraft::getSingleplayerServer);
		context.runOnClient(mc -> {
			if (mc.level != null) {
				mc.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
				mc.disconnectWithSavingScreen();
			}
		});
		context.waitFor(mc -> mc.level == null && (previous == null || !previous.getRunningThread().isAlive()), 2400);
		context.setScreen(TitleScreen::new);
		handedOnComing(context);
		groundOnly(context);
	}

	/**
	 * A world that only carries the head-on ground's data, as every new world of an older NeoForge build did, is the
	 * training ground's and nothing else: no village goes up in it as it opens.
	 */
	private static void groundOnly(final ClientGameTestContext context) {
		context.runOnClient(mc -> {
			try {
				String folder = net.minecraft.util.FileUtil.findAvailableName(mc.getLevelSource().getBaseDir(), "Both grounds", "");
				net.minecraft.world.level.WorldDataConfiguration config = new net.minecraft.world.level.WorldDataConfiguration(
					new net.minecraft.world.level.DataPackConfig(java.util.List.of("vanilla", life.shizune.mistinn.training.TrainingGround.PACK_ID, DuelGround.PACK_ID),
						java.util.List.of()), net.minecraft.world.level.WorldDataConfiguration.DEFAULT.enabledFeatures());
				net.minecraft.world.level.LevelSettings settings = new net.minecraft.world.level.LevelSettings("Both grounds", net.minecraft.world.level.GameType.SURVIVAL,
					new net.minecraft.world.level.LevelSettings.DifficultySettings(net.minecraft.world.Difficulty.NORMAL, false, false), false, config);
				life.shizune.mistinn.story.WorldMode.choose(null);
				mc.createWorldOpenFlows().createFreshLevel(folder, settings, net.minecraft.world.level.levelgen.WorldOptions.defaultWithRandomSeed(),
					net.minecraft.world.level.levelgen.presets.WorldPresets::createNormalWorldDimensions, mc.gui.screen());
			} catch (java.io.IOException error) {
				throw new AssertionError("a world with both grounds' data could not be made", error);
			}
		});
		context.waitFor(mc -> mc.player != null && mc.level != null, 2400);
		onServer(context, server -> {
			check(server.getLevel(DuelGround.KEY) != null, "the world does carry the head-on ground");
			check(life.shizune.mistinn.story.WorldMode.of(server) == life.shizune.mistinn.story.WorldMode.TRAINING, "and is the training ground's");
			check(!DuelService.raised(), "so no village went up as it opened");
			return null;
		});
		net.minecraft.client.server.IntegratedServer opened = context.computeOnClient(Minecraft::getSingleplayerServer);
		context.runOnClient(mc -> {
			if (mc.level != null) {
				mc.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
				mc.disconnectWithSavingScreen();
			}
		});
		context.waitFor(mc -> mc.level == null && (opened == null || !opened.getRunningThread().isAlive()), 2400);
		context.setScreen(TitleScreen::new);
	}

	/**
	 * In an ordinary world, as its owner comes in: what was bought for it is handed over on the way in, and struck from
	 * the list the next time they come, once the world is known to have kept it. It is never handed over twice.
	 */
	private static void handedOnComing(final ClientGameTestContext context) {
		net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave save;
		net.minecraft.world.item.Item pills = life.shizune.mistinn.registry.MistinnItems.PAINKILLERS;
		int had;
		String folder;
		try (net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext world = context.worldBuilder().create()) {
			save = world.getWorldSave();
			had = world.getServer().computeOnServer(server -> life.shizune.mistinn.grid.Carried.count(server.getPlayerList().getPlayers().getFirst(), pills));
			folder = world.getServer().computeOnServer(server -> {
				String name = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString();
				VillageParcels.send(name, VillagePurse.Good.PAINKILLERS, server.getPlayerList().getPlayers().getFirst().getUUID());
				return name;
			});
			check(VillageParcels.waiting(folder) == 1, "a parcel waits for the world it was bought for");
		}
		try (net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext world = save.open()) {
			context.waitTicks(5);
			int now = world.getServer().computeOnServer(server -> life.shizune.mistinn.grid.Carried.count(server.getPlayerList().getPlayers().getFirst(), pills));
			check(now == had + 2, "coming into that world, the owner is handed it: had " + had + ", now " + now);
			check(VillageParcels.listed(folder) == 1, "and it stays on the list until the world is known to have kept it");
			check(VillageParcels.waiting(folder) == 0, "but it is no longer on its way");
			java.util.UUID hunter = world.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getUUID());
			java.nio.file.Path all = save.getSaveDirectory().toAbsolutePath().normalize().getParent();
			int[] back = VillageParcels.recall(hunter, all);
			check(back[0] == 0 && VillageParcels.listed(folder) == 1, "a world that is there keeps what was handed in it");
			// the same parcel, as if its world were gone: looked for among worlds it is not in
			int before = VillageParcels.tallies(hunter);
			java.nio.file.Path elsewhere = all.resolve("parcel-elsewhere");
			try {
				java.nio.file.Files.createDirectories(elsewhere);
			} catch (java.io.IOException e) {
				throw new AssertionError(e);
			}
			int[] gone = VillageParcels.recall(hunter, elsewhere);
			check(VillageParcels.listed(folder) == 0 && VillageParcels.tallies(hunter) == before,
				"handed over and then its world gone, it is struck and nothing is paid back: " + gone[0] + ", " + gone[1]);
		}

		try (net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext world = save.open()) {
			context.waitTicks(5);
			int now = world.getServer().computeOnServer(server -> life.shizune.mistinn.grid.Carried.count(server.getPlayerList().getPlayers().getFirst(), pills));
			check(now == had + 2, "coming in again, it is not handed over twice: now " + now);
			check(VillageParcels.listed(folder) == 0, "and it is off the list");
		}
	}

	/** The win was paid once; the store sells only what can be paid for, to a world that is there; a parcel is handed over once, whole, and never twice. */
	private static void tallies(final ClientGameTestContext context, final int before, final int worth) {
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(worth > 0 && VillagePurse.held(player) == before + worth, "a fight won is paid once: " + before + " + " + worth + ", not " + VillagePurse.held(player));
			java.nio.file.Path here = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize();
			java.nio.file.Path other = here.resolveSibling("parcel-target");
			try {
				java.nio.file.Files.createDirectories(other);
				net.minecraft.nbt.CompoundTag data = new net.minecraft.nbt.CompoundTag();
				data.putString("LevelName", "Ember Hollow");
				net.minecraft.nbt.CompoundTag root = new net.minecraft.nbt.CompoundTag();
				root.put("Data", data);
				net.minecraft.nbt.NbtIo.writeCompressed(root, other.resolve("level.dat"));
				java.nio.file.Path twin = here.resolveSibling("parcel-twin");
				java.nio.file.Files.createDirectories(twin);
				net.minecraft.nbt.NbtIo.writeCompressed(root, twin.resolve("level.dat"));
				java.nio.file.Path blank = here.resolveSibling("parcel-blank");
				java.nio.file.Files.createDirectories(blank);
				java.nio.file.Files.write(blank.resolve("level.dat"), new byte[0]);
				// played in this order: the twin longest ago, the target last
				long now = System.currentTimeMillis();
				java.nio.file.Files.setLastModifiedTime(twin.resolve("level.dat"), java.nio.file.attribute.FileTime.fromMillis(now - 3_000_000L));
				java.nio.file.Files.setLastModifiedTime(blank.resolve("level.dat"), java.nio.file.attribute.FileTime.fromMillis(now - 2_000_000L));
				java.nio.file.Files.setLastModifiedTime(other.resolve("level.dat"), java.nio.file.attribute.FileTime.fromMillis(now - 1_000_000L));
			} catch (java.io.IOException e) {
				throw new AssertionError(e);
			}
			check(VillagePurse.saves(server).contains("parcel-target"), "the world beside this one is somewhere to send to");
			java.util.List<String> saves = VillagePurse.saves(server);
			java.util.List<String> titles = VillagePurse.titles(server, saves);
			check(titles.get(saves.indexOf("parcel-target")).equals("Ember Hollow (parcel-target)")
				&& titles.get(saves.indexOf("parcel-twin")).equals("Ember Hollow (parcel-twin)"),
				"the store calls a world by its name, and two of a name by their folders too: " + titles);
			check(titles.get(saves.indexOf("parcel-blank")).equals("parcel-blank"), "a world whose name cannot be read goes by its folder");
			check(saves.indexOf("parcel-target") < saves.indexOf("parcel-blank") && saves.indexOf("parcel-blank") < saves.indexOf("parcel-twin"),
				"the world last played comes first: " + saves);
			check(VillageParcels.tallies(player.getUUID()) == before + worth, "and it is written outside the world, which will not be come back to");
			check(java.nio.file.Files.isDirectory(here.resolve("dimensions").resolve("mistinn").resolve("duel_ground")) && !VillagePurse.saves(server).contains(here.getFileName().toString()),
				"a head-on world is known for one, and is nowhere to send to");
			VillageParcels.credit(player.getUUID(), 50 - VillageParcels.tallies(player.getUUID()));
			VillagePurse.show(player);
			check(!VillagePurse.buy(player, "surgery_kit", "parcel-target"), "nothing is sold for more than is held");
			check(!VillagePurse.buy(player, "painkillers", "no-such-world"), "nor to a world that is not there");
			check(VillagePurse.buy(player, "painkillers", "parcel-target"), "what can be paid for is sold");
			check(VillagePurse.held(player) == 10 && VillageParcels.waiting("parcel-target") == 1, "paid for, and waiting for its world");
			check(!VillagePurse.buy(player, "painkillers", "parcel-target") && VillageParcels.waiting("parcel-target") == 1, "and not sold again on nothing");
			// the handing over, as the world it was bought for would do it
			String save = here.getFileName().toString();
			net.minecraft.world.item.Item pills = life.shizune.mistinn.registry.MistinnItems.PAINKILLERS;
			int had = life.shizune.mistinn.grid.Carried.count(player, pills);
			VillageParcels.send(save, VillagePurse.Good.PAINKILLERS);
			int handed = VillageParcels.deliver(player, server, false);
			check(handed == 1 && life.shizune.mistinn.grid.Carried.count(player, pills) == had + 2,
				"a parcel is handed to the owner in its world: handed " + handed + ", had " + had);
			check(VillageParcels.deliver(player, server, false) == 0 && VillageParcels.listed(save) == 1 && VillageParcels.waiting(save) == 0
				&& life.shizune.mistinn.grid.Carried.count(player, pills) == had + 2,
				"and not handed over twice, nor struck before the world is known to have kept it");
			check(VillageParcels.deliver(player, server, true) == 0, "nor when the owner next comes in");
			check(VillageParcels.listed(save) == 0 && VillageParcels.waiting("parcel-target") == 1, "it is struck from the list; the other world's still waits");
			roomless(player, server, save);
			lost(player, here);
			return null;
		});
		// the store itself, asked for by its keeper
		context.runOnClient(mc -> check(
			life.shizune.mistinn.client.duel.DuelClient.board(mc, life.shizune.mistinn.station.StaffRole.GODFIRE_MERCHANT, "wares"),
			"the keeper is asked what there is"));
		context.waitFor(mc -> mc.gui.screen() instanceof life.shizune.mistinn.client.duel.VillageShopScreen, 100);
		context.waitTicks(10);
		shot(context, "33-store");
		context.runOnClient(mc -> {
			life.shizune.mistinn.client.duel.VillageShopScreen store = (life.shizune.mistinn.client.duel.VillageShopScreen) mc.gui.screen();
			check(store.target() != null && store.target().equals(VillagePurse.saves(mc.getSingleplayerServer()).getFirst()),
				"the store opens on the world last played: " + store.target());
			for (int i = 0; i < 9; i++) {
				store.keyPressed(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_DOWN, 0, 0));
			}
			check(store.good() == VillagePurse.Good.INJECTOR, "and the last thing it keeps can be reached");
		});
		context.waitTicks(4);
		shot(context, "34-store-end");
		context.runOnClient(mc -> mc.gui.setScreen(null));
	}

	/**
	 * A parcel with no room for all of it: two packs of pills, room for one. Nothing is handed over, and what the hunter
	 * carries is left exactly as it was, their own half-used pack of the same pills included.
	 */
	private static void roomless(final ServerPlayer player, final net.minecraft.server.MinecraftServer server, final String save) {
		net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
		java.util.List<net.minecraft.world.item.ItemStack> kept = new java.util.ArrayList<>();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			kept.add(inventory.getItem(slot).copy());
		}
		life.shizune.mistinn.grid.GridInventory grid = life.shizune.mistinn.grid.GridService.get(player);
		net.minecraft.world.item.ItemStack used = new net.minecraft.world.item.ItemStack(life.shizune.mistinn.registry.MistinnItems.PAINKILLERS);
		used.setDamageValue(1);
		int main = inventory.getNonEquipmentItems().size();
		for (int slot = 0; slot < main; slot++) {
			inventory.setItem(slot, slot == 0 ? used.copy() : slot == main - 1 ? net.minecraft.world.item.ItemStack.EMPTY
				: new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT, 64));
		}
		for (int i = 0; i < 400 && life.shizune.mistinn.grid.GridService.insert(player, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT, 64)); i++) {
			// fill every pocket and pack until nothing more goes in
		}
		for (int i = 0; i < 400 && life.shizune.mistinn.grid.GridService.insert(player, new net.minecraft.world.item.ItemStack(life.shizune.mistinn.registry.MistinnItems.PAINKILLERS)); i++) {
			// and every gap a pack of pills would still fit in
		}
		life.shizune.mistinn.grid.GridInventory full = life.shizune.mistinn.grid.GridService.get(player);
		VillageParcels.send(save, VillagePurse.Good.PAINKILLERS);
		check(VillageParcels.deliver(player, server, false) == 0, "a parcel with room for half of it is not handed over");
		check(inventory.getItem(main - 1).isEmpty(), "and the half that would have gone in is not left behind");
		check(net.minecraft.world.item.ItemStack.matches(inventory.getItem(0), used), "and the hunter's own half-used pack is not taken in its place");
		check(life.shizune.mistinn.grid.GridService.get(player).equals(full), "and the grid is as it was");
		// room again: it is handed over, and struck when the world is next come to
		for (int slot = 1; slot < main; slot++) {
			inventory.setItem(slot, net.minecraft.world.item.ItemStack.EMPTY);
		}
		life.shizune.mistinn.grid.GridService.set(player, grid);
		check(VillageParcels.deliver(player, server, false) == 1, "with room made, the parcel is handed over");
		VillageParcels.deliver(player, server, true);
		check(VillageParcels.listed(save) == 0, "and struck from the list");
		for (int slot = 0; slot < kept.size(); slot++) {
			inventory.setItem(slot, kept.get(slot));
		}
		life.shizune.mistinn.grid.GridService.set(player, grid);
	}

	/**
	 * A world bought for and then deleted or renamed: what was paid for it comes back, once, to the one who paid. One put
	 * down without paying is not paid back. The store, opened after, shows what is still on its way to a world.
	 */
	private static void lost(final ServerPlayer player, final java.nio.file.Path here) {
		java.nio.file.Path all = here.getParent();
		check(VillageParcels.waiting("parcel-target") == 1, "a parcel waits for a world that is there");
		check(VillageParcels.recall(player.getUUID(), all)[0] == 0, "and a world that is there keeps what waits for it");
		try {
			java.nio.file.Path renamed = here.resolveSibling("parcel-renamed");
			// a run before this one may have left it
			java.nio.file.Files.deleteIfExists(renamed.resolve("level.dat"));
			java.nio.file.Files.deleteIfExists(renamed);
			java.nio.file.Files.move(here.resolveSibling("parcel-target"), renamed);
		} catch (java.io.IOException e) {
			throw new AssertionError(e);
		}
		int before = VillageParcels.tallies(player.getUUID());
		int[] back = VillageParcels.recall(player.getUUID(), all);
		check(back[0] == 1 && back[1] == VillagePurse.Good.PAINKILLERS.price, "a parcel for a world gone is taken back: " + back[0] + ", " + back[1]);
		check(VillageParcels.tallies(player.getUUID()) == before + back[1] && VillageParcels.waiting("parcel-target") == 0, "and paid back to the account");
		check(VillageParcels.recall(player.getUUID(), all)[0] == 0 && VillageParcels.tallies(player.getUUID()) == before + back[1], "once");
		VillageParcels.send("parcel-nowhere", VillagePurse.Good.FLARE);
		check(VillageParcels.recall(player.getUUID(), all)[0] == 0, "one nobody paid for is not paid back");
		VillageParcels.send("parcel-blank", VillagePurse.Good.FLARE);
		VillagePurse.show(player);
	}

	/** The key of the line a member has up over their head, as the hunter's game sees it; null when nothing is said. */
	private static String said(final Minecraft mc, final int id) {
		net.minecraft.world.entity.Entity entity = mc.level == null ? null : mc.level.getEntity(id);
		return entity != null && entity.isCustomNameVisible() && entity.getCustomName() != null
			&& entity.getCustomName().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents line
			&& line.getKey().contains(".bark.") ? line.getKey() : null;
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of("village-" + name).withSize(1280, 720));
	}
}
