package life.shizune.mistinn.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.function.Consumer;
import life.shizune.mistinn.client.hunt.DawnLetterScreen;
import life.shizune.mistinn.client.hunt.HuntersLedgerScreen;
import life.shizune.mistinn.client.hunt.LetterScreen;
import life.shizune.mistinn.client.music.DawnMusic;
import life.shizune.mistinn.dawn.DawnHand;
import life.shizune.mistinn.dawn.DawnMove;
import life.shizune.mistinn.dawn.DawnPart;
import life.shizune.mistinn.dawn.Dawnmane;
import life.shizune.mistinn.registry.HuntEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.Music;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/** The dawnmane as it is seen: dark and alight, by day and by night, whole and broken, with its prints and whatever gets up out of them; and what is played of it. */
public final class MistinnDawnLookTest implements FabricClientGameTest {
	private Dawnmane dawn;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		boolean hidden = context.computeOnClient(mc -> mc.gui.hud.isHidden());
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String command : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamemode spectator @a", "difficulty normal",
				"weather clear", "time set 1800", "tp @a 8 200.2 21 facing 0 205.5 2"}) {
				world.getServer().runCommand(command);
			}
			context.waitTicks(50);
			world.getServer().runCommand("fill -64 199 -64 64 199 64 mistinn:salt_crust");
			world.getServer().runOnServer(server -> {
				this.dawn = HuntEntities.DAWNMANE.create(server.overworld(), EntitySpawnReason.COMMAND);
				this.dawn.snapTo(0.5, 200.0, 0.5, 0.0F, 0.0F);
				server.overworld().addFreshEntity(this.dawn);
				DawnHand.bides(this.dawn, true);
			});
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			context.waitTicks(40);
			plays(context, DawnMusic.NEAR, "while it only goes round");
			this.view(context, world, "8 200.6 24 facing 0 205.5 0", "dawn-stands");
			this.view(context, world, "26 206 2 facing 0 205 -2", "dawn-side");
			this.view(context, world, "-15 212 -22 facing 0 204.5 -2", "dawn-back");
			world.getServer().runCommand("time set 18000");
			this.lit(context, world, 1.0F, "dawn-one");
			this.lit(context, world, 3.0F, "dawn-three");
			this.lit(context, world, 6.0F, "dawn-six");
			this.does(world, one -> one.perform(DawnMove.IGNITE));
			context.waitTicks(45);
			this.view(context, world, "14 203 22 facing 0 206 0", "dawn-alight");
			world.getServer().runCommand("time set 1800");
			this.view(context, world, "9 201 24 facing 0 206.5 0", "dawn-alight-by-day");
			this.does(world, one -> {
				for (int i = 0; i < 5; i++) {
					double turn = Math.toRadians(60.0 * i - 120.0);
					DawnHand.lays(one, new Vec3(0.5 + Math.sin(turn) * 13.0, 200.0, 0.5 + Math.cos(turn) * 13.0), (float) (60.0 * i));
				}
			});
			context.waitTicks(20);
			this.view(context, world, "10 214 26 facing 0 200 4", "dawn-prints");
			this.does(world, one -> DawnHand.sendsBack(one, 3));
			context.waitTicks(14);
			this.view(context, world, "10 206 26 facing 0 203 4", "dawn-kindles", 0);
			context.waitTicks(40);
			this.does(world, one -> {
				one.perform(DawnMove.NONE);
				one.settle(new Vec3(0.5, 200.0, 0.5), 0.0F);
				for (DawnPart part : new DawnPart[] {DawnPart.HORN_LEFT, DawnPart.TAIL, DawnPart.LEFT_ARM}) {
					one.breaks(part);
				}
			});
			context.waitTicks(90);
			this.does(world, one -> one.settle(new Vec3(0.5, 200.0, 0.5), 0.0F));
			this.view(context, world, "12 204 24 facing 0 205.5 0", "dawn-broken");
			this.does(world, one -> one.hurtServer((ServerLevel) one.level(), one.damageSources().genericKill(), 100000.0F));
			context.waitTicks(12);
			plays(context, DawnMusic.REQUIEM, "over it");
			context.waitTicks(290);
			this.view(context, world, "16 207 14 facing 0 202 0", "dawn-lies");
			this.letter(context);
		} finally {
			context.runOnClient(mc -> {
				if (mc.gui.hud.isHidden() != hidden) {
					mc.gui.hud.toggle();
				}
			});
		}
	}

	/** The letter about it, page by page; and room for what is written on each in every language there is. */
	private void letter(final ClientGameTestContext context) {
		context.runOnClient(mc -> {
			for (String lang : new String[] {"zh_tw", "zh_hk", "zh_cn", "ja_jp", "en_gb", "en_us"}) {
				JsonObject words = words(lang);
				for (int page = 0; page < 2; page++) {
					String[] passages = new String[3];
					for (int i = 0; i < 3; i++) {
						passages[i] = words.get("gui.mistinn.dawnmane.line" + (page * 3 + i + 1)).getAsString();
					}
					if (!LetterScreen.fits(mc.font, passages)) {
						throw new AssertionError("page " + (page + 1) + " of the letter runs over in " + lang);
					}
				}
				if (mc.font.width(words.get("block.mistinn.hunters_ledger").getAsString()) > HuntersLedgerScreen.SEALED_ROOM) {
					throw new AssertionError("the letters lie over the ledger's title in " + lang);
				}
			}
		});
		String language = context.computeOnClient(mc -> mc.getLanguageManager().getSelected());
		for (String lang : new String[] {"en_gb", "ja_jp", "zh_tw"}) {
			speaks(context, lang);
			context.runOnClient(mc -> mc.gui.setScreen(new HuntersLedgerScreen(BlockPos.ZERO, 1, 0, true)));
			context.waitTicks(6);
			shot(context, "dawn-ledger-" + lang);
		}
		context.runOnClient(mc -> mc.gui.setScreen(new DawnLetterScreen(new HuntersLedgerScreen(BlockPos.ZERO, 1, 0, true), BlockPos.ZERO)));
		context.waitTicks(6);
		shot(context, "dawn-letter");
		context.runOnClient(mc -> ((DawnLetterScreen) mc.gui.screen()).turn());
		context.waitTicks(6);
		shot(context, "dawn-letter-second");
		context.runOnClient(mc -> mc.gui.setScreen(null));
		speaks(context, language);
	}

	private static void speaks(final ClientGameTestContext context, final String lang) {
		context.runOnClient(mc -> {
			mc.getLanguageManager().setSelected(lang);
			mc.reloadResourcePacks();
		});
		context.waitTicks(20);
		context.waitFor(mc -> mc.gui.overlay() == null, 1200);
	}

	private static JsonObject words(final String lang) {
		try (var in = MistinnDawnLookTest.class.getResourceAsStream("/assets/mistinn/lang/" + lang + ".json")) {
			return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private void does(final TestSingleplayerContext world, final Consumer<Dawnmane> what) {
		world.getServer().runOnServer(server -> what.accept(this.dawn));
	}

	/** With so much light in it, from its side. */
	private void lit(final ClientGameTestContext context, final TestSingleplayerContext world, final float much, final String name) {
		this.does(world, one -> DawnHand.light(one, much));
		context.waitTicks(6);
		this.view(context, world, "24 205 12 facing 0 205 -2", name);
	}

	private void view(final ClientGameTestContext context, final TestSingleplayerContext world, final String at, final String name) {
		this.view(context, world, at, name, 10);
	}

	private void view(final ClientGameTestContext context, final TestSingleplayerContext world, final String at, final String name, final int waits) {
		world.getServer().runCommand("tp @a " + at);
		context.waitTicks(Math.max(2, waits));
		shot(context, name);
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("dawn-shots")));
	}

	private static void plays(final ClientGameTestContext context, final Music what, final String when) {
		Music now = context.computeOnClient(mc -> DawnMusic.current());
		if (now != what) {
			throw new AssertionError("the wrong piece is played " + when);
		}
	}
}
