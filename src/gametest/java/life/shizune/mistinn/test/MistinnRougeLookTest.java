package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.function.Consumer;
import life.shizune.mistinn.client.music.RougeMusic;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.rouge.RougeHand;
import life.shizune.mistinn.rouge.RougeMove;
import life.shizune.mistinn.rouge.RougePart;
import life.shizune.mistinn.rouge.Rougeveil;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.Music;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/** The rougeveil as it is seen: how many of its tails are open, whether its flower is lit, all of it open, its flowers, its petals, its hollow others, and broken. */
public final class MistinnRougeLookTest implements FabricClientGameTest {
	private Rougeveil rouge;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		boolean hidden = context.computeOnClient(mc -> mc.gui.hud.isHidden());
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String command : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamemode spectator @a", "difficulty normal",
				"weather clear", "time set 1800", "tp @a 8 200.2 26 facing 0 206 4"}) {
				world.getServer().runCommand(command);
			}
			context.waitTicks(50);
			world.getServer().runCommand("fill -64 199 -64 64 199 64 mistinn:salt_crust");
			world.getServer().runOnServer(server -> {
				this.rouge = HuntEntities.ROUGEVEIL.create(server.overworld(), EntitySpawnReason.COMMAND);
				this.rouge.snapTo(0.5, 200.0, 0.5, 0.0F, 0.0F);
				server.overworld().addFreshEntity(this.rouge);
				RougeHand.bides(this.rouge, true);
			});
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			context.waitTicks(60);
			plays(context, RougeMusic.NEAR, "while it only looks");
			this.view(context, world, "10 200.6 30 facing 0 206.5 4", "rouge-stands");
			this.view(context, world, "32 206 -4 facing 0 205 -5", "rouge-side");
			this.view(context, world, "7 209 21 facing 0.5 209.5 11", "rouge-face");
			this.does(world, one -> RougeHand.opens(one, 3));
			context.waitTicks(30);
			this.view(context, world, "26 207 -26 facing 0 205 -12", "rouge-five-tails");
			this.does(world, one -> RougeHand.opens(one, 4));
			context.waitTicks(30);
			this.view(context, world, "26 207 -26 facing 0 205 -12", "rouge-nine-tails");
			this.told(context, world);
			this.hides(context, world);
			this.opens(context, world);
			this.goes(context, world);
			this.suffers(context, world);
		} finally {
			context.runOnClient(mc -> {
				if (mc.gui.hud.isHidden() != hidden) {
					mc.gui.hud.toggle();
				}
			});
		}
	}

	/** One and the same look of a thing by evening: with its flower dark, and lit; and the moment in between. */
	private void told(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("time set 13200");
		this.moment(context, world, RougeMove.POUNCE, 15, "5 207 26 facing 0 209 9", "rouge-may-be");
		check(context, one -> one.doubts() && !one.means(), "its flower does not go dark");
		this.moment(context, world, RougeMove.SWEEP_LEFT, 12, "5 207 26 facing 0 209 9", "rouge-is-meant");
		check(context, one -> one.means() && !one.doubts(), "its flower is not lit");
		this.moment(context, world, RougeMove.SWEEP_LEFT, 29, "17 206 27 facing 0 204 -2", "rouge-sweeps");
		this.moment(context, world, RougeMove.SHAM, 15, "12 202 30 facing 0 207 3", "rouge-sham");
		this.moment(context, world, RougeMove.BALK, 4, "5 207 26 facing 0 209 9", "rouge-balks");
		world.getServer().runCommand("time set 1800");
		this.moment(context, world, RougeMove.LUNGE, 26, "24 203 20 facing 0 202 8", "rouge-lunges");
		this.moment(context, world, RougeMove.POUNCE, 27, "26 205 18 facing 0 205 8", "rouge-pounces");
		this.moment(context, world, RougeMove.LASH, 25, "26 207 -8 facing 0 208 -6", "rouge-lash");
		this.moment(context, world, RougeMove.COIL_LEFT, 40, "24 214 30 facing 0 202 12", "rouge-coils");
		this.moment(context, world, RougeMove.SEEN, 30, "14 202 22 facing 0 203 2", "rouge-seen");
	}

	/** Three of it, and only one of them there: the others have no shadow, and petals come off them. */
	private void hides(final ClientGameTestContext context, final TestSingleplayerContext world) {
		this.does(world, one -> RougeHand.stand(one, one.level().players().getFirst(), 120, new Vec3(-16.0, 200.0, 4.0), new Vec3(16.0, 200.0, 4.0)));
		context.waitTicks(40);
		this.view(context, world, "0 207 42 facing 0 204 0", "rouge-three-of-it", 20);
		this.view(context, world, "9 203 22 facing 15 203 4", "rouge-which-is-it", 2);
		context.waitTicks(90);
		check(context, one -> RougeHand.others(one).isEmpty(), "the others of it stand there for ever");
	}

	/** All of it at once, by day and by night, and what there is left of it then. */
	private void opens(final ClientGameTestContext context, final TestSingleplayerContext world) {
		this.moment(context, world, RougeMove.OPEN, 50, "13 203 32 facing 0 207 2", "rouge-open");
		plays(context, RougeMusic.BLOOM, "while all of it stands open");
		world.getServer().runCommand("time set 18000");
		this.moment(context, world, RougeMove.NONE, 20, "13 203 32 facing 0 207 2", "rouge-open-by-night");
		this.does(world, one -> RougeHand.others(one, new Vec3(-16.0, 200.0, 10.0), new Vec3(6.0, 200.0, 20.0)));
		context.waitTicks(16);
		this.view(context, world, "14 210 34 facing -5 204 2", "rouge-and-another", 2);
		context.waitTicks(40);
		this.does(world, one -> {
			one.perform(RougeMove.NINE);
			RougeHand.flowers(one, new Vec3(6.0, 200.0, 14.0), new Vec3(-5.0, 200.0, 18.0), new Vec3(0.0, 200.0, 11.0));
		});
		context.waitTicks(10);
		this.view(context, world, "14 210 34 facing 0 202 10", "rouge-sets-nine", 2);
		context.waitTicks(3);
		shot(context, "rouge-nine-comes");
		world.getServer().runCommand("time set 1800");
		this.moment(context, world, RougeMove.SPENT, 50, "14 203 24 facing 0 202.5 2", "rouge-spent");
	}

	/** Going as petals, and there again. */
	private void goes(final ClientGameTestContext context, final TestSingleplayerContext world) {
		this.does(world, one -> RougeHand.veils(one, new Vec3(-12.0, 200.0, 12.0)));
		context.waitTicks(18);
		this.view(context, world, "18 212 30 facing -4 201 6", "rouge-petals", 2);
		check(context, Rougeveil::veiled, "it is still there to be seen");
		context.waitTicks(30);
		this.view(context, world, "18 212 30 facing -8 203 10", "rouge-there-again", 2);
		this.does(world, one -> {
			one.perform(RougeMove.NONE);
			one.settle(new Vec3(0.5, 200.0, 0.5), 0.0F);
		});
		context.waitTicks(30);
		this.moment(context, world, RougeMove.SLEEPS, 60, "20 207 16 facing 0 202 -4", "rouge-sleeps");
		this.moment(context, world, RougeMove.PREENS, 60, "20 205 18 facing 0 205 2", "rouge-preens");
	}

	private void suffers(final ClientGameTestContext context, final TestSingleplayerContext world) {
		this.does(world, one -> {
			one.perform(RougeMove.NONE);
			for (RougePart part : new RougePart[] {RougePart.CREST_LEFT, RougePart.TAIL, RougePart.MANTLE}) {
				one.breaks(part);
			}
		});
		context.waitTicks(90);
		this.does(world, one -> one.settle(new Vec3(0.5, 200.0, 0.5), 0.0F));
		this.view(context, world, "20 206 22 facing 0 205 -2", "rouge-broken");
		this.does(world, one -> one.hurtServer((ServerLevel) one.level(), one.damageSources().genericKill(), 100000.0F));
		context.waitTicks(12);
		plays(context, RougeMusic.REQUIEM, "over it");
		context.waitTicks(240);
		this.view(context, world, "18 207 18 facing 0 202 0", "rouge-lies");
	}

	private void does(final TestSingleplayerContext world, final Consumer<Rougeveil> what) {
		world.getServer().runOnServer(server -> what.accept(this.rouge));
	}

	/** So many ticks into a move, from here. */
	private void moment(final ClientGameTestContext context, final TestSingleplayerContext world, final RougeMove move, final int ticks, final String at, final String name) {
		world.getServer().runCommand("tp @a " + at);
		this.does(world, one -> {
			one.settle(new Vec3(0.5, 200.0, 0.5), 0.0F);
			one.aimAt(new Vec3(0.5, 201.0, 14.0));
			one.perform(move);
		});
		context.waitTicks(ticks);
		shot(context, name);
		if (!name.startsWith("rouge-may") && !name.startsWith("rouge-is") && move != RougeMove.OPEN) {
			this.does(world, one -> one.perform(RougeMove.NONE));
			context.waitTicks(12);
		}
	}

	private void view(final ClientGameTestContext context, final TestSingleplayerContext world, final String at, final String name) {
		this.view(context, world, at, name, 8);
	}

	private void view(final ClientGameTestContext context, final TestSingleplayerContext world, final String at, final String name, final int waits) {
		world.getServer().runCommand("tp @a " + at);
		context.waitTicks(waits);
		shot(context, name);
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("rouge-shots")));
	}

	private static void plays(final ClientGameTestContext context, final Music what, final String when) {
		Music now = context.computeOnClient(mc -> RougeMusic.current());
		if (now != what) {
			throw new AssertionError("the wrong piece is played " + when);
		}
	}

	/** Whether the one that is seen is so. */
	private static void check(final ClientGameTestContext context, final java.util.function.Predicate<Rougeveil> what, final String wrong) {
		boolean so = context.computeOnClient(mc -> mc.level.getEntitiesOfClass(Rougeveil.class, mc.player.getBoundingBox().inflate(90.0)).stream().anyMatch(what));
		if (!so) {
			throw new AssertionError(wrong);
		}
	}
}
