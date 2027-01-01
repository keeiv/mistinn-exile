package life.shizune.mistinn.rouge;

import java.util.List;
import life.shizune.mistinn.living.Channel;

/** How the rougeveil looks just now: what is still on it, and where the light in it is. */
final class RougeLooks {
	/** The groups its hide's faces come in, by the order the hide has them. */
	private static final List<String> GROUPS = List.of("body", "crest_l", "crest_l_stub", "crest_r", "crest_r_stub", "mantle", "tail", "tail_stub", "hand_l", "hand_r");
	/** The numbers its lamps have on the hide. */
	private static final int EYES = 1;
	private static final int MOUTH = 2;
	private static final int CREST = 3;
	private static final int THREAD = 4;
	private static final int MANTLE = 5;
	private static final int SLEEVE = 6;
	private static final int TAIL = 7;
	private static final int CLAWS = 8;
	/** How long it takes to go dark once it is dead, in ticks. */
	private static final float FADES = 220.0F;

	/** All of it that is there when nothing has been broken off it. */
	static final long WHOLE = group("body") | group("crest_l") | group("crest_r") | group("mantle") | group("tail") | group("hand_l") | group("hand_r");

	private RougeLooks() {
	}

	private static long group(final String name) {
		return 1L << GROUPS.indexOf(name);
	}

	private static long either(final boolean whole, final String one) {
		return group(whole ? one : one + "_stub");
	}

	static long groups(final Rougeveil rouge) {
		if (rouge.veiled()) {
			return 0L;
		}
		return group("body") | group("hand_l") | group("hand_r") | (rouge.broken(RougePart.MANTLE) ? 0L : group("mantle")) | either(!rouge.broken(RougePart.CREST_LEFT), "crest_l")
			| either(!rouge.broken(RougePart.CREST_RIGHT), "crest_r") | either(!rouge.broken(RougePart.TAIL), "tail");
	}

	/** Its flower is the thing to look at: bright when it means what it is doing, and nearly out while it may still do something else. */
	static void lamps(final Rougeveil rouge, final float partial, final float[] into) {
		float alive = rouge.isAlive() ? 1.0F : Math.max(0.0F, 1.0F - (rouge.deathTime + partial) / FADES);
		float now = rouge.tickCount + partial;
		float open = rouge.opened();
		boolean doubts = rouge.doubts();
		float flower = rouge.means() ? 1.0F : doubts ? 0.02F : 0.24F + 0.5F * open;
		into[EYES] = alive * 0.95F;
		into[MOUTH] = alive * (0.2F + 0.5F * Math.clamp(rouge.body().ask(Channel.JAW) / 24.0F, 0.0F, 1.0F));
		into[CREST] = alive * flower * beat(now, 0.0F);
		into[THREAD] = alive * (rouge.means() ? 1.0F : doubts ? 0.0F : 0.4F + 0.5F * open);
		into[MANTLE] = alive * (0.16F + 0.8F * open) * beat(now, 1.8F);
		into[SLEEVE] = alive * (0.2F + 0.75F * open) * beat(now, 2.4F);
		into[TAIL] = alive * Math.clamp(0.1F + 0.9F * rouge.lit() / RougeTails.ALL, 0.0F, 1.0F) * beat(now, 3.6F);
		into[CLAWS] = alive * 0.35F;
	}

	private static float beat(final float now, final float later) {
		return 0.86F + 0.14F * (float) Math.sin(now * 0.09F - later);
	}
}
