package life.shizune.mistinn.client.flow;

import java.util.function.Supplier;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.InHand;
import life.shizune.mistinn.client.move.EarlyPress;
import life.shizune.mistinn.client.move.RollClient;
import life.shizune.mistinn.skytow.SilkArts;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.WeaponItem;
import life.shizune.mistinn.weapon.flow.Flow;
import life.shizune.mistinn.weapon.flow.FlowMove;
import life.shizune.mistinn.weapon.flow.FlowRules;
import life.shizune.mistinn.weapon.flow.FlowService;
import life.shizune.mistinn.weapon.flow.Spirit;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

/**
 * 搓招: what the hunter's keys mean with a long sword in hand. Every press begins the move it means at once, or is kept a
 * moment for when that may begin; no key waits to see whether another goes down with it. Crouch held since before the blows
 * began is only a crouch: it turns a key into another move when it goes down among them.
 */
public final class FlowInput {
	/** A press that came early, and the move it meant when it did: one made as the blade lands is kept until the next may follow. */
	private static final EarlyPress KEPT = new EarlyPress(450);
	private static @Nullable FlowMove kept;
	private static int keptWay;

	/** Whether the use key went down since the last tick, and whether crouch did among the hunter's blows. */
	private static boolean useWasDown;
	private static boolean usePressed;
	/** Whether the off hand is having its try at the use key. */
	private static boolean yielded;
	private static boolean shiftWasDown;
	private static boolean shifted;

	/** Ticks until another step out of a blow's way. */
	private static long stepped = Long.MIN_VALUE / 2;
	/** Ticks between two reminders that the blade has no scabbard, and when the last was given. */
	private static final int REMINDS = 600;
	private static long told = Long.MIN_VALUE / 2;

	private FlowInput() {
	}

