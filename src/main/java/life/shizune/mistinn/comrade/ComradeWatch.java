package life.shizune.mistinn.comrade;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.dragon.DragonAlly;
import life.shizune.mistinn.dragon.DragonFalls;
import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.DragonQuarter;
import life.shizune.mistinn.dragon.GhostFire;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.edge.Edge;
import life.shizune.mistinn.grid.QuickUse;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.stamina.StaminaService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What of all that goes on is worth a word: it looks at how things stand with the hunter, the dragon and themselves, and
 * says so as they change. It does nothing but look, and everything said for it is so at the moment it is said.
 */
final class ComradeWatch {
	/** How much of all they have a hunter loses at once for somebody to say something of it. */
	private static final float HARD = 0.15F;
	/** What is left of a hunter's breath when it shows. */
	private static final float SHORT = 15.0F;
	/** A lamp comes from behind that is this near, in seconds, and this far out of the picture. */
	private static final float NEAR = 0.35F;
	private static final float FAR = 1.3F;
	private static final double BEHIND = 0.05;
	/** How far off one that lies on the ground is worth pointing out, how long after it fell, and how near to one that lies in wait it is better left. */
	private static final double WALK = 14.0;
	private static final int LIES = 40;
	private static final double CLEAR = 5.0;
	/** How long somebody goes to the hunter before they say so, and how near to the hunter it is they have to be going. */
	private static final int SETS_OUT = 6;
	private static final double TO = 1.5;
	/** How long into it the lamps of the ground are pointed out to one who has never lit any. */
	private static final int LAMPS = 1400;
	private final ComradeBand band;
	private final Map<ComradeWho, Integer> moves = new EnumMap<>(ComradeWho.class);
	private final Set<ComradeWho> spent = EnumSet.noneOf(ComradeWho.class);
	private final Set<DragonQuarter> broken = EnumSet.noneOf(DragonQuarter.class);
	private DragonFalls.Tally tally = DragonFalls.Tally.NONE;
	private float flesh = -1.0F;
	private boolean tends;
	private boolean winded;
	private boolean dull;
	private boolean reels;
	private boolean flew;
	private boolean went;
	private boolean kept;
	private DragonPhase phase = DragonPhase.WHITE;
	private int lies;
	private int warded;
	private long from;

	ComradeWatch(final ComradeBand band) {
		this.band = band;
	}

	private ComradeVoice voice() {
		return this.band.voice();
	}

	void tick(final long now) {
		if (this.from == 0L) {
			this.from = now;
			this.flesh = this.whole();
		}
		WhiteDragon dragon = this.band.dragon();
		this.fallen(dragon, now);
		if (dragon == null) {
			return;
		}
		this.dragon(dragon, now);
		this.ground(dragon, now);
		if (this.band.standing() != null) {
			this.hunter(dragon, now);
		}
		for (Comrade each : this.band.all()) {
			this.theirs(each, now);
		}
	}

	/** What the hunter has done to it, or because of it. */
	void deed(final LivingEntity by, final DragonAlly.Deed what, final long now) {
		if (by == this.band.hunter()) {
			switch (what) {
				case RETURNS -> this.voice().says(ComradeWord.TURNED, now);
				case PUTS_OUT -> this.voice().says(ComradeWord.SNUFFED, now);
				case MEETS -> this.voice().says(ComradeWord.PARRIED, now);
				default -> {
				}
			}
		}
	}

	// ── The hunter ─────────────────────────────────────────────────

	private float whole() {
		return BodyService.get(this.band.hunter()).total() / (BodyPart.MAX * BodyPart.values().length);
	}

	private void hunter(final WhiteDragon dragon, final long now) {
		ServerPlayer hunter = this.band.hunter();
		float has = this.whole();
		if (this.flesh - has >= HARD) {
			this.voice().says(ComradeWord.HURT, now);
		}
		this.flesh = has;
		DragonOmen omen = DragonOmen.of(dragon);
		// nobody says there is time when there is none
		boolean time = !omen.comes(now) || omen.harm(new ComradeWays.Stand(hunter.position()), now, 1.0) <= 0.0F;
		boolean tending = TreatmentService.active(hunter) || QuickUse.eating(hunter);
		if (tending && !this.tends && time) {
			this.voice().says(ComradeWord.HEALS, now);
		}
		this.tends = tending;
		boolean out = StaminaService.get(hunter) < SHORT;
		if (out && !this.winded) {
			this.voice().says(ComradeWord.BREATH, now);
		}
		this.winded = out;
		ItemStack held = hunter.getMainHandItem();
		boolean blunt = Edge.has(held) && Edge.share(held) < Edge.KEEN;
		if (blunt && (!this.dull || now % 40 == 0)) {
			this.voice().says(ComradeWord.DULL, now);
		}
		this.dull = blunt;
		for (DragonOmen.Flight each : DragonOmen.flights(dragon)) {
			if (each.meant() != hunter || each.fire().state() != GhostFire.State.SENT || each.left() <= NEAR || each.left() >= FAR) {
				continue;
			}
			Vec3 toward = each.fire().position().subtract(hunter.position()).multiply(1.0, 0.0, 1.0).normalize();
			if (toward.dot(hunter.getLookAngle().multiply(1.0, 0.0, 1.0).normalize()) < BEHIND) {
				this.voice().says(ComradeWord.BEHIND, now);
			}
		}
	}

