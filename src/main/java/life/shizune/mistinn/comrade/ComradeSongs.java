package life.shizune.mistinn.comrade;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.dragon.DragonQuarter;
import life.shizune.mistinn.dragon.GhostFire;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.registry.ComradeSounds;
import life.shizune.mistinn.stamina.StaminaService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What has been blown and still holds, and what it does for the hunter and for all who came with them. Of two that do the same
 * only the greater tells, and all that makes blows softer comes to no more than so much together.
 */
public final class ComradeSongs {
	private static final float EDGE = 0.1F;
	private static final float GUARD = 0.06F;
	private static final float GUARDED = 0.9F;
	private static final float LIMBS = 0.75F;
	private static final float GRACE = 0.7F;
	private static final int GRACES = 300;
	/** What the shell takes in all, and how long it is until there is another. */
	private static final float WARD = 4.0F;
	private static final int WARDS = 900;
	/** The least that comes through of a blow, whatever holds. */
	private static final float LEAST = 0.7F;
	private static final float BREATH = 1.2F;
	private static final float EASE = 0.88F;
	private static final float BUGS = 0.75F;
	private static final float ECHO = 0.15F;
	private static final int STANDS = 300;
	/** How often a little comes back, how many times for one time it is blown, and how long nothing does after a blow. */
	private static final int MENDS = 100;
	private static final int MENDED = 4;
	private static final int SORE = 80;
	/** What an arrow that went off in a part does for the hunter there, and for how long. */
	private static final float OPENED = 0.1F;
	private static final int OPENS = 120;
	/** How near behind the shield somebody is behind it, and what that is worth. */
	private static final double BEHIND = 3.0;
	private static final float SHIELDED = 0.9F;
	/** How soon after one another has to begin for the two to go together, and how much longer both hold for it. */
	static final int FOLLOWS = 60;
	private static final int LONGER = 300;
	private static final float STEADY = 0.01F;
	private static final Map<UUID, ComradeSongs> HUNTERS = Fleeting.byHunter();

	/** Who blew it, and until when it holds. */
	private record Air(Comrade by, long from, long until) {
	}

	/** What it is good for only every so often, for one of them. */
	private static final class Kept {
		private long grace;
		private long ward;
		private long stand;
		private long hurt;
		private int mended;
	}

	private final ComradeBand band;
	private final ServerPlayer hunter;
	private final Map<ComradeSong, Air> air = new EnumMap<>(ComradeSong.class);
	private final Map<UUID, Kept> kept = new HashMap<>();
	private final Map<DragonQuarter, Long> opened = new EnumMap<>(DragonQuarter.class);
	private @Nullable Comrade blows;
	private @Nullable Comrade last;
	private long ended = -LONGER;
	/** How short of breath the hunter has been lately, 0 to 1. */
	private float tired;

	ComradeSongs(final ComradeBand band, final ServerPlayer hunter) {
		this.band = band;
		this.hunter = hunter;
		HUNTERS.put(hunter.getUUID(), this);
	}

	/** What holds for this one, or null for somebody nothing was ever blown for. */
	private static @Nullable ComradeSongs of(final @Nullable Entity who) {
		if (who instanceof Comrade one) {
			return one.band() == null ? null : one.band().songs();
		}
		return who instanceof ServerPlayer ? HUNTERS.get(who.getUUID()) : null;
	}

	/** It is over, and none of it holds any more. */
	void ends() {
		HUNTERS.remove(this.hunter.getUUID(), this);
		this.air.clear();
	}

	private long now() {
		return this.hunter.level().getGameTime();
	}

	private Kept kept(final Entity who) {
		return this.kept.computeIfAbsent(who.getUUID(), id -> new Kept());
	}

	boolean holds(final ComradeSong song) {
		return this.left(song) > 0;
	}

	/** For how many more ticks it holds. */
	int left(final ComradeSong song) {
		Air there = this.air.get(song);
		return there == null || there.by.isRemoved() ? 0 : (int) Math.max(0L, there.until - this.now());
	}

	/** How many of theirs still hold for longer than this. */
	int theirs(final Comrade by, final int longer) {
		return (int) this.air.entrySet().stream().filter(each -> each.getValue().by == by && this.left(each.getKey()) > longer).count();
	}

	float tired() {
		return this.tired;
	}

	// ── Blowing it ─────────────────────────────────────────────────

