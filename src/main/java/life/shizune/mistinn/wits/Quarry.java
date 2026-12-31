package life.shizune.mistinn.wits;

import java.util.ArrayDeque;
import java.util.Deque;
import life.shizune.mistinn.boss.Observation;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.PlayerModel;
import life.shizune.mistinn.boss.Study;
import life.shizune.mistinn.living.LivingBeast;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.weapon.ParryService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One hunter, as far as a beast can see them: what they do is seen a little late, as anybody sees it, and nothing of
 * what they press is ever known. What it learns of how they answer it is kept in the same {@link Study} that 3412 goes by,
 * and is not forgotten when it leaves.
 */
public final class Quarry {
	/** How late it sees, in ticks. */
	private static final int SIGHT = 3;
	/** A hunter with less than this share of their health, or this little breath, is hard pressed. */
	private static final float HURT = 0.4F;
	private static final float WINDED = 26.0F;
	/** How long a blow that has just landed still counts against them, in ticks. */
	private static final int REELS = 24;
	/** How high over the ground somebody is who is no longer merely jumping, and for how long they have to be. */
	private static final double UP = 3.5;
	private static final int STAYS_UP = 14;

	/** What can be seen of them besides where they are and how their arm moves. */
	private record Doing(boolean guards, boolean draws, boolean down, boolean heals, float health, double high) {
	}

	public final ServerPlayer who;
	private final Study study = new Study();
	private final Deque<Doing> doings = new ArrayDeque<>();
	private @Nullable Observation seen;
	private Doing now = new Doing(false, false, false, false, 1.0F, 0.0);
	private long struckAt = -1000;
	private long dealtAt = -1000;
	/** How much they have done to it of late: it goes down again by itself. */
	private float dealt;
	/** Where they last stood to be healed, and how many times that has been seen. */
	private @Nullable Vec3 healedAt;
	private int healed;
	private boolean healing;
	private double guarded;
	private int up;

	public Quarry(final ServerPlayer who) {
		this.who = who;
		this.study.sight(SIGHT);
	}

	/** Takes in this tick of them; {@code at} is the part of it nearest to them, {@code high} how far they are off the ground. */
	public void watch(final long time, final Vec3 at, final double high) {
		Observation o = this.study.watch(this.who, time, at, this.pressed(time));
		if (o != null) {
			this.seen = o;
		}
		boolean heals = o != null && o.action() == PlayerAction.TREAT;
		this.doings.addLast(new Doing(this.who.isBlocking() || ParryService.guarding(this.who), this.who.isUsingItem() && this.who.getUseItem().getItem() instanceof ProjectileWeaponItem,
			DownService.isDown(this.who), heals, this.who.getHealth() / Math.max(1.0F, this.who.getMaxHealth()), high));
		while (this.doings.size() > SIGHT + 1) {
			this.doings.removeFirst();
		}
		this.now = this.doings.getFirst();
		this.up = this.now.high > UP ? this.up + 1 : 0;
		this.dealt *= 0.995F;
		this.guarded += ((this.now.guards ? 1.0 : 0.0) - this.guarded) * 0.01;
		if (heals && !this.healing && this.seen != null) {
			this.healedAt = this.seen.pos();
			this.healed++;
		}
		this.healing = heals;
		if (this.study.fresh() && this.seen != null) {
			double far = this.seen.pos().subtract(at).horizontalDistance();
			this.model().at(far, this.pressed(time));
			this.model().noteDistance(far);
		}
	}

	// ── What it sees ───────────────────────────────────────────────

	public Study study() {
		return this.study;
	}

	public PlayerModel model() {
		return this.study.model();
	}

	/** Whether it has seen enough of them to do anything about them. */
	public boolean known() {
		return this.seen != null;
	}

	/** Where they are, as far as it can see. */
	public Vec3 at() {
		return this.seen == null ? this.who.position() : this.seen.pos();
	}

	/** Where they are going to be this many ticks from now, by the way they are going. */
	public Vec3 at(final long time, final int ahead) {
		return this.seen == null ? this.who.position() : this.study.predict(time, ahead);
	}

	/** How fast they go, in blocks a tick. */
	public Vec3 going() {
		return this.seen == null ? Vec3.ZERO : this.seen.velocity();
	}

	public boolean does(final PlayerAction what) {
		return this.seen != null && this.seen.action() == what;
	}

	/** Whether they are taken up with a swing, a dose or a line, and will be a moment late to answer anything. */
	public boolean busy() {
		return this.does(PlayerAction.SWING) || this.does(PlayerAction.TREAT) || this.does(PlayerAction.TOW);
	}

	public boolean guards() {
		return this.now.guards;
	}

	public boolean draws() {
		return this.now.draws;
	}

	public boolean down() {
		return this.now.down;
	}

	public float health() {
		return this.now.health;
	}

	/** How much of the time they stand behind a guard, 0 to 1. */
	public double guarded() {
		return this.guarded;
	}

	/** Whether they are off the ground and mean to stay there: on wings of their own, or on somebody else's. */
	public boolean aloft() {
		return this.up > STAYS_UP;
	}

	/** Whether there is so little left of them that they have other things to think of than pressing on. */
	public boolean pressed(final long time) {
		return this.now.health < HURT || this.seen != null && this.seen.stamina() < WINDED || time - this.struckAt < REELS;
	}

	// ── What it remembers ──────────────────────────────────────────

	public void struck(final long time) {
		this.struckAt = time;
	}

	public long struckAt() {
		return this.struckAt;
	}

	/** Whether something of its has struck them since then. */
	public boolean struckSince(final long time) {
		return this.struckAt >= time;
	}

	/** They have done it this much harm. */
	public void dealt(final float harm, final long time) {
		this.dealt += harm;
		this.dealtAt = time;
	}

	/** How much of late, and when last. */
	public float dealt() {
		return this.dealt;
	}

	public long dealtAt() {
		return this.dealtAt;
	}

	/** Where they go to be healed, once they have been seen at it. */
	public @Nullable Vec3 heals() {
		return this.healed > 0 ? this.healedAt : null;
	}

	public boolean healing() {
		return this.healing;
	}

	/** The nearest of its parts to somebody, as a place on the level they stand on. */
	public static Vec3 nearest(final LivingBeast beast, final Vec3 to) {
		Vec3 best = beast.position();
		double least = Double.MAX_VALUE;
		for (AABB part : beast.spread()) {
			double x = Math.clamp(to.x, part.minX, part.maxX);
			double z = Math.clamp(to.z, part.minZ, part.maxZ);
			double far = (x - to.x) * (x - to.x) + (z - to.z) * (z - to.z);
			if (far < least) {
				least = far;
				best = new Vec3(x, to.y, z);
			}
		}
		return best;
	}
}
