package life.shizune.mistinn.dragon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.registry.DragonEntities;
import life.shizune.mistinn.registry.DragonSounds;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.flow.Flow;
import life.shizune.mistinn.weapon.flow.FlowBlows;
import life.shizune.mistinn.weapon.flow.FlowService;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The white dragon's lamps, as it keeps count of them: which hang on their threads, which it has let go, which lie about on
 * the ground, and what comes to it when one of them is put out. It holds on the server alone.
 */
public final class DragonFires {
	public static final ResourceKey<DamageType> BURNT = ResourceKey.create(Registries.DAMAGE_TYPE, Mistinn.id("ghost_fire"));
	/** The share of its health that goes with a lamp put out, and the share one struck back at it takes in all. */
	static final float PUT_OUT = 0.01F;
	static final float BROUGHT_BACK = 0.022F;
	/** How wide a burst is, and what it does at the middle and the edge of it. */
	public static final double BURST = 2.25;
	public static final float HARM = 5.0F;
	public static final float EDGE = 1.5F;
	/** The share of a blow on a tied lamp that runs up the thread to the bone. */
	private static final float RUNS = 0.5F;
	/** Two bursts within this many ticks hurt somebody no more than the worse of them would alone. */
	private static final int TOGETHER = 8;
	/** This many struck back at it in one flight bring it down. */
	private static final int BRINGS_DOWN = 2;
	/** How far ahead of a hunter one may be for a swing that began too soon to be meant for it. */
	private static final double AHEAD = 7.0;

	/** What a burst has just done to somebody, and when. */
	private record Burnt(int tick, float harm) {
	}

	private final WhiteDragon dragon;
	private final @Nullable GhostFire[] hung = new GhostFire[DragonLamp.COUNT];
	/** Those that hang on nothing: let go, struck back, on the ground, or in its teeth. */
	private final Set<GhostFire> loose = new LinkedHashSet<>();
	private final Map<UUID, Burnt> burnt = new HashMap<>();
	private final Map<UUID, Float> swings = new HashMap<>();
	private boolean alight;
	private int shot;

	DragonFires(final WhiteDragon dragon) {
		this.dragon = dragon;
	}

	// ── How many there are ─────────────────────────────────────────

	/** Those on their threads. */
	public int hanging() {
		int count = 0;
		for (GhostFire fire : this.hung) {
			count += fire == null ? 0 : 1;
		}
		return count;
	}

	/** All it has any hope of: on their threads, on their way, on the ground or in its teeth. */
	public int count() {
		return this.hanging() + this.loose.size();
	}

	/** How many of those that hang on nothing are doing this. */
	int count(final GhostFire.State state) {
		return (int) this.loose.stream().filter(fire -> fire.state() == state).count();
	}

	/** How many on their threads are swelling to be let go. */
	int swelling() {
		int count = 0;
		for (GhostFire fire : this.hung) {
			count += fire != null && fire.state() == GhostFire.State.READY ? 1 : 0;
		}
		return count;
	}

	@Nullable GhostFire at(final DragonLamp lamp) {
		return this.hung[lamp.ordinal()];
	}

	/** Every one of them, on its thread or off it. */
	List<GhostFire> about() {
		List<GhostFire> all = new ArrayList<>(this.loose);
		for (GhostFire fire : this.hung) {
			if (fire != null) {
				all.add(fire);
			}
		}
		return all;
	}

	Set<GhostFire> loose() {
		return this.loose;
	}

	/** Lights lamps at its empty places, in their order, until it has this many in all. */
	void light(final ServerLevel level, final int upTo) {
		for (DragonLamp lamp : DragonLamp.values()) {
			if (this.count() >= upTo) {
				return;
			}
			if (this.hung[lamp.ordinal()] == null) {
				this.light(level, lamp, this.dragon.lampTied(lamp));
			}
		}
	}

	/** Lights this one here, wherever that is: it goes to its own place from there, or to where something else has it. */
	@Nullable GhostFire light(final ServerLevel level, final DragonLamp lamp, final Vec3 at) {
		GhostFire fire = DragonEntities.GHOST_FIRE.create(level, EntitySpawnReason.TRIGGERED);
		if (fire == null) {
			return null;
		}
		fire.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		fire.belongs(this.dragon, lamp);
		level.addFreshEntity(fire);
		this.hung[lamp.ordinal()] = fire;
		this.alight = true;
		return fire;
	}