	/** Who has the horn at their lips. */
	@Nullable Comrade blows() {
		return this.blows != null && this.blows.move() != null && this.blows.move().kind == ComradeMove.Kind.PLAY ? this.blows : null;
	}

	void begins(final Comrade by) {
		this.blows = by;
	}

	/** Whether somebody else has only just had done: what this one began now would go with it. */
	boolean follows(final Comrade by, final long now) {
		return this.last != null && this.last != by && !this.last.isRemoved() && now - this.ended <= FOLLOWS;
	}

	/** The sound of it goes out: with that of the one before under it, if this is near enough upon that. */
	boolean sounds(final ServerLevel level, final Comrade by, final ComradeSong song) {
		boolean both = this.follows(by, level.getGameTime());
		level.playSound(null, by, song.sound(by.who()), SoundSource.NEUTRAL, 1.0F, 1.0F);
		if (both) {
			level.playSound(null, this.last, ComradeSounds.DUET, SoundSource.NEUTRAL, 1.0F, 1.0F);
		}
		return both;
	}

	/** It has been blown to the end, and holds from here on. */
	void takes(final Comrade by, final ComradeSong song, final boolean both) {
		long now = this.now();
		if (both && this.last != null) {
			this.air.replaceAll((each, there) -> there.by == this.last && there.until > now && now - there.from < LONGER ? new Air(there.by, there.from, there.until + LONGER) : there);
			this.shows(this.last);
		}
		this.air.put(song, new Air(by, now, now + ComradeSong.LASTS + (both ? LONGER : 0)));
		while (this.theirs(by, 0) > ComradeSong.EACH) {
			this.air.entrySet().stream().filter(each -> each.getValue().by == by).min(Map.Entry.comparingByValue((one, two) -> Long.compare(one.from, two.from)))
				.ifPresent(oldest -> this.air.remove(oldest.getKey()));
		}
		if (song == ComradeSong.MEND) {
			this.kept.values().forEach(each -> each.mended = 0);
		}
		this.last = by;
		this.ended = now;
		this.shows(by);
	}

	/** Written on them for whoever sees them. */
	private void shows(final Comrade by) {
		int all = ComradeSong.NOTHING;
		int slot = 0;
		for (Map.Entry<ComradeSong, Air> each : this.air.entrySet()) {
			if (each.getValue().by == by && this.left(each.getKey()) > 0 && slot < ComradeSong.EACH) {
				all = ComradeSong.write(all, slot++, each.getKey(), each.getValue().until);
			}
		}
		by.sings(all);
	}

	// ── What it does ───────────────────────────────────────────────

	/** How much more a blow of this one's does. */
	public static float power(final @Nullable Entity by) {
		ComradeSongs songs = of(by);
		return songs == null ? 1.0F : 1.0F + (songs.holds(ComradeSong.EDGE) ? EDGE : songs.holds(ComradeSong.GUARD) ? GUARD : 0.0F);
	}

	/** What of a blow comes to this one; {@code part} is where it lands, if that is known. */
	public static float taken(final LivingEntity who, final DamageSource source, final @Nullable BodyPart part, final float damage) {
		ComradeSongs songs = of(who);
		return songs == null || damage <= 0.0F || source.getEntity() == null ? damage : songs.comes(who, source, part, damage);
	}

