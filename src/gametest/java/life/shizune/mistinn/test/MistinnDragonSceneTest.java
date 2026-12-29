package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.client.dragon.DragonClient;
import life.shizune.mistinn.client.duel.DuelClient;
import life.shizune.mistinn.client.duel.DuelCutscene;
import life.shizune.mistinn.client.duel.DuelLoadoutStore;
import life.shizune.mistinn.client.station.StationTalkScreen;
import life.shizune.mistinn.comrade.ComradePick;
import life.shizune.mistinn.dragon.DragonFalls;
import life.shizune.mistinn.dragon.DragonHunt;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelGround;
import life.shizune.mistinn.duel.DuelLevel;
import life.shizune.mistinn.duel.DuelLoadout;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.duel.DuelVillage;
import life.shizune.mistinn.station.StaffRole;
import life.shizune.mistinn.station.StationHand;
import life.shizune.mistinn.station.StationTalk;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The fight with the white dragon from its opening to both its ends: two minutes of it seen through, the hunter down five
 * times and the fight lost with the fifth, asked for again with the short opening, and won. Pictures all the way, of
 * whichever parts are named in the environment ({@code DRAGON_SCENE}: long, short, lost, won; all of them if it is not set).
 * With somebody asked along ({@code COMRADES}) it is seen what they have to say to either end, and afterwards in the village.
 */
public final class MistinnDragonSceneTest implements FabricClientGameTest {
	private static final Path SHOTS = Path.of("dragon-shots");
	private static final int WAITS = 400;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		String asked = System.getenv("DRAGON_SCENE");
		Set<String> parts = Set.of((asked == null || asked.isBlank() ? "long,short,lost,won" : asked).split(","));
		context.runOnClient(DuelClient::createWorld);
		context.waitFor(mc -> mc.player != null && mc.level != null, 2400);
		context.getInput().resizeWindow(1280, 720);
		DuelBoard.list(context);
		context.waitTicks(20);
		// asked of the world outright: it is on nobody's list yet
		String with = System.getenv("COMRADES");
		boolean others = with != null && !with.isBlank();
		context.runOnClient(mc -> {
			ClientPlayNetworking.send(new DuelLoadout.Payload(DuelLoadoutStore.get().told()));
			if (others) {
				ClientPlayNetworking.send(new ComradePick.Payload(MistinnComradeSceneTest.picks(with)));
			}
		});
		context.waitTicks(5);
		MistinnDuelTest.onServer(context, server -> {
			DuelService.pick(hunter(server), Duel.WHITE_DRAGON, DuelLevel.SPAR);
			return null;
		});
		context.waitFor(mc -> DuelCutscene.current() != null, 600);
		if (parts.contains("long")) {
			this.seen(context, "long", 2400, 24);
		} else {
			this.skips(context);
		}
		context.waitFor(mc -> phase(mc) == DuelService.FIGHT, 200);
		context.waitTicks(3);
		this.stands(context, "after the opening");
		shot(context, "scene-fight-0");
		context.waitTicks(50);
		shot(context, "scene-fight-1");

