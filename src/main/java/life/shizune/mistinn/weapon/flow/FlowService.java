package life.shizune.mistinn.weapon.flow;

import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.awakening.TraitSteps;
import life.shizune.mistinn.board.BoardService;
import life.shizune.mistinn.body.Hands;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.net.Latency;
import life.shizune.mistinn.skill.SlideService;
import life.shizune.mistinn.skill.StrengthPerks;
import life.shizune.mistinn.skytow.SilkArts;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.voice.Voice;
import life.shizune.mistinn.weapon.Weapons;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 太刀: the server's side of the long sword's moves. The hunter's game asks for a move and shows it at once; whether it
 * counts, what it costs, whom it strikes and what comes of it are settled here. A hunter is in one move at a time, and
 * anything else that takes their body (a roll, a fall, a creature's hold, another weapon in the hand) ends it.
 */
public final class FlowService {
	/** A move under way and the weapon it is made with: another in the hand ends it. */
	private record Going(Flow flow, Item weapon) {
	}

	private static final Map<UUID, Going> GOING = Fleeting.byHunter();
	/** When a hunter last stepped out of a blow's way with it. */
	private static final Map<UUID, Long> STEPPED = Fleeting.byHunter();

	private FlowService() {
	}

	public static void register() {
		Spirit.register();
		FlowPayloads.register();
		SpiritService.register();
		ServerTickEvents.END_SERVER_TICK.register(FlowService::tick);
		ServerPlayNetworking.registerGlobalReceiver(FlowPayloads.AskPayload.TYPE, (payload, context) -> {
			FlowMove move = FlowMove.at(payload.move());
			if (move != null && move != FlowMove.FALL) {
				begin(context.player(), move, Math.clamp(payload.way(), Flow.BACK, Flow.RIGHT));
			}
		});
	}

	/** What the hunter is in the middle of, or null. */
	public static @Nullable Flow of(final ServerPlayer hunter) {
		Going going = GOING.get(hunter.getUUID());
		return going == null ? null : going.flow();
	}

	/** When the hunter began gathering for something heavy (a cut that breaks a foe's own off, or a wait over the sheathed blade), or null: what a wary foe reads as it reads a charge. */
	public static @Nullable Long looms(final ServerPlayer hunter) {
		Flow flow = of(hunter);
		return flow != null && !flow.landed && (flow.move.sheathes() || flow.move.cut.breaks()) ? (Long) flow.start : null;
	}

	/** How far through a cut of these the hunter is, in hundredths, or below 0 when they are in none: the game itself sees no swing in them. */
	public static int swinging(final ServerPlayer hunter) {
		Flow flow = of(hunter);
		return flow == null || flow.move == FlowMove.LIGHT || !flow.move.cuts() ? -1 : Math.min(99, 100 * flow.age(hunter.level().getGameTime()) / flow.move.beat.length());
	}

	/** Begins a move if the hunter may; returns whether it has begun. */
	public static boolean begin(final ServerPlayer hunter, final FlowMove asked, final int way) {
		long now = hunter.level().getGameTime();
		Flow from = of(hunter);
		FlowMove move = FlowRules.settle(hunter, asked);
		if (!FlowRules.able(hunter, move) || BoardService.playing(hunter) || RollService.rolling(hunter) || SlideService.sliding(hunter)
			|| !FlowRules.may(from, move, now, RollService.SLACK) || !pays(hunter, move, now)) {
			if (move != FlowMove.LIGHT) {
				// shown already in the hunter's own game: it is told, so the picture does not run on without the blow
				tell(hunter, new FlowPayloads.ShowPayload(hunter.getId(), FlowPayloads.ENDED, asked.ordinal(), way, Spirit.of(hunter).level()));
			}
			return false;
		}
		start(hunter, move, way, now);
		return true;
	}

	/** Takes what a move costs, all of it or, where something is lacking, none. */
	private static boolean pays(final ServerPlayer hunter, final FlowMove move, final long now) {
		Spirit spirit = Spirit.of(hunter);
		boolean steps = move == FlowMove.BACKSTEP || move == FlowMove.FORESIGHT;
		if (steps && now - STEPPED.getOrDefault(hunter.getUUID(), now - FlowRules.REST) < FlowRules.REST - RollService.SLACK
			|| (move == FlowMove.THRUST || move == FlowMove.SILK_FALL) && spirit.level() < 1) {
			return false;
		}
		float breath = cost(hunter, move);
		if (StaminaService.applies(hunter) && !StaminaService.has(hunter, breath) || move == FlowMove.SILK_FALL && !SilkArts.lift(hunter)) {
			return false;
		}
		if (steps) {
			STEPPED.put(hunter.getUUID(), now);
		}
		if (StaminaService.applies(hunter) && breath > 0.0F) {
			StaminaService.spend(hunter, breath);
		}
		if (move == FlowMove.FORESIGHT) {
			SpiritService.set(hunter, spirit.with(-Spirit.FULL));
		} else if (move == FlowMove.SILK_FALL) {
			SpiritService.set(hunter, spirit.duller(now));
		} else if (move.spirit > 0.0F) {
			SpiritService.set(hunter, spirit.with(-move.spirit));
		}
		return true;
	}

	/** The stamina a move takes from this hunter; a plain swing pays for itself as every swing does. */
	public static float cost(final net.minecraft.world.entity.player.Player hunter, final FlowMove move) {
		return move.cuts() ? StrengthPerks.swingCost(hunter, move.stamina) : move.stamina;
	}

	private static void start(final ServerPlayer hunter, final FlowMove move, final int way, final long now) {
		ItemStack weapon = hunter.getMainHandItem();
		Flow flow = new Flow(move, now, way);
		GOING.put(hunter.getUUID(), new Going(flow, weapon.getItem()));
		if (move == FlowMove.LIGHT) {
			return;
		}
		Hands.free(hunter);
		hunter.stopUsingItem();
		hunter.resetAttackStrengthTicker();
		if (move == FlowMove.SHEATHE) {
			TraitSteps.charging(hunter);
		}
		if (move.cuts()) {
			NoiseService.emit(hunter, move.cut.breaks() ? NoiseService.Noise.HEAVY : NoiseService.Noise.SWING);
			if (move.draws()) {
				Scabbards.drew(hunter, weapon);
			}
			if (!life.shizune.mistinn.home.PracticeRounds.at(hunter)) {
				weapon.hurtAndBreak(move.cut.wear() + (move.draws() && Scabbards.rubs(hunter, weapon) ? 1 : 0), hunter, EquipmentSlot.MAINHAND);
			}
		}
		show(hunter, FlowPayloads.BEGUN, move, way);
	}

	/** The blade is let go: heard by everyone but the hunter, whose own game has played it already. */
	private static void loose(final ServerPlayer hunter, final FlowMove move) {
		if (move.cut.breaks()) {
			Voice.effort(hunter);
		}
		Weapons.Profile profile = Weapons.profile(hunter.getMainHandItem());
		if (profile != null) {
			hunter.level().playSound(hunter, hunter.getX(), hunter.getEyeY() - 0.3, hunter.getZ(), profile.swing(), SoundSource.PLAYERS, 0.9F, profile.pitch() * pitch(move));
		}
	}

	/** Lower for a cut with the whole body in it, higher for a flick. */
	public static float pitch(final FlowMove move) {
		return switch (move) {
			case WHIRL, FALL, SILK_FALL -> 0.8F;
			case IAI, IAI_SPIRIT, THRUST -> 1.2F;
			case FALTER -> 0.9F;
			default -> 1.0F;
		};
	}

	private static void tick(final MinecraftServer server) {
		for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
			Going going = GOING.get(hunter.getUUID());
			if (going == null) {
				continue;
			}
			Flow flow = going.flow();
			long now = hunter.level().getGameTime();
			int age = flow.age(now);
			if (age < 0 || age >= flow.move.lasts() + RollService.SLACK) {
				GOING.remove(hunter.getUUID());
				continue;
			}
			if (hunter.getMainHandItem().getItem() != going.weapon() || !FlowRules.wields(hunter) || !holds(hunter, flow)) {
				drop(hunter);
				continue;
			}
			if (flow.move.leaps()) {
				hunter.resetFallDistance();
			}
			int land = flow.move.beat.land();
			if (!flow.loosed && flow.move.cuts() && age >= flow.move.looses()) {
				flow.loosed = true;
				loose(hunter, flow.move);
			}
			// a blow met is met late on a slow line: what it is drawn into waits as long as it may still come
			int late = flow.move == FlowMove.IAI_SPIRIT && flow.met < 0L ? Latency.grace(hunter) : 0;
			if (!flow.landed && land >= 0 && age >= land + late) {
				flow.landed = true;
				FlowBlows.land(hunter, flow, now);
			}
		}
	}

	/** Whether the hunter's body is still the move's own. */
	private static boolean holds(final ServerPlayer hunter, final Flow flow) {
		return !hunter.isDeadOrDying() && !hunter.isPassenger() && !hunter.isFallFlying() && !life.shizune.mistinn.path.Floored.bound(hunter)
			&& !life.shizune.mistinn.enemy.ExecutionService.gripped(hunter) && (flow.move.leaps() || !hunter.isSwimming());
	}

	/** The thrust has bitten: what follows is up off it. */
	static void rise(final ServerPlayer hunter, final Flow thrust, final long now) {
		FlowMove move = FlowMove.FALL;
		if (!FlowRules.able(hunter, move) || StaminaService.applies(hunter) && StaminaService.get(hunter) <= 0.0F) {
			return;
		}
		if (StaminaService.applies(hunter)) {
			StaminaService.spend(hunter, cost(hunter, move));
		}
		SpiritService.set(hunter, Spirit.of(hunter).duller(now));
		start(hunter, move, thrust.way, now);
	}

	/** Something else has the hunter's body: the move is broken off, blow and all. */
	public static void drop(final ServerPlayer hunter) {
		Going going = GOING.remove(hunter.getUUID());
		if (going != null && going.flow().move != FlowMove.LIGHT) {
			show(hunter, FlowPayloads.ENDED, going.flow().move, going.flow().way);
		}
	}

	/** Tells the hunter, and those watching, what has come of a move. */
	static void show(final ServerPlayer hunter, final int what, final FlowMove move, final int way) {
		FlowPayloads.ShowPayload news = new FlowPayloads.ShowPayload(hunter.getId(), what, move.ordinal(), way, Spirit.of(hunter).level());
		tell(hunter, news);
		for (ServerPlayer watcher : PlayerLookup.tracking(hunter)) {
			if (watcher != hunter) {
				tell(watcher, news);
			}
		}
	}

	private static void tell(final ServerPlayer who, final FlowPayloads.ShowPayload news) {
		if (ServerPlayNetworking.canSend(who, FlowPayloads.ShowPayload.TYPE)) {
			ServerPlayNetworking.send(who, news);
		}
	}
}
