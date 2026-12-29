package life.shizune.mistinn.dragon;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import life.shizune.mistinn.registry.DragonSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 黃燈: the lamps of the ground it is met on. Those of the ring burn of themselves as long as it has any use for them. The one
 * at the foot of each pillar is the hunter's: struck, it burns warm for a while, one of them at a time, and whatever lamps of
 * the dragon's hang near are drawn to it and cannot be let go. The dragon knows what is keeping them, and comes to blow it
 * out if it is let; and what it runs into in a rage comes down.
 */
final class DragonGlims {
	/** How long one burns, how long it is before any can be lit again, and how soon the dragon sees that one is, in ticks. */
	private static final int BURNS = 100;
	private static final int AGAIN = 360;
	private static final int SEES = 14;
	/** How near a lamp of its has to hang to be drawn, how many are, and how far off its thread lets it be kept. */
	private static final double DRAWS = 9.0;
	private static final int MOST = 2;
	private static final double KEEPS = 15.0;
	/** How far off it can blow one out, and the moment of the move it is out from. */
	private static final double BLOWS = 17.0;
	private static final float BLOWN = 1.55F;
	/** How far off a pillar's middle its body may be for it to have been the pillar it ran into. */
	private static final double RAN = 9.0;

	private final WhiteDragon dragon;
	private final BlockPos origin;
	private int lit = -1;
	private int since;
	private int again;
	private int time;
	private boolean on;
	/** How many of the ring have gone out since it took their light. */
	private int gone = -1;
	private List<Integer> going = List.of();
	private final List<GhostFire> drawn = new ArrayList<>();

	DragonGlims(final WhiteDragon dragon, final BlockPos origin) {
		this.dragon = dragon;
		this.origin = origin;
	}

	private ServerLevel level() {
		return (ServerLevel) this.dragon.level();
	}

	void begins() {
		this.on = true;
		for (int i = 0; i < DragonPlace.RING.size(); i++) {
			DragonPlace.glows(this.level(), this.origin, i, true);
		}
	}

	void ends(final boolean won) {
		this.on = false;
		this.lets();
	}

	/** One lamp is left burning, the nearest to here, however long it has burnt already. */
	void leaves(final Vec3 near) {
		int nearest = 0;
		for (int i = 1; i < DragonPlace.pillars(); i++) {
			if (this.flame(i).distanceTo(near) < this.flame(nearest).distanceTo(near)) {
				nearest = i;
			}
		}
		if (this.lit != nearest) {
			Vec3 flame = this.flame(nearest);
			this.level().playSound(null, flame.x, flame.y, flame.z, DragonSounds.LAMP_LIT, SoundSource.BLOCKS, 1.0F, 1.0F);
		}
		for (int i = 0; i < DragonPlace.pillars(); i++) {
			DragonPlace.lights(this.level(), this.origin, i, i == nearest);
		}
	}

	/** Has the lamp at this pillar burn, or go out, whatever the hunter does. */
	void burns(final int pillar, final boolean burns) {
		DragonPlace.lights(this.level(), this.origin, pillar, burns);
		Vec3 flame = this.flame(pillar);
		if (!burns) {
			this.level().playSound(null, flame.x, flame.y, flame.z, DragonSounds.LAMP_OUT, SoundSource.BLOCKS, 1.0F, 1.0F);
		}
	}

	/** Where the one that burns does, once the dragon has had time to see it. */
	@Nullable Vec3 burning() {
		return this.lit >= 0 && this.time - this.since >= SEES ? this.flame(this.lit) : null;
	}

	/** How many of the dragon's own it keeps from it. */
	int keeps() {
		return this.drawn.size();
	}

	/** The one that keeps lamps of its from it now, if it is not too far off to be seen to and burns long enough for that to be worth its while. */
	@Nullable Vec3 troubles() {
		Vec3 flame = this.drawn.isEmpty() ? null : this.burning();
		boolean time = this.time - this.since < BURNS - BLOWN * 20.0F - 6;
		return flame != null && time && flame.subtract(this.dragon.position()).horizontalDistance() < BLOWS + 5.0 ? flame : null;
	}

	private Vec3 flame(final int pillar) {
		return Vec3.atCenterOf(this.origin.offset(DragonPlace.lamp(pillar))).add(0.0, 0.3, 0.0);
	}

	/** A hunter has struck or used a lamp here. */
	void touched(final ServerPlayer player, final BlockPos pos) {
		int pillar = DragonPlace.pillarOf(pos.subtract(this.origin));
		if (pillar >= 0 && this.on && this.lit < 0 && this.time >= this.again && !DragonFalls.of(player).down()) {
			this.lit = pillar;
			this.since = this.time;
			this.again = this.time + AGAIN;
			DragonPlace.lights(this.level(), this.origin, pillar, true);
			Vec3 flame = this.flame(pillar);
			this.level().playSound(null, flame.x, flame.y, flame.z, DragonSounds.LAMP_LIT, SoundSource.PLAYERS, 1.0F, 1.0F);
		}
	}

	void tick(final ServerPlayer player) {
		this.time++;
		if (this.lit >= 0) {
			this.burns();
		}
		this.stands();
		this.ring();
	}