	private float comes(final LivingEntity who, final DamageSource source, final @Nullable BodyPart part, final float damage) {
		long now = this.now();
		Kept kept = this.kept(who);
		kept.hurt = now;
		float share = this.holds(ComradeSong.GUARD) ? GUARDED : 1.0F;
		if (part != null && (part.isArm() || part.isLeg()) && this.holds(ComradeSong.LIMB)) {
			share *= LIMBS;
		}
		if (this.holds(ComradeSong.GRACE) && now >= kept.grace) {
			kept.grace = now + GRACES;
			share *= GRACE;
		}
		if (source.getSourcePosition() != null && this.behind(who, source.getSourcePosition())) {
			share *= SHIELDED;
		}
		float comes = damage * Math.max(LEAST, share);
		if (this.holds(ComradeSong.WARD) && now >= kept.ward && !(source.getDirectEntity() instanceof GhostFire)) {
			kept.ward = now + WARDS;
			// a touch of it always comes through, for all that a blow sets going
			comes = Math.max(0.01F, comes - WARD);
			if (who.level() instanceof ServerLevel level) {
				level.playSound(null, who.blockPosition(), ComradeSounds.HORN_SET, SoundSource.NEUTRAL, 1.0F, 1.5F);
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, who.getX(), who.getY() + 1.0, who.getZ(), 18, 0.5, 0.7, 0.5, 0.1);
			}
		}
		return comes;
	}

	/** One of theirs has been hurt, wherever it was: an arm or a leg is spared as much as a hunter's would have been. */
	static void spares(final Comrade who, final Body before) {
		ComradeSongs songs = of(who);
		if (songs == null || !songs.holds(ComradeSong.LIMB)) {
			return;
		}
		for (BodyPart part : BodyPart.values()) {
			float lost = before.get(part) - who.flesh.body().get(part);
			if (lost > 0.0F && (part.isArm() || part.isLeg())) {
				who.flesh.set(who, part, who.flesh.body().get(part) + lost * (1.0F - LIMBS));
			}
		}
	}

	/** Whether there is a shield of theirs between this one and where it came from. */
	private boolean behind(final LivingEntity who, final Vec3 from) {
		Vec3 toward = from.subtract(who.position()).multiply(1.0, 0.0, 1.0).normalize();
		for (Comrade each : this.band.all()) {
			Vec3 off = each.position().subtract(who.position()).multiply(1.0, 0.0, 1.0);
			if (each != who && !each.fallen() && !each.isRemoved() && each.arm() == ComradeArm.SHIELD && off.length() < BEHIND && off.normalize().dot(toward) > 0.6) {
				return true;
			}
		}
		return false;
	}

	/** What something costs this one in breath. */
	public static float spends(final LivingEntity who, final float cost) {
		ComradeSongs songs = of(who);
		return songs != null && songs.holds(ComradeSong.EASE) ? cost * EASE : cost;
	}

	/** At what pace breath comes back to this one. */
	public static float breathes(final LivingEntity who, final float rate) {
		ComradeSongs songs = of(who);
		return songs != null && songs.holds(ComradeSong.BREATH) ? rate * BREATH : rate;
	}

	/** For how long a bug of this one's is away. */
	public static int rests(final LivingEntity who, final int ticks) {
		ComradeSongs songs = of(who);
		return songs != null && songs.holds(ComradeSong.BUG) ? Math.round(ticks * BUGS) : ticks;
	}

	/** Whether the wind of its wings goes by this one, this time. */
	public static boolean stands(final LivingEntity who) {
		ComradeSongs songs = of(who);
		if (songs == null || !songs.holds(ComradeSong.STAND) || songs.now() < songs.kept(who).stand) {
			return false;
		}
		songs.kept(who).stand = songs.now() + STANDS;
		return true;
	}

	/** How much more of a blow stays in this part of the dragon, and on what is tied there. */
	float gathers(final DragonQuarter quarter) {
		boolean open = this.opened.getOrDefault(quarter, Long.MIN_VALUE) > this.now();
		return 1.0F + (this.holds(ComradeSong.ECHO) ? ECHO : 0.0F) + (open ? OPENED : 0.0F);
	}

	/** An arrow has gone off in this part of it. */
	void opens(final DragonQuarter quarter) {
		this.opened.put(quarter, this.now() + OPENS);
	}

	/** One tick of all of it. */
	void tick(final long now) {
		this.tired += (1.0F - StaminaService.get(this.hunter) / Math.max(1.0F, StaminaService.max(this.hunter)) - this.tired) * STEADY;
		if (now % MENDS != 0L || !this.holds(ComradeSong.MEND)) {
			return;
		}
		if (this.band.standing() != null && this.mends(this.hunter, now)) {
			BodyService.heal(this.hunter, 1.0F);
		}
		for (Comrade each : this.band.all()) {
			if (!each.fallen() && this.mends(each, now)) {
				each.flesh.inject(BodyService.DAMAGE_SCALE);
			}
		}
	}

	private boolean mends(final LivingEntity who, final long now) {
		Kept kept = this.kept(who);
		boolean whole = who instanceof Comrade ? who.getHealth() >= who.getMaxHealth() : BodyService.get(this.hunter).total() >= BodyPart.MAX * BodyPart.values().length;
		if (whole || kept.mended >= MENDED || now - kept.hurt < SORE) {
			return false;
		}
		kept.mended++;
		return true;
	}

	/** What everybody has of it, for the tests. */
	List<ComradeSong> all() {
		return this.air.keySet().stream().filter(this::holds).toList();
	}
}
