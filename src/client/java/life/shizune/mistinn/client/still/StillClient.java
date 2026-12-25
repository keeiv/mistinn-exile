package life.shizune.mistinn.client.still;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.client.ContentLevel;
import life.shizune.mistinn.client.ledger.LedgerClient;
import life.shizune.mistinn.still.StillGround;
import life.shizune.mistinn.still.StillService;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What comes to a hunter who has stood still long enough ({@link StillService}). It waits until they are there to see it;
 * then, at full content only and once in this machine's ledger, it takes the game out of their hands, and plays its
 * parts one after another on the game's own ticks. It can be left at any time ({@link StillInput}), it stops while the
 * game's menu is open or the window is behind another, and however it ends the hunter gets back all that was taken.
 */
public final class StillClient {
	/** What the ledger remembers it by. */
	public static final String SEEN = "scare.still";
	/** Ticks between the hunter's first stir and the beginning. */
	private static final int SOON = 70;
	/** Ticks a crossing may take before it is given up, and ticks the dark is kept once it is over. */
	private static final int CROSSING = 20 * 20;
	private static final int SETTLES = 15;
	private static final int DARK = 0xFF000000;

	/** The lens of every view that is not the hunter's own, whatever theirs is set to. */
	public static final float LENS = 68.0F;

	/** Where the view is, what it is turned on, and how wide it takes it in. */
	public record View(Vec3 eye, Vec3 look, float lens) {
		View(final Vec3 eye, final Vec3 look) {
			this(eye, look, LENS);
		}
	}

	private enum State {
		NONE, COME, SOON, PLAYS, CROSSES
	}

	private static State state = State.NONE;
	private static int ticks;
	private static boolean again;
	private static List<StillPart> parts = List.of();
	private static int part;
	private static StillService.@Nullable Step awaited;
	private static boolean placed;
	private static int settled;
	private static BlockPos origin = BlockPos.ZERO;
	private static @Nullable CameraType view;
	private static final List<SoundInstance> SOUNDS = new ArrayList<>();
	/** For the look test only: it plays whether or not anyone is at the window. */
	public static boolean unwatched;

