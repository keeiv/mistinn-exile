package life.shizune.mistinn.thorn;

import java.util.List;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Channel;
import org.jspecify.annotations.Nullable;

/** How the thorncrown looks just now: what is still on it, which of its thorns are pale and which are black, and what burns. */
final class ThornLooks {
	/** The groups its hide's faces come in, by the order the hide has them. */
	private static final List<String> GROUPS = List.of("body", "crown_l", "crown_l_stub", "crown_r", "crown_r_stub", "tail", "tail_stub", "horns", "horns_stub",
		"ray_l_pale", "ray_l_black", "ray_r_pale", "ray_r_black", "arm_l_pale", "arm_l_black", "arm_r_pale", "arm_r_black",
		"mane_pale", "mane_black", "back_pale", "back_black", "tail_pale", "tail_black", "halo_pale", "halo_black", "plate_l", "plate_r", "relic");
	/** The numbers its lamps have on the hide. */
	private static final int EYES = 1;
	private static final int BREAST = 2;
	private static final int CROWN_LEFT = 3;
	private static final int CROWN_RIGHT = 4;
	private static final int MOUTH = 5;
	private static final int ARM_LEFT = 6;
	private static final int ARM_RIGHT = 7;
	private static final int MANE = 8;
	private static final int TAIL = 9;

	private ThornLooks() {
	}

	private static long group(final String name) {
		return 1L << GROUPS.indexOf(name);
	}

	/** The one of two groups that is so: whole or broken, black or pale. */
	private static long either(final boolean first, final String one, final String two) {
		return group(first ? one : two);
	}

	static long groups(final Thorncrown crown) {
		long shown = group("body") | group("relic");
		boolean left = !crown.broken(ThornPart.LEFT);
		boolean right = !crown.broken(ThornPart.RIGHT);
		boolean tail = !crown.broken(ThornPart.TAIL);
		shown |= either(left, "crown_l", "crown_l_stub") | either(right, "crown_r", "crown_r_stub") | either(tail, "tail", "tail_stub");
		shown |= either(!crown.broken(ThornPart.HEAD), "horns", "horns_stub");
		if (left) {
			shown |= either(crown.hard(ThornQuarter.LEFT_CROWN), "ray_l_black", "ray_l_pale");
		}
		if (right) {
			shown |= either(crown.hard(ThornQuarter.RIGHT_CROWN), "ray_r_black", "ray_r_pale");
		}
		shown |= either(crown.hard(ThornQuarter.LEFT_ARM), "arm_l_black", "arm_l_pale") | either(crown.hard(ThornQuarter.RIGHT_ARM), "arm_r_black", "arm_r_pale");
		boolean back = crown.hard(ThornQuarter.BACK);
		shown |= either(back, "mane_black", "mane_pale") | either(back, "back_black", "back_pale") | either(back, "halo_black", "halo_pale");
		shown |= either(crown.hard(ThornQuarter.TAIL), "tail_black", "tail_pale");
		shown |= crown.broken(ThornPart.LEFT_ARM) ? 0L : group("plate_l");
		return shown | (crown.broken(ThornPart.RIGHT_ARM) ? 0L : group("plate_r"));
	}

	static void lamps(final Thorncrown crown, final float partial, final float[] into) {
		float alive = crown.isAlive() ? 1.0F : Math.max(0.0F, 1.0F - (crown.deathTime + partial) / 190.0F);
		float beat = 0.5F + 0.5F * (float) Math.sin((crown.tickCount + partial) * (crown.angry() ? 0.32F : 0.14F));
		float hard = crown.hardened() / (float) ThornQuarter.COUNT;
		into[EYES] = alive * (0.85F + 0.15F * hard);
		into[BREAST] = alive * (0.12F + 0.5F * hard + (0.1F + 0.2F * hard) * beat);
		into[MOUTH] = alive * Math.clamp(crown.body().ask(Channel.JAW) / 34.0F, 0.0F, 1.0F) * (0.35F + 0.5F * hard);
		into[CROWN_LEFT] = alive * ember(crown, ThornQuarter.LEFT_CROWN, beat);
		into[CROWN_RIGHT] = alive * ember(crown, ThornQuarter.RIGHT_CROWN, beat);
		into[ARM_LEFT] = alive * ember(crown, ThornQuarter.LEFT_ARM, beat);
		into[ARM_RIGHT] = alive * ember(crown, ThornQuarter.RIGHT_ARM, beat);
		into[MANE] = alive * ember(crown, ThornQuarter.BACK, beat);
		into[TAIL] = alive * ember(crown, ThornQuarter.TAIL, beat);
	}

	/** How it holds itself, by what it is doing, by whether it has its mind on anybody, and by what its thorns have come to. */
	static void bears(final Thorncrown crown, final Body now, final @Nullable ThornDress dress, final int told, final boolean minding) {
		ThornMove move = crown.doing();
		int black = crown.hardened();
		now.followThrough = crown.level().isClientSide() && !move.strikes();
		now.breaths = !crown.isAlive() ? 3.0F : 11.0F + black * 1.6F + (crown.angry() ? 5.0F : 0.0F);
		ThornFrame.bears(now, move.lies() ? 0.0F : minding ? 0.36F : 0.1F, move.strikes());
		now.bearing[ThornDress.BRISTLE.ordinal()] = move.lies() || move == ThornMove.MOURN ? 0.0F : 0.25F + 0.08F * black;
		for (int i = 0; dress != null && i < ThornQuarter.COUNT; i++) {
			dress.grown[i] = (told >> i * 3 & 3) / 3.0F;
		}
	}

	/** What has gone hard keeps a little of the heat it did it with, at its edges. */
	private static float ember(final Thorncrown crown, final ThornQuarter quarter, final float beat) {
		return crown.hard(quarter) ? 0.55F + 0.3F * beat : 0.06F;
	}
}