	/** They are down, or up again; and who has to do with it. */
	private void fallen(final @Nullable WhiteDragon dragon, final long now) {
		ServerPlayer hunter = this.band.hunter();
		DragonFalls.Tally is = DragonFalls.of(hunter);
		DragonFalls.Tally was = this.tally;
		this.tally = is;
		if (is.down()) {
			this.flesh = -1.0F;
			if (!was.down()) {
				this.went = false;
			}
			for (Comrade each : this.band.all()) {
				Vec3 to = each.feet.to();
				boolean there = each.move() == ComradeMove.HELP || to != null && to.distanceTo(hunter.position()) < TO;
				if (!this.went && this.band.down() != null && now - is.since() >= SETS_OUT && there && this.band.goes(each)) {
					this.went = true;
					this.voice().says(ComradeWord.GOES, each, now);
				}
				if (dragon != null && DragonOmen.of(dragon).meant == each && DragonOmen.of(dragon).comes(now)) {
					this.voice().says(ComradeWord.DRAWS, each, now);
				}
				if (each.shields() && this.band.aids().wards > this.warded) {
					this.voice().says(ComradeWord.WARDS, each, now);
				}
			}
			this.warded = this.band.aids().wards;
		} else if (was.down()) {
			this.flesh = this.whole();
			Comrade by = this.band.all().stream().filter(each -> each.getId() == was.helper()).findFirst().orElse(null);
			if (is.falls() >= DragonFalls.MAY) {
				this.voice().says(ComradeWord.LAST_FALL, now);
			} else if (by != null) {
				this.voice().says(ComradeWord.LIFTS, by, now);
			} else {
				this.voice().says(ComradeWord.ALONE_UP, now);
			}
		}
	}

	// ── The dragon, and its ground ─────────────────────────────────

	private void dragon(final WhiteDragon dragon, final long now) {
		for (DragonQuarter each : DragonQuarter.values()) {
			if (dragon.broken(each) && this.broken.add(each)) {
				ComradeWord word = switch (each) {
					case HEAD -> ComradeWord.HORN;
					case WING_LEFT, WING_RIGHT -> ComradeWord.WING;
					case TAIL -> ComradeWord.TAIL;
					default -> ComradeWord.SHELL;
				};
				this.voice().says(word, now);
			}
		}
		boolean down = dragon.reeling();
		if (down && !this.reels && !this.band.chord().just(now)) {
			this.voice().says(ComradeWord.REELS, now);
		}
		this.reels = down;
		if (dragon.aloft() && !this.flew) {
			this.flew = true;
			this.voice().says(ComradeWord.FLIES, now);
		}
		DragonPhase is = dragon.phase();
		if (is.ordinal() > this.phase.ordinal()) {
			this.phase = is;
			if (is == DragonPhase.LAST) {
				this.voice().says(ComradeWord.LAST, now);
			} else if (is == DragonPhase.DARK) {
				this.voice().darkens(now);
			}
		}
	}

	private void ground(final WhiteDragon dragon, final long now) {
		ServerPlayer hunter = this.band.hunter();
		boolean keeps = DragonOmen.keeps(dragon) > 0;
		if (keeps && !this.kept) {
			ComradeLog.counts(hunter, ComradeLog.LAMP);
			this.voice().says(ComradeWord.LIT, now);
		}
		this.kept = keeps;
		if (now - this.from > LAMPS && !keeps && now % 40 == 0 && dragon.lampsLeft() > 2 && dragon.phase().ordinal() < DragonPhase.DARK.ordinal() && ComradeLog.times(hunter, ComradeLog.LAMP) == 0) {
			this.voice().says(ComradeWord.POST, now);
		}
		boolean near = DragonOmen.lost(dragon).stream().anyMatch(at -> at.distanceTo(hunter.position()) < WALK
			&& DragonOmen.traps(dragon).stream().noneMatch(trap -> trap.distanceTo(at) < CLEAR));
		this.lies = near && this.band.standing() != null ? this.lies + 1 : 0;
		if (this.lies >= LIES && this.lies % 20 == 0) {
			this.voice().says(ComradeWord.LOST, now);
		}
	}

	// ── Themselves ─────────────────────────────────────────────────

	private void theirs(final Comrade one, final long now) {
		ComradeMove move = one.move();
		Integer before = this.moves.put(one.who(), move == null ? 0 : one.moveStart());
		if (one.kit.needles() == 0 && this.spent.add(one.who())) {
			this.voice().says(ComradeWord.OUT, one, now);
		}
		if (move == null || before != null && before == one.moveStart()) {
			return;
		}
		switch (move) {
			case SILK_SAVE -> this.voice().says(ComradeWord.HAULS, one, now);
			case PLATFORM -> this.voice().says(ComradeWord.PLATFORM, one, now);
			case INJECT, SEW -> this.voice().says(ComradeWord.TENDS, one, now);
			case WHET -> this.voice().says(ComradeWord.WHETS, one, now);
			case DOWN -> this.voice().says(ComradeWord.FELL, one, now);
			case RISE -> this.rises(one, now);
			default -> {
				if (move.kind == ComradeMove.Kind.PLAY && !this.band.chord().sounds()) {
					this.voice().says(ComradeWord.PLAYS, one, now);
				}
			}
		}
	}

	private void rises(final Comrade one, final long now) {
		LivingEntity by = one.falls.helper();
		if (by instanceof Player) {
			this.voice().says(ComradeWord.THANKS, one, now);
		} else if (by instanceof Comrade other) {
			this.voice().says(ComradeWord.HELPED, List.of(one), List.of("comrade.mistinn." + other.who().id), now);
		} else {
			this.voice().says(ComradeWord.RISES, one, now);
		}
	}
}
