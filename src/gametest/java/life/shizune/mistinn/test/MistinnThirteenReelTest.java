package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import life.shizune.mistinn.client.ContentLevel;
import life.shizune.mistinn.client.ledger.Haunting;
import life.shizune.mistinn.client.ledger.Ledger;
import life.shizune.mistinn.client.ledger.LedgerClient;
import life.shizune.mistinn.client.path.ThirteenthClient;
import life.shizune.mistinn.client.story.StoryCardScreen;
import life.shizune.mistinn.client.story.StoryClient;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.ledger.LedgerService;
import life.shizune.mistinn.path.PathService;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.path.Thirteenth;
import life.shizune.mistinn.story.StoryScript;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 十三人斬, filmed whole: on the tillers' way, by a hunter whose other worlds sent the salt up and never burned it, the
 * twelfth falls; the twelve are stitched into the thirteenth; Hunter No. 3412 comes out of the fog and puts it down;
 * the dark after; waking, and the end card. Played at the middle content level (no frightening pictures or sounds,
 * the words as written). Each frame is written with where the stitched body and a story card's picture fall on the
 * screen, so they can be covered over, and every sound the game plays is written down beside the frames, so the sound
 * can be rebuilt from the game's own files. Runs only with -Dmistinn.thirteenreel=true (build.gradle:
 * -PthirteenReel); writes to thirteenreel/.
 */
@SuppressWarnings("UnstableApiUsage")
public class MistinnThirteenReelTest implements FabricClientGameTest {
	private static final Path OUT = Path.of("thirteenreel");
	private static final int WIDTH = 1280;
	private static final int HEIGHT = 720;
	/** The most frames filmed, so the video stays well under a quarter of an hour. */
	private static final int MOST = 9000;
	/** Frames a story card's line is left up once it is all typed. */
	private static final int READ = 46;
	/** Frames the way's end screen is left up before each click on it. */
	private static final int END_READ = 120;
	/** The longest the fight is left to run before the hunter is told to finish it. */
	private static final int FIGHT = 2400;

