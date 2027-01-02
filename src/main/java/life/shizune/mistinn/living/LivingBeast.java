package life.shizune.mistinn.living;

import java.util.List;
import java.util.function.Predicate;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.hunt.GreatBeast;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * A great beast with a living body in it. The same body is kept on both sides and goes by the same rules on each, so that
 * what is seen is what strikes and what is struck. The game's own box is only its trunk; where it goes is worked out by
 * {@link Drive} from what its feet can give it, or by the move it is making, and is never set.
 */
public abstract class LivingBeast extends GreatBeast implements Embodied {
	/** How many times the body is moved on in a tick. */
	public static final int STEPS = 3;
	private static final float STEP = 0.05F / STEPS;
	/** How high its feet have to be over the ground before its wings bear it. */
	private static final float BORNE = 0.35F;
	/** What it is doing: the move's number, and over that a count, so that the same move can follow itself. */
	private static final EntityDataAccessor<Integer> DATA_DOES = SynchedEntityData.defineId(LivingBeast.class, EntityDataSerializers.INT);
	private static final int MOVES = 0xFF;
	/** What it looks at: an entity's id, or -1. */
	private static final EntityDataAccessor<Integer> DATA_LOOK = SynchedEntityData.defineId(LivingBeast.class, EntityDataSerializers.INT);
	/** The place its move goes for, in the world. */
	private static final EntityDataAccessor<Vector3fc> DATA_AIM = SynchedEntityData.defineId(LivingBeast.class, EntityDataSerializers.VECTOR3);
	/** The last blow it felt, packed: a count, the way it was driven, which end, and how hard. */
	private static final EntityDataAccessor<Integer> DATA_BLOW = SynchedEntityData.defineId(LivingBeast.class, EntityDataSerializers.INT);
	/** Which way it faces, finer than the game itself tells it: the end of a tail that long goes a hand's breadth for a degree. */
	private static final EntityDataAccessor<Float> DATA_FACES = SynchedEntityData.defineId(LivingBeast.class, EntityDataSerializers.FLOAT);

	private @Nullable Body body;
	private @Nullable Ground ground;
	private @Nullable Drive drive;
	/** Where its bones were at the end of the last tick and after each step of this one. */
	private float[][] shots = new float[0][];
	private int seenDoes = Integer.MIN_VALUE;
	private int doesSince;
	private int seenBlow;
	private float faced;
	/** What it means to do with its feet, set anew each tick by its mind: a pace in metres a second, and a facing in degrees. */
	protected float pace;
	protected float heading;
	protected boolean haste;
	/** How much of the ground a move covers it is to cover this time, and how much of the way round. */
	protected float stride = 1.0F;
	protected float swing = 1.0F;
	/** Borne by its wings, and the height over the ground it keeps to while no move says otherwise. */
	protected boolean flying;
	protected float keeps = 8.0F;
	/** Whether it comes down through water as it does through the air. */
	protected boolean plunges;
	/** The height a move began from, and what share of its rise and fall it is to make. */
	private double rose;
	protected float rises = 1.0F;
	/** How fast it was going when it last ran into something, until that is answered. */
	protected float crashed;
	/** Where the last blow it gave was given from. */
	protected @Nullable Vec3 blowFrom;
	/** How hard the ground has been shaken by it since that was last asked. */
	private float quake;
	private boolean shown;
	private final Members members = new Members(this);
	private @Nullable Hands hands;

	protected LivingBeast(final EntityType<? extends LivingBeast> type, final Level level) {
		super(type, level);
	}

	protected abstract Build build();

	/** How it holds itself, for one that is not made as the white dragon is. */
	protected Carriage carriage() {
		return Carriage.DRAGON;
	}

	/** What it has about it that no other kind has. */
	protected @Nullable Dress dress(final Skeleton bones) {
		return null;
	}

	/** The name its bones are kept under. */
	protected abstract String frame();

	/** The body's move for one of the kind's own numbers; null for simply standing or going. */
	protected abstract @Nullable Clip clip(int move);

	/** How high up water bears it just now as the ground would: without end, on the top of it, and if less than anything, nowhere. */
	protected float borne() {
		return Float.NEGATIVE_INFINITY;
	}

	@Override
	public boolean canStandOnFluid(final FluidState fluid) {
		return this.borne() == Float.POSITIVE_INFINITY && fluid.is(FluidTags.WATER);
	}

