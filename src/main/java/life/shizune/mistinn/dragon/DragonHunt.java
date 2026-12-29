package life.shizune.mistinn.dragon;

import java.util.List;
import java.util.Set;
import life.shizune.mistinn.boss.PlayerModel;
import life.shizune.mistinn.comrade.ComradeGreat;
import life.shizune.mistinn.comrade.ComradeLog;
import life.shizune.mistinn.comrade.ComradeParty;
import life.shizune.mistinn.comrade.ComradePick;
import life.shizune.mistinn.comrade.ComradeSaid;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelGround;
import life.shizune.mistinn.duel.DuelLevel;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.keeper.LampStandBlock;
import life.shizune.mistinn.path.ApostleMemory;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 正面交鋒 with the white dragon, as far as it goes its own way there: it is not held still like the others but goes through
 * its scenes, the hunter may get up again four times, the ground has lamps of its own, and both ways it can end are seen to
 * the end. There is one such fight at a time.
 */
public final class DragonHunt {
	/** How long its opening is for one who has asked for it again at once, and how long either end of it is, in ticks. */
	public static final int BRIEF = 240;
	/** A fight won is seen in the hunter's own eyes this long, for the last blow is theirs, and from outside after that. */
	public static final int SEEN = 38;
	public static final int WON = SEEN + 580;
	public static final int LOST = 320;
	/** A fight lost goes dark first: the tick everybody is put where its end is seen, and the tick it is seen from. */
	static final int PLACES = 18;
	public static final int DIMS = 26;
	/** The tick of a fight won on which everybody is put where its end is seen, and the one from which nothing lies under the mist any more. */
	private static final int STANDS = 30;
	private static final int GOES = SEEN + 412;
	/** How far south of the middle of its ground it lies then. */
	static final int LAY = -6;
	/** Where a hunter lies then, from the middle of the ground. */
	private static final Vec3 LIES = new Vec3(0.0, 1.0, 10.0);
	/** The ticks on which the lamps at the pillars go out after it. */
	private static final int[] FADES = {260, 274, 288, 302};
	/** What the state of the fight says of an opening that is the short one. */
	public static final int BRIEFLY = 3;
	/** The first lamp it ever lets go at a hunter comes slowly and from the front, this long after it wakes. */
	private static final int TEACHES = 46;
	private static final double SLOWLY = 0.75;

	private static @Nullable DragonHunt now;

	private final WhiteDragon dragon;
	private final DuelLevel level;
	private final boolean briefly;
	private final DragonGlims glims;
	private int fought = -1;
	private @Nullable ComradeParty party;
	private boolean said;
	private boolean stood;
	private boolean gone;

	private DragonHunt(final WhiteDragon dragon, final Duel duel, final DuelLevel level, final boolean briefly) {
		this.dragon = dragon;
		this.level = level;
		this.briefly = briefly;
		this.glims = new DragonGlims(dragon, duel.origin);
	}

