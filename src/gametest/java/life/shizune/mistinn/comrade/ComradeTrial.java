package life.shizune.mistinn.comrade;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.comrade.ComradeMove.Note;
import life.shizune.mistinn.dragon.DragonQuarter;
import life.shizune.mistinn.dragon.WhiteDragon;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** What is asked of those who come along that only their own package can ask. */
public final class ComradeTrial {
	private ComradeTrial() {
	}

	/** The songs that no blows of whoever knows them ever come to. */
	public static List<String> unheard() {
		List<String> wrong = new ArrayList<>();
		for (ComradeSong song : ComradeSong.values()) {
			boolean known = false;
			for (ComradeWho who : ComradeWho.values()) {
				if (song.knows(who)) {
					known = true;
					if (!comes(who, song.notes(who))) {
						wrong.add(who + " has no way to the notes of " + song);
					}
				}
			}
			if (!known) {
				wrong.add("nobody knows " + song);
			}
		}
		return wrong;
	}

	/** Whether some run of their blows has these three in it, one straight after another. */
	private static boolean comes(final ComradeWho who, final List<Note> notes) {
		Set<List<Note>> seen = new HashSet<>();
		Deque<List<Note>> next = new ArrayDeque<>();
		next.add(List.of());
		while (!next.isEmpty()) {
			List<Note> before = next.poll();
			for (ComradeMove move : ComradeMove.values()) {
				if (move.kind != ComradeMove.Kind.BLOW || !move.fits(who, ComradeArm.HORN)) {
					continue;
				}
				List<Note> then = new ArrayList<>(before);
				for (ComradeMove.Hit hit : move.hits) {
					if (hit.of() == ComradeMove.Of.BLUNT) {
						then.add(move.note(hit));
						while (then.size() > 3) {
							then.removeFirst();
						}
						if (then.equals(notes)) {
							return true;
						}
					}
				}
				if (seen.add(List.copyOf(then))) {
					next.add(List.copyOf(then));
				}
			}
		}
		return false;
	}

	/** One of them blows this to the end, all at once. */
	public static void blown(final Comrade by, final ComradeSong song) {
		by.band().songs().takes(by, song, false);
	}

	public static List<ComradeSong> hold(final Comrade one) {
		return one.band().songs().all();
	}

	public static float taken(final LivingEntity who, final DamageSource source, final BodyPart part, final float damage) {
		return ComradeSongs.taken(who, source, part, damage);
	}

	/** They strike it on this quarter for all they are worth, whatever that comes to: so many times. */
	public static void strikes(final ServerLevel level, final Comrade one, final WhiteDragon dragon, final DragonQuarter quarter, final float amount) {
		ComradeActs.blow(level, one, dragon, quarter, one, amount);
	}

	/** They begin on this song now, wherever they are. */
	public static void plays(final Comrade one, final ComradeSong song) {
		one.horn.begins(song, one.faces());
	}

	public static void begins(final Comrade one, final ComradeMove move) {
		one.begins(move, one.faces());
	}

	/** A hunter uses them. */
	public static void uses(final Comrade one, final ServerPlayer hunter) {
		one.mobInteract(hunter, InteractionHand.MAIN_HAND);
	}

	public static boolean picks(final Comrade one) {
		return one.isPickable();
	}
}
