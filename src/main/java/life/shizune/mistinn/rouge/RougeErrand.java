package life.shizune.mistinn.rouge;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.registry.RougeSounds;
import life.shizune.mistinn.wits.Lie;
import life.shizune.mistinn.wits.Quarry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 捉迷藏: what it does in a hunt that is not its own. It wants neither the beast nor what is paid for it; it has come to be
 * looked at. It goes to and fro before them and sings, and then there are three of it, and only one of those is there. Whoever
 * lays a hand on that one has found it. Whoever strikes one of the others has it come for them, out of where it really was; and
 * where nobody will play it goes for whoever is watching the wrong one. Found often enough it has had all that it came for.
 * Which of the three it is goes by where they have looked for it before, and nothing of it is drawn by lot.
 */
public final class RougeErrand {
	/** What it is about just now. */
	enum About {
		DANCES, SINGS, HIDES, STANDS, COMES, FOUND, ANSWERS, LEAVES
	}

	/** How far off it goes to and fro. */
	private static final double OFF = 22.0;
	/** How long it does before it sings, and between two times of hiding, and how much sooner for every one there has been, in ticks. */
	private static final int FIRST = 190;
	private static final int BETWEEN = 320;
	private static final int SOONER = 35;
	private static final int SOONEST = 180;
	private static final int PREENS = 70;
	/** How far about somebody they stand, at how many places that could be, how far from the beast, and how long they wait. */
	private static final double ABOUT = 17.0;
	private static final int PLACES = 12;
	private static final double CLEAR = 9.0;
	private static final int WAITS = 190;
	private static final int TURNS_HEAD = 60;
	/** How many moves it comes for somebody with the first time and after that, and how long it is at it at most. */
	private static final int ONE = 1;
	private static final int TWO = 2;
	private static final int STAYS = 230;
	/** How often it has to have been found. */
	private static final int PLEASED = 3;
	/** How long blows of theirs count as one quarrel, how many it puts up with, and for how long it then has no thought for anything else. */
	private static final int QUARREL = 320;
	private static final int PUTS_UP_WITH = 2;
	private static final int MINDS_THEM = 300;
	private static final float SORE = 0.04F;
	/** How long it stays at the most, and with nobody there. */
	private static final int LONGEST = 3600;
	private static final int ALONE = 300;

	private final Rougeveil rouge;
	private final RougeWill will;
	private final Lie lie;
	private @Nullable GreatBeast quarry;
	private About about = About.DANCES;
	private int since;
	private int alone;
	private boolean sung;
	private boolean preened;
	/** How often it has hidden, and how often it has been found. */
	private int hidden;
	private int found;
	/** Where the others of it are to stand, which of the places is its own, by how little of it they see, and how often they have struck what stood at each of those. */
	private List<Vec3> others = List.of();
	private int own;
	private final int[] looked = new int[3];
	private @Nullable Quarry marked;
	private int began;
	private int hits;
	private int hitAt = -QUARREL;
	private float harm;
	private int answers;
	private boolean pleased;

	RougeErrand(final Rougeveil rouge, final RougeWill will, final Lie lie) {
		this.rouge = rouge;
		this.will = will;
		this.lie = lie;
	}

	/** It has come to where this one is being hunted. */
	void after(final GreatBeast beast) {
		this.quarry = beast;
		this.since = this.rouge.tickCount;
	}

	About about() {
		return this.about;
	}

	int found() {
		return this.found;
	}

	/** Whether it has been found as often as it wanted to be. */
	boolean pleased() {
		return this.pleased;
	}

	/** Whether it is only playing: nobody has given it cause to do all that it can. */
	boolean holdsBack() {
		return this.rouge.visiting() && this.about != About.ANSWERS;
	}

	/** The one it is coming for, while it is. */
	@Nullable Quarry marked() {
		return this.about == About.COMES ? this.marked : null;
	}

	private void turns(final About to) {
		this.about = to;
		this.since = this.rouge.tickCount;
	}

	private int been() {
		return this.rouge.tickCount - this.since;
	}

	// ── What is done to it ─────────────────────────────────────────

	/** A hunter has struck it this hard. */
	void struck(final Player by, final float much) {
		if (this.about == About.STANDS) {
			this.isFound(by);
			return;
		}
		int now = this.rouge.tickCount;
		if (now - this.hitAt > QUARREL) {
			this.hits = 0;
			this.harm = 0.0F;
		}
		if (now - this.hitAt > 8) {
			this.hits++;
		}
		this.hitAt = now;
		this.harm += this.about == About.FOUND ? 0.0F : much;
	}

