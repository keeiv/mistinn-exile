package life.shizune.mistinn.duel;

import io.netty.buffer.ByteBuf;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.dragon.DragonFalls;
import life.shizune.mistinn.dragon.DragonHunt;
import life.shizune.mistinn.dragon.GhostFire;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.hunt.BeastMark;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.keeper.Keeper;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.station.StationBarks;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.trial.Bouts;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 正面交鋒: a world of head-on fights, asked for in 神火村 ({@link DuelVillage}). Its one hunter (the world's owner)
 * walks the village between fights; a fight asked for at the board is drummed out, the hunter kitted and stood on
 * their mark while the opening plays, fights, and is brought back whole to the square, win or lose. Nothing of the
 * wider world is kept here: no salt, no achievement, no page of the bestiary, no line in the ledger, and no death
 * (a hunter beaten here has lost, not died). The one thing taken out of it is that one of the hardest challenges was met
 * here ({@link life.shizune.mistinn.trial.TrialBook}).
 */
public final class DuelService {
	/** Between fights, in the village; the opening playing; the fight; and the breath after it, won or lost. */
	public static final int SELECT = 0;
	public static final int INTRO = 1;
	public static final int FIGHT = 2;
	/** How long the other stands still once the fight is on, in ticks, so that the hunter is not struck as the view comes back. */
	public static final int BREATH = 24;
	public static final int RESULT = 3;
	/** Picked, and the hunter stood in the place, but the place is not awake yet: the other is not called until it is. */
	public static final int ARRIVE = 4;
	/** How long a place may take to wake before the fight is called off. */
	public static final int ARRIVE_TICKS = 100;
	/** Asked for at the board: the drum sends the hunter out, and the place is made ready as its last stroke falls. */
	public static final int DEPART = 5;
	/** The fight is over and its end is being gone through: only one of them has one. */
	public static final int END = 6;
	/** How long the sending-off is, and the ticks of it the drum is struck on: slow, then quick. */
	public static final int DEPART_TICKS = 64;
	private static final int[] STROKES = {2, 18, 32, 42, 49, 54};
	/** How a fight ended. */
	public static final int WON = 1;
	public static final int LOST = 2;
	/** The opening begins this long after the fight is picked: the client has the place and the other by then. */
	public static final int LEAD = 12;
	/** How long the breath after a fight is, and how far into it the same fight may be asked for again. */
	public static final int RESULT_TICKS = 90;
	public static final int AGAIN_FROM = 15;
	/** Everything the service puts into a place carries this, and goes with the fight. */
	public static final String FOE = "mistinn.duel_foe";

	/**
	 * Where the hunter's head-on world stands: the phase, which fight, the game time the phase began (the opening's
	 * first tick, the result's first), the other's entity id, how the last fight ended, and how hard it was fought.
	 */
	public record State(int phase, int duel, long start, int foe, int outcome, int level) {
		public static final StreamCodec<ByteBuf, State> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, State::phase,
			ByteBufCodecs.VAR_INT, State::duel,
			ByteBufCodecs.VAR_LONG, State::start,
			ByteBufCodecs.VAR_INT, State::foe,
			ByteBufCodecs.VAR_INT, State::outcome,
			ByteBufCodecs.VAR_INT, State::level,
			State::new);
		public static final State WAITING = new State(SELECT, 0, 0L, -1, 0, DuelLevel.SPAR.ordinal());
	}

	/** Kept in memory only: a world closed mid-fight opens in the village. */
	public static final AttachmentType<State> STATE = Synced.of(AttachmentRegistry.<State>create(Mistinn.id("duel_state"), builder -> builder
		.syncWith(State.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), State.STREAM_CODEC, Synced.Reach.SELF);

	/** The hunter picks a fight from the list, and how hard it is to be fought. */
	public record PickPayload(int duel, int level) implements CustomPacketPayload {
		public static final Type<PickPayload> TYPE = new Type<>(Mistinn.id("duel_pick"));
		public static final StreamCodec<ByteBuf, PickPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, PickPayload::duel,
			ByteBufCodecs.VAR_INT, PickPayload::level,
			PickPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** The hunter asks to be past something: the opening (skipped), the fight (given up), or the breath after it (the same fight again). */
	public record PassPayload(int phase) implements CustomPacketPayload {
		public static final Type<PassPayload> TYPE = new Type<>(Mistinn.id("duel_pass"));
		public static final StreamCodec<ByteBuf, PassPayload> CODEC = ByteBufCodecs.VAR_INT.map(PassPayload::new, PassPayload::phase);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Whether the village has been built since the server started. */
	private static boolean villageBuilt;

	private DuelService() {
	}

	public static void init() {
		VillagePurse.register();
		VillageParcels.register();
		DuelGround.init();
		DuelLoadout.init();
		VillagePeople.init();
		PayloadTypeRegistry.serverboundPlay().register(PickPayload.TYPE, PickPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(PassPayload.TYPE, PassPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(PickPayload.TYPE, (payload, context) -> pick(context.player(), listed(payload.duel()),
			payload.level() >= 0 && payload.level() < DuelLevel.values().length ? DuelLevel.values()[payload.level()] : null));
		ServerPlayNetworking.registerGlobalReceiver(PassPayload.TYPE, (payload, context) -> pass(context.player(), payload.phase()));
		ServerTickEvents.END_SERVER_TICK.register(DuelService::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> villageBuilt = false);
		// outside the fight itself nothing is hurt: not the hunter in the village or through an opening, not the other while it is held
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !practice(entity.level())) {
				return true;
			}
			if (entity instanceof ServerPlayer player) {
				return state(player).phase() == FIGHT && !DragonFalls.safe(player);
			}
			return !(entity instanceof Mob mob) || !mob.entityTags().contains(FOE) || !mob.isNoAi();
		});
		// whatever gets past the body's own reckoning (a fall, the game's own damage): still lost, not died
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (!(entity instanceof ServerPlayer player) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !practice(player.level())) {
				return true;
			}
			beaten(player);
			return false;
		});
	}

	/** The fight a list may ask for by this number: none that is not on it. */
	private static @Nullable Duel listed(final int number) {
		Duel duel = Duel.byIndex(number);
		return duel != null && duel.listed() ? duel : null;
	}

	// ── The one question everything else asks ─────────────────────

	/** Whether this is a world of practice fights, where nothing is kept. */
	public static boolean practice(final @Nullable MinecraftServer server) {
		return server != null && WorldMode.of(server) == WorldMode.DUEL;
	}

	public static boolean practice(final Level level) {
		return practice(level.getServer());
	}

	/**
	 * Asked when a blow would kill: in a world of practice fights it does not. The fight is lost instead, and the
	 * hunter is whole again. Returns whether the hunter was spared.
	 */
	public static boolean spares(final ServerPlayer player) {
		if (!practice(player.level())) {
			return false;
		}
		beaten(player);
		return true;
	}

	public static State state(final ServerPlayer player) {
		return player.getAttachedOrElse(STATE, State.WAITING);
	}

	/** How hard this world's fights are fought just now: its one hunter's pick, or as made. */
	public static DuelLevel level(final MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (server.isSingleplayerOwner(player.nameAndId())) {
				return DuelLevel.byIndex(state(player).level());
			}
		}
		return DuelLevel.SPAR;
	}

	/** What a blow takes from this hunter, times: the level's share in a practice fight, the whole of it anywhere else. */
	public static float taken(final Player player) {
		return player instanceof ServerPlayer hunter && practice(hunter.level()) ? DuelLevel.byIndex(state(hunter).level()).taken : 1.0F;
	}

	// ── Every tick ────────────────────────────────────────────────

	private static void tick(final MinecraftServer server) {
		if (!practice(server)) {
			return;
		}
		ServerLevel ground = server.getLevel(DuelGround.KEY);
		if (ground == null) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (server.isSingleplayerOwner(player.nameAndId())) {
				run(player, ground);
			}
		}
		// the village's people call out as the hunter passes, as the station's do
		if (server.getTickCount() % 5 == 2) {
			for (ServerPlayer player : ground.players()) {
				if (DuelVillage.holds(player.position())) {
					StationBarks.tick(ground, player);
				}
			}
		}
	}

	private static void run(final ServerPlayer player, final ServerLevel ground) {
		State state = player.getAttached(STATE);
		Duel duel = state == null ? null : Duel.byIndex(state.duel());
		if (state == null || duel == null || player.level() != ground) {
			arrive(player, ground);
			return;
		}
		if (player.gameMode() != GameType.SURVIVAL) {
			player.setGameMode(GameType.SURVIVAL);
		}
		long now = ground.getGameTime();
		DuelArena.air(ground, duel, now);
		switch (state.phase()) {
			case INTRO -> {
				Mob foe = foe(ground, state);
				if (foe == null) {
					home(player, ground, 0);
					return;
				}
				long tick = now - state.start();
				if (tick == duel.turn) {
					DuelArena.turn(ground, duel);
				}
				DuelArena.scar(ground, duel, tick);
				if (tick >= DragonHunt.opening(duel, state.outcome())) {
					begin(player, ground, duel, foe);
				}
			}
			case FIGHT -> {
				Mob foe = foe(ground, state);
				if (duel == Duel.WHITE_DRAGON) {
					DragonHunt.fights(player);
				}
				if (foe == null || !foe.isAlive()) {
					finish(player, ground, state, WON);
				} else if (foe.isNoAi() && now - state.start() >= DuelLevel.byIndex(state.level()).breath) {
					foe.setNoAi(false);
					if (foe instanceof GreatBeast) {
						foe.setTarget(player);
					}
				} else if (player.getY() < duel.origin.getY() - 6) {
					// over the rail and into the sea
					finish(player, ground, state, LOST);
				}
			}
			case ARRIVE -> {
				// a place far from the village wakes some ticks after the hunter lands in it; anything put into it before
				// then is put away with it and comes back as another, so the other is called only once it is awake
				if (ground.isPositionEntityTicking(BlockPos.containing(duel.foeMark()))) {
					sweep(ground);
					Mob foe = summon(player, ground, duel, DuelLevel.byIndex(state.level()), state.outcome());
					if (foe == null) {
						home(player, ground, 0);
					} else {
						player.setAttached(STATE, new State(INTRO, state.duel(), now + LEAD, foe.getId(), state.outcome(), state.level()));
					}
				} else if (now - state.start() > ARRIVE_TICKS) {
					home(player, ground, 0);
				}
			}
			case END -> {
				DragonHunt.ending(player, state.outcome() == WON, (int) (now - state.start()));
				if (now - state.start() >= (state.outcome() == WON ? DragonHunt.WON : DragonHunt.LOST)) {
					player.setAttached(STATE, new State(RESULT, state.duel(), now, state.foe(), state.outcome(), state.level()));
				}
			}
			case RESULT -> {
				DragonHunt.after(player, state.outcome() == WON);
				if (now - state.start() >= RESULT_TICKS) {
					home(player, ground, state.outcome());
				}
			}
			case DEPART -> {
				long tick = now - state.start();
				for (int stroke : STROKES) {
					if (tick == stroke) {
						VillageRites.stroke(ground, tick >= STROKES[STROKES.length - 2]);
					}
				}
				if (!DuelVillage.holds(player.position())) {
					arrive(player, ground);
				} else if (tick >= DEPART_TICKS) {
					embark(player, ground, duel, DuelLevel.byIndex(state.level()), 0);
				}
			}
			default -> {
				// the village is the hunter's to walk; the hills round it are not
				if (!DuelVillage.holds(player.position())) {
					arrive(player, ground);
				}
			}
		}
	}

	// ── The fight's course ────────────────────────────────────────

	/**
	 * Asks for a fight in the village, and how hard: the drum sends the hunter out ({@link #DEPART}), and the fight
	 * begins as its last stroke falls. A fight asked for at a level it does not allow is not begun.
	 */
	public static void pick(final ServerPlayer player, final @Nullable Duel duel, final @Nullable DuelLevel level) {
		MinecraftServer server = player.level().getServer();
		ServerLevel ground = server == null ? null : server.getLevel(DuelGround.KEY);
		if (duel == null || level == null || !level.allows(duel) || !level.earned(player, duel) || ground == null
			|| !practice(server) || !server.isSingleplayerOwner(player.nameAndId()) || state(player).phase() != SELECT) {
			return;
		}
		player.setAttached(STATE, new State(DEPART, duel.ordinal(), ground.getGameTime(), -1, 0, level.ordinal()));
	}

	/**
	 * The drum's last stroke: the place is built as new, the hunter kitted and stood where the opening has them first;
	 * the other is called and the opening begins once the place is awake.
	 */
	private static void embark(final ServerPlayer player, final ServerLevel ground, final Duel duel, final DuelLevel level, final int how) {
		sweep(ground);
		DuelArena.build(ground, duel);
		DuelKit.equip(player);
		Vec3 stand = duel.hunterFrom();
		player.teleportTo(ground, stand.x, stand.y, stand.z, Set.of(), duel.hunterYaw, 0.0F, true);
		player.setAttached(STATE, new State(ARRIVE, duel.ordinal(), ground.getGameTime(), -1, how, level.ordinal()));
	}

	/** Stands the other on its mark, as the opening asked for finds it, with the health the level gives it. */
	private static @Nullable Mob summon(final ServerPlayer player, final ServerLevel ground, final Duel duel, final DuelLevel level, final int how) {
		Mob foe = duel.foe().create(ground, EntitySpawnReason.EVENT);
		if (foe == null) {
			return null;
		}
		Vec3 mark = duel.foeMark();
		foe.snapTo(mark.x, mark.y, mark.z, duel.foeYaw, 0.0F);
		foe.setYHeadRot(duel.foeYaw);
		foe.setYBodyRot(duel.foeYaw);
		// it stands where the opening leaves it, and does nothing of its own until then
		foe.setNoAi(true);
		foe.setSilent(true);
		foe.addTag(FOE);
		if (foe instanceof GreatBeast beast && !(foe instanceof WhiteDragon)) {
			// every great beast met here is a 歷戰 one, shown to the hunter by the opening
			beast.setMark(BeastMark.VETERAN);
			beast.mind().introduce();
			beast.mind().tempo(level.beastTempo);
		}
		AttributeInstance health = foe.getAttribute(Attributes.MAX_HEALTH);
		if (health != null && level.health != 1.0F) {
			health.setBaseValue(health.getBaseValue() * level.health);
			foe.setHealth(foe.getMaxHealth());
		}
		if (foe instanceof Keeper keeper) {
			keeper.settle(duel.centre().add(0.0, 1.0, 0.0));
			if (level == DuelLevel.VETERAN) {
				keeper.veteran();
			}
			// 歷戰: whoever it fought here before, it remembers
			keeper.brain().remembers((hunter, model) -> life.shizune.mistinn.path.ApostleMemory.recallFoe(hunter, duel.id, model));
		}
		ground.addFreshEntity(foe);
		if (foe instanceof life.shizune.mistinn.path.RustApostle apostle) {
			apostle.spar(player, level.apostleTaken, level.apostleEarnest, level.ferocity, level.apostleBind, level == DuelLevel.VETERAN);
		} else if (foe instanceof WhiteDragon dragon) {
			DragonHunt.called(player, dragon, duel, level, how == DragonHunt.BRIEFLY);
		}
		return foe;
	}

	/** The hunter asks to be past the opening or the fight. */
	public static void pass(final ServerPlayer player, final int phase) {
		State state = state(player);
		Duel duel = Duel.byIndex(state.duel());
		if (duel == null || state.phase() != phase || !(player.level() instanceof ServerLevel ground) || !practice(ground)) {
			return;
		}
		if (phase == INTRO) {
			Mob foe = foe(ground, state);
			if (foe != null) {
				begin(player, ground, duel, foe);
			}
		} else if (phase == FIGHT) {
			Bouts.headOn(player, duel, DuelLevel.byIndex(state.level()), false);
			home(player, ground, 0);
		} else if (phase == END) {
			player.setAttached(STATE, new State(RESULT, state.duel(), ground.getGameTime(), state.foe(), state.outcome(), state.level()));
		} else if (phase == RESULT && ground.getGameTime() - state.start() >= AGAIN_FROM) {
			again(player, ground, duel, state);
		}
	}

	/** The same fight once more, from the place it ended in: everything as new, and straight to it, without the road or the opening. */
	private static void again(final ServerPlayer player, final ServerLevel ground, final Duel duel, final State state) {
		if (state.outcome() == WON) {
			paid(player, state);
		}
		DuelLevel level = DuelLevel.byIndex(state.level());
		DragonHunt.over(player);
		if (duel == Duel.WHITE_DRAGON || !ground.isPositionEntityTicking(BlockPos.containing(duel.foeMark()))) {
			embark(player, ground, duel, level, duel == Duel.WHITE_DRAGON ? DragonHunt.BRIEFLY : 0);
			return;
		}
		sweep(ground);
		DuelArena.build(ground, duel);
		DuelKit.equip(player);
		Mob foe = summon(player, ground, duel, level, 0);
		if (foe == null) {
			home(player, ground, 0);
		} else {
			begin(player, ground, duel, foe);
		}
	}

	/** The opening is over, played or skipped: the place has turned, both stand on their marks, and the fight is on. */
	private static void begin(final ServerPlayer player, final ServerLevel ground, final Duel duel, final Mob foe) {
		DuelArena.turn(ground, duel);
		Vec3 mark = duel.foeMark();
		foe.snapTo(mark.x, mark.y, mark.z, duel.foeYaw, 0.0F);
		foe.setYHeadRot(duel.foeYaw);
		foe.setYBodyRot(duel.foeYaw);
		// held still a breath longer: the hunter has the first move
		foe.setNoAi(true);
		foe.setSilent(false);
		if (foe instanceof RustApostle apostle) {
			apostle.bind.grace();
		}
		Vec3 stand = duel.hunterMark();
		player.teleportTo(ground, stand.x, stand.y, stand.z, Set.of(), duel.hunterYaw, 0.0F, true);
		player.getInventory().setSelectedSlot(DuelKit.BLADE_SLOT);
		if (foe instanceof WhiteDragon dragon) {
			DragonHunt.begins(player, dragon);
		} else if (foe instanceof GreatBeast beast) {
			// it knows the one it faces from the first, and the fight is kept however soon it ends
			beast.mind().meet(player);
		}
		player.setAttached(STATE, new State(FIGHT, duel.ordinal(), ground.getGameTime(), foe.getId(), 0, state(player).level()));
	}

	/** A blow that would have killed: the fight is lost, and the hunter is whole; or they may get up from it, and it is not. */
	private static void beaten(final ServerPlayer player) {
		State state = state(player);
		if (state.phase() == FIGHT ? DragonHunt.falls(player) : DragonFalls.holds(player)) {
			return;
		}
		if (!DragonFalls.keeps(player)) {
			DuelKit.mend(player);
		}
		if (state.phase() == FIGHT && player.level() instanceof ServerLevel ground) {
			finish(player, ground, state, LOST);
		}
	}

	private static void finish(final ServerPlayer player, final ServerLevel ground, final State state, final int outcome) {
		Duel duel = Duel.values()[state.duel()];
		// asked while the fight is still on: how it was fought is all that leaves this world
		Bouts.headOn(player, duel, DuelLevel.byIndex(state.level()), outcome == WON);
		Mob foe = foe(ground, state);
		if (foe instanceof life.shizune.mistinn.path.RustApostle apostle) {
			// a fight 3412 keeps, however it ended (a death is kept as it happens, and not twice)
			life.shizune.mistinn.path.ApostleMemory.remember(apostle, player, outcome == WON);
		} else if (foe instanceof Keeper keeper && keeper.brain().model(player.getUUID()) instanceof life.shizune.mistinn.boss.PlayerModel model) {
			life.shizune.mistinn.path.ApostleMemory.keepFoe(player, duel.id, model, outcome == WON);
		} else if (duel == Duel.WHITE_DRAGON) {
			DragonHunt.ends(player, foe instanceof WhiteDragon dragon ? dragon : null, outcome == WON);
		} else if (foe instanceof GreatBeast beast && beast.mind().studies(player)) {
			// what it made of the hunter, kept under its kind: the next 歷戰 one of it, here or in the wild, knows them
			beast.mind().keep(player, outcome == WON);
		}
		if (foe != null && foe.isAlive() && duel != Duel.WHITE_DRAGON) {
			// it stands over a beaten hunter and does no more
			foe.setNoAi(true);
			foe.setTarget(null);
		}
		if (!DragonFalls.keeps(player)) {
			DuelKit.mend(player);
		}
		if (outcome == WON) {
			VillagePurse.pay(player, duel, state.level());
		}
		player.setAttached(STATE, new State(duel == Duel.WHITE_DRAGON ? END : RESULT, state.duel(), ground.getGameTime(), state.foe(), outcome, state.level()));
	}

	/** Onto the road in, as a hunter comes to the village: at the world's first tick, and whenever they have left its ground. */
	private static void arrive(final ServerPlayer player, final ServerLevel ground) {
		settle(player, ground);
		player.teleportTo(ground, DuelGround.QUAY.getX() + 0.5, DuelGround.QUAY.getY(), DuelGround.QUAY.getZ() + 0.5, Set.of(), 180.0F, 0.0F, true);
	}

	/** Back to the square from a fight, whole: the drum and the village answer how it went (0 for one given up). */
	private static void home(final ServerPlayer player, final ServerLevel ground, final int outcome) {
		settle(player, ground);
		Vec3 square = DuelVillage.SQUARE;
		player.teleportTo(ground, square.x, square.y, square.z, Set.of(), 180.0F, 0.0F, true);
		VillageRites.welcome(ground, player, outcome);
		if (outcome == WON) {
			paid(player, state(player));
		}
	}

	/** Tells what the village paid for a fight won. */
	private static void paid(final ServerPlayer player, final State won) {
		player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("village.mistinn.paid",
			VillagePurse.worth(Duel.values()[won.duel()], won.level()), VillagePurse.held(player)));
	}

	/** Every place emptied, the village standing and its people in it, the hunter whole and free to ask for a fight. */
	private static void settle(final ServerPlayer player, final ServerLevel ground) {
		State before = state(player);
		sweep(ground);
		raise(ground);
		DragonHunt.over(player);
		DuelKit.mend(player);
		// the last fight and how it went stay on the state for the list to show
		player.setAttached(STATE, new State(SELECT, before.duel(), ground.getGameTime(), -1, before.outcome(), before.level()));
	}

	/**
	 * The village raised while the world is still loading, so the hunter does not stand frozen on the road while it goes up.
	 * Heard from {@link WorldMode} once the world's mode is written down: a world that only carries the ground's data
	 * (an older NeoForge build put it into every new world) is not a head-on world, and gets no village.
	 */
	public static void raise(final MinecraftServer server) {
		if (practice(server) && server.getLevel(DuelGround.KEY) instanceof ServerLevel ground) {
			raise(ground);
		}
	}

	/** Whether the village has gone up since this world was opened, for the game tests. */
	public static boolean raised() {
		return villageBuilt;
	}

	/** The village and its people, once each time the world is opened: before anyone comes, or else as the first one does. */
	private static void raise(final ServerLevel ground) {
		if (!villageBuilt) {
			DuelVillage.build(ground);
			VillagePeople.settle(ground);
			villageBuilt = true;
		}
	}

	/** Empties every place of what a fight left in it: the other and anything it called up, what was dropped, what was thrown. */
	private static void sweep(final ServerLevel ground) {
		for (Duel duel : Duel.values()) {
			double reach = duel.reach() + 8.0;
			AABB place = new AABB(duel.origin).inflate(reach, 48.0, reach);
			for (Entity entity : ground.getEntities((Entity) null, place,
				each -> each instanceof Mob || each instanceof ItemEntity || each instanceof ExperienceOrb || each instanceof Projectile || each instanceof GhostFire)) {
				entity.discard();
			}
		}
	}

	private static @Nullable Mob foe(final ServerLevel ground, final State state) {
		return ground.getEntity(state.foe()) instanceof Mob mob ? mob : null;
	}
}