	private final List<String> frames = Collections.synchronizedList(new ArrayList<>());
	private final List<String> sounds = Collections.synchronizedList(new ArrayList<>());
	private volatile int frame;
	private int cardHeld;
	private int lastSwing = -100;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass()) || !Boolean.getBoolean("mistinn.thirteenreel")) {
			return;
		}
		context.getInput().resizeWindow(WIDTH, HEIGHT);
		Path ledgerFile = FabricLoader.getInstance().getGameDir().resolve("mistinn-thirteenreel-ledger.json");
		ContentLevel before = context.computeOnClient(mc -> ContentLevel.current());
		boolean[] reloaded = {false};
		context.runOnClient(mc -> {
			try {
				Files.deleteIfExists(ledgerFile);
			} catch (IOException e) {
				throw new AssertionError(e);
			}
			LedgerClient.use(ledgerFile);
			// in another world they sent the salt up, and never once burned it
			Ledger ledger = LedgerClient.ledger();
			ledger.world("00000000-0000-4000-8000-000000000001", "story");
			ledger.event("00000000-0000-4000-8000-000000000001", "ending.anchor", true);
			// no frightening pictures or sounds; the words as written
			ContentLevel.set(ContentLevel.NORMAL);
			mc.options.languageCode = "zh_tw";
			mc.getLanguageManager().setSelected("zh_tw");
			mc.reloadResourcePacks().thenRun(() -> reloaded[0] = true);
		});
		context.waitFor(mc -> reloaded[0], 2400);
		SoundEventListener listener = this::heard;
		context.runOnClient(mc -> mc.getSoundManager().addListener(listener));

		WorldMode.choose(WorldMode.PATH);
		Hardship.choose(Hardship.RUST_ANCHOR);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String command : List.of("weather clear", "gamerule advance_weather false", "gamerule spawn_mobs false", "time set 12600",
				"gamerule advance_time false")) {
				world.getServer().runCommand(command);
			}
			boolean placed = false;
			for (int i = 0; i < 180 && !placed; i++) {
				context.waitTicks(20);
				placed = world.getServer().computeOnServer(server -> player(server).getAttachedOrElse(PathService.PLACED, false));
			}
			if (!placed) {
				throw new AssertionError("failed: the hunter was never brought to the settlement");
			}
			// eleven down; the one walking now is the last of them
			world.getServer().runOnServer(server -> {
				LedgerService.setTone(player(server), Thirteenth.CRUEL_STORY);
				PathService.Line line = PathService.line(server);
				List<Integer> eleven = new ArrayList<>();
				for (int i = 0; i < PathService.PEOPLE - 1; i++) {
					eleven.add(i);
				}
				server.overworld().setAttached(PathService.LINE,
					new PathService.Line(line.domain(), List.copyOf(eleven), PathService.PEOPLE - 1, PathService.Step.LIGHT.ordinal(), line.tide()));
			});
			context.runOnClient(mc -> {
				mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
				mc.options.fovEffectScale().set(0.0);
			});
			// the way's opening card is put away: the reel begins with the twelfth already walking
			for (int i = 0; i < 400; i++) {
				context.runOnClient(mc -> {
					if (mc.gui.screen() instanceof StoryCardScreen) {
						mc.gui.setScreen(null);
					}
				});
				context.waitTicks(1);
				if (i > 40 && context.computeOnClient(mc -> mc.gui.screen() == null && StoryClient.idle())) {
					break;
				}
			}
			world.getConnection().waitForChunksRender();
			context.waitTicks(40);
			clearFrames();
			this.film(context, world);
		} finally {
			context.runOnClient(mc -> {
				mc.getSoundManager().removeListener(listener);
				ContentLevel.set(before);
			});
			write(OUT.resolve("frames.csv"), "frame,stitched,bx0,by0,bx1,by1,card,cx0,cy0,cx1,cy1,camx,camy,camz,screen", this.frames);
			write(OUT.resolve("sounds.csv"), "frame,event,file,source,volume,pitch,x,y,z,relative,attenuation,range", this.sounds);
		}
	}

	private void film(final ClientGameTestContext context, final TestSingleplayerContext world) {
		// the twelfth, by the hub, a little while
		this.run(context, 80, () -> { });
		// and falls
		world.getServer().runCommand("kill @a");
		this.until(context, mc -> mc.gui.screen() instanceof life.shizune.mistinn.client.death.MissionEndScreen, 200);
		this.until(context, mc -> life.shizune.mistinn.client.death.DeathScene.seconds() > life.shizune.mistinn.client.death.DeathScene.SCREEN + 1.8F, 600);
		this.run(context, 80, () -> { });
		context.runOnClient(mc -> mc.player.respawn());
		// the stitching, its card
		this.until(context, mc -> mc.gui.screen() instanceof StoryCardScreen card && card.cardId().equals(StoryScript.PATH_STITCHED.id()), 400);
		this.until(context, mc -> mc.gui.screen() == null, 2400);
		// waiting, until the hunter comes out of the fog
		this.until(context, mc -> hunter(mc) != null, 400);
		this.run(context, 30, () -> { });
		// the fight: the thing walks at the hunter and swings, untended, until they finish it
		int start = this.frame;
		boolean finished = false;
		while (this.frame - start < FIGHT && this.frame < MOST) {
			if (context.computeOnClient(mc -> mc.gui.screen() instanceof ThirteenthClient.Death)) {
				finished = true;
				break;
			}
			this.fightTick(context);
			this.shoot(context);
		}
		release(context.getInput());
		if (!finished) {
			world.getServer().runOnServer(server -> {
				for (RustApostle hunter : server.overworld().getEntitiesOfClass(RustApostle.class, player(server).getBoundingBox().inflate(64.0))) {
					hunter.finishNow();
				}
			});
			this.until(context, mc -> mc.gui.screen() instanceof ThirteenthClient.Death, 600);
		}
		// the dark, then waking
		this.until(context, mc -> mc.player != null && mc.player.isAlive() && !(mc.gui.screen() instanceof ThirteenthClient.Death), 600);
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		// the end card
		this.until(context, mc -> mc.gui.screen() instanceof StoryCardScreen card && card.cardId().equals(StoryScript.THIRTEEN_END.id()), 1500);
		this.until(context, mc -> mc.gui.screen() == null, 2400);
		this.run(context, 100, () -> { });
		System.out.println("[mistinn thirteenreel] filmed " + this.frame + " frames, " + this.sounds.size() + " sounds");
	}

	/** One tick of the fight: turned toward the hunter, walking up while far, swinging when near. */
	private void fightTick(final ClientGameTestContext context) {
		TestInput input = context.getInput();
		double[] gap = context.computeOnClient(mc -> {
			RustApostle hunter = hunter(mc);
			if (hunter == null || mc.player == null) {
				return new double[] {99.0};
			}
			double dx = hunter.getX() - mc.player.getX();
			double dz = hunter.getZ() - mc.player.getZ();
			float want = (float) Math.toDegrees(Math.atan2(-dx, dz)) - 14.0F;
			float yaw = mc.player.getYRot();
			yaw += net.minecraft.util.Mth.clamp(net.minecraft.util.Mth.wrapDegrees(want - yaw), -12.0F, 12.0F);
			mc.player.setYRot(yaw);
			mc.player.setYHeadRot(yaw);
			mc.player.setXRot(4.0F);
			return new double[] {Math.sqrt(dx * dx + dz * dz)};
		});
		hold(input, InputConstants.KEY_W, gap[0] > 3.0 && gap[0] < 40.0);
		if (gap[0] < 3.6 && this.frame - this.lastSwing > 14) {
			this.lastSwing = this.frame;
			input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		}
	}

	/** Films {@code count} frames, doing {@code each} before each. */
	private void run(final ClientGameTestContext context, final int count, final Runnable each) {
		for (int i = 0; i < count && this.frame < MOST; i++) {
			each.run();
			this.shoot(context);
		}
	}

	/** Films until {@code done} holds (story cards read on their own as they come), or {@code most} frames. */
	private void until(final ClientGameTestContext context, final java.util.function.Predicate<Minecraft> done, final int most) {
		for (int i = 0; i < most && this.frame < MOST; i++) {
			if (context.computeOnClient(done::test)) {
				return;
			}
			this.read(context);
			this.shoot(context);
		}
	}

	/** A story card on screen is read at an easy pace: each line left up a while once it is typed, then the next. */
	private void read(final ClientGameTestContext context) {
		boolean next = context.computeOnClient(mc -> {
			// the way's end screen is clicked on, as a player would: once for the rest of it, once to close
			if (mc.gui.screen() instanceof life.shizune.mistinn.client.path.PathEndScreen) {
				return ++this.cardHeld >= END_READ;
			}
			if (!(mc.gui.screen() instanceof StoryCardScreen card)) {
				this.cardHeld = 0;
				return false;
			}
			StoryScript.Card shown = (StoryScript.Card) field(card, "card");
			int line = (int) field(card, "line");
			int lineTicks = (int) field(card, "lineTicks");
			if (line >= shown.lines()) {
				return false;
			}
			int length = Haunting.text(shown.line(line)).getString().length();
			if (lineTicks / 20.0F * StoryClient.TYPE_SPEED < length) {
				return false;
			}
			return ++this.cardHeld >= READ;
		});
		if (next) {
			this.cardHeld = 0;
			context.runOnClient(mc -> {
				if (mc.gui.screen() instanceof StoryCardScreen card) {
					card.advance();
				} else if (mc.gui.screen() instanceof life.shizune.mistinn.client.path.PathEndScreen end) {
					end.advance();
				}
			});
		}
	}

	/** One frame: where things fall on the screen, then the picture, then a tick on. */
	private void shoot(final ClientGameTestContext context) {
		int n = this.frame;
		this.frames.add(context.computeOnClient(mc -> row(mc, n)));
		context.takeScreenshot(TestScreenshotOptions.of(String.format("f_%05d", n)).withSize(WIDTH, HEIGHT).disableCounterPrefix().withDestinationDir(OUT));
		this.frame = n + 1;
		context.waitTicks(1);
	}

	private static String row(final Minecraft mc, final int n) {
		StringBuilder out = new StringBuilder().append(n);
		// the stitched body, wherever it is on the screen (third person)
		boolean stitched = mc.player != null && mc.player.isAlive() && Thirteenth.stitched(mc.player) && !mc.options.getCameraType().isFirstPerson();
		float[] body = stitched ? box(mc, mc.player.getBoundingBox().inflate(0.25, 0.2, 0.25)) : null;
		out.append(',').append(stitched);
		append(out, body);
		// a story card's picture
		String card = "";
		float[] picture = null;
		if (mc.gui.screen() instanceof StoryCardScreen screen) {
			card = screen.cardId();
			if (Haunting.picture(card) != null) {
				int gw = mc.getWindow().getGuiScaledWidth();
				int gh = mc.getWindow().getGuiScaledHeight();
				int scale = Math.max(1, Math.min((gw - 24) / 320, (gh - 70) / 180));
				int x = (gw - 320 * scale) / 2;
				int y = Math.max(22, (gh - 180 * scale - 48) / 2);
				float px = WIDTH / (float) gw;
				float py = HEIGHT / (float) gh;
				picture = new float[] {x * px, y * py, (x + 320 * scale) * px, (y + 180 * scale + 6) * py};
			}
		}
		out.append(',').append(card);
		append(out, picture);
		Vec3 eye = mc.gameRenderer.mainCamera().position();
		out.append(String.format(",%.2f,%.2f,%.2f,", eye.x, eye.y, eye.z));
		out.append(mc.gui.screen() == null ? "" : mc.gui.screen().getClass().getSimpleName());
		return out.toString();
	}

	/** Where a box falls on the screen, in pixels of the frame, or null if any of it is behind the eye. */
	private static float @org.jspecify.annotations.Nullable [] box(final Minecraft mc, final AABB box) {
		Vec3 eye = mc.gameRenderer.mainCamera().position();
		Vec3 look = Vec3.directionFromRotation(mc.gameRenderer.mainCamera().xRot(), mc.gameRenderer.mainCamera().yRot());
		float x0 = Float.MAX_VALUE;
		float y0 = Float.MAX_VALUE;
		float x1 = -Float.MAX_VALUE;
		float y1 = -Float.MAX_VALUE;
		for (int i = 0; i < 8; i++) {
			Vec3 corner = new Vec3((i & 1) == 0 ? box.minX : box.maxX, (i & 2) == 0 ? box.minY : box.maxY, (i & 4) == 0 ? box.minZ : box.maxZ);
			if (corner.subtract(eye).dot(look) <= 0.05) {
				return new float[] {0.0F, 0.0F, WIDTH, HEIGHT};
			}
			Vec3 screen = mc.gameRenderer.projectPointToScreen(corner);
			float x = (float) ((screen.x + 1.0) / 2.0 * WIDTH);
			float y = (float) ((1.0 - screen.y) / 2.0 * HEIGHT);
			x0 = Math.min(x0, x);
			y0 = Math.min(y0, y);
			x1 = Math.max(x1, x);
			y1 = Math.max(y1, y);
		}
		return new float[] {x0, y0, x1, y1};
	}

	private static void append(final StringBuilder out, final float @org.jspecify.annotations.Nullable [] box) {
		for (int i = 0; i < 4; i++) {
			out.append(',');
			if (box != null) {
				out.append(Math.round(box[i]));
			}
		}
	}

	/** Every sound the game plays, as it plays it. */
	private void heard(final SoundInstance sound, final WeighedSoundEvents events, final float range) {
		if (sound.getSound() == null) {
			return;
		}
		this.sounds.add(String.format("%d,%s,%s,%s,%.3f,%.3f,%.2f,%.2f,%.2f,%s,%s,%.1f", this.frame, sound.getIdentifier(), sound.getSound().getPath(),
			sound.getSource().getName(), sound.getVolume(), sound.getPitch(), sound.getX(), sound.getY(), sound.getZ(), sound.isRelative(),
			sound.getAttenuation().name(), range));
	}

	private static @org.jspecify.annotations.Nullable RustApostle hunter(final Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			return null;
		}
		List<RustApostle> found = mc.level.getEntitiesOfClass(RustApostle.class, mc.player.getBoundingBox().inflate(80.0));
		return found.isEmpty() ? null : found.getFirst();
	}

	private static Object field(final Object owner, final String name) {
		try {
			Field field = owner.getClass().getDeclaredField(name);
			field.setAccessible(true);
			return field.get(owner);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void hold(final TestInput input, final int key, final boolean down) {
		if (down) {
			input.holdKey(key);
		} else {
			input.releaseKey(key);
		}
	}

	private static void release(final TestInput input) {
		input.releaseKey(InputConstants.KEY_W);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/** The frames of an earlier take go first: a shorter take would leave the old ones behind it. */
	private static void clearFrames() {
		try {
			Files.createDirectories(OUT);
			try (java.util.stream.Stream<Path> old = Files.list(OUT)) {
				for (Path file : old.toList()) {
					Files.delete(file);
				}
			}
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}

	private static void write(final Path file, final String header, final List<String> rows) {
		StringBuilder out = new StringBuilder(header).append('\n');
		synchronized (rows) {
			for (String row : rows) {
				out.append(row).append('\n');
			}
		}
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, out.toString(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}
}
