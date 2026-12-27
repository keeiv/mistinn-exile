package life.shizune.mistinn.home;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

/**
 * What a hunter gets out of a {@link PracticePost}: each blow told as it lands, and once they let up, the round as a whole. Straw
 * wears nothing: while a hunter is at it, their weapon neither blunts nor breaks.
 */
public final class PracticeRounds {
	/** A round is over once nothing has landed for this long, in ticks. */
	public static final int LETS_UP = 60;

	/** One hunter's blows, from the first to the last, on however many posts stand together. */
	static final class Round {
		final Set<UUID> posts = new HashSet<>();
		final long first;
		long last;
		int blows;
		/** What the blow now landing has come to: a sweep through three posts is one blow, and so is an edge with its weight behind it. */
		float blow;
		float total;
		float best;

		Round(final long now) {
			this.first = now;
		}

		void add(final float dealt) {
			this.blow += dealt;
			this.total += dealt;
			this.best = Math.max(this.best, this.blow);
		}

		/** Damage a second, each blow counted with the pause after it; the last blow's pause is taken to be like the others. */
		float rate() {
			return this.blows < 2 || this.last <= this.first ? 0.0F : this.total * 20.0F * (this.blows - 1) / (this.blows * (float) (this.last - this.first));
		}
	}

	private static final Map<UUID, Round> ROUNDS = new HashMap<>();

	private PracticeRounds() {
	}

	/** A blow, a shot, or what burns on after one, has told on this post. */
	static void struck(final PracticePost post, final DamageSource source, final float dealt) {
		long now = post.level().getGameTime();
		if (source.getEntity() instanceof ServerPlayer hunter) {
			Round round = ROUNDS.get(hunter.getUUID());
			if (round == null || now - round.last > LETS_UP) {
				round = new Round(now);
				ROUNDS.put(hunter.getUUID(), round);
			}
			if (round.blows == 0 || now > round.last) {
				round.blows++;
				round.blow = 0.0F;
			}
			round.last = now;
			round.posts.add(post.getUUID());
			round.add(dealt);
			hunter.sendOverlayMessage(Component.translatable("message.mistinn.practice.blow", told(round.blow), round.blows, told(round.total)));
			return;
		}
		for (Round round : ROUNDS.values()) {
			if (round.posts.contains(post.getUUID())) {
				round.total += dealt;
				return;
			}
		}
	}

	private static String told(final float damage) {
		return String.format(Locale.ROOT, "%.1f", damage);
	}

	/** Whether this hunter is at a post just now, and nothing else. */
	public static boolean at(final ServerPlayer hunter) {
		return ROUNDS.containsKey(hunter.getUUID());
	}

	private static void tick(final MinecraftServer server) {
		for (Iterator<Map.Entry<UUID, Round>> each = ROUNDS.entrySet().iterator(); each.hasNext();) {
			Map.Entry<UUID, Round> entry = each.next();
			ServerPlayer hunter = server.getPlayerList().getPlayer(entry.getKey());
			Round round = entry.getValue();
			if (hunter != null && hunter.level().getGameTime() - round.last <= LETS_UP) {
				continue;
			}
			each.remove();
			if (hunter != null && round.blows > 1) {
				hunter.sendOverlayMessage(Component.translatable("message.mistinn.practice.round", round.blows, told(round.total), told(round.best), told(round.rate())));
			}
		}
	}

	public static void init() {
		// a blow on anything alive is the end of practice
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (!(entity instanceof PracticePost) && source.getEntity() instanceof ServerPlayer hunter) {
				ROUNDS.remove(hunter.getUUID());
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(PracticeRounds::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ROUNDS.clear());
	}
}