	/** The lamps of its ground answer a blow or a touch, and nothing else is done to them. */
	public static void init() {
		DragonFalls.init();
		ComradePick.init();
		ComradeGreat.init();
		ComradeSaid.init();
		ComradeLog.init();
		AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> touches(player, level, hand, pos));
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> touches(player, level, hand, hit.getBlockPos()));
	}

	private static InteractionResult touches(final Player player, final Level level, final InteractionHand hand, final BlockPos pos) {
		if (!level.dimension().equals(DuelGround.KEY) || !(level.getBlockState(pos).getBlock() instanceof LampStandBlock) || !DragonFalls.keeps(player)) {
			return InteractionResult.PASS;
		}
		if (hand == InteractionHand.MAIN_HAND && now != null && player instanceof ServerPlayer hunter && now.dragon.level() == level) {
			now.glims.touched(hunter, pos);
		}
		return InteractionResult.SUCCESS;
	}

	/** The fight going on, if there is one. */
	public static @Nullable DragonHunt now() {
		return now;
	}

	/** How long the opening is that is asked for so. */
	public static int opening(final Duel duel, final int how) {
		return duel == Duel.WHITE_DRAGON && how == BRIEFLY ? BRIEF : duel.opening;
	}

	// ── Its course ─────────────────────────────────────────────────

	/** It has been called to its mark: it lies where its opening finds it. */
	public static void called(final ServerPlayer player, final WhiteDragon dragon, final Duel duel, final DuelLevel level, final boolean briefly) {
		ComradeSaid.hush(player);
		ComradeParty.hardens(dragon, player);
		now = new DragonHunt(dragon, duel, level, briefly);
		dragon.setNoAi(false);
		dragon.setSilent(false);
		dragon.will().on(DragonPlace.field(duel.centre()));
		dragon.will().glims = now.glims;
		DragonScene scene = briefly ? DragonStagings::brief : DragonStagings.opening();
		// whoever looks on sees it from a little later than it is called: every tick of it is one of theirs
		dragon.stages((ground, it, tick) -> scene.play(ground, it, tick - DuelService.LEAD));
	}

	/** Its opening is over, seen or not: it stands ready, with its lamps about it, and waits out the hunter's first breath. */
	public static void begins(final ServerPlayer player, final WhiteDragon dragon) {
		dragon.setNoAi(false);
		dragon.stages(DragonStagings::ready);
		dragon.light(DragonPhase.WHITE.lamps);
		DragonFalls.begins(player);
		if (now != null && now.dragon == dragon) {
			now.fought = 0;
			now.glims.begins();
			now.party = ComradeParty.comes(player, dragon, now.level.taken, now.briefly);
		}
	}

	/** One tick of the fight itself. */
	public static void fights(final ServerPlayer player) {
		DragonFalls.tick(player);
		if (now != null && now.fought >= 0) {
			now.tick(player);
		}
	}

	private void tick(final ServerPlayer player) {
		if (this.fought == this.level.breath) {
			this.dragon.stages(null);
			this.wakes();
		}
		if (this.fought == this.level.breath + TEACHES && this.dragon.doing() == DragonMove.NONE && this.dragon.fires().at(DragonLamp.HORN_LEFT) != null) {
			Vec3 at = player.position();
			this.dragon.lookAt(player);
			this.dragon.will().begins(new DragonAct(DragonMove.SEND_LEFT, player, at, 1.0F, 1.0F, SaltFire.NONE, List.of(new DragonAct.Send(DragonLamp.HORN_LEFT, 3, SLOWLY))));
		}
		this.glims.tick(player);
		this.fought++;
	}

	/** Its mind wakes: how late it sees, how far it thinks ahead and how soon it comes again go by how hard the fight is to be. */
	private void wakes() {
		switch (this.level) {
			case TRIAL -> this.dragon.rouse(6, 1, 1.7F);
			case NIGHTMARE -> this.dragon.rouse(3, 3, 0.75F);
			case VETERAN -> this.dragon.rouse(3, 3, 0.6F);
			default -> this.dragon.rouse(4, 2, 1.0F);
		}
	}

	/** Something has struck a hunter down for good, or would have: whether the fight goes on all the same. */
	public static boolean falls(final ServerPlayer player) {
		return DragonFalls.keeps(player) && DragonFalls.falls(player);
	}

	/** The fight is over: what it made of the hunter is kept, and its end is gone through. */
	public static void ends(final ServerPlayer player, final @Nullable WhiteDragon dragon, final boolean won) {
		if (dragon != null) {
			PlayerModel model = dragon.will().mind.model(player);
			if (model != null) {
				ApostleMemory.keepFoe(player, Duel.WHITE_DRAGON.id, model, won);
			}
			if (!won) {
				dragon.stages(DragonStagings::lost);
			} else if (dragon.doing() == DragonMove.DIES) {
				// it only reels yet: how it goes down is seen from outside
				dragon.perform(DragonMove.STAGGER);
			}
		}
		if (won) {
			DragonFalls.clear(player);
		} else if (!DragonFalls.of(player).down()) {
			// over the wall and away: they lie there all the same
			DragonFalls.falls(player);
		}
		if (now != null) {
			now.fought = -1;
			now.glims.ends(won);
			if (now.party != null) {
				now.party.ended(player, won);
			}
		}
	}

	/** One tick of either end of it. */
	public static void ending(final ServerPlayer player, final boolean won, final int tick) {
		if (now == null) {
			return;
		}
		if (now.party != null) {
			now.party.tick(player);
			if (tick == (won ? STANDS : PLACES)) {
				now.party.leaves(true);
			}
		}
		if (won) {
			if (tick == STANDS) {
				now.stands(player);
			} else if (tick == SEEN) {
				now.dragon.perform(DragonMove.DIES);
			} else if (tick == GOES) {
				now.goes(player);
			}
			return;
		}
		if (tick == PLACES) {
			Vec3 at = Duel.WHITE_DRAGON.centre().add(LIES);
			player.teleportTo(player.level(), at.x, at.y, at.z, Set.of(), Duel.WHITE_DRAGON.hunterYaw, 0.0F, true);
			for (int i = 0; i < DragonPlace.pillars(); i++) {
				now.glims.burns(i, true);
			}
		}
		for (int i = 0; i < FADES.length; i++) {
			if (tick == FADES[i]) {
				now.glims.burns(i, false);
			}
		}
	}

	/** Beaten, it stands up to the hunter once more, and the lamp nearest to them is left burning: there is no other light soon. */
	private void stands(final ServerPlayer player) {
		this.stood = true;
		Vec3 at = Duel.WHITE_DRAGON.hunterMark();
		player.teleportTo(player.level(), at.x, at.y, at.z, Set.of(), Duel.WHITE_DRAGON.hunterYaw, 0.0F, true);
		DragonStagings.beaten(this.dragon);
		this.glims.leaves(at);
	}

	/** Under the mist it is there no longer. Nobody saw it go, and only the shape of it is left in the salt. */
	private void goes(final ServerPlayer player) {
		this.gone = true;
		DragonShape.press(player.level(), Duel.WHITE_DRAGON.origin, LAY);
		this.dragon.discard();
	}

	/** It is over and seen to the end: those who came along say what they have to say to it, once. */
	public static void after(final ServerPlayer player, final boolean won) {
		// not seen to its end, it has ended so all the same
		if (now != null && won && !now.stood) {
			now.stands(player);
		}
		if (now != null && won && !now.gone) {
			now.goes(player);
		}
		if (now != null && now.party != null && !now.said) {
			now.said = true;
			now.party.after(player, won);
		}
	}

	/** A hunter has met a blow of this one's at the last moment: whoever came along with them sees it. */
	public static void met(final ServerPlayer player, final @Nullable Entity by) {
		if (by instanceof WhiteDragon dragon) {
			dragon.will().crowd.heard(player, DragonAlly.Deed.MEETS);
		}
	}

	/** Nothing of it is left: the hunter goes home, or asks for it again. */
	public static void over(final ServerPlayer player) {
		DragonFalls.clear(player);
		if (now != null && now.party != null) {
			now.party.leaves(true);
		}
		now = null;
	}
}