	/** Hangs the moves on the use key, the screen and the clock. */
	public static void init() {
		FlowClient.init();
		WeaponItem.drawnOnClient = player -> !(player instanceof LocalPlayer self) || open(self);
		HudElementRegistry.addLast(Mistinn.id("spirit"), new SpiritHud());
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			FlowClient.tick(mc);
			SpiritHud.tick(mc);
		});
	}

	// ── The keys as they stand ────────────────────────────────────

	/** Before the game reads this tick's keys. */
	public static void read(final LocalPlayer player, final Options options) {
		yielded = false;
		boolean use = options.keyUse.isDown();
		usePressed = !use || !useWasDown;
		useWasDown = use;
		boolean shift = options.keyShift.isDown();
		if (!shift || FlowClient.own() == null) {
			shifted = false;
		} else if (!shiftWasDown) {
			shifted = true;
		}
		shiftWasDown = shift;
		KEPT.tick(() -> kept == null ? EarlyPress.Answer.SPENT : attempt(player, kept, keptWay));
	}

	/** Whether crouch belongs to the moves now, and is not to lower the hunter. */
	public static boolean takesCrouch() {
		return shifted && FlowClient.own() != null;
	}

	/** The way the movement keys point a step: to a side if one is held, or else back. */
	private static int way(final Options options) {
		boolean left = options.keyLeft.isDown();
		boolean right = options.keyRight.isDown();
		return left == right ? Flow.BACK : left ? Flow.LEFT : Flow.RIGHT;
	}

	// ── What each key means ───────────────────────────────────────

	/** The attack key: true when the press was a move's, false when it is a plain swing's, to be struck or kept as ever. */
	public static boolean attack(final LocalPlayer player) {
		Flow now = FlowClient.own();
		if (now == null) {
			return false;
		}
		Options options = Minecraft.getInstance().options;
		if (now.move.sheathes()) {
			press(player, FlowMove.IAI, 0);
			return true;
		}
		if (!shifted) {
			return false;
		}
		boolean pierce = options.keyUp.isDown() && !options.keyDown.isDown() && Spirit.of(player).level() > 0;
		press(player, pierce ? FlowMove.THRUST : FlowMove.FADE, way(options));
		return true;
	}

	/** Whether a plain swing has to wait for the move under way. */
	public static boolean swingWaits() {
		return FlowClient.holds();
	}

	/** A plain swing goes out: what may follow it is counted from now. */
	public static void swung(final LocalPlayer player) {
		FlowClient.begin(player, FlowMove.LIGHT, 0);
	}

	/** The use key among the hunter's blows: whether it was theirs, pressed or only held. */
	public static boolean use(final LocalPlayer player) {
		Flow now = FlowClient.own();
		if (now == null) {
			return false;
		}
		if (usePressed) {
			usePressed = false;
			press(player, shifted && !now.move.sheathes() ? FlowMove.SHEATHE : FlowRules.slash(now), 0);
		}
		return true;
	}

	/**
	 * The use key with nothing under way and nothing in front of the hunter that wanted it: the first of the spirit cuts. At a
	 * block, what is in the off hand has a try at it first (a torch goes down, say): false, and {@link #unused} if nothing came of it.
	 */
	public static boolean open(final LocalPlayer player) {
		ItemStack other = player.getOffhandItem();
		HitResult at = Minecraft.getInstance().hitResult;
		if (!other.isEmpty() && other.getUseDuration(player) == 0 && at != null && at.getType() == HitResult.Type.BLOCK) {
			yielded = true;
			return false;
		}
		cut(player);
		return true;
	}

	/** Neither hand had a use for the key: if the off hand was let try first, the cut is made after all. */
	public static void unused(final LocalPlayer player) {
		if (yielded) {
			yielded = false;
			cut(player);
		}
	}

	private static void cut(final LocalPlayer player) {
		if (usePressed) {
			usePressed = false;
			press(player, FlowMove.SPIRIT_1, 0);
		}
	}

	/** The guard key: a long sword has no guard, but a way out of the blow's. */
	public static EarlyPress.Answer guard(final LocalPlayer player) {
		Flow now = FlowClient.own();
		if (now != null && now.move.sheathes()) {
			return EarlyPress.Answer.SPENT;
		}
		return attempt(player, now == null ? FlowMove.BACKSTEP : FlowMove.FORESIGHT, way(Minecraft.getInstance().options));
	}

	/** The skytow key over a sheathed blade: up on the bugs' silk. Whether the press was that. */
	public static boolean tow(final LocalPlayer player, final Skytow bugs) {
		Flow now = FlowClient.own();
		if (now == null || !now.move.sheathes()) {
			return false;
		}
		if (Spirit.of(player).level() < 1) {
			player.sendOverlayMessage(Component.translatable("message.mistinn.flow.dull"));
		} else if (bugs.ready() < SilkArts.LIFTS) {
			player.sendOverlayMessage(Component.translatable("message.mistinn.flow.silk", SilkArts.LIFTS));
		} else {
			press(player, FlowMove.SILK_FALL, 0);
		}
		return true;
	}

	private static void press(final LocalPlayer player, final FlowMove move, final int way) {
		KEPT.forget();
		if (attempt(player, move, way) == EarlyPress.Answer.LATER) {
			kept = move;
			keptWay = way;
			KEPT.press();
		}
	}

	private static EarlyPress.Answer attempt(final LocalPlayer player, final FlowMove asked, final int way) {
		if (!FlowRules.wields(player) || player.isUsingItem()) {
			return EarlyPress.Answer.SPENT;
		}
		EarlyPress.Answer out = InHand.answer();
		if (out != null) {
			if (kept != null) {
				KEPT.press();
			}
			return out;
		}
		Flow now = FlowClient.own();
		if (asked == FlowMove.SHEATHE && FlowRules.bare(player)) {
			return refused(player, "message.mistinn.flow.bare", true);
		}
		// what the key gives is told by what has come of the last move, up to the moment it begins
		boolean slash = asked == FlowMove.SPIRIT_1 || asked == FlowMove.SPIRIT_2 || asked == FlowMove.SPIRIT_3 || asked == FlowMove.WHIRL;
		FlowMove move = FlowRules.settle(player, slash ? FlowRules.slash(now) : asked);
		long time = player.level().getGameTime();
		if (RollClient.busy() || !FlowRules.may(now, move, time, 0)) {
			return RollClient.busy() || FlowRules.follows(now, move) ? EarlyPress.Answer.LATER : EarlyPress.Answer.SPENT;
		}
		if (!FlowRules.able(player, move)) {
			// off the ground for a moment only: the press is kept for the landing
			return player.onGround() ? refused(player, "message.mistinn.no_arms", !FlowRules.bothArms(player)) : EarlyPress.Answer.LATER;
		}
		if (move != asked && FlowRules.bare(player) && time - told > REMINDS) {
			told = time;
			player.sendOverlayMessage(Component.translatable("message.mistinn.flow.bare"));
		}
		boolean steps = move == FlowMove.BACKSTEP || move == FlowMove.FORESIGHT;
		if (steps && time - stepped < FlowRules.REST) {
			return EarlyPress.Answer.LATER;
		}
		if (StaminaService.applies(player) && !StaminaService.has(player, FlowService.cost(player, move))) {
			return refused(player, "message.mistinn.no_stamina", true);
		}
		if (steps) {
			stepped = time;
		}
		FlowClient.begin(player, move, way);
		return EarlyPress.Answer.SPENT;
	}

	private static EarlyPress.Answer refused(final LocalPlayer player, final String why, final boolean said) {
		if (said) {
			player.sendOverlayMessage(Component.translatable(why));
		}
		return EarlyPress.Answer.SPENT;
	}

	public static void forget() {
		KEPT.forget();
		kept = null;
		shifted = false;
		stepped = Long.MIN_VALUE / 2;
		told = Long.MIN_VALUE / 2;
	}

	/** Test hook: presses the key that asks for this, as if it had just gone down. */
	public static void ask(final LocalPlayer player, final Supplier<FlowMove> move, final int way) {
		press(player, move.get(), way);
	}
}