	// ── Each tick ──────────────────────────────────────────────────

	void tick() {
		this.loose.removeIf(fire -> fire.isRemoved() || fire.state() == GhostFire.State.OUT);
		int told = 0;
		boolean[] next = new boolean[DragonQuarter.values().length];
		for (DragonLamp lamp : DragonLamp.values()) {
			int at = lamp.ordinal();
			GhostFire fire = this.hung[at];
			if (fire != null && (fire.isRemoved() || fire.state() == GhostFire.State.OUT)) {
				this.hung[at] = null;
				fire = null;
			}
			if (fire == null) {
				continue;
			}
			int quarter = lamp.quarter.ordinal();
			// the first one tied to a quarter is the next to go
			fire.strain(next[quarter] ? 0.0F : this.dragon.wounds().strain(lamp.quarter));
			next[quarter] = true;
			told |= (fire.state() == GhostFire.State.READY ? 2 : 1) << at * 3;
		}
		for (GhostFire fire : this.loose) {
			int at = fire.lamp().ordinal() * 3;
			if ((told >> at & 7) == 0) {
				told |= (fire.state() == GhostFire.State.LOST ? 4 : fire.state() == GhostFire.State.HELD ? 5 : fire.state() == GhostFire.State.LAID ? 6 : 3) << at;
			}
		}
		this.dragon.tellLamps(told);
		this.early();
		if (this.alight && this.count() == 0) {
			this.alight = false;
			this.dragon.emptied();
		}
	}

	/** A hunter who swings a moment before one has come within their reach has swung at it all the same. */
	private void early() {
		for (Player player : this.dragon.level().players()) {
			float at = player.isSwinging() ? player.getSwingAnimation(1.0F) : 0.0F;
			float was = this.swings.getOrDefault(player.getUUID(), 0.0F);
			this.swings.put(player.getUUID(), at);
			if (at <= 0.0F || was > 0.0F && at >= was) {
				continue;
			}
			for (GhostFire fire : this.loose) {
				Vec3 toward = fire.middle().subtract(player.getEyePosition());
				if (fire.state() == GhostFire.State.SENT && toward.lengthSqr() < AHEAD * AHEAD && toward.normalize().dot(player.getLookAngle()) > 0.6) {
					fire.meant(player, player.getLookAngle());
				}
			}
		}
	}

	/** Whether whatever it has let go now only falls: it is down, or it is over. */
	boolean doused() {
		return !this.dragon.isAlive() || this.dragon.doing().down();
	}

	// ── Threads ────────────────────────────────────────────────────

	/** Whether a lamp hangs from this quarter. */
	boolean tied(final DragonQuarter quarter) {
		return this.first(quarter) != null;
	}

	private @Nullable DragonLamp first(final DragonQuarter quarter) {
		for (DragonLamp lamp : DragonLamp.values()) {
			if (lamp.quarter == quarter && this.hung[lamp.ordinal()] != null) {
				return lamp;
			}
		}
		return null;
	}

	/** Parts the thread of the next lamp tied to a quarter; whether there was one. */
	public boolean loosen(final DragonQuarter quarter) {
		DragonLamp lamp = this.first(quarter);
		if (lamp == null) {
			return false;
		}
		GhostFire fire = this.hung[lamp.ordinal()];
		Vec3 out = fire.middle().subtract(this.dragon.position()).multiply(1.0, 0.0, 1.0);
		out = out.lengthSqr() < 1.0E-3 ? this.dragon.getLookAngle().multiply(1.0, 0.0, 1.0) : out;
		fire.snapped(out.normalize().scale(0.16).add(0.0, 0.12, 0.0));
		return true;
	}

	/** Sets the lamp here to swell, and to be let go at someone. */
	boolean send(final DragonLamp lamp, final LivingEntity meant, final boolean seen, final double pace) {
		GhostFire fire = this.hung[lamp.ordinal()];
		if (fire == null || !fire.free()) {
			return false;
		}
		fire.ready(meant, seen, pace);
		return true;
	}

	/** One has left its thread and is on its way. */
	void sent(final GhostFire fire) {
		this.untie(fire);
	}