	/** They have found it, and it is beside itself. */
	private void isFound(final Player by) {
		this.found++;
		this.looked[this.own]++;
		this.will.hollows().scatter();
		RougeWill.petals((net.minecraft.server.level.ServerLevel) this.rouge.level(), this.rouge.where("head"), 90, 3.0);
		this.rouge.sounds(RougeSounds.FAILS, 1.15F);
		by.sendOverlayMessage(Component.translatable("message.mistinn.rougeveil.seen").withStyle(ChatFormatting.GOLD));
		this.rouge.perform(RougeMove.SEEN);
		this.turns(About.FOUND);
	}

	/** They have struck one of the others. */
	void fooled(final Player by, final Vec3 at) {
		if (this.about != About.STANDS) {
			return;
		}
		int rank = 0;
		for (int i = 0; i < this.others.size(); i++) {
			if (this.others.get(i).distanceTo(at) < 3.0) {
				rank = i < this.own ? i : i + 1;
			}
		}
		this.looked[rank]++;
		this.comes(this.will.mind().of(by));
	}

	// ── Each tick ──────────────────────────────────────────────────

	/** One tick of it; whether it is at somebody. */
	boolean tick(final @Nullable Quarry foe) {
		if (!this.rouge.isAlive() || this.about == About.LEAVES) {
			return false;
		}
		RougeMove doing = this.rouge.doing();
		this.alone = foe == null ? this.alone + 1 : 0;
		boolean over = this.quarry == null || !this.quarry.isAlive() || this.quarry.isRemoved();
		if ((over || this.pleased || this.rouge.tickCount > LONGEST || this.alone > ALONE) && doing.idle()) {
			this.turns(About.LEAVES);
			this.rouge.leave();
			return false;
		}
		if (foe == null || !foe.known()) {
			if (this.about != About.DANCES && this.about != About.FOUND) {
				this.will.hollows().scatter();
				this.turns(About.DANCES);
			}
			return false;
		}
		if (this.quarrels()) {
			return true;
		}
		return switch (this.about) {
			case DANCES -> this.dances(foe, doing);
			case SINGS -> this.sings(foe, doing);
			case HIDES -> this.hides(foe, doing);
			case STANDS -> this.stands(foe, doing);
			case COMES -> this.isComing(doing);
			case FOUND -> this.composes(doing);
			case ANSWERS -> this.answers(doing);
			case LEAVES -> false;
		};
	}

	/** Whether they have done it enough harm that it will have no more of it. */
	private boolean quarrels() {
		if (this.about == About.ANSWERS || this.about == About.FOUND || this.rouge.tickCount - this.hitAt > QUARREL
			|| this.hits <= PUTS_UP_WITH && this.harm < this.rouge.getMaxHealth() * SORE) {
			return false;
		}
		this.hits = 0;
		this.harm = 0.0F;
		this.answers = this.rouge.tickCount + MINDS_THEM;
		this.will.hollows().scatter();
		this.will.mind().lets(Integer.MAX_VALUE);
		this.will.mind().meets();
		this.turns(About.ANSWERS);
		return true;
	}

	private boolean answers(final RougeMove doing) {
		if (this.rouge.tickCount < this.answers || !doing.idle()) {
			return true;
		}
		this.turns(About.DANCES);
		return false;
	}

	/** To and fro before them, and stopping to see to what it wears. */
	private boolean dances(final Quarry foe, final RougeMove doing) {
		this.rouge.lookAt(foe.who);
		if (doing != RougeMove.NONE) {
			return false;
		}
		int wants = this.hidden == 0 ? FIRST : Math.max(SOONEST, BETWEEN - SOONER * this.hidden);
		if (this.been() > wants) {
			this.preened = false;
			if (!this.sung) {
				this.sung = true;
				this.rouge.aimAt(foe.at().add(0.0, 1.0, 0.0));
				this.rouge.perform(RougeMove.SONG);
				this.turns(About.SINGS);
			} else {
				this.vanishes(foe);
			}
			return false;
		}
		if (!this.preened && this.been() > PREENS && this.been() < wants - RougeMove.PREENS.ticks()) {
			this.preened = true;
			this.rouge.perform(RougeMove.PREENS);
			return false;
		}
		RougeSight sight = RougeSight.of(this.rouge, foe, this.lie, this.rouge.level().getGameTime(), false);
		this.will.mind().steps().goes(sight, OFF, false);
		return false;
	}

	private boolean sings(final Quarry foe, final RougeMove doing) {
		if (doing == RougeMove.NONE) {
			this.vanishes(foe);
		}
		return false;
	}

	// ── Hiding ─────────────────────────────────────────────────────

	/** It is petals, and there are three places about them for it to be at; where there are not two at the least it comes as it is. */
	private void vanishes(final Quarry foe) {
		List<Vec3> places = this.places(foe);
		this.hidden++;
		if (places.size() < 2) {
			this.comes(foe);
			return;
		}
		this.own = 0;
		for (int i = 1; i < places.size(); i++) {
			this.own = this.looked[i] < this.looked[this.own] ? i : this.own;
		}
		List<Vec3> rest = new ArrayList<>(places);
		Vec3 mine = rest.remove(this.own);
		this.others = List.copyOf(rest);
		this.rouge.aimAt(foe.at().add(0.0, 1.0, 0.0));
		this.rouge.perform(RougeMove.VEIL);
		this.will.bound(mine);
		this.turns(About.HIDES);
	}