	private StillClient() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(StillService.ComePayload.TYPE, (payload, context) -> come(payload.again()));
		ClientPlayNetworking.registerGlobalReceiver(StillService.PlacePayload.TYPE, (payload, context) -> placed(context.client(), payload));
		ClientTickEvents.END_CLIENT_TICK.register(StillClient::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> mc.execute(() -> finish(mc)));
		LevelExtractionEvents.END_EXTRACTION.register(StillWorld::extract);
		LevelRenderEvents.COLLECT_SUBMITS.register(StillWorld::submit);
	}

	private static void come(final boolean more) {
		if (state == State.NONE) {
			state = State.COME;
			again = more;
			ticks = 0;
		}
	}

	/** A move of the mouse or a key: if it has come, they are there. */
	static void stirred() {
		Minecraft mc = Minecraft.getInstance();
		if (state != State.COME || mc.gui.screen() != null || !(mc.isWindowActive() || unwatched) || !ClientPlayNetworking.canSend(StillService.StepPayload.TYPE)) {
			return;
		}
		tell(StillService.Step.AWAKE);
		boolean plays = ContentLevel.scenes() && (again || !LedgerClient.ledger().seen(SEEN));
		state = plays ? State.SOON : State.NONE;
		ticks = 0;
	}

	/** Whether the scene has begun and is not over. */
	public static boolean plays() {
		return state == State.PLAYS || state == State.CROSSES;
	}

	/** Whether the mouse and the keys are the scene's now: not while a screen of the game's own is open over it. */
	static boolean holds() {
		return held() && !foreign(Minecraft.getInstance().gui.screen());
	}

	/** Whether the part it is at has the hunter's hands. */
	private static boolean held() {
		return plays() && (state != State.PLAYS || parts.get(part).holds(ticks));
	}

	private static boolean foreign(final @Nullable Screen screen) {
		return screen != null && !(screen instanceof StillScreen) && !(screen instanceof LevelLoadingScreen);
	}

	/** Whether the game's own interface is put away now. */
	public static boolean bare() {
		return state == State.CROSSES || state == State.PLAYS && parts.get(part).bare();
	}

	/** Whether the view is not the hunter's own: their body is left out of it. */
	public static boolean outside() {
		return view(0.0F) != null;
	}

	/** Where the view is now, or null for the hunter's own eyes. */
	public static @Nullable View view(final float partial) {
		return state == State.PLAYS ? parts.get(part).view(ticks + partial) : null;
	}

	/** How fast the hunter walks ahead now, or below 0 when their legs are their own. */
	public static float walks() {
		return !held() ? -1.0F : state == State.PLAYS ? parts.get(part).walks(ticks) : 0.0F;
	}

	/** How far into the part it is, between two ticks. */
	static float time(final float partial) {
		return ticks + partial;
	}

	static boolean pauses() {
		return state == State.PLAYS && parts.get(part).pauses();
	}

	/** Where the server has put the hunter: the parts there are laid out from it. */
	static Vec3 origin() {
		return new Vec3(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
	}

	/** Whether a sound that is not the scene's own is left out now. */
	public static boolean hushed(final SoundInstance sound) {
		return plays() && !sound.getIdentifier().getPath().startsWith("still.") && !foreign(Minecraft.getInstance().gui.screen());
	}

	/** Plays a sound of the scene's own, in the hunter's ears. */
	static void sound(final SoundEvent event, final float volume, final float pitch) {
		start(SimpleSoundInstance.forUI(event, pitch, volume));
	}

	/** And one that comes from somewhere. */
	static void sound(final SoundEvent event, final Vec3 at, final float volume, final float pitch) {
		start(new SimpleSoundInstance(event, net.minecraft.sounds.SoundSource.MASTER, volume, pitch, net.minecraft.util.RandomSource.create(), at.x, at.y, at.z));
	}

	private static void start(final SoundInstance sound) {
		SOUNDS.removeIf(each -> !Minecraft.getInstance().getSoundManager().isActive(each));
		SOUNDS.add(sound);
		Minecraft.getInstance().getSoundManager().play(sound);
	}

	/** Everything of the scene's that is still sounding stops at once. */
	static void silence() {
		SOUNDS.forEach(Minecraft.getInstance().getSoundManager()::stop);
		SOUNDS.clear();
	}

	private static void tell(final StillService.Step step) {
		if (ClientPlayNetworking.canSend(StillService.StepPayload.TYPE)) {
			ClientPlayNetworking.send(new StillService.StepPayload(step.ordinal()));
		}
	}

	private static void placed(final Minecraft mc, final StillService.PlacePayload payload) {
		if (state == State.CROSSES && awaited != null && payload.where() == awaited.ordinal()) {
			origin = payload.at();
			placed = true;
		} else if (plays() && payload.where() == StillService.Step.LEAVE.ordinal()) {
			// put back by the server, or never taken
			finish(mc);
		}
	}

	private static void tick(final Minecraft mc) {
		StillAfter.tick(mc);
		if (state == State.NONE) {
			return;
		}
		if (mc.level == null && state != State.CROSSES) {
			finish(mc);
			return;
		}
		if (state == State.COME) {
			return;
		}
		if (state == State.SOON) {
			if (mc.gui.screen() == null && ++ticks >= SOON) {
				begin(mc);
			}
			return;
		}
		if (mc.player != null && !mc.player.isAlive()) {
			leave(mc);
			return;
		}
		if (mc.isPaused() || held() && (foreign(mc.gui.screen()) || !(mc.isWindowActive() || unwatched))) {
			return;
		}
		if (StillInput.leaving() || !ContentLevel.scenes()) {
			leave(mc);
			return;
		}
		if (state == State.CROSSES) {
			cross(mc);
			return;
		}
		StillPart now = parts.get(part);
		StillHud.tick();
		now.tick(mc, ticks);
		if (state == State.PLAYS && ++ticks >= now.length()) {
			next(mc);
		}
	}

	private static void begin(final Minecraft mc) {
		if (mc.player == null || !mc.player.isAlive()) {
			state = State.NONE;
			return;
		}
		tell(StillService.Step.HOLD);
		KeyMapping.releaseAll();
		StillInput.forget();
		mc.getMusicManager().stopPlaying();
		play(mc, List.of(new OpeningPart(), new RoomPart(), new CrowdPart(), new FightPart(), new PalmPart(), new ReturnPart()));
	}

	private static void play(final Minecraft mc, final List<StillPart> all) {
		parts = all;
		part = 0;
		ticks = 0;
		state = State.PLAYS;
		view(mc);
		parts.get(0).begin(mc);
	}

	/** On to the next part, across to wherever it is. */
	private static void next(final Minecraft mc) {
		StillPart done = parts.get(part);
		done.end(mc);
		if (done instanceof OpeningPart) {
			seen();
		}
		if (part + 1 >= parts.size()) {
			finish(mc);
			return;
		}
		part++;
		ticks = 0;
		StillPart now = parts.get(part);
		awaited = now instanceof RoomPart ? StillService.Step.ROOM : now instanceof CrowdPart ? StillService.Step.OPEN : now instanceof ReturnPart ? StillService.Step.LEAVE : null;
		if (awaited != null) {
			state = State.CROSSES;
			placed = false;
			settled = 0;
			view(mc);
			tell(awaited);
			return;
		}
		view(mc);
		now.begin(mc);
	}

	/** Waits in the dark until the hunter is where the next part is, and the place is there to be seen. */
	private static void cross(final Minecraft mc) {
		if (++ticks > CROSSING) {
			leave(mc);
			return;
		}
		boolean there = placed && mc.level != null && mc.player != null && mc.gui.screen() == null
			&& StillGround.is(mc.level) == (awaited != StillService.Step.LEAVE) && mc.player.distanceToSqr(origin()) < 9.0
			&& mc.level.hasChunkAt(mc.player.blockPosition());
		if (!there || ++settled < SETTLES) {
			return;
		}
		StillInput.taken();
		state = State.PLAYS;
		ticks = 0;
		view(mc);
		parts.get(part).begin(mc);
	}

	/** The game draws no hand in the picture, and no body of its own, while the view is not the hunter's. */
	private static void view(final Minecraft mc) {
		if (view == null) {
			view = mc.options.getCameraType();
		}
		mc.options.setCameraType(state == State.PLAYS && parts.get(part).view(0.0F) != null ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
	}

	/** Left early: straight back. */
	private static void leave(final Minecraft mc) {
		if (part > 0 || parts.get(0) instanceof OpeningPart opening && opening.struck()) {
			seen();
		}
		tell(StillService.Step.LEAVE);
		finish(mc);
	}

	private static void seen() {
		if (!again) {
			LedgerClient.ledger().see(SEEN);
		}
	}

	/** Everything back in the hunter's hands. */
	private static void finish(final Minecraft mc) {
		boolean played = plays();
		StillPart now = played && state == State.PLAYS ? parts.get(part) : null;
		boolean whole = now instanceof ReturnPart;
		state = State.NONE;
		ticks = 0;
		parts = List.of();
		part = 0;
		awaited = null;
		if (!played) {
			return;
		}
		if (now != null) {
			now.end(mc);
		}
		if (!whole) {
			silence();
		}
		StillWorld.clear(mc);
		StillHud.clear();
		StillInput.forget();
		if (view != null) {
			mc.options.setCameraType(view);
			view = null;
		}
		if (mc.gui.screen() instanceof StillScreen && mc.level != null) {
			mc.gui.setScreen(null);
		}
	}

	/** Draws the scene over everything the game has drawn. */
	public static void over(final GuiGraphicsExtractor g, final float partial) {
		if (!plays() || foreign(Minecraft.getInstance().gui.screen())) {
			return;
		}
		g.nextStratum();
		if (state == State.CROSSES) {
			g.fill(0, 0, g.guiWidth(), g.guiHeight(), DARK);
		} else {
			parts.get(part).over(g, ticks + partial);
		}
		if (StillInput.telling()) {
			g.text(Minecraft.getInstance().font, Component.translatable("message.mistinn.still.leave"), 6, 6, 0xFF8C8478);
		}
	}

	/** For the look test: straight to the end of the part it is at. */
	public static void skip() {
		if (state == State.PLAYS) {
			if (part == 0 && Minecraft.getInstance().player != null) {
				StillHud.take(Minecraft.getInstance().player);
				StillHud.gathered = 1.0F;
			}
			ticks = Math.max(ticks, parts.get(part).length() - 1);
		}
	}

	/** For the look test: which part it is at, ten thousand to each, and how far in; -1 when it is not playing. */
	public static int at() {
		return !plays() ? -1 : part * 10_000 + (state == State.CROSSES ? 9_999 : ticks);
	}
}