	/** One has dropped, from its thread or from the end of its way. */
	void lost(final GhostFire fire) {
		this.untie(fire);
	}

	private void untie(final GhostFire fire) {
		for (int i = 0; i < this.hung.length; i++) {
			if (this.hung[i] == fire) {
				this.hung[i] = null;
			}
		}
		this.loose.add(fire);
	}

	/** Shakes one off its thread, to come down here and wait there for somebody. */
	void lay(final GhostFire fire, final Vec3 where) {
		this.untie(fire);
		fire.lay(where);
	}

	/** Whether those that lie in wait may be set off: not while the ground about them has worse in store. */
	boolean wakes() {
		DragonMove move = this.dragon.doing();
		return move != DragonMove.BOW && move != DragonMove.BOW_CLAWS && move != DragonMove.LIGHT_LEFT && move != DragonMove.LIGHT_RIGHT;
	}

	/** Takes one up off the ground in its teeth. */
	void hold(final GhostFire fire) {
		this.untie(fire);
		fire.become(GhostFire.State.HELD);
	}

	/** The one in its teeth. */
	@Nullable GhostFire held() {
		return this.loose.stream().filter(fire -> fire.state() == GhostFire.State.HELD).findFirst().orElse(null);
	}

	/** Ties one to the first of its places that has none; whether there was such a place. */
	boolean tie(final GhostFire fire) {
		for (DragonLamp lamp : DragonLamp.values()) {
			if (this.hung[lamp.ordinal()] == null) {
				this.loose.remove(fire);
				this.hung[lamp.ordinal()] = fire;
				fire.tie(lamp);
				return true;
			}
		}
		return false;
	}

	// ── What becomes of them ───────────────────────────────────────

	/** One has been struck back the way it came. */
	void turned(final GhostFire fire, final LivingEntity by) {
		this.untie(fire);
		this.dragon.turnedBack(by, fire.lamp().quarter);
		this.dragon.will().crowd.heard(by, DragonAlly.Deed.TURNS);
	}

	/** One struck back has come to the dragon itself: it bursts on whatever it met. */
	void cameBack(final ServerLevel level, final GhostFire fire, final Vec3 at, final @Nullable LivingEntity by) {
		this.loose.remove(fire);
		DragonQuarter met = this.dragon.quarterAt(at);
		this.dragon.burnt(level, fire, by, met, BROUGHT_BACK);
		this.dragon.wounds().sore(met);
		if (by != null) {
			this.dragon.will().crowd.heard(by, DragonAlly.Deed.RETURNS);
		}
		level.playSound(null, at.x, at.y, at.z, DragonSounds.FIRE_TURNED_HIT, SoundSource.HOSTILE, 1.0F, 1.0F);
		if (this.dragon.aloft() && ++this.shot >= BRINGS_DOWN) {
			this.shot = 0;
			this.dragon.shotDown(met);
		}
	}

	/** It has left the ground, or come back to it: what was struck back at it before is forgotten. */
	void flies() {
		this.shot = 0;
	}