	private void burns() {
		Vec3 flame = this.flame(this.lit);
		if (this.dragon.doing() == DragonMove.BLOW_OUT && this.dragon.moment() >= BLOWN && this.reaches(flame) || this.time - this.since >= BURNS) {
			this.out();
			return;
		}
		this.drawn.removeIf(fire -> fire.isRemoved() || !fire.tied() || this.dragon.lampTied(fire.lamp()).distanceTo(flame) > KEEPS);
		List<GhostFire> near = new ArrayList<>();
		for (DragonLamp lamp : DragonLamp.values()) {
			GhostFire fire = this.dragon.fires().at(lamp);
			if (fire != null && fire.state() == GhostFire.State.KEPT && !this.drawn.contains(fire) && fire.middle().distanceTo(flame) < DRAWS) {
				near.add(fire);
			} else if (fire != null && !this.drawn.contains(fire)) {
				fire.snared(null);
			}
		}
		near.sort(Comparator.comparingDouble(fire -> fire.middle().distanceTo(flame)));
		for (GhostFire fire : near) {
			if (this.drawn.size() >= MOST) {
				break;
			}
			this.drawn.add(fire);
		}
		for (int i = 0; i < this.drawn.size(); i++) {
			double round = this.time * 0.06 + i * Math.PI;
			this.drawn.get(i).snared(flame.add(Math.cos(round) * 1.1, 0.7 + i * 0.3, Math.sin(round) * 1.1));
		}
	}

	/** Whether it could blow this out from where it stands. */
	boolean reaches(final Vec3 flame) {
		double[] at = DragonSight.local(this.dragon.position(), this.dragon.getYRot(), flame);
		return at[1] > 4.0 && Math.hypot(at[0], at[1]) < BLOWS && Math.abs(Math.atan2(at[0], at[1])) < 0.9;
	}

	private void out() {
		Vec3 flame = this.flame(this.lit);
		DragonPlace.lights(this.level(), this.origin, this.lit, false);
		this.level().playSound(null, flame.x, flame.y, flame.z, DragonSounds.LAMP_OUT, SoundSource.BLOCKS, 1.0F, 1.0F);
		this.lets();
		this.lit = -1;
	}

	private void lets() {
		this.drawn.forEach(fire -> fire.snared(null));
		this.drawn.clear();
	}

	// ── The pillars ────────────────────────────────────────────────

	/** Whatever it has run into, or brought its weight or its tail across, comes down. */
	private void stands() {
		float ran = this.dragon.ranInto();
		DragonMove move = this.dragon.doing();
		boolean charges = move == DragonMove.CHARGE;
		float[] when = DragonStrikes.when(move);
		boolean strikes = when != null && this.dragon.moment() >= when[0] && this.dragon.moment() <= when[1] + 0.1F && switch (move) {
			case CHARGE, TAIL_ROUND_LEFT, TAIL_ROUND_RIGHT, TAIL_DOWN, REAR_FALL, DROP, GATE -> true;
			default -> false;
		};
		if (!strikes && ran <= 0.0F) {
			return;
		}
		for (int i = 0; i < DragonPlace.pillars(); i++) {
			Vec3 foot = Vec3.atBottomCenterOf(this.origin.offset(DragonPlace.foot(i)));
			boolean met = ran > 0.0F && foot.subtract(this.dragon.position()).horizontalDistance() < RAN;
			boolean stands = !DragonPlace.felled(this.level(), this.origin, i);
			if (stands && (met || strikes && this.sweeps(foot))) {
				if (this.lit == i) {
					this.out();
				}
				DragonPlace.fell(this.level(), this.origin, i);
				this.level().playSound(null, foot.x, foot.y + 4.0, foot.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 3.0F, 0.5F);
				this.dragon.shaken(0.8F);
			}
			if (met && charges && ran > 4.0F) {
				// and it knows better the next time
				this.dragon.will().mind.bumped();
				this.dragon.perform(DragonMove.WALL);
			}
		}
	}

	private boolean sweeps(final Vec3 foot) {
		AABB top = new AABB(foot.add(-1.5, DragonPlace.STUMP + 0.5, -1.5), foot.add(1.5, DragonPlace.TALL, 1.5));
		return this.dragon.spread().stream().anyMatch(top::intersects);
	}

	// ── The ring ───────────────────────────────────────────────────

	/** Once it has gone dark there is no light left in any of them: they go one after another, the nearest to it first. */
	private void ring() {
		if (this.gone < 0 && this.dragon.phase().ordinal() >= DragonPhase.DARK.ordinal()) {
			this.gone = 0;
			Vec3 from = this.dragon.position();
			List<Integer> all = new ArrayList<>();
			for (int i = 0; i < DragonPlace.RING.size(); i++) {
				all.add(i);
			}
			all.sort(Comparator.comparingDouble(i -> Vec3.atCenterOf(this.origin.offset(DragonPlace.RING.get(i))).distanceTo(from)));
			this.going = List.copyOf(all);
		}
		if (this.gone >= 0 && this.gone < this.going.size() && this.time % 2 == 0) {
			DragonPlace.glows(this.level(), this.origin, this.going.get(this.gone++), false);
		}
	}
}
