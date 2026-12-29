package life.shizune.mistinn.comrade;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.comrade.ComradeMove.Note;
import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.registry.ComradeSounds;
import life.shizune.mistinn.skytow.Skytow;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 弒神笛γ in one pair of hands: which song the hunter would be the better for, how to strike so that its three notes come
 * together, and the blowing of it. What is wanted comes first, and how they fight follows from that.
 */
final class ComradeHorn {
	/** When the breath for it is drawn, and when it is done, in ticks from putting it to their lips. */
	private static final int BLOWS = 9;
	static final int DONE = 66;
	private static final int SHOWN = 9;
	/** What a song has to be worth before anybody works at it, and how little is enough for one that goes with another's. */
	private static final double LEAST = 0.3;
	private static final double LITTLE = 0.12;
	/** One that holds for longer than this is not blown again yet, in ticks. */
	private static final int STILL = 260;
	private static final int NOTES = 3;
	/** The longest it is kept in hand for the sake of a song, by one who has brought something else as well. */
	private static final int KEEPS = 900;
	private static final ComradeSong[] SONGS = ComradeSong.values();
	private final Comrade self;
	private final List<Note> heard = new ArrayList<>();
	private final Set<ComradeSong> ready = EnumSet.noneOf(ComradeSong.class);
	private @Nullable ComradeSong means;
	private @Nullable ComradeSong plays;
	private boolean both;
	/** What they have blown to the end and what was broken off, for the tests. */
	final List<ComradeSong> blown = new ArrayList<>();
	int broken;

	ComradeHorn(final Comrade self) {
		this.self = self;
	}

	// ── What to blow ───────────────────────────────────────────────

	/** What the hunter would be the better for of what they know, as things stand; nothing for what holds still, or is another's to see to. */
	double worth(final ComradeSong song) {
		ComradeBand band = this.self.band();
		if (band == null || !song.knows(this.self.who()) || band.songs().left(song) > STILL || band.songs().theirs(this.self, STILL) >= ComradeSong.EACH) {
			return 0.0;
		}
		for (Comrade other : band.all()) {
			if (other != this.self && !other.fallen() && (other.horn.plays == song || other.horn.means == song && other.who().ordinal() < this.self.who().ordinal())) {
				return 0.0;
			}
		}
		ServerPlayer hunter = band.hunter();
		Body body = BodyService.get(hunter);
		double hurt = 1.0 - Math.min(1.0, body.total() / (BodyPart.MAX * BodyPart.values().length));
		double tired = band.songs().tired();
		return switch (song) {
			case EDGE -> band.songs().holds(ComradeSong.GUARD) ? 0.6 : 0.8;
			case GUARD -> (band.songs().holds(ComradeSong.EDGE) ? 0.5 : 0.7) + 0.4 * hurt;
			case ECHO -> 0.5 + 0.45 * (band.dragon() == null ? 0.0 : DragonOmen.worn(band.dragon()));
			case BREATH -> 0.45 + 0.9 * tired;
			case EASE -> 0.45 + 0.8 * tired;
			case LIMB -> 0.35 + 0.9 * limbs(body);
			// it goes up on its wings between two thirds of its strength and one
			case STAND -> band.dragon() != null && band.dragon().aloft() ? 0.9 : band.dragon() != null && DragonOmen.flies(band.dragon()) ? 0.75 : 0.32;
			case BUG -> 0.4 + 0.5 * away(Skytow.of(hunter));
			case GRACE -> 0.5 + 0.5 * hurt;
			case WARD -> 0.55 + 0.6 * hurt;
			case MEND -> 0.2 + 1.3 * hurt;
		};
	}

	/** How far gone whichever of the hunter's arms and legs is the worst off, 0 to 1. */
	private static double limbs(final Body body) {
		double most = 0.0;
		for (BodyPart part : BodyPart.values()) {
			if (part.isArm() || part.isLeg()) {
				most = Math.max(most, 1.0 - body.get(part) / BodyPart.MAX);
			}
		}
		return Math.min(1.0, most);
	}

	private static double away(final Skytow bugs) {
		int all = bugs.ready() + bugs.away().size();
		return all == 0 ? 0.0 : bugs.away().size() / (double) all;
	}

	/** How much the hunter would be the better for a song, with a horn among what they brought and something else in hand. */
	double calls() {
		double most = 0.0;
		if (this.self.arm() != ComradeArm.HORN && this.self.arms().contains(ComradeArm.HORN)) {
			for (ComradeSong song : SONGS) {
				most = Math.max(most, this.worth(song));
			}
		}
		return most;
	}

	/** Whether there is something yet to be done with it before it is put away. */
	boolean busy() {
		return this.self.arm() == ComradeArm.HORN && this.self.armed() < KEEPS && (this.means != null || this.ready.stream().anyMatch(song -> this.worth(song) >= LEAST));
	}

