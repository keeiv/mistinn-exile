package life.shizune.mistinn.client.dragon;

import java.util.Map;
import java.util.TreeMap;
import life.shizune.mistinn.dragon.DragonHunt;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.duel.DuelService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The air over the ground the white dragon is met on: clear and cold at first, bluer once it burns, close and black once its
 * lamps are out, and paler toward the end of it. It goes from one to the next slowly, as weather does. Once the dragon is
 * down the mist comes in over everything.
 */
public final class DragonAir {
	/** What the air is like: the colour at the foot of the sky and over head, where things begin to go, and where they are gone. */
	private record Mood(int low, int high, float from, float to) {
		float[] parts() {
			return new float[] {(this.low >> 16 & 255) / 255.0F, (this.low >> 8 & 255) / 255.0F, (this.low & 255) / 255.0F, (this.high >> 16 & 255) / 255.0F,
				(this.high >> 8 & 255) / 255.0F, (this.high & 255) / 255.0F, this.from, this.to};
		}
	}

	private static final Mood WHITE = new Mood(0x1B2733, 0x0B131D, 34.0F, 96.0F);
	private static final Mood LIT = new Mood(0x152A45, 0x091528, 30.0F, 92.0F);
	private static final Mood DARK = new Mood(0x080D14, 0x03060A, 14.0F, 50.0F);
	private static final Mood LAST = new Mood(0x53636E, 0x1E2B38, 30.0F, 100.0F);
	/** Nothing but the one lamp of theirs; the mist that comes in over what lies there; and a little of the morning behind it. */
	private static final Mood NIGHT = new Mood(0x040609, 0x020305, 3.0F, 30.0F);
	private static final Mood OVER = new Mood(0x5F6C74, 0x46535C, 1.0F, 15.0F);
	private static final Mood MORNING = new Mood(0xA3ACAC, 0x7E8F98, 6.0F, 44.0F);
	private static final Mood LEFT = new Mood(0x0E1925, 0x060B12, 8.0F, 58.0F);
	private static final Mood GONE = new Mood(0x070B10, 0x030508, 2.0F, 44.0F);
	private static final Mood BEFORE = new Mood(0x141D27, 0x080E16, 18.0F, 70.0F);
	private static final float SLOW = 0.016F;
	/** What the air comes to, and on which tick of either end, a fight won being counted from when it is seen from outside; what it was as the fight ended is what it comes from. */
	private static final Map<Integer, Mood> WON = new TreeMap<>(Map.of(84, LAST, 196, NIGHT, 244, NIGHT, 400, OVER, 440, OVER, 520, MORNING));
	private static final Map<Integer, Mood> LOST = new TreeMap<>(Map.of(18, LEFT, 240, LEFT, 306, GONE));
	private static final float[] FROM = new float[8];
	private static boolean ending;

	private static @Nullable Mood wanted;
	private static final float[] NOW = new float[8];
	private static final float[] WAS = new float[8];
	private static boolean on;

	private DragonAir() {
	}

	static void tick(final Minecraft mc) {
		Mood next = mood(mc);
		System.arraycopy(NOW, 0, WAS, 0, NOW.length);
		if (next == null) {
			on = false;
			return;
		}
		DuelService.State state = DragonHud.state(mc);
		if (state != null && (state.phase() == DuelService.END || state.phase() == DuelService.RESULT)) {
			ends(state, (int) (mc.level.getGameTime() - state.start()) - (state.outcome() == DuelService.WON ? DragonHunt.SEEN : 0));
			return;
		}
		ending = false;
		float[] to = next.parts();
		boolean begins = !on;
		on = true;
		wanted = next;
		for (int i = 0; i < NOW.length; i++) {
			NOW[i] = begins ? to[i] : Mth.lerp(SLOW, NOW[i], to[i]);
			if (begins) {
				WAS[i] = NOW[i];
			}
		}
	}

	/** Either end has its own air, tick by tick. */
	private static void ends(final DuelService.State state, final int tick) {
		if (!ending) {
			ending = true;
			System.arraycopy(NOW, 0, FROM, 0, NOW.length);
		}
		float[] before = FROM;
		int since = 0;
		for (Map.Entry<Integer, Mood> each : (state.outcome() == DuelService.WON ? WON : LOST).entrySet()) {
			float[] next = each.getValue().parts();
			if (state.phase() == DuelService.END && tick < each.getKey()) {
				float share = Mth.smoothstep(Math.max(0, tick - since) / (float) (each.getKey() - since));
				for (int i = 0; i < NOW.length; i++) {
					NOW[i] = Mth.lerp(share, before[i], next[i]);
				}
				return;
			}
			before = next;
			since = each.getKey();
		}
		System.arraycopy(before, 0, NOW, 0, NOW.length);
	}

	private static @Nullable Mood mood(final Minecraft mc) {
		DuelService.State state = DragonHud.state(mc);
		if (state == null || state.phase() == DuelService.SELECT || state.phase() == DuelService.DEPART) {
			return null;
		}
		WhiteDragon dragon = DragonClient.dragon();
		if (state.phase() == DuelService.ARRIVE || state.phase() == DuelService.INTRO) {
			return BEFORE;
		}
		if (state.phase() == DuelService.END || state.phase() == DuelService.RESULT) {
			return OVER;
		}
		return dragon == null ? wanted : dragon.phase() == DragonPhase.WHITE ? WHITE : dragon.phase() == DragonPhase.LIT ? LIT : dragon.phase() == DragonPhase.DARK ? DARK : LAST;
	}

	private static float at(final int which, final float partial) {
		return Mth.lerp(partial, WAS[which], NOW[which]);
	}

	/** The mist the world is about to be drawn with is the ground's own. */
	public static void fog(final FogData fog, final float partial) {
		if (!on) {
			return;
		}
		float from = at(6, partial);
		float to = at(7, partial);
		fog.environmentalStart = from;
		fog.environmentalEnd = to;
		fog.renderDistanceStart = Math.min(fog.renderDistanceStart, Math.max(from, to - 8.0F));
		fog.renderDistanceEnd = Math.min(fog.renderDistanceEnd, to + 4.0F);
		fog.skyEnd = Math.min(fog.skyEnd, to * 1.6F);
		fog.cloudEnd = Math.min(fog.cloudEnd, to);
		fog.color.set(at(0, partial), at(1, partial), at(2, partial), fog.color.w);
	}

	public static void sky(final SkyRenderState state, final float partial) {
		if (on) {
			state.skyColor = new Vector3f(at(3, partial), at(4, partial), at(5, partial));
		}
	}
}
