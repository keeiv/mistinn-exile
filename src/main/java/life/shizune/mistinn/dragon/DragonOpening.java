package life.shizune.mistinn.dragon;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import life.shizune.mistinn.duel.DuelService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import life.shizune.mistinn.duel.Duel;

/**
 * 開場: two minutes in which a white hill turns out to have been lying there all along. The lamps of the place come on by
 * themselves, their flames leave the wicks and gather over the hill, and it gets up. Every tick here is one of the music's.
 */
final class DragonOpening implements DragonScene {
	/** Where it lies while its tail is across the way in, from the middle of the ground, and which way it faces there. */
	private static final Vec3 ACROSS = new Vec3(18.2, 1.0, 25.0);
	private static final float TURNED = -88.0F;
	/** The ticks on which it is put elsewhere, each while nobody is shown it: to its own place, back across the way, and to its own again. */
	private static final int HILL = 242;
	private static final int BACK = 668;
	private static final int AGAIN = 832;
	/** What it does, and from when. */
	private static final int SLIDES = 705;
	private static final int WAKES = 1154;
	private static final int LOOMS = 1543;
	private static final int BLACK = 1823;
	private static final int KINDLES = 1853;
	private static final int ROARS = 1944;
	private static final int GROWLS = 2106;
	/** The lamps that come on one by one, and when: the first behind whoever has come, the last behind the hill. */
	private static final int[][] LIGHTS = {{365, 29}, {410, 0}, {456, 28}, {486, 1}, {516, 8}, {532, 21}, {547, 9}, {562, 20}, {570, 10}, {577, 19}, {638, 13}, {653, 16}};
	/** The seven whose flames leave them, and when. */
	private static final int[][] LEAVES = {{851, 9}, {911, 20}, {934, 8}, {957, 21}, {972, 0}, {987, 28}, {1003, 13}};
	/** How long a flame takes to rise off its wick and how far, and how long it is on its way from there. */
	private static final int RISES = 30;
	private static final double OVER = 2.3;
	private static final int GOES = 84;
	/** The rest of the ring comes on from the one end of it and the other, a pair at a time, from here on. */
	private static final int CLOSES = 1063;
	private static final double EACH = 3.8;
	/** The ring is lit again by the voice itself, going out from it: from when, and how many ticks a metre. */
	private static final int CARRIES = 1975;
	private static final double SLOW = 1.5;

	private final BlockPos origin = Duel.WHITE_DRAGON.origin;

	@Override
	public void play(final ServerLevel level, final WhiteDragon dragon, final int tick) {
		switch (tick) {
			case -DuelService.LEAD -> {
				this.lies(dragon, true);
				dragon.perform(DragonMove.LAIN);
			}
			case HILL -> this.lies(dragon, false);
			case AGAIN -> {
				this.lies(dragon, false);
				dragon.perform(DragonMove.COILED);
			}
			case BACK -> this.lies(dragon, true);
			case SLIDES -> dragon.perform(DragonMove.TAIL_AWAY);
			case WAKES -> dragon.perform(DragonMove.WAKES);
			case LOOMS -> dragon.perform(DragonMove.LOOMS);
			case BLACK -> {
				dragon.fires().allOut();
				for (int i = 0; i < DragonPlace.RING.size(); i++) {
					DragonPlace.glows(level, this.origin, i, false);
				}
			}
			case KINDLES -> dragon.perform(DragonMove.KINDLES);
			case ROARS -> dragon.perform(DragonMove.ROAR);
			case GROWLS -> dragon.perform(DragonMove.GROWL);
			default -> {
			}
		}
		if (tick < BLACK) {
			this.lamps(level, dragon, tick);
		}
		flares(level, dragon, tick - KINDLES);
		carries(level, dragon, tick - CARRIES);
	}

	private void lies(final WhiteDragon dragon, final boolean across) {
		Vec3 at = across ? Duel.WHITE_DRAGON.centre().add(ACROSS) : Duel.WHITE_DRAGON.foeMark();
		dragon.settle(at, across ? TURNED : Duel.WHITE_DRAGON.foeYaw);
	}

	private void lamps(final ServerLevel level, final WhiteDragon dragon, final int tick) {
		for (int[] each : LIGHTS) {
			if (each[0] == tick) {
				DragonPlace.glows(level, this.origin, each[1], true);
			}
		}
		for (int i = 0; i < LEAVES.length; i++) {
			this.leaves(level, dragon, DragonLamp.values()[i], LEAVES[i][1], tick - LEAVES[i][0]);
		}
		int half = DragonPlace.RING.size() / 2;
		for (int i = 0; i < half; i++) {
			if (tick == CLOSES + (int) (i * EACH)) {
				DragonPlace.glows(level, this.origin, i, true);
				DragonPlace.glows(level, this.origin, DragonPlace.RING.size() - 1 - i, true);
			}
		}
	}

	/** One flame lets go of its wick, goes straight up, stays there a moment, and then goes over to what lies there. */
	private void leaves(final ServerLevel level, final WhiteDragon dragon, final DragonLamp lamp, final int from, final int age) {
		if (age < 0 || age > RISES + GOES) {
			return;
		}
		Vec3i stand = DragonPlace.RING.get(from);
		Vec3 wick = Vec3.atBottomCenterOf(this.origin.offset(stand)).add(0.0, 0.7, 0.0);
		if (age == 0) {
			DragonPlace.glows(level, this.origin, from, false);
			dragon.fires().light(level, lamp, wick);
		}
		GhostFire fire = dragon.fires().at(lamp);
		if (fire == null) {
			return;
		}
		if (age == RISES + GOES) {
			fire.snared(null);
			return;
		}
		Vec3 top = wick.add(0.0, OVER * Mth.smoothstep(Math.min(1.0F, age / (float) RISES)), 0.0);
		double along = Mth.smoothstep(Math.max(0.0F, (age - RISES) / (float) GOES));
		Vec3 home = dragon.lines().home(lamp, dragon.tickCount);
		fire.snared(top.lerp(home, along).add(0.0, Math.sin(along * Math.PI) * 2.6, 0.0));
	}

	/** Its seven are lit out of its own breast, one after another. */
	static void flares(final ServerLevel level, final WhiteDragon dragon, final int since) {
		int which = (since - 44) / 6;
		if (since >= 44 && (since - 44) % 6 == 0 && which < DragonPhase.WHITE.lamps) {
			dragon.fires().light(level, DragonLamp.values()[which], dragon.where("heart"));
		}
	}

	/** Its voice reaches the lamps of the ring, the nearest first, and each comes on as it does. */
	static void carries(final ServerLevel level, final WhiteDragon dragon, final int since) {
		if (since < 0 || since > 120) {
			return;
		}
		BlockPos origin = Duel.WHITE_DRAGON.origin;
		List<Integer> all = new ArrayList<>();
		for (int i = 0; i < DragonPlace.RING.size(); i++) {
			all.add(i);
		}
		all.sort(Comparator.comparingDouble(i -> far(dragon, origin, i)));
		double first = far(dragon, origin, all.getFirst());
		for (int i : all) {
			if ((int) ((far(dragon, origin, i) - first) * SLOW) == since) {
				DragonPlace.glows(level, origin, i, true);
			}
		}
	}

	private static double far(final WhiteDragon dragon, final BlockPos origin, final int which) {
		return Vec3.atCenterOf(origin.offset(DragonPlace.RING.get(which))).distanceTo(dragon.position());
	}
}