	/** As many as three places as far apart as they can be about somebody, the one they see least of first. */
	private List<Vec3> places(final Quarry foe) {
		Vec3 them = foe.at();
		Vec3[] round = new Vec3[PLACES];
		for (int i = 0; i < PLACES; i++) {
			double turn = i * Math.PI * 2.0 / PLACES;
			Vec3 at = them.add(Math.sin(turn) * ABOUT, 0.0, Math.cos(turn) * ABOUT);
			float top = this.lie.top(at.x, at.z, them.y);
			Vec3 there = at.with(Direction.Axis.Y, top);
			boolean free = this.quarry == null || this.quarry.position().subtract(there).horizontalDistance() > CLEAR;
			round[i] = !Float.isNaN(top) && Math.abs(top - them.y) < 6.0 && free && this.lie.lands(there) && this.lie.open(there, 1.0) ? there : null;
		}
		List<Vec3> best = new ArrayList<>();
		for (int i = 0; i < PLACES; i++) {
			List<Vec3> some = new ArrayList<>();
			for (int by = 0; by < PLACES; by += PLACES / 3) {
				Vec3 at = round[(i + by) % PLACES];
				if (at != null) {
					some.add(at);
				}
			}
			best = some.size() > best.size() ? some : best;
		}
		best.sort(java.util.Comparator.comparingDouble(each -> watched(foe, each)));
		return best;
	}

	/** How straight somebody is looking at a place: 1 right at it, and less than nothing with their back to it. */
	private static double watched(final Quarry one, final Vec3 place) {
		return one.who.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().dot(place.subtract(one.at()).multiply(1.0, 0.0, 1.0).normalize());
	}

	private boolean hides(final Quarry foe, final RougeMove doing) {
		if (doing == RougeMove.VEIL) {
			if (!this.others.isEmpty() && this.will.hollows().count() == 0 && this.rouge.moment() >= RougeWill.COMES) {
				// all of them at the same moment
				this.will.hollows().stand(this.others, foe.who, WAITS + 60);
			}
			return false;
		}
		if (doing != RougeMove.NONE || this.will.hollows().count() == 0) {
			this.turns(About.DANCES);
			return false;
		}
		this.turns(About.STANDS);
		return false;
	}

	/** They all look at them, and turn their heads alike. */
	private boolean stands(final Quarry foe, final RougeMove doing) {
		this.rouge.lookAt(foe.who);
		if (doing == RougeMove.NONE) {
			this.rouge.walks(0.0F, RougeSteps.yaw(this.rouge.position(), foe.at()), false);
			if (this.been() == TURNS_HEAD) {
				this.rouge.perform(RougeMove.LISTENS);
			}
		}
		if (doing.suffered()) {
			// it has given itself away
			this.will.hollows().scatter();
			this.turns(About.DANCES);
			return false;
		}
		if (this.been() < WAITS || !doing.idle()) {
			return false;
		}
		Quarry worst = foe;
		double most = -9.0;
		for (Quarry each : this.will.mind().all()) {
			if (each.down() || !each.known()) {
				continue;
			}
			double wrong = this.others.stream().mapToDouble(other -> watched(each, other)).max().orElse(0.0) - watched(each, this.rouge.position());
			if (wrong > most) {
				most = wrong;
				worst = each;
			}
		}
		this.comes(worst);
		return true;
	}

	// ── Coming for somebody ────────────────────────────────────────

	private void comes(final @Nullable Quarry one) {
		this.will.hollows().scatter();
		if (one == null) {
			this.turns(About.DANCES);
			return;
		}
		this.marked = one;
		this.will.mind().lets(this.hidden <= 1 ? ONE : TWO);
		this.will.mind().meets();
		this.began = this.will.mind().acts();
		this.turns(About.COMES);
	}

	/** On them for as many moves as it allows itself, and off again. */
	private boolean isComing(final RougeMove doing) {
		int made = this.will.mind().acts() - this.began;
		boolean done = made >= (this.hidden <= 1 ? ONE : TWO) || this.been() > STAYS || this.marked == null || this.marked.down();
		if (doing != RougeMove.NONE || !done) {
			return true;
		}
		this.will.mind().lets(Integer.MAX_VALUE);
		this.marked = null;
		this.turns(About.DANCES);
		return false;
	}

	/** It gathers itself after it has been found; the last time it goes. */
	private boolean composes(final RougeMove doing) {
		if (!doing.idle()) {
			return false;
		}
		this.pleased = this.found >= PLEASED;
		this.hits = 0;
		this.harm = 0.0F;
		this.turns(About.DANCES);
		return false;
	}
}