		// down five times, and up again four
		for (int fall = 1; fall <= DragonFalls.MAY + 1; fall++) {
			int now = fall;
			MistinnDuelTest.onServer(context, server -> {
				ServerPlayer player = hunter(server);
				Body body = BodyService.get(player);
				for (BodyPart part : BodyPart.values()) {
					body = body.with(part, 0.0F);
				}
				BodyService.set(player, body);
				MistinnDuelTest.check(player.isAlive() && DragonFalls.of(player).falls() == now, "down for the " + now + ". time: " + DragonFalls.of(player));
				return null;
			});
			if (fall <= DragonFalls.MAY) {
				MistinnDuelTest.check(context.computeOnClient(mc -> phase(mc)) == DuelService.FIGHT, "the fight goes on after fall " + fall);
				context.waitTicks(30);
				if (fall == 1 || fall == DragonFalls.MAY) {
					shot(context, "scene-down-" + fall);
				}
				context.waitFor(mc -> !DragonFalls.of(mc.player).down(), WAITS);
				context.waitTicks(2);
				if (fall == 1) {
					shot(context, "scene-up-0");
					context.waitTicks(8);
					shot(context, "scene-up-1");
				}
			}
		}
		context.waitFor(mc -> phase(mc) == DuelService.END, 40);
		MistinnDuelTest.check(context.computeOnClient(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).outcome()) == DuelService.LOST, "the fifth fall loses it");
		if (parts.contains("lost")) {
			context.waitFor(mc -> DuelCutscene.current() != null, 60);
			this.seen(context, "lost", DragonHunt.LOST - DragonHunt.DIMS, 10);
		} else {
			context.waitFor(mc -> DuelCutscene.current() != null, 60);
			this.skips(context);
		}
		context.waitFor(mc -> phase(mc) == DuelService.RESULT, 100);
		context.waitTicks(30);
		shot(context, "scene-lost-result");
		if (others) {
			context.waitTicks(25);
			shot(context, "scene-lost-result-1");
		}

		// asked for again at once
		context.getInput().holdKeyFor(InputConstants.KEY_RETURN, 3);
		context.waitFor(mc -> DuelCutscene.current() != null, 200);
		if (parts.contains("short")) {
			this.seen(context, "short", DragonHunt.BRIEF, 8);
		} else {
			this.skips(context);
		}
		context.waitFor(mc -> phase(mc) == DuelService.FIGHT, 200);
		context.waitTicks(3);
		this.stands(context, "after the short one");
		context.waitTicks(50);
		MistinnDuelTest.onServer(context, server -> {
			ServerPlayer player = hunter(server);
			WhiteDragon dragon = dragon(server);
			// far enough off, and a little to one side, to see the whole of it go down
			Vec3 middle = Duel.WHITE_DRAGON.centre();
			Vec3 inward = middle.subtract(dragon.position()).multiply(1.0, 0.0, 1.0);
			Vec3 way = inward.lengthSqr() < 1.0 ? new Vec3(0.0, 0.0, 1.0) : inward.normalize();
			Vec3 from = dragon.position().add(way.scale(21.0)).add(new Vec3(way.z, 0.0, -way.x).scale(9.0));
			Vec3 toward = dragon.position().subtract(from);
			player.teleportTo(player.level(), from.x, dragon.getY(), from.z, Set.of(), (float) Math.toDegrees(Math.atan2(-toward.x, toward.z)), -4.0F, true);
			dragon.hurtServer(player.level(), dragon.damageSources().playerAttack(player), 100000.0F);
			return null;
		});
		context.waitFor(mc -> phase(mc) == DuelService.END, 100);
		long start = context.computeOnClient(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).start());
		Vec3 fell = context.computeOnClient(mc -> DragonClient.dragon().position());
		if (parts.contains("won")) {
			int next = 0;
			while (context.computeOnClient(mc -> phase(mc)) == DuelService.END) {
				int at = (int) (context.computeOnClient(mc -> mc.level.getGameTime()) - start);
				if (at >= next) {
					context.runOnClient(mc -> {
						// kept in sight, as anybody would
						Vec3 way = DragonClient.dragon() == null ? null : DragonClient.dragon().position().subtract(mc.player.position());
						if (way != null) {
							mc.player.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
						}
					});
					context.waitTick();
					shot(context, String.format("scene-won-%04d", next));
					next += 20;
				} else {
					context.waitTick();
				}
			}
		}
		context.waitFor(mc -> phase(mc) == DuelService.RESULT, 700);
		double slid = context.computeOnClient(mc -> DragonClient.dragon().position().subtract(fell).horizontalDistance());
		MistinnDuelTest.check(slid < 3.0, "it lies where it fell: " + slid);
		context.waitTicks(30);
		shot(context, "scene-won-result");
		context.waitFor(mc -> phase(mc) == DuelService.SELECT, 400);
		if (others) {
			this.home(context);
		}
		MistinnDuelTest.onServer(context, server -> {
			ServerPlayer player = hunter(server);
			MistinnDuelTest.check(!DragonFalls.keeps(player) && player.isAlive(), "nothing of the fight is left on the hunter");
			MistinnDuelTest.check(DragonHunt.now() == null, "and none of it goes on");
			return null;
		});
		MistinnDuelTest.closeWorld(context);
	}

	/** Back in the village: what was still being said goes on, and those who were there have something of their own to say to it. */
	private void home(final ClientGameTestContext context) {
		for (int i = 0; i < 6; i++) {
			context.waitTicks(40);
			shot(context, "scene-home-" + i);
		}
		for (StaffRole role : List.of(StaffRole.GODFIRE_QUEST, StaffRole.GODFIRE_HALL)) {
			MistinnDuelTest.onServer(context, server -> {
				ServerPlayer player = hunter(server);
				Vec3 middle = Vec3.atCenterOf(DuelVillage.ORIGIN);
				StationHand keeper = player.level().getEntitiesOfClass(StationHand.class, new AABB(middle, middle).inflate(140.0), each -> each.role() == role).getFirst();
				player.teleportTo(player.level(), keeper.getX(), keeper.getY(), keeper.getZ() + 2.0, Set.of(), 180.0F, 0.0F, true);
				StationTalk.open(player, keeper);
				return null;
			});
			context.waitForScreen(StationTalkScreen.class);
			MistinnDuelTest.check(context.computeOnClient(mc -> ((StationTalkScreen) mc.gui.screen()).topic()).startsWith("dragon_won_"), role + " has something of their own to say");
			context.waitTicks(80);
			shot(context, "scene-home-" + role.id);
			context.runOnClient(mc -> mc.gui.setScreen(null));
			context.waitTicks(5);
		}
	}

	/** Seen through to its end, with a picture every so many ticks. */
	private void seen(final ClientGameTestContext context, final String name, final int length, final int every) {
		Set<Integer> looks = new TreeSet<>();
		for (int tick = 4; tick < length; tick += every) {
			looks.add(tick);
		}
		if (!name.equals("lost")) {
			// the way back into the hunter's own eyes
			looks.addAll(Set.of(length - 11, length - 8, length - 5, length - 2));
		}
		int last = -1;
		while (context.computeOnClient(mc -> DuelCutscene.current() != null)) {
			int tick = context.computeOnClient(mc -> DuelCutscene.current() == null ? -1 : (int) DuelCutscene.current().time(0.0F));
			last = Math.max(last, tick);
			Integer due = null;
			for (int each : looks) {
				if (each <= tick) {
					due = each;
				}
			}
			if (due == null) {
				context.waitTick();
				continue;
			}
			int upTo = due;
			looks.removeIf(each -> each <= upTo);
			shot(context, String.format("scene-%s-%04d", name, upTo));
		}
		MistinnDuelTest.check(last >= length - 6, name + " was seen through: " + last + " of " + length);
	}

	private void skips(final ClientGameTestContext context) {
		context.waitTicks(20);
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitFor(mc -> DuelCutscene.current() == null, 60);
	}

	/** Whatever came before, the two are on their marks and the hunter is whole. */
	private void stands(final ClientGameTestContext context, final String when) {
		MistinnDuelTest.onServer(context, server -> {
			ServerPlayer player = hunter(server);
			WhiteDragon dragon = dragon(server);
			MistinnDuelTest.check(dragon != null, "it is there, " + when);
			Vec3 off = dragon.position().subtract(Duel.WHITE_DRAGON.foeMark());
			MistinnDuelTest.check(off.horizontalDistance() < 1.5, "it is on its mark, " + when + ": " + off);
			MistinnDuelTest.check(player.position().distanceTo(Duel.WHITE_DRAGON.hunterMark()) < 0.3, "the hunter is on theirs, " + when + ": " + player.position());
			MistinnDuelTest.check(dragon.fires().count() == 7, "seven lamps hang about it, " + when + ": " + dragon.fires().count());
			return null;
		});
		context.runOnClient(mc -> MistinnDuelTest.check(mc.gui.screen() == null && !mc.gui.hud.isHidden() && DragonClient.dragon() != null, "the hunter sees it, " + when));
	}

	private static int phase(final Minecraft mc) {
		return mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase();
	}

	private static ServerPlayer hunter(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static WhiteDragon dragon(final MinecraftServer server) {
		return server.getLevel(DuelGround.KEY).getEntity(DuelService.state(hunter(server)).foe()) instanceof WhiteDragon dragon ? dragon : null;
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(SHOTS));
	}
}
