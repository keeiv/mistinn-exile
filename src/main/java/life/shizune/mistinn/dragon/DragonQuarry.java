package life.shizune.mistinn.dragon;

import java.util.ArrayDeque;
import java.util.Deque;
import life.shizune.mistinn.boss.Observation;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.PlayerModel;
import life.shizune.mistinn.boss.Study;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.weapon.ParryService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One of those who have come for it, as far as it can see them: what they do is seen a little late, as anybody sees it, and
 * nothing of what they press is ever known. What it learns of how they answer it is kept in the same {@link Study} that 3412
 * goes by; beside that it remembers what becomes of the lamps it sends them, and where they go to be left alone.
 */
final class DragonQuarry {
	/** How late it sees, in ticks, at its sharpest. */
	static final int SIGHT = 3;
	/** A hunter with less than this share of their health, or this little breath, is hard pressed. */
	private static final float HURT = 0.4F;
	private static final float WINDED = 26.0F;
	/** How long a blow that has just landed still counts against them, in ticks. */
	private static final int REELS = 24;
	/** How many lamps' worth of guessing it starts with: of so many sent, so many met them and so many came back. */
	private static final double SENT = 4.0;
	private static final double MET = 1.4;
	private static final double CAME_BACK = 0.7;
	/** What an older lamp counts for once another has been sent. */
	private static final double KEEPS = 0.86;

	/** What can be seen of them besides where they are and how their arm moves. */
	private record Doing(long time, boolean guards, boolean draws, boolean down, boolean heals, float health) {
	}

	final LivingEntity who;
	private final Study study = new Study();
	private final Deque<Doing> doings = new ArrayDeque<>();
	private @Nullable Observation own;
	private @Nullable Observation seen;
	private Doing now;
	private double sent = SENT;
	private double met = MET;
	private double back = CAME_BACK;
	private int backRunning;
	private long struckAt = -1000;
	/** Where they last stood to be healed, and how many times that has been seen. */
	private @Nullable Vec3 healedAt;
	private int healed;
	private boolean healing;
	private double guarded;

	DragonQuarry(final LivingEntity who, final int sight) {
		this.who = who;
		this.now = new Doing(0, false, false, false, false, 1.0F);
		this.study.sight(sight);
	}