	/** One bursts here, going this way: whoever is near enough is burnt by it, the nearer the worse. */
	void burst(final ServerLevel level, final GhostFire fire, final Vec3 at, final Vec3 way) {
		this.untie(fire);
		this.loose.remove(fire);
		for (LivingEntity each : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(BURST + 1.0), DragonBlows::harms)) {
			double far = Math.sqrt(each.getBoundingBox().distanceToSqr(at));
			if (far <= BURST) {
				Vec3 away = each.position().subtract(at).multiply(1.0, 0.0, 1.0);
				away = away.lengthSqr() < 1.0E-3 ? way.multiply(1.0, 0.0, 1.0) : away;
				this.burns(level, fire, each, Mth.lerp((float) (far / BURST), HARM, EDGE), away.normalize().scale(0.45).add(0.0, 0.2, 0.0));
			}
		}
	}

	/** Puts out one that lies on the ground: the dragon loses by it, and is sorer where it was tied. */
	void putOut(final ServerLevel level, final GhostFire fire, final @Nullable LivingEntity by) {
		DragonQuarter from = fire.lamp().quarter;
		this.loose.remove(fire);
		fire.goOut();
		this.dragon.wounds().sore(from);
		this.dragon.burnt(level, fire, by, from, PUT_OUT);
		if (by != null) {
			this.dragon.will().crowd.heard(by, DragonAlly.Deed.PUTS_OUT);
		}
	}

	/** Its own light lies on the salt: whatever of its burns low there is drowned in it, and is lost to it like any other. */
	void litUp(final ServerLevel level, final SaltFire light) {
		for (GhostFire fire : List.copyOf(this.loose)) {
			if ((fire.state() == GhostFire.State.LOST || fire.state() == GhostFire.State.LAID) && light.covers(fire.getX(), fire.getZ(), 0.0)
				&& !light.shaded(level, fire, fire.getX(), fire.getY(), fire.getZ())) {
				this.putOut(level, fire, null);
			}
		}
	}

	/** A blow on one that hangs: half of it runs up the thread to the bone. */
	void tugged(final ServerLevel level, final GhostFire fire, final DamageSource source, final float amount) {
		this.dragon.struckAt(level, source, fire.lamp().quarter, amount * RUNS);
	}

	/** What a burst does to somebody. */
	void burns(final ServerLevel level, final GhostFire fire, final LivingEntity victim, final float harm, final Vec3 push) {
		Burnt before = this.burnt.get(victim.getUUID());
		float left = harm;
		if (before != null && this.dragon.tickCount - before.tick() <= TOGETHER) {
			left = harm - before.harm();
			if (left <= 0.0F) {
				return;
			}
		}
		if (Blows.again(level, victim, level.damageSources().source(BURNT, fire, this.dragon), left)) {
			this.burnt.put(victim.getUUID(), new Burnt(this.dragon.tickCount, harm));
			victim.push(push.x, push.y, push.z);
			victim.syncVelocity = true;
			this.dragon.harmed(victim);
			this.dragon.will().mind.met(victim);
		}
	}

	/**
	 * How a hunter meets one that has come to them: {@link ParryService#PARRIED} if it goes back, {@link ParryService#BLOCKED_BLOW} if
	 * it is stopped, {@link #PAST} if they are no longer where it came, or -1 if it bursts on them.
	 */
	private int guard(final ServerPlayer player, final GhostFire fire) {
		if (FlowBlows.evading(player)) {
			Flow flow = FlowService.of(player);
			FlowBlows.met(player, player.damageSources().mobAttack(fire));
			return flow != null && flow.move.cuts() ? ParryService.PARRIED : PAST;
		}
		int met = ParryService.thrown(player, fire.middle());
		// a great blade is broad enough to send it back whenever it is up
		return met == ParryService.BLOCKED_BLOW && WeaponStyle.of(player.getMainHandItem()) == WeaponStyle.CLEAVE ? ParryService.PARRIED : met;
	}

	private static final int PAST = 99;

	/** How somebody it has come to meets one of them. */
	DragonAlly.Meets meets(final LivingEntity met, final GhostFire fire) {
		if (met instanceof DragonAlly ally) {
			return ally.meets(fire);
		}
		if (!(met instanceof ServerPlayer player)) {
			return DragonAlly.Meets.TAKES;
		}
		return switch (RollService.dodging(player) ? PAST : this.guard(player, fire)) {
			case PAST -> DragonAlly.Meets.PAST;
			case ParryService.PARRIED -> DragonAlly.Meets.TURNS;
			case ParryService.BLOCKED_BLOW -> DragonAlly.Meets.STOPS;
			default -> DragonAlly.Meets.TAKES;
		};
	}

	/** Everything it had goes out at once. */
	void allOut() {
		for (GhostFire fire : this.hung) {
			if (fire != null) {
				fire.goOut();
			}
		}
		this.loose.forEach(GhostFire::goOut);
		this.alight = false;
	}

	/** The nearest on the ground that it may take up again, within this many blocks of a place. */
	@Nullable GhostFire nearest(final Vec3 to, final double within) {
		GhostFire best = null;
		double nearest = within * within;
		for (GhostFire fire : this.loose) {
			double far = fire.cooled() ? fire.distanceToSqr(to) : Double.MAX_VALUE;
			if (far < nearest) {
				nearest = far;
				best = fire;
			}
		}
		return best;
	}

	/** Whether this one is any of its. */
	boolean has(final Entity fire) {
		return fire instanceof GhostFire each && each.dragon() == this.dragon;
	}
}
