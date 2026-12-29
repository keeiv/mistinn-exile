package life.shizune.mistinn.client.flow;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import life.shizune.mistinn.client.anim.Blow;
import life.shizune.mistinn.client.anim.CameraSwing;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.client.anim.HitStop;
import life.shizune.mistinn.client.anim.SwingChain;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.Weapons;
import life.shizune.mistinn.weapon.flow.Flow;
import life.shizune.mistinn.weapon.flow.FlowMove;
import life.shizune.mistinn.weapon.flow.FlowPayloads;
import life.shizune.mistinn.weapon.flow.FlowPayloads.ShowPayload;
import life.shizune.mistinn.weapon.flow.FlowRules;
import life.shizune.mistinn.weapon.flow.FlowService;
import life.shizune.mistinn.weapon.flow.Spirit;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * 太刀的招式, as they are seen: the hunter's own begin the moment the key goes down, everyone else's when the server says so.
 * A move is drawn as a heavy blow is ({@link HeavyClient#KEY}), so whatever gives way to one of those gives way to it.
 */
public final class FlowClient {
	/** Ticks the blade takes to come out again after a wait over it that came to nothing. */
	public static final int REDRAW = 8;
	/** Ticks a move takes to let go of the pose the last one had. */
	private static final float LET_GO = 2.0F;
	private static final String CLIPS = "flow/";
	private static final String OUT = CLIPS + "redraw";

	/** One frame of a move: its clip and where in it, what it set out from, whether it runs out into the carry, how keen the edge is. */
	public record Flowing(FlowMove move, Clip clip, float tick, @Nullable Clip from, float fromTick, boolean out, int level, boolean hit) {
		/** The body in it. */
		public Blow blow(final int side) {
			float in = this.from == null ? smooth(this.tick / this.clip.number("blend_in", 1.5F)) : 1.0F;
			return new Blow(this.clip, this.tick, this.from, this.fromTick, smooth(this.tick / LET_GO), in, this.out, 0.0F, side);
		}
	}

	/** Where a body was in the clip before: what the next one sets out from. */
	public record Before(Clip clip, float tick) {
	}

	private record Shown(Flow flow, int level, @Nullable Before before) {
	}

	private static final Map<Integer, Shown> SHOWN = new HashMap<>();
	/** For the frame sheets only: when set, the local hunter and every mannequin are drawn frozen in this. */
	public static @Nullable Flowing preview;

	private FlowClient() {
	}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(ShowPayload.TYPE, (payload, context) -> received(payload));
	}

	public static void forgetAll() {
		SHOWN.clear();
		preview = null;
	}

	public static Clip clip(final FlowMove move) {
		return Clip.get(CLIPS + move.id);
	}

	private static float smooth(final float t) {
		float c = Math.clamp(t, 0.0F, 1.0F);
		return c * c * (3.0F - 2.0F * c);
	}

	private static long now() {
		Minecraft mc = Minecraft.getInstance();
		return mc.level == null ? 0L : mc.level.getGameTime();
	}

	// ── The hunter's own ──────────────────────────────────────────

	/** What the hunter is in the middle of, a plain swing counted, or null. */
	public static @Nullable Flow own() {
		LocalPlayer player = Minecraft.getInstance().player;
		Shown shown = player == null || !FlowRules.wields(player) ? null : SHOWN.get(player.getId());
		return shown == null || shown.flow().age(now()) >= shown.flow().move.lasts() ? null : shown.flow();
	}

	/** Whether the hunter's body is a move's own now: no roll, swing or item until the next may follow. */
	public static boolean holds() {
		Flow flow = own();
		return flow != null && flow.move != FlowMove.LIGHT && !flow.move.sheathes() && flow.age(now()) < flow.move.beat.next();
	}

	/** Whether the hunter is in a move at all, waiting over the blade included, and not only in what follows a plain swing. */
	public static boolean moving() {
		Flow flow = own();
		return flow != null && flow.move != FlowMove.LIGHT;
	}

	/** The hunter begins a move: seen and felt at once, and asked for. */
	static void begin(final LocalPlayer player, final FlowMove move, final int way) {
		Flow flow = new Flow(move, now(), way);
		SHOWN.put(player.getId(), new Shown(flow, Spirit.of(player).level(), before(player)));
		if (move != FlowMove.FALL) {
			ClientPlayNetworking.send(new FlowPayloads.AskPayload(move.ordinal(), way));
		}
		if (move == FlowMove.LIGHT) {
			return;
		}
		player.setSprinting(false);
		player.resetAttackStrengthTicker();
		HeavyService.breakCharge(player);
		ParryService.putDown(player);
		if (move.cuts()) {
			CameraSwing.lands(move.beat.land(), move.cut.breaks());
		}
	}

	/** Something else has the hunter's body now. */
	public static void drop() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null) {
			SHOWN.remove(player.getId());
		}
	}

	// ── What the server says ──────────────────────────────────────

	private static void received(final ShowPayload news) {
		FlowMove move = FlowMove.at(news.move());
		Minecraft mc = Minecraft.getInstance();
		if (move == null || mc.level == null) {
			return;
		}
		boolean self = mc.player != null && mc.player.getId() == news.hunter();
		Shown shown = SHOWN.get(news.hunter());
		boolean same = shown != null && shown.flow().move == move;
		switch (news.what()) {
			case FlowPayloads.BEGUN -> {
				if (self && move == FlowMove.FALL) {
					begin(mc.player, move, news.way());
				} else if (!self && mc.level.getEntity(news.hunter()) instanceof LivingEntity hunter) {
					SHOWN.put(news.hunter(), new Shown(new Flow(move, now(), news.way()), news.level(), before(hunter)));
				}
			}
			case FlowPayloads.HIT -> {
				if (same) {
					shown.flow().hit = true;
				}
			}
			case FlowPayloads.MET -> {
				if (same) {
					shown.flow().met = now();
				}
				if (self) {
					CameraSwing.met(true);
				}
			}
			default -> {
				if (same) {
					SHOWN.remove(news.hunter());
				}
			}
		}
	}

	// ── Each frame and each tick ──────────────────────────────────

	/** The clip this body is in and where, for the next to set out from; what it was in is over with it. */
	public static @Nullable Before before(final LivingEntity entity) {
		Flowing flowing = sample(entity, 0.0F);
		return flowing != null ? new Before(flowing.clip(), flowing.tick()) : SwingChain.under(entity);
	}

	/** A plain swing has begun out of a move: what it sets out from, and the move is no longer drawn. */
	public static @Nullable Before swung(final LivingEntity entity) {
		Shown shown = SHOWN.get(entity.getId());
		if (shown == null) {
			return null;
		}
		if (shown.flow().move == FlowMove.LIGHT) {
			return shown.before();
		}
		// the move may have run out already and only not been put away yet: then it sets out from nothing, and the chain is not asked, for it is the chain that asks
		Flowing flowing = sample(entity, 0.0F);
		SHOWN.remove(entity.getId());
		return flowing == null ? null : new Before(flowing.clip(), flowing.tick());
	}

	/** The move this body is drawn in now, or null. */
	public static @Nullable Flowing sample(final Entity entity, final float partial) {
		if (preview != null && (entity == Minecraft.getInstance().player || entity instanceof net.minecraft.world.entity.decoration.Mannequin)) {
			return preview;
		}
		Shown shown = SHOWN.get(entity.getId());
		if (shown == null || shown.flow().move == FlowMove.LIGHT || !(entity instanceof LivingEntity living) || !living.isAlive()
			|| WeaponStyle.of(living.getMainHandItem()) != WeaponStyle.DRAW) {
			return null;
		}
		FlowMove move = shown.flow().move;
		float tick = Math.max(0.0F, now() - shown.flow().start + partial);
		float length = move.beat.length();
		Clip clip = clip(move);
		Clip from = shown.before() == null ? null : shown.before().clip();
		float fromTick = shown.before() == null ? 0.0F : shown.before().tick();
		if (move.sheathes()) {
			float over = tick - move.lasts();
			return over < 0.0F ? new Flowing(move, clip, Math.min(tick, length), from, fromTick, false, shown.level(), shown.flow().hit)
				: over < REDRAW ? new Flowing(move, Clip.get(OUT), over, clip, length, true, shown.level(), shown.flow().hit) : null;
		}
		if (tick >= length) {
			return null;
		}
		if (entity == Minecraft.getInstance().player && move.cuts()) {
			tick = HitStop.progress(tick / length) * length;
		}
		return new Flowing(move, clip, tick, from, fromTick, true, shown.level(), shown.flow().hit);
	}

	/** Whether the blade is in its scabbard in this frame of the move, {@code home} until {@code out} of its clip. */
	public static boolean sheathed(final @Nullable Flowing flowing) {
		if (flowing == null) {
			return false;
		}
		float home = flowing.clip().number("home", -1.0F);
		return home >= 0.0F && flowing.tick() >= home && flowing.tick() < flowing.clip().number("out", Float.MAX_VALUE);
	}

	/** Every tick: the hunter's own body is carried by the move, and blades are heard going home and let go. */
	public static void tick(final Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			SHOWN.clear();
			return;
		}
		for (Iterator<Map.Entry<Integer, Shown>> all = SHOWN.entrySet().iterator(); all.hasNext();) {
			Map.Entry<Integer, Shown> entry = all.next();
			Flow flow = entry.getValue().flow();
			int age = flow.age(now());
			Entity hunter = mc.level.getEntity(entry.getKey());
			if (age < 0 || age > flow.move.lasts() + REDRAW || !(hunter instanceof LivingEntity living) || !living.isAlive()) {
				all.remove();
				continue;
			}
			if (flow.move == FlowMove.LIGHT) {
				continue;
			}
			if (hunter == mc.player) {
				if (!FlowRules.wields(mc.player) || mc.player.isPassenger()) {
					all.remove();
					continue;
				}
				FlowSteps.carry(mc.player, flow, age);
				if (flow.move.cuts() && flow.passes(flow.move.looses(), age)) {
					loose(mc.player, flow.move);
				}
			}
			int home = (int) clip(flow.move).number("home", -1.0F);
			if (home > 0 && flow.passes(home, age)) {
				mc.level.playLocalSound(hunter.getX(), hunter.getY() + 1.0, hunter.getZ(), MistinnSounds.LONGSWORD_SHEATHE, SoundSource.PLAYERS, 0.8F, 1.0F, false);
			}
			flow.seen = Math.max(flow.seen, age);
		}
	}

	private static void loose(final LocalPlayer player, final FlowMove move) {
		Weapons.Profile profile = Weapons.profile(player.getMainHandItem());
		if (profile != null) {
			player.level().playLocalSound(player.getX(), player.getEyeY() - 0.3, player.getZ(), profile.swing(), SoundSource.PLAYERS, 0.9F,
				profile.pitch() * FlowService.pitch(move), false);
		}
	}
}