	/** As high as still water stands in its block. */
	@Override
	public VoxelShape getLiquidCollisionShape() {
		return this.borne() == Float.POSITIVE_INFINITY ? BlockGround.STILL : super.getLiquidCollisionShape();
	}

	/** Its parts as they lie at rest, in a fixed order, and the bone each follows. */
	protected abstract List<BeastPart> resting();

	protected abstract int[] follows(Skeleton bones);

	/** One step of the body is about to be made: how it is to carry itself. On both sides. */
	protected void carry(final Body now) {
	}

	/** One step of the body has gone by, for what is heard and seen of it. On both sides. */
	protected void stepped(final Body now) {
	}

	/** One step of the body has gone by on the server, for whatever its moves strike. */
	protected void swept(final ServerLevel level, final Body now) {
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_DOES, 0);
		builder.define(DATA_LOOK, -1);
		builder.define(DATA_AIM, new Vector3f());
		builder.define(DATA_BLOW, 0);
		builder.define(DATA_FACES, 0.0F);
	}

	/** The living body, made the first time it is wanted. */
	public Body body() {
		if (this.body == null) {
			// one made for a page stands on nothing but its own height
			this.ground = this.pictured() ? (x, z, from) -> this.getY() : new BlockGround(this.level(), this::getScale, this::borne);
			this.body = new Body(Skeleton.of(this.frame()), this.build(), this.carriage(), this.ground);
			this.body.dress = this.dress(this.body.pose.bones);
			this.shots = new float[STEPS + 1][this.body.pose.bones.size() * 12];
			this.faced = this.getYRot();
			this.put();
		}
		return this.body;
	}

	/** Whether it was made only to be drawn on a page, and is in no world. */
	@Override
	public boolean pictured() {
		return this.getId() < 0;
	}

	/** One tick of it on a page: it stands there and breathes, and is not heard. */
	public void poses() {
		this.live();
	}

	/** Puts it down here, facing this way, on its feet and doing nothing. */
	public void settle(final Vec3 at, final float yaw) {
		this.flying = false;
		this.snapTo(at.x, at.y, at.z, yaw, 0.0F);
		this.setYHeadRot(yaw);
		this.setYBodyRot(yaw);
		this.setDeltaMovement(Vec3.ZERO);
		this.pace = 0.0F;
		this.heading = yaw;
	}

	/** Stands the body where the creature is, whatever it was doing. */
	private void put() {
		float by = 1.0F / this.getScale();
		this.body.stand(this.getX() * by, this.getY() * by, this.getZ() * by, this.faced * Mth.DEG_TO_RAD);
		this.body.step(this.getX() * by, this.getY() * by, this.getZ() * by, this.faced * Mth.DEG_TO_RAD, STEP);
		for (float[] shot : this.shots) {
			this.body.pose.write(shot);
		}
	}

	protected Ground ground() {
		this.body();
		return this.ground;
	}

	protected Drive drive() {
		if (this.drive == null) {
			this.drive = new Drive(this.build());
		}
		return this.drive;
	}

	@Override
	public int boneCount() {
		return this.body().pose.bones.size();
	}

	@Override
	public void bones(final float partial, final float[] into) {
		this.body();
		float at = Math.clamp(partial, 0.0F, 1.0F) * STEPS;
		int from = Math.min(STEPS - 1, (int) at);
		float share = at - from;
		float[] a = this.shots[from];
		float[] b = this.shots[from + 1];
		for (int i = 0; i < a.length; i++) {
			into[i] = a[i] + (b[i] - a[i]) * share;
		}
	}

	// ── What it is doing ───────────────────────────────────────────

	@Override
	public int move() {
		return this.entityData.get(DATA_DOES) & MOVES;
	}

	@Override
	protected void setMove(final int move) {
		int count = (this.entityData.get(DATA_DOES) >>> 8) + 1 & 0xFFFF;
		this.entityData.set(DATA_DOES, count << 8 | move & MOVES);
		this.doesSince = this.tickCount;
		this.rose = this.getY();
		this.stride = 1.0F;
		this.swing = 1.0F;
		Clip clip = this.clip(move);
		// a move that comes down out of the air comes down from wherever it is
		boolean falls = clip != null && clip.moves(Channel.GO_UP) && clip.at(Channel.GO_UP, clip.length) < 0.0F || this.flying;
		this.rises = falls ? Math.max(0.2F, this.high() / 8.0F) : 1.0F;
	}

	/** A count that goes up with every move it begins. */
	public int times() {
		return this.entityData.get(DATA_DOES) >>> 8;
	}

	/** How long the move has gone on, in ticks. */
	@Override
	public float moveAge(final float partialTicks) {
		return this.tickCount - this.doesSince + partialTicks;
	}

	/** How far into its move it is, in seconds. */
	public float moment() {
		return this.moveAge(0.0F) * 0.05F;
	}

	@Override
	public void onSyncedDataUpdated(final EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (DATA_DOES.equals(key)) {
			this.doesSince = this.tickCount;
		}
	}

	public void lookAt(final @Nullable Entity what) {
		this.entityData.set(DATA_LOOK, what == null ? -1 : what.getId());
	}

	/** Sets the place its move goes for. */
	public void aimAt(final Vec3 place) {
		if (place.distanceToSqr(this.aimed()) > 1.0E-3) {
			this.entityData.set(DATA_AIM, place.toVector3f());
		}
	}

	public Vec3 aimed() {
		return new Vec3(this.entityData.get(DATA_AIM));
	}

	/** How high its feet are over whatever would bear them, in blocks. */
	public float high() {
		return this.pictured() ? 0.0F : Leap.high(this.level(), this.position(), this.borne());
	}

	// ── Going ──────────────────────────────────────────────────────

	@Override
	public void travel(final Vec3 input) {
		if (this.level().isClientSide()) {
			return;
		}
		float scale = this.getScale();
		Clip clip = this.clip(this.move());
		float from = this.moment();
		float to = from + 0.05F;
		float went = clip == null ? 0.0F : clip.at(Channel.GO_AHEAD, to) - clip.at(Channel.GO_AHEAD, from);
		float aside = clip == null ? 0.0F : clip.at(Channel.GO_LEFT, to) - clip.at(Channel.GO_LEFT, from);
		float round = clip == null ? 0.0F : clip.at(Channel.GO_TURN, to) - clip.at(Channel.GO_TURN, from);
		float yaw = this.turned() - round * this.swing;
		this.setYRot(yaw);
		this.yBodyRot = yaw;
		this.yHeadRot = yaw;
		this.entityData.set(DATA_FACES, Mth.wrapDegrees(yaw));
		double ahead = (this.drive().speed * 0.05 + went * this.stride) * scale;
		double left = aside * this.swing * scale;
		double rise = this.rise(clip, to) * scale;
		double sin = Mth.sin(yaw * Mth.DEG_TO_RAD);
		double cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
		Vec3 way = new Vec3(left * cos - ahead * sin, rise, left * sin + ahead * cos);
		Vec3 before = this.position();
		this.setDeltaMovement(way);
		this.move(MoverType.SELF, way);
		double flat = way.horizontalDistance();
		if (this.horizontalCollision && this.position().subtract(before).horizontalDistance() < flat * 0.55) {
			if (flat > 0.09 * scale) {
				this.crashed = (float) (flat * 20.0 / scale);
			}
			this.drive().check(0.15F);
		}
	}

	/** How much quicker than its build has it, it turns just now: on the wing nothing holds it to the ground. */
	protected float nimble() {
		return this.flying ? 2.4F : 1.0F;
	}

	/** Moves its own going on, and gives the facing it comes to. */
	private float turned() {
		float off = Mth.wrapDegrees(this.heading - this.getYRot());
		Drive drive = this.drive();
		float by = 1.0F / this.getScale();
		drive.grip = this.flying ? 0.7F : 1.0F - 0.6F * this.ground().slick(this.getX() * by, this.getY() * by, this.getZ() * by);
		drive.nimble = this.nimble();
		// what has fallen goes nowhere any more, whatever it last had in mind
		drive.step(this.isAlive() ? this.pace : 0.0F, this.isAlive() ? off : 0.0F, this.haste, 0.05F);
		return this.getYRot() + drive.turning * 0.05F;
	}

	/** How far it goes up on this tick, in its own metres: as the move has it, to the height it keeps, or down. */
	private double rise(final @Nullable Clip clip, final float to) {
		float by = 1.0F / this.getScale();
		if (clip != null && clip.moves(Channel.GO_UP)) {
			double up = (this.rose - this.getY()) * by + clip.at(Channel.GO_UP, to) * this.rises;
			Leap leap = this.isInWater() && !this.plunges || this.flying && clip.at(Channel.GO_UP, clip.length) >= 0.0F ? null : clip.leap();
			// the ground it comes down on may be further down than what it left
			return leap == null ? up : to > leap.down() ? this.sinks(by) : up - leap.further(this, clip, to, this.rose, this.rises, this.stride);
		}
		return this.flying ? this.climbs(this.keeps - this.high() * by) : this.sinks(by);
	}

	/** How far it goes up on this tick, in its own metres, to come to where it keeps, which is this much higher up. */
	protected double climbs(final float off) {
		return Math.clamp(off * 0.06, -0.3, 0.3);
	}

	/** How far it goes up on this tick with nothing under it and nothing that bears it, in its own metres. */
	protected double sinks(final float by) {
		return this.onGround() ? -0.1 : Math.max(-2.0, (this.getDeltaMovement().y * by - 0.08) * 0.98);
	}

	/** The flame the game draws is one sheet as big as its box: it burns in small ones instead, wherever there is any of it. */
	@Override
	public boolean displayFireAnimation() {
		return false;
	}

	/** Nothing its own feet have not done moves it. */
	@Override
	public boolean isPushable() {
		return false;
	}

	/** Whoever stands under it is not shoved out from under it: there is room between its legs. */
	@Override
	protected void pushEntities() {
	}

	@Override
	public boolean isAffectedByFluids() {
		return false;
	}

	@Override
	public boolean causeFallDamage(final double distance, final float multiplier, final DamageSource source) {
		return false;
	}

	// ── The body, each tick ────────────────────────────────────────

	@Override
	public void tick() {
		super.tick();
		if (this.tickCount == 1) {
			Shots.about(this);
		}
		this.live();
	}

	@Override
	public void remove(final RemovalReason reason) {
		super.remove(reason);
		Shots.gone(this);
	}

	/** The ground is shaken by it this hard, 0 to 1. */
	protected void shakes(final float hard) {
		this.quake = Math.max(this.quake, hard);
	}

	/** How hard it has shaken the ground since this was last asked. */
	public float quake() {
		float was = this.quake;
		this.quake = 0.0F;
		return was;
	}

	private void live() {
		Body now = this.body();
		int does = this.entityData.get(DATA_DOES);
		if (does != this.seenDoes) {
			this.seenDoes = does;
			now.play(this.clip(does & MOVES), this.moment());
		}
		int blow = this.entityData.get(DATA_BLOW);
		if (blow != this.seenBlow) {
			this.seenBlow = blow;
			now.struck((blow >> 8 & 0xFF) / 127.0F - 1.0F, (blow >> 16 & 0xFF) / 127.0F - 1.0F, (blow & 1) != 0, (blow >> 1 & 0x7F) / 64.0F);
		}
		float by = 1.0F / this.getScale();
		Entity what = this.level().getEntity(this.entityData.get(DATA_LOOK));
		if (what != null) {
			now.look(what.getX() * by, what.getEyeY() * by, what.getZ() * by, 1.0F);
		} else {
			now.look(0.0, 0.0, 0.0, 0.0F);
		}
		Vector3fc aim = this.entityData.get(DATA_AIM);
		now.aim(aim.x() * by, aim.y() * by, aim.z() * by);
		now.above = this.high() * by;
		now.airborne = now.above > BORNE;
		this.carry(now);
		boolean client = this.level().isClientSide();
		if (client) {
			float[] last = this.shots[STEPS];
			this.shots[STEPS] = this.shots[0];
			this.shots[0] = last;
		}
		float was = this.faced;
		float faces = client && !this.pictured() ? this.entityData.get(DATA_FACES) : this.getYRot();
		float turns = Mth.wrapDegrees(faces - was);
		this.faced = was + (client && Math.abs(turns) < 60.0F ? turns * 0.5F : turns);
		if (client) {
			this.members.ease();
			Smoulder.on(this);
		}
		for (int i = 1; i <= STEPS; i++) {
			float share = (float) i / STEPS;
			now.step(Mth.lerp(share, this.xo, this.getX()) * by, Mth.lerp(share, this.yo, this.getY()) * by, Mth.lerp(share, this.zo, this.getZ()) * by,
				Mth.lerp(share, was, this.faced) * Mth.DEG_TO_RAD, STEP);
			if (this.tickCount > 5 && !this.pictured()) {
				this.stepped(now);
			}
			if (client) {
				now.pose.write(this.shots[i]);
			} else if (this.isAlive()) {
				this.swept((ServerLevel) this.level(), now);
			}
		}
	}

	/** Where a point of it that lies here at rest is in the world now. */
	public Vec3 where(final int joint, final Vector3f rest) {
		Vector3f at = this.body().pose.point(joint, rest, new Vector3f());
		float scale = this.getScale();
		return new Vec3((this.body.x + at.x) * scale, (this.body.y + at.y) * scale, (this.body.z + at.z) * scale);
	}

	/** The same, for a joint by its name and the place it lies at itself. */
	public Vec3 where(final String joint) {
		int at = this.body().pose.bones.find(joint);
		return this.where(at, this.body.pose.bones.rest(at));
	}

	/** Throws up what the ground is made of here. */
	public void scuff(final double x, final double y, final double z, final int much, final double wide, final double hard) {
		Scuff.up(this.level(), this.random, x, y, z, much, wide, hard);
	}

	// ── Its parts, where they are now ──────────────────────────────

	@Override
	protected List<BeastPart> parts() {
		return this.members == null || this.body == null ? this.resting() : this.members.live();
	}

	/** The room each of its parts takes up in the world, in the order of its parts. */
	public List<AABB> spread() {
		this.body();
		return this.members.spread();
	}

	/** Where a line through the world first meets one of its parts, let out by this much; null for nowhere. */
	public @Nullable Vec3 crossed(final Vec3 from, final Vec3 to, final double margin) {
		this.body();
		return this.members.crossed(from, to, margin);
	}

	/** What blows and shots meet of it. */
	public Hands hands() {
		if (this.hands == null) {
			this.hands = this.made();
		}
		return this.hands;
	}

	/** The same, made for the first time: its parts and no more, unless a kind has more to be struck. */
	protected Hands made() {
		return new Hands(this, List.of(), new int[0], part -> 0.0);
	}

	/** Whether something that asks this of whatever is in its way may hit it. */
	public boolean allows(final Predicate<Entity> asks) {
		this.shown = true;
		try {
			return asks.test(this);
		} finally {
			this.shown = false;
		}
	}

	/** The box the game has for it is no more than its trunk, with room to stand under: hands find it by its parts, and so do shots. */
	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public boolean canBeHitByProjectile() {
		return this.shown && this.isAlive();
	}

	/** Where the blow it is giving comes from: the tooth or the foot, not the middle of it. */
	public Vec3 blowFrom() {
		return this.blowFrom == null ? this.position() : this.blowFrom;
	}

	/** Brought up short: a third blow of its turned aside in a row, or a line strung across its way. */
	public void reel() {
	}

	/** Whether it is not on its feet, or not yet. */
	public boolean reeling() {
		return false;
	}

	@Override
	protected @Nullable BeastPart struck(final DamageSource source) {
		BeastPart shot = source.isDirect() ? null : this.hands().shot();
		return shot == null ? super.struck(source) : shot;
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		BeastPart part = source.getDirectEntity() == null ? null : this.struck(source);
		float before = this.getHealth();
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && source.getDirectEntity() != null) {
			this.feel(source.getDirectEntity(), part, before - this.getHealth());
		}
		if (hurt) {
			this.wounded(level, source, part, before - this.getHealth());
		}
		return hurt;
	}

	/** Sets the body to give under a blow, on both sides, by where it came from and how hard it was for something this size. */
	private void feel(final Entity by, final @Nullable BeastPart part, final float harm) {
		Vec3 from = BeastPart.toLocal(this, by.position());
		Vec3 at = part == null ? Vec3.ZERO : part.from().add(part.to()).scale(0.5 * this.size());
		Vec3 way = new Vec3(at.x - from.x, 0.0, at.z - from.z);
		this.jolt(way, at.z > 0.0, harm / this.getMaxHealth() * 28.0F);
	}

	/** Drives it this way, in its own frame, by its fore or its hind end: 1 is as hard as anything that would stagger it. */
	protected void jolt(final Vec3 toward, final boolean fore, final float hard) {
		Vec3 way = toward.horizontalDistanceSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, -1.0) : toward.multiply(1.0, 0.0, 1.0).normalize();
		int much = Math.clamp((int) (hard * 64.0F), 3, 127);
		int left = Math.clamp((int) ((way.x + 1.0) * 127.0), 0, 254);
		int ahead = Math.clamp((int) ((way.z + 1.0) * 127.0), 0, 254);
		int count = (this.entityData.get(DATA_BLOW) >>> 24) + 1 & 0xFF;
		this.entityData.set(DATA_BLOW, count << 24 | ahead << 16 | left << 8 | much << 1 | (fore ? 1 : 0));
	}

	/** A blow has been taken, for what the kind makes of it. */
	protected void wounded(final ServerLevel level, final DamageSource source, final @Nullable BeastPart part, final float harm) {
	}
}
