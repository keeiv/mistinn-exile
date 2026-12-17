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
import life.shizune.mistinn.duel.VillagePeople;
import life.shizune.mistinn.station.StaffRole;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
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
		check(context.computeOnClient(mc -> ((DuelSelectScreen) mc.gui.screen()).duel().stage != null), "the board in the square opens on the beasts");
		context.waitTicks(20);
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(3);
		check(context.computeOnClient(mc -> mc.gui.screen() == null), "the list put down, the hunter is in the village again");
		DuelBoard.list(context);
		context.getInput().pressKey(InputConstants.KEY_RETURN);

		// the drum sends them out, and no sooner
		context.waitFor(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() == DuelService.DEPART, 100);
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
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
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

		net.minecraft.client.server.IntegratedServer previous = context.computeOnClient(Minecraft::getSingleplayerServer);
		context.runOnClient(mc -> {
			if (mc.level != null) {
				mc.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
				mc.disconnectWithSavingScreen();
			}
		});
		context.waitFor(mc -> mc.level == null && (previous == null || !previous.getRunningThread().isAlive()), 2400);
		context.setScreen(TitleScreen::new);
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of("village-" + name).withSize(1280, 720));
	}
}
