package life.shizune.mistinn.dawn;

import java.util.List;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Channel;
import org.jspecify.annotations.Nullable;

/** How the dawnmane looks just now: what is still on it, how much light there is in its seams, and how it holds itself. */
final class DawnLooks {
	/** The groups its hide's faces come in, by the order the hide has them. */
	private static final List<String> GROUPS = List.of("body", "horn_l", "horn_l_stub", "horn_r", "horn_r_stub", "halo", "tail", "tail_stub", "plate_l", "plate_r", "back", "haunch_l", "haunch_r");
	/** The numbers its lamps have on the hide: the first of its six rows of slits is the hindmost. */
	private static final int EYES = 1;
	private static final int FIRST_ROW = 2;
	private static final int MOUTH = 8;
	private static final int HORNS = 9;
	static final int HALO = 10;
	private static final int PAWS = 11;
	private static final int FUR = 12;
	/** How long it takes to go dark once it is dead, in ticks. */
	private static final float FADES = 230.0F;

	/** All of it that is there when nothing has been broken off it and it burns. */
	static final long WHOLE = group("body") | group("back") | group("haunch_l") | group("haunch_r") | group("plate_l") | group("plate_r") | group("horn_l") | group("horn_r") | group("tail")
		| group("halo");

	private DawnLooks() {
	}

	private static long group(final String name) {
		return 1L << GROUPS.indexOf(name);
	}

	/** The one of two groups that is so: whole or broken. */
	private static long either(final boolean whole, final String one) {
		return group(whole ? one : one + "_stub");
	}

	static long groups(final Dawnmane dawn) {
		long shown = group("body") | group("back") | group("haunch_l") | group("haunch_r");
		shown |= either(!dawn.broken(DawnPart.HORN_LEFT), "horn_l") | either(!dawn.broken(DawnPart.HORN_RIGHT), "horn_r") | either(!dawn.broken(DawnPart.TAIL), "tail");
		shown |= dawn.broken(DawnPart.LEFT_ARM) ? 0L : group("plate_l");
		shown |= dawn.broken(DawnPart.RIGHT_ARM) ? 0L : group("plate_r");
		return shown | (dawn.closed() ? group("halo") : 0L);
	}

	static void lamps(final Dawnmane dawn, final float partial, final float[] into) {
		float alive = dawn.isAlive() ? 1.0F : Math.max(0.0F, 1.0F - (dawn.deathTime + partial) / FADES);
		float now = dawn.tickCount + partial;
		float held = dawn.light();
		boolean burns = dawn.burning();
		float asks = Math.clamp(dawn.body().ask(DawnDress.BURNS), 0.0F, 1.0F);
		into[EYES] = alive * (burns ? 1.0F : 0.75F + 0.25F * asks);
		for (int i = 0; i < DawnEmbers.ALL; i++) {
			// each reach of it lags a little behind the one after it, so that the light is seen to go forward along it
			float beat = 0.5F + 0.5F * (float) Math.sin(now * (burns ? 0.34F : 0.13F) - i * 0.8F);
			float lit = Math.clamp(held - i, 0.0F, 1.0F);
			into[FIRST_ROW + i] = alive * Math.clamp(lit * (0.62F + 0.38F * beat) + asks * 0.5F * Math.max(0.3F, lit), 0.05F, 1.0F);
		}
		float share = held / DawnEmbers.ALL;
		float pulse = 0.5F + 0.5F * (float) Math.sin(now * 0.2F);
		into[MOUTH] = alive * Math.clamp(dawn.body().ask(Channel.JAW) / 34.0F, 0.0F, 1.0F) * (0.25F + 0.75F * share);
		into[HORNS] = alive * Math.clamp(burns ? 0.85F + 0.15F * pulse : share * 0.55F + asks * 0.45F, 0.04F, 1.0F);
		into[HALO] = alive * (0.82F + 0.18F * pulse);
		into[PAWS] = alive * Math.clamp(share * 0.7F + asks * 0.4F, 0.0F, 1.0F);
		// its mane takes it up only while it burns
		into[FUR] = alive * (burns ? 0.62F + 0.24F * pulse : Math.max(0.0F, asks - 0.6F) * share);
	}

	/** How it holds itself, by what it is doing, by whether it has its mind on anybody, and by how much light there is in it. */
	static void bears(final Dawnmane dawn, final Body now, final boolean minding) {
		DawnMove move = dawn.doing();
		now.followThrough = dawn.level().isClientSide() && !move.strikes();
		now.breaths = !dawn.isAlive() ? 3.0F : move == DawnMove.SLEEPS ? 6.0F : dawn.burning() ? 24.0F : 11.0F + dawn.light() * 1.4F;
		DawnFrame.bears(now, move.idle() && !minding ? 0.0F : 0.45F, dawn.burning() ? 0.65F : 0.06F + 0.02F * dawn.light(), move.strikes());
	}

	/** Whether the light that closes the ring over its head is there to be seen: it burns, or it is just about to. */
	static boolean closed(final Dawnmane dawn, final @Nullable DawnMove move, final float moment) {
		return dawn.burning() || move == DawnMove.IGNITE && moment > 1.36F;
	}
}
