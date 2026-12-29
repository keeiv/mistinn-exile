package life.shizune.mistinn.comrade;

import java.util.List;
import life.shizune.mistinn.comrade.ComradeMove.Note;
import life.shizune.mistinn.registry.ComradeSounds;
import net.minecraft.sounds.SoundEvent;
import org.jspecify.annotations.Nullable;

/** What there is to be blown on 弒神笛γ: who knows it, the three notes that have to have been struck for it, and how it goes when they blow it. */
public enum ComradeSong {
	/** 銳氣: what a blow does. */
	EDGE("edge", way(ComradeWho.APOSTLE, ComradeSounds.SONG_EDGE_A, Note.LOW, Note.HIGH, Note.LOW)),
	/** 餘響: what a blow leaves behind in a part and on a thread. */
	ECHO("echo", way(ComradeWho.APOSTLE, ComradeSounds.SONG_ECHO_A, Note.MID, Note.MID, Note.LOW)),
	/** 長息: breath, coming back. */
	BREATH("breath", way(ComradeWho.APOSTLE, ComradeSounds.SONG_BREATH_A, Note.HIGH, Note.MID, Note.MID)),
	/** 護肢: arms and legs. */
	LIMB("limb", way(ComradeWho.APOSTLE, ComradeSounds.SONG_LIMB_A, Note.MID, Note.MID, Note.HIGH)),
	/** 不退: the wind of its wings. */
	STAND("stand", way(ComradeWho.APOSTLE, ComradeSounds.SONG_STAND_A, Note.LOW, Note.MID, Note.MID)),
	/** 攻擊＆防禦UP: a little of both. */
	GUARD("guard", way(ComradeWho.CLARE, ComradeSounds.SONG_GUARD_B, Note.LOW, Note.LOW, Note.HIGH), way(ComradeWho.MAREN, ComradeSounds.SONG_GUARD_C, Note.MID, Note.MID, Note.HIGH)),
	/** 省力: breath, going. */
	EASE("ease", way(ComradeWho.CLARE, ComradeSounds.SONG_EASE_B, Note.HIGH, Note.HIGH, Note.LOW), way(ComradeWho.MAREN, ComradeSounds.SONG_EASE_C, Note.LOW, Note.MID, Note.MID)),
	/** The bugs, home sooner. */
	BUG("bug", way(ComradeWho.CLARE, ComradeSounds.SONG_BUG_B, Note.HIGH, Note.HIGH, Note.MID)),
	/** 鏽神的加護: the first blow in a while. */
	GRACE("grace", way(ComradeWho.CLARE, ComradeSounds.SONG_GRACE_B, Note.MID, Note.MID, Note.LOW)),
	/** 弒神屏障γ: a shell that takes a blow, and is gone. */
	WARD("ward", way(ComradeWho.MAREN, ComradeSounds.SONG_WARD_C, Note.LOW, Note.HIGH, Note.HIGH)),
	/** What was lost, a little at a time. */
	MEND("mend", way(ComradeWho.MAREN, ComradeSounds.SONG_MEND_C, Note.HIGH, Note.HIGH, Note.MID));

	/** How long one of them holds, in ticks, and how many of anybody's hold at once. */
	public static final int LASTS = 1200;
	static final int EACH = 2;
	private static final ComradeSong[] ALL = values();
	/** How the two of anybody's are written into one number: which, and until which second, sixteen bits to each. */
	private static final int BITS = 16;
	private static final int SECONDS = 0xFFF;
	private static final int NONE = 15;
	public static final int NOTHING = NONE << 12 | NONE << 12 + BITS;
	public final String id;
	private final List<Way> ways;

	/** How one of them goes about it. */
	private record Way(ComradeWho who, SoundEvent sound, List<Note> notes) {
	}

	ComradeSong(final String id, final Way... ways) {
		this.id = id;
		this.ways = List.of(ways);
	}

	private static Way way(final ComradeWho who, final SoundEvent sound, final Note first, final Note second, final Note third) {
		return new Way(who, sound, List.of(first, second, third));
	}

	private @Nullable Way of(final ComradeWho who) {
		for (Way way : this.ways) {
			if (way.who == who) {
				return way;
			}
		}
		return null;
	}

	/** Whether this one knows it. */
	public boolean knows(final ComradeWho who) {
		return this.of(who) != null;
	}

	/** The notes this one strikes for it. */
	List<Note> notes(final ComradeWho who) {
		return this.of(who).notes;
	}

	/** What is heard when this one blows it. */
	SoundEvent sound(final ComradeWho who) {
		return this.of(who).sound;
	}

	// ── In one number, for whoever draws them ──────────────────────

	/** This one, until that game time, as the first or the second of somebody's, set into what is written there already. */
	static int write(final int into, final int slot, final @Nullable ComradeSong song, final long until) {
		int one = song == null ? NONE << 12 : song.ordinal() << 12 | (int) (until / 20L) & SECONDS;
		return into & ~(0xFFFF << slot * BITS) | one << slot * BITS;
	}

	/** The one written there, or null for none. */
	public static @Nullable ComradeSong read(final int from, final int slot) {
		int which = from >> slot * BITS + 12 & 15;
		return which >= ALL.length ? null : ALL[which];
	}

	/** For how many more seconds the one written there holds. */
	public static int left(final int from, final int slot, final long now) {
		int left = (from >> slot * BITS) - (int) (now / 20L) & SECONDS;
		return left > SECONDS / 2 ? 0 : left;
	}
}