	/** What they are working at: the best there is for them to do, and held to for as long as it is worth anything. */
	void thinks() {
		if (this.self.arm() != ComradeArm.HORN) {
			this.means = null;
			return;
		}
		if (this.means != null && !this.ready.contains(this.means) && this.worth(this.means) >= LEAST) {
			return;
		}
		this.means = null;
		double most = LEAST;
		for (ComradeSong song : SONGS) {
			// of two as good the one there is less left to strike for
			double worth = this.ready.contains(song) ? 0.0 : this.worth(song);
			worth += worth <= 0.0 ? 0.0 : 0.05 * near(this.heard, song.notes(this.self.who()));
			if (worth > most) {
				most = worth;
				this.means = song;
			}
		}
	}

	/** How many of these notes the last ones struck come to already, from the first of them on. */
	private static int near(final List<Note> heard, final List<Note> notes) {
		for (int many = Math.min(NOTES, heard.size()); many > 0; many--) {
			if (heard.subList(heard.size() - many, heard.size()).equals(notes.subList(0, many))) {
				return many;
			}
		}
		return 0;
	}

	/** How much nearer doing this would bring them to what they are working at, 0 to 1; less than nothing if it takes them further from it. */
	double brings(final ComradeMove move) {
		if (this.means == null || this.self.arm() != ComradeArm.HORN) {
			return 0.0;
		}
		List<Note> notes = this.means.notes(this.self.who());
		List<Note> then = new ArrayList<>(this.heard);
		int before = near(then, notes);
		for (ComradeMove.Hit hit : move.hits) {
			if (hit.of() == ComradeMove.Of.BLUNT) {
				then.add(move.note(hit));
				if (near(then, notes) == NOTES) {
					return 1.0;
				}
			}
		}
		return (near(then, notes) - before) / (double) NOTES;
	}

	/** One of them has been struck: whatever the last three come to is there to be blown. */
	void struck(final Note note) {
		this.heard.add(note);
		while (this.heard.size() > NOTES) {
			this.heard.removeFirst();
		}
		for (ComradeSong song : SONGS) {
			if (song.knows(this.self.who()) && near(this.heard, song.notes(this.self.who())) == NOTES) {
				this.ready.add(song);
			}
		}
	}

	/** Which of those there are the notes for is to be blown now, or null for none. */
	@Nullable ComradeSong best(final long now) {
		if (this.self.arm() != ComradeArm.HORN || this.ready.isEmpty() || this.self.band() == null || this.self.band().songs().blows() != null) {
			return null;
		}
		ComradeSong best = null;
		double most = this.self.band().songs().follows(this.self, now) ? LITTLE : LEAST;
		for (ComradeSong song : this.ready) {
			double worth = this.worth(song);
			if (worth > most) {
				most = worth;
				best = song;
			}
		}
		return best;
	}

	// ── Blowing it ─────────────────────────────────────────────────

	void begins(final ComradeSong song, final Vec3 toward) {
		ComradeMove move = ComradeMove.of(ComradeMove.Kind.PLAY, this.self.who(), ComradeArm.HORN);
		this.self.begins(move, toward);
		this.plays = song;
		this.self.band().songs().begins(this.self);
	}

	/** One tick of it. */
	void tick(final ServerLevel level, final int tick) {
		if (this.plays == null || this.self.band() == null) {
			return;
		}
		if (tick == BLOWS) {
			this.both = this.self.band().songs().sounds(level, this.self, this.plays);
		}
		if (tick > BLOWS && tick < DONE && tick % SHOWN == 0) {
			Vec3 bell = this.self.position().add(this.self.faces().scale(1.6)).add(0.0, 2.7, 0.0);
			level.sendParticles(ParticleTypes.NOTE, bell.x, bell.y, bell.z, 0, (this.plays.ordinal() * 2 + 1) / 24.0, 0.0, 0.0, 1.0);
		}
		if (tick == DONE) {
			this.self.band().songs().takes(this.self, this.plays, this.both);
			this.ready.remove(this.plays);
			this.blown.add(this.plays);
			this.plays = null;
		}
	}

	/** They have it from their lips: too soon, if it was not done. */
	void ends(final int tick) {
		ComradeSong song = this.plays;
		this.plays = null;
		if (song == null || tick < BLOWS || !(this.self.level() instanceof ServerLevel level)) {
			return;
		}
		this.broken++;
		SoundEvent sound = song.sound(this.self.who());
		ClientboundStopSoundPacket stops = new ClientboundStopSoundPacket(sound.location(), SoundSource.NEUTRAL);
		level.players().stream().filter(each -> each.distanceTo(this.self) < 96.0F).forEach(each -> each.connection.send(stops));
		level.playSound(null, this.self, ComradeSounds.HORN_BROKEN, SoundSource.NEUTRAL, 1.0F, 1.0F);
	}

	/** What they are working at, for the tests. */
	@Nullable ComradeSong means() {
		return this.means;
	}
}
