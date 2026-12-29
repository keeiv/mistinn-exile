package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.client.comrade.ComradeHud;
import life.shizune.mistinn.client.duel.DuelClient;
import life.shizune.mistinn.client.duel.DuelCutscene;
import life.shizune.mistinn.client.duel.DuelLoadoutStore;
import life.shizune.mistinn.comrade.Comrade;
import life.shizune.mistinn.comrade.ComradeArm;
import life.shizune.mistinn.comrade.ComradePick;
import life.shizune.mistinn.comrade.ComradeWho;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelGround;
import life.shizune.mistinn.duel.DuelLevel;
import life.shizune.mistinn.duel.DuelLoadout;
import life.shizune.mistinn.duel.DuelService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Those who come along, seen in the fight itself: they walk in behind the hunter, have their cards at the side of the picture,
 * fight, and are gone when it is over. Who comes, with what, and for how many ticks they are watched is asked for in the
 * environment ({@code COMRADES=apostle:longsword;clare:bow}, {@code COMRADE_TICKS}).
 */
public final class MistinnComradeSceneTest implements FabricClientGameTest {
	private static final Path SHOTS = Path.of("comrade-shots");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		String asked = System.getenv("COMRADES");
		List<List<Integer>> picks = picks(asked == null || asked.isBlank() ? "apostle:longsword" : asked);
		String ticks = System.getenv("COMRADE_TICKS");
		int lasts = ticks == null || ticks.isBlank() ? 400 : Integer.parseInt(ticks);
		context.runOnClient(DuelClient::createWorld);
		context.waitFor(mc -> mc.player != null && mc.level != null, 2400);
		context.getInput().resizeWindow(1280, 720);
		DuelBoard.list(context);
		context.waitTicks(20);
		context.runOnClient(mc -> {
			ClientPlayNetworking.send(new DuelLoadout.Payload(DuelLoadoutStore.get().told()));
			ClientPlayNetworking.send(new ComradePick.Payload(picks));
		});
		context.waitTicks(5);
		MistinnDuelTest.onServer(context, server -> {
			DuelService.pick(hunter(server), Duel.WHITE_DRAGON, DuelLevel.SPAR);
			return null;
		});
		context.waitFor(mc -> DuelCutscene.current() != null, 600);
		context.waitTicks(20);
		MistinnDuelTest.check(context.computeOnClient(mc -> ComradeHud.all(mc).isEmpty()), "nobody is in the opening but the two it is about");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitFor(mc -> DuelCutscene.current() == null, 60);
		context.waitFor(mc -> phase(mc) == DuelService.FIGHT, 200);
		int come = (int) picks.stream().filter(each -> !each.isEmpty()).count();
		context.waitFor(mc -> ComradeHud.all(mc).size() == come, 40);
		for (int i = 0; i < 4; i++) {
			context.waitTicks(8);
			shot(context, "comrade-in-" + i);
		}
		for (int at = 0; at < lasts; at += 5) {
			int now = at;
			MistinnDuelTest.onServer(context, server -> {
				ServerPlayer player = hunter(server);
				BodyService.restoreAll(player);
				List<Comrade> all = player.level().getEntitiesOfClass(Comrade.class, player.getBoundingBox().inflate(80.0));
				if (all.isEmpty()) {
					return null;
				}
				Comrade one = all.get(now / 100 % all.size());
				if (now % 50 == 0) {
					// seen from a little way off, from the side they have to the open ground
					Vec3 out = one.position().subtract(Duel.WHITE_DRAGON.centre()).multiply(1.0, 0.0, 1.0).normalize();
					Vec3 side = new Vec3(-out.z, 0.0, out.x);
					Vec3 from = one.position().add(out.scale(3.0)).add(side.scale(3.6));
					player.teleportTo(player.level(), from.x, Duel.WHITE_DRAGON.centre().y + 1.0, from.z, Set.of(), player.getYRot(), 4.0F, true);
				}
				return null;
			});
			context.runOnClient(mc -> {
				List<Comrade> all = ComradeHud.all(mc);
				if (!all.isEmpty()) {
					Vec3 way = all.get(now / 100 % all.size()).getEyePosition().subtract(mc.player.getEyePosition());
					mc.player.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
					mc.player.setXRot((float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())) + 4.0F);
				}
			});
			context.waitTicks(4);
			shot(context, String.format(Locale.ROOT, "comrade-%04d", at));
			context.waitTicks(1);
		}
		MistinnDuelTest.onServer(context, server -> {
			ServerPlayer player = hunter(server);
			player.level().getServer().getLevel(DuelGround.KEY).getEntity(DuelService.state(player).foe()).hurtServer(player.level(), player.damageSources().playerAttack(player), 100000.0F);
			return null;
		});
		context.waitFor(mc -> phase(mc) == DuelService.END, 100);
		context.waitTicks(130);
		MistinnDuelTest.check(context.computeOnClient(mc -> ComradeHud.all(mc).isEmpty()), "and they are gone when it is over");
		MistinnDuelTest.closeWorld(context);
	}

	/** Who comes and with what, as the page would tell it. */
	static List<List<Integer>> picks(final String told) {
		List<List<Integer>> all = new ArrayList<>();
		for (ComradeWho who : ComradeWho.values()) {
			List<Integer> arms = new ArrayList<>();
			for (String each : told.split(";")) {
				String[] two = each.split(":");
				if (two[0].equals(who.id)) {
					for (String arm : two[1].split(",")) {
						arms.add(Arrays.stream(ComradeArm.values()).filter(one -> one.id.equals(arm)).findFirst().orElseThrow().ordinal());
					}
				}
			}
			all.add(arms);
		}
		return all;
	}

	private static int phase(final Minecraft mc) {
		return mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase();
	}

	private static ServerPlayer hunter(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(SHOTS));
	}
}