	/** Takes in this tick of them; {@code at} is the part of it nearest to them. */
	void watch(final long time, final Vec3 at) {
		Observation o = this.who instanceof ServerPlayer player ? this.study.watch(player, time, at, this.pressed(time)) : this.study.watch(this.sighted(time), time, at, this.pressed(time));
		if (o != null) {
			this.seen = o;
		}
		boolean heals = o != null && o.action() == PlayerAction.TREAT;
		boolean down = this.who instanceof DragonAlly ally ? ally.fallen() : this.who instanceof Player player && DownService.isDown(player);
		this.doings.addLast(new Doing(time, guards(this.who), draws(this.who), down, heals,
			this.who.getHealth() / Math.max(1.0F, this.who.getMaxHealth())));
		while (this.doings.size() > this.study.sight() + 1) {
			this.doings.removeFirst();
		}
		this.now = this.doings.getFirst();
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

	private static boolean guards(final LivingEntity who) {
		return who.isBlocking() || who instanceof DragonAlly ally && ally.guards() || who instanceof ServerPlayer player && ParryService.guarding(player);
	}

	private static boolean draws(final LivingEntity who) {
		return who.isUsingItem() && who.getUseItem().getItem() instanceof ProjectileWeaponItem;
	}

	/** Somebody who is no player, as they are this tick. */
	private Observation sighted(final long time) {
		Vec3 pos = this.who.position();
		Vec3 velocity = this.own == null || time <= this.own.time() ? Vec3.ZERO : pos.subtract(this.own.pos()).scale(1.0 / (time - this.own.time()));
		double speed = velocity.horizontalDistance();
		PlayerAction doing = this.who.isSwinging() ? PlayerAction.SWING : speed > 0.2 ? PlayerAction.SPRINT : speed > 0.02 ? PlayerAction.WALK : PlayerAction.IDLE;
		if (this.who instanceof DragonAlly ally && ally.seen() != null) {
			doing = ally.seen();
		}
		int swing = this.who.isSwinging() ? Math.round(this.who.getSwingAnimation(0.0F) * 100.0F) : Observation.NO_SWING;
		this.own = new Observation(time, pos, velocity, this.who.getYRot(), doing, 100.0F, false, 3.0, !this.who.onGround(), swing, this.who.getHealth() / this.who.getMaxHealth());
		return this.own;
	}

	// ── What it sees ───────────────────────────────────────────────

	Study study() {
		return this.study;
	}

	PlayerModel model() {
		return this.study.model();
	}

	/** Whether it has seen enough of them to do anything about them. */
	boolean known() {
		return this.seen != null;
	}

	/** Where they are, as far as it can see. */
	Vec3 at() {
		return this.seen == null ? this.who.position() : this.seen.pos();
	}

	/** Where they are going to be this many ticks from now, by the way they are going. */
	Vec3 at(final long time, final int ahead) {
		return this.seen == null ? this.who.position() : this.study.predict(time, ahead);
	}

	/** How fast they go, in blocks a tick. */
	Vec3 going() {
		return this.seen == null ? Vec3.ZERO : this.seen.velocity();
	}

	/** The way they look, in degrees. */
	float faces() {
		return this.seen == null ? this.who.getYRot() : this.seen.yaw();
	}

	boolean does(final PlayerAction what) {
		return this.seen != null && this.seen.action() == what;
	}

	/** Whether they are taken up with a swing, a dose or a line, and will be a moment late to answer anything. */
	boolean busy() {
		return this.does(PlayerAction.SWING) || this.does(PlayerAction.TREAT) || this.does(PlayerAction.TOW);
	}

	boolean guards() {
		return this.now.guards;
	}

	boolean draws() {
		return this.now.draws;
	}

	boolean down() {
		return this.now.down;
	}

	float health() {
		return this.now.health;
	}

	/** How much of the time they stand behind a guard, 0 to 1. */
	double guarded() {
		return this.guarded;
	}

	boolean pressed(final long time) {
		return this.now.health < HURT || this.seen != null && this.seen.stamina() < WINDED || time - this.struckAt < REELS;
	}

	/** Whether they look this way, more or less. */
	boolean looks(final Vec3 toward) {
		float yaw = this.faces() * (float) (Math.PI / 180.0);
		Vec3 way = toward.subtract(this.at()).multiply(1.0, 0.0, 1.0).normalize();
		return way.x * -Math.sin(yaw) + way.z * Math.cos(yaw) > 0.35;
	}

	// ── What it remembers ──────────────────────────────────────────

	void struck(final long time) {
		this.struckAt = time;
	}

	/** When something of its last struck them. */
	long struck() {
		return this.struckAt;
	}

	/** Whether something of its has struck them since then. */
	boolean struckSince(final long time) {
		return this.struckAt >= time;
	}

	/** A lamp is on its way to them. */
	void sent() {
		this.sent = this.sent * KEEPS + 1.0;
		this.met *= KEEPS;
		this.back *= KEEPS;
	}

	void met() {
		this.met += 1.0;
		this.backRunning = 0;
	}

	void turnedBack() {
		this.back += 1.0;
		this.backRunning++;
	}

	/** How often a lamp sent to them meets them, and how often it comes back, 0 to 1. */
	double meets() {
		return Math.min(1.0, this.met / this.sent);
	}

	double returns() {
		return Math.min(1.0, this.back / this.sent);
	}

	/** How many lamps on end they have sent back. */
	int returnedRunning() {
		return this.backRunning;
	}

	/** Where they go to be healed, once they have been seen at it. */
	@Nullable Vec3 heals() {
		return this.healed > 0 ? this.healedAt : null;
	}

	boolean healing() {
		return this.healing;
	}

	/** The nearest of its parts to somebody, as a place on the level they stand on. */
	static Vec3 nearest(final WhiteDragon dragon, final Vec3 to) {
		Vec3 best = dragon.position();
		double least = Double.MAX_VALUE;
		for (AABB part : dragon.spread()) {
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
