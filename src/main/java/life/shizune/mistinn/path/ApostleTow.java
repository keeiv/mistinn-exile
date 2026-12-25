package life.shizune.mistinn.path;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.skytow.SkytowSnares;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 曳空: the bugs in 3412．鏽錨使徒's case and the body on the end of the line. They have what a hunter has, two bugs that take
 * as long to come home, and the lights of the case tell how many are in it; what they do better is use them. The bug is
 * let go first, and where it bites is where they mean to go: it can be seen and heard for some time before the body
 * follows. Nothing protects them on the way. A blow that lands on the line's length snaps it, and they fall out of it open.
 * What a line is worth is {@link ApostleSilk}'s to say; where there is room for one, what it does to the body and what is
 * told of it to those who watch is kept here.
 */
public final class ApostleTow {
	/** The lines weighed beside the blows: the one that turns in the air and the one that gets out have their own moments. */
	private static final List<ApostleMove> LINES = List.of(ApostleMove.TOW_IN, ApostleMove.TOW_ROUND, ApostleMove.TOW_FALL, ApostleMove.TOW_REEL,
		ApostleMove.TOW_WHEEL, ApostleMove.TOW_PASS);
	/** Ticks ahead of themself they aim a line at the most: nobody keeps straight on for longer. */
	private static final int LEADS = 12;
	/** The shortest line worth a bug. */
	private static final double SHORTEST = 2.2;
	/** How far out of a blow's way a line carries them. */
	private static final double OUT_FAR = 7.5;
	/** How far beyond the other a line that only passes them sets them down, and how far aside of them it goes by. */
	private static final double BEYOND = 3.4;
	private static final double ASIDE = 1.1;
	/** How far aside from the top of it they can still come down. */
	private static final double DRIFT = 3.0;
	/** Ticks after the body goes in which they look again at where the other went, and turn if they must. */
	private static final int LOOKS_AGAIN = 3;
	/** How near the bug has to pass a body to bite it, and how near one is hauled. */
	private static final double BITES = 1.3;
	/** How far into it a swing still counts as one sent at the line. */
	private static final float FRESH = 0.35F;

	/** One way through the air: out of {@code from} to {@code to}, bent by {@code bulge} in the middle, behind a bug that bit at {@code bug}. */
	private record Way(Vec3 from, Vec3 to, Vec3 bulge, Vec3 bug, Vec3 meant) {
		Vec3 at(final double u) {
			return this.from.lerp(this.to, u).add(this.bulge.scale(4.0 * u * (1.0 - u)));
		}
	}

	private final RustApostle self;
	private boolean awake;
	/** Ticks left for each bug that is out. */
	private final List<Integer> away = new ArrayList<>();
	private List<ApostleSilk.Plan> plans = List.of();
	private @Nullable ApostleMove blow;
	private @Nullable Way way;
	private Vec3 going = Vec3.ZERO;
	private boolean lifted;
	private boolean caught;
	/** The last pull given the one on the line, which they have yet to say they have gone. */
	private double pulled;
	private @Nullable ApostleMove last;

	/** For tests: lines let go, turned in the air, cut, and followed by a blow. */
	public int let;
	public int folded;
	public int cut;
	public int followed;

	ApostleTow(final RustApostle self) {
		this.self = self;
	}

	/** Both bugs home and the case on the belt: a fight between equals has begun. */
	void wake() {
		this.awake = true;
		this.away.clear();
		this.show();
	}

	/** Bugs at home. */
	public int bugs() {
		return this.awake ? SkytowService.BUGS - this.away.size() : 0;
	}

	private void show() {
		this.self.setAttached(MistinnAttachments.WORN_CASE, this.bugs());
	}

	/** How much of a pull the arms still hold: all of it with both, less with one, nothing with none. */
	private double arms() {
		boolean numb = this.self.flesh.numb(this.self.level().getGameTime());
		double left = ApostleHurt.felt(this.self.flesh.body(), BodyPart.LEFT_ARM, numb);
		double right = ApostleHurt.felt(this.self.flesh.body(), BodyPart.RIGHT_ARM, numb);
		return left >= 1.0 && right >= 1.0 ? 0.0 : 1.0 - 0.3 * Math.max(left, right);
	}

	private ApostleSilk.Means means(final ServerPlayer target) {
		return new ApostleSilk.Means(this.bugs(), Skytow.of(target).ready(), this.arms(), target.getHealth() / target.getMaxHealth(),
			this.self.getHealth() / this.self.getMaxHealth());
	}

	// ── Weighing ──────────────────────────────────────────────────────

	/** The lines there is room for now, each with what it is worth and the blow it is for; {@code high} when only a line gets there at all. */
	List<ApostleSilk.Plan> plans(final ServerPlayer target, final ApostleChoice.Situation s, final Function<ApostleMove, Map<Response, Double>> answers,
		final ToDoubleFunction<ApostleMove> rate, final List<ApostleMove> recent, final boolean high) {
		this.plans = List.of();
		if (this.bugs() <= 0 || !this.self.onGround()) {
			return this.plans;
		}
		ApostleSilk.Means means = this.means(target);
		ApostleHurt hurt = this.self.flesh.hurt();
		List<ApostleSilk.Plan> found = new ArrayList<>();
		for (ApostleMove line : LINES) {
			if (high && (line == ApostleMove.TOW_REEL || line == ApostleMove.TOW_PASS) || line.blow() && !hurt.bothHands()
				|| line.sworn() && this.self.helm() || line == ApostleMove.TOW_PASS && this.bugs() < 2) {
				continue;
			}
			ApostleSilk.Plan plan = ApostleSilk.weigh(line, s, means, answers.apply(line), answers, rate.applyAsDouble(line), rate, recent, move -> hurt.allows(move) && this.self.arms.carries(move));
			if (plan == null || this.way(line, plan.blow(), target) == null) {
				continue;
			}
			// the same line twice running is one they are ready for
			found.add(line == this.last ? new ApostleSilk.Plan(line, plan.blow(), plan.worth() * 0.6) : plan);
		}
		this.plans = found;
		return found;
	}

	/** The line taken of those weighed. */
	void takes(final ApostleMove line) {
		for (ApostleSilk.Plan plan : this.plans) {
			if (plan.line() == line) {
				this.blow = plan.blow();
				this.last = line;
			}
		}
	}

	/** What getting out on a line is worth against a swing that is coming; nothing when there is nowhere to go. */
	double out(final ServerPlayer target, final boolean heavy, final boolean cornered) {
		if (this.bugs() <= 0) {
			return 0.0;
		}
		double worth = ApostleSilk.out(this.means(target), heavy, this.self.flesh.hurt().roll(), cornered);
		return worth > 0.0 && this.way(ApostleMove.TOW_OUT, null, target) != null ? worth : 0.0;
	}

	// ── Where there is room ───────────────────────────────────────────

	/** Where the other will be when a line has run its length: where their own bug bit if they are on one, else as they have been going. */
	private Vec3 aim(final ServerPlayer target, final int ahead) {
		Vec3 bit = SkytowService.bit(target);
		if (bit != null) {
			return target.position().lerp(new Vec3(bit.x, Math.min(bit.y, target.getY() + 3.0), bit.z), 0.85);
		}
		Vec3 there = this.self.mind.predict(Math.min(ahead, LEADS));
		return there.lengthSqr() == 0.0 || there.distanceToSqr(target.position()) > 64.0 ? target.position() : there;
	}

	/** The way this line would take now, or null when it has none: too short or too long, a wall in it, no floor at the end of it, a strung line across it. */
	private @Nullable Way way(final ApostleMove line, final @Nullable ApostleMove blow, final ServerPlayer target) {
		Vec3 here = this.self.position();
		Vec3 meant = this.aim(target, ApostleSilk.beat(line).land());
		Vec3 flat = here.subtract(meant).multiply(1.0, 0.0, 1.0);
		double off = flat.length();
		Vec3 back = off < 0.1 ? Vec3.directionFromRotation(0.0F, this.self.getYRot()).scale(-1.0) : flat.scale(1.0 / off);
		double stands = blow == null ? 2.8 : ApostleSilk.stands(blow);
		switch (line) {
			case TOW_IN, TOW_FOLD -> {
				return off < stands + (line == ApostleMove.TOW_IN ? SHORTEST : 0.0) ? null
					: this.open(here, meant.add(back.scale(stands)), new Vec3(0.0, 0.35, 0.0), meant);
			}
			case TOW_ROUND -> {
				Vec3 behind = Vec3.directionFromRotation(0.0F, target.getYRot()).scale(-stands);
				Vec3 to = meant.add(behind);
				Vec3 side = new Vec3(-back.z, 0.0, back.x).scale(Math.clamp(off * 0.35, 1.4, 3.0));
				// round the side they are already turned away from first
				double turned = behind.x * side.x + behind.z * side.z;
				for (Vec3 bulge : new Vec3[] {turned >= 0.0 ? side : side.scale(-1.0), turned >= 0.0 ? side.scale(-1.0) : side}) {
					Way round = this.open(here, to, bulge.add(0.0, 0.3, 0.0), meant);
					if (round != null) {
						return round;
					}
				}
				return null;
			}
			case TOW_OUT -> {
				Vec3 from = here.subtract(target.position()).multiply(1.0, 0.0, 1.0);
				Vec3 clear = from.lengthSqr() < 0.01 ? back : from.normalize();
				for (double far = OUT_FAR * Math.max(0.6, this.arms()); far >= 4.0; far -= 1.75) {
					for (float turn : new float[] {0.0F, 0.6F, -0.6F, 1.2F, -1.2F}) {
						Way out = this.open(here, here.add(clear.yRot(turn).scale(far)), new Vec3(0.0, 1.3, 0.0), meant);
						if (out != null) {
							return out;
						}
					}
				}
				return null;
			}
			case TOW_PASS, TOW_RETURN -> {
				// by on the side that leaves them at the right hand
				Vec3 left = new Vec3(-back.z, 0.0, back.x).scale(ASIDE);
				return off < SHORTEST ? null : this.open(here, meant.subtract(back.scale(BEYOND)).add(left), left.scale(0.4).add(0.0, 0.25, 0.0), meant);
			}
			case TOW_FALL, TOW_WHEEL -> {
				Vec3 top = meant.add(back.scale(0.8)).add(0.0, ApostleSilk.over(line), 0.0);
				Way up = new Way(here, top, Vec3.ZERO, top.add(0.0, 1.6, 0.0), meant);
				return here.distanceTo(top) <= ApostleSilk.CARRIES * this.arms() && this.clear(up) && this.footing(meant.add(back.scale(1.2))) != null ? up : null;
			}
			case TOW_REEL -> {
				Vec3 chest = meant.add(0.0, 1.1, 0.0);
				boolean level = Math.abs(meant.y - here.y) < 1.5;
				return off >= ApostleSilk.REEL_NEAR && off <= ApostleSilk.REEL_FAR && level && this.sees(chest) ? new Way(here, here, Vec3.ZERO, chest, meant) : null;
			}
			default -> {
				return null;
			}
		}
	}

	/** The way between two places when the arms can hold it, there is a floor at its end and nothing in it. */
	private @Nullable Way open(final Vec3 from, final Vec3 to, final Vec3 bulge, final Vec3 meant) {
		Vec3 floor = this.footing(to);
		if (floor == null || from.distanceTo(floor) > ApostleSilk.CARRIES * this.arms() || from.distanceTo(floor) < 1.0) {
			return null;
		}
		// the bug bites past the end of it, a little over head height: the line is pulled along, not stood under
		Vec3 along = floor.subtract(from).normalize();
		Way way = new Way(from, floor, bulge, floor.add(along.scale(1.4)).add(bulge.multiply(0.6, 0.0, 0.6)).add(0.0, 1.9, 0.0), meant);
		return this.clear(way) ? way : null;
	}

	/** Room to stand at or a little under or over a place, on something that will hold; null for none. */
	private @Nullable Vec3 footing(final Vec3 at) {
		AABB body = this.self.getBoundingBox().deflate(0.05).move(at.subtract(this.self.position()));
		for (double step : new double[] {0.05, 1.05, -0.95, -1.95}) {
			AABB there = body.move(0.0, step, 0.0);
			if (this.self.level().noCollision(this.self, there) && !this.self.level().noCollision(this.self, there.expandTowards(0.0, -1.1, 0.0))) {
				double fall = 0.0;
				while (fall < 1.1 && this.self.level().noCollision(this.self, there.move(0.0, -fall - 0.1, 0.0))) {
					fall += 0.1;
				}
				Vec3 spot = at.add(0.0, step - fall, 0.0);
				return this.self.level().getFluidState(net.minecraft.core.BlockPos.containing(spot)).isEmpty() ? spot : null;
			}
		}
		return null;
	}

	private boolean clear(final Way way) {
		AABB body = this.self.getBoundingBox().deflate(0.08);
		Vec3 here = this.self.position();
		int steps = Math.max(4, (int) Math.ceil(way.from.distanceTo(way.to) / 0.6));
		Vec3 before = way.from;
		for (int i = 1; i <= steps; i++) {
			Vec3 at = way.at((double) i / steps);
			if (!this.self.level().noCollision(this.self, body.move(at.subtract(here)).move(0.0, 0.1, 0.0))
				|| this.self.level() instanceof ServerLevel level && SkytowSnares.across(level, body.move(before.subtract(here)), at.subtract(before))) {
				return false;
			}
			before = at;
		}
		return true;
	}

	private boolean sees(final Vec3 at) {
		return this.self.level().clip(new ClipContext(this.self.getEyePosition(), at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.self)).getType()
			== HitResult.Type.MISS;
	}

	// ── On the line ───────────────────────────────────────────────────

	/** One tick of a line; true when another move has taken its place. */
	boolean run(final ServerLevel level, final @Nullable ServerPlayer target, final ApostleMove move, final int t) {
		if (!move.tows() || target == null) {
			// no one left to go to: nothing holds them up either
			this.drop();
			return false;
		}
		ApostleSilk.Beat beat = ApostleSilk.beat(move);
		if (t == beat.cast() && !this.cast(level, target, move, beat)) {
			return true;
		}
		Way on = this.way;
		if (on == null) {
			return false;
		}
		if (t == beat.bite()) {
			level.playSound(null, on.bug.x, on.bug.y, on.bug.z, MistinnSounds.SKYTOW_WINGS, SoundSource.HOSTILE, 1.2F, 0.85F);
		}
		if (move == ApostleMove.TOW_REEL) {
			return this.reel(level, target, on, beat, t);
		}
		if (move == ApostleMove.TOW_FOLD && t < beat.pull()) {
			// the first line still has the last of them: carried on by it while the second bites
			return this.fly(level, this.self.position().add(this.going.scale(0.2)));
		}
		if (t >= beat.pull() && t < beat.land()) {
			this.lift(true);
			if (t == beat.pull() + 1) {
				this.changes(move);
			}
			if (this.fly(level, on.at(ApostleSilk.along((t - beat.pull() + 1.0) / (beat.land() - beat.pull()))))) {
				return true;
			}
			return t == beat.pull() + LOOKS_AGAIN && (move == ApostleMove.TOW_IN || move == ApostleMove.TOW_ROUND) && this.folds(target, on);
		}
		if (move.falls() && t >= beat.land()) {
			return this.falls(level, target, move, t);
		}
		if (t == beat.land()) {
			this.down(level);
		}
		if (move == ApostleMove.TOW_PASS) {
			return t == beat.land() + 2 && this.returns(target);
		}
		return t == beat.land() + 1 && move != ApostleMove.TOW_OUT && move != ApostleMove.TOW_RETURN && this.follow(target, move);
	}

	/** Set down beyond them with a bug to spare: round, and back the way they came. */
	private boolean returns(final ServerPlayer target) {
		if (this.bugs() <= 0 || Floored.is(target) || !this.self.flesh.hurt().bothHands() || this.way(ApostleMove.TOW_RETURN, null, target) == null) {
			return false;
		}
		this.self.begin(ApostleMove.TOW_RETURN);
		return true;
	}

	/** The bug let go: false when there is no longer a way for it, and the weight already sent has to be stopped. */
	private boolean cast(final ServerLevel level, final ServerPlayer target, final ApostleMove move, final ApostleSilk.Beat beat) {
		Vec3 at = this.self.position();
		this.way = this.bugs() <= 0 ? null : this.way(move, this.blow, target);
		this.caught = false;
		this.pulled = 0.0;
		if (this.way == null) {
			this.self.begin(ApostleMove.LET_GO);
			return false;
		}
		if (move == ApostleMove.TOW_FOLD) {
			Vec3 hung = at.add(this.going.scale(0.2 * beat.pull()));
			this.way = new Way(hung, this.way.to, this.way.bulge, this.way.bug, this.way.meant);
		}
		this.away.add(SkytowService.BACK_TICKS);
		this.let++;
		this.show();
		level.playSound(null, this.self.blockPosition(), MistinnSounds.SKYTOW_CAST, SoundSource.HOSTILE, 1.0F, 0.85F + this.self.getRandom().nextFloat() * 0.1F);
		this.tell(new ApostleLinePayload(this.self.getId(), -1, level.getGameTime() - beat.cast(), beat.cast(), beat.bite(), beat.pull(), beat.land(), false, at, this.way.from, this.way.to,
			this.way.bulge, this.way.bug));
		return true;
	}

	/** The arm for the blow this line is for, taken on the way: there is no time for it at the other end. */
	private void changes(final ApostleMove move) {
		WeaponStyle style = move.sworn() ? WeaponStyle.DRAW : move == ApostleMove.TOW_FALL ? WeaponStyle.CLEAVE : this.blow == null ? null : this.blow.style;
		if (style != null && style != this.self.held()) {
			this.self.arms.take(style);
			this.self.level().playSound(null, this.self.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.HOSTILE, 0.7F, 1.4F);
		}
	}

	/** Carried to a place, or as far toward it as there is room; true when a line strung across the way took them out of the air. */
	private boolean fly(final ServerLevel level, final Vec3 to) {
		Vec3 by = to.subtract(this.self.position());
		if (SkytowSnares.run(level, this.self.getBoundingBox(), by)) {
			this.snap(level);
			return true;
		}
		this.going = by;
		this.self.setDeltaMovement(Vec3.ZERO);
		this.self.move(MoverType.SELF, by);
		this.self.resetFallDistance();
		return false;
	}

	/** Off the line in mid-air with nothing to come of it: they fall from here, and whoever watches is told so, or they would be drawn going on to where it led. */
	private void drop() {
		if (!this.lifted) {
			return;
		}
		this.lift(false);
		Vec3 here = this.self.position();
		this.tell(new ApostleLinePayload(this.self.getId(), -1, this.self.level().getGameTime(), 0, 0, 0, 0, false, here, here, here, Vec3.ZERO,
			this.way == null ? here.add(0.0, 2.0, 0.0) : this.way.bug));
		this.way = null;
	}

	private void lift(final boolean on) {
		if (this.lifted != on) {
			this.lifted = on;
			this.self.setNoGravity(on);
		}
	}

	/** Set down: the ground takes what is left of the going. */
	private void down(final ServerLevel level) {
		this.lift(false);
		this.self.setDeltaMovement(this.going.x * 0.15, -0.1, this.going.z * 0.15);
		level.playSound(null, this.self.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.HOSTILE, 0.8F, 0.8F);
		level.sendParticles(ParticleTypes.CLOUD, this.self.getX(), this.self.getY() + 0.1, this.self.getZ(), 8, 0.3, 0.02, 0.3, 0.05);
	}

	/** Looked at again on the way: the other is not where this line goes, and a second bug would mend it. */
	private boolean folds(final ServerPlayer target, final Way on) {
		double slipped = this.aim(target, ApostleSilk.beat(ApostleMove.TOW_FOLD).land()).subtract(on.meant).horizontalDistance();
		if (!ApostleSilk.folds(slipped, this.means(target)) || this.way(ApostleMove.TOW_FOLD, this.blow, target) == null) {
			return false;
		}
		this.folded++;
		this.self.begin(ApostleMove.TOW_FOLD);
		return true;
	}

	/** On the ground beside them: the blow it was all for, or whatever fits what is found there. */
	private boolean follow(final ServerPlayer target, final ApostleMove line) {
		ApostleMove then = this.self.mind.arrived(target, line, this.blow);
		if (then == null) {
			return false;
		}
		this.followed++;
		this.self.begin(then);
		return true;
	}

	/** 曳空・落: held at the top of the line for a breath, then down on where they are now. */
	private boolean falls(final ServerLevel level, final ServerPlayer target, final ApostleMove move, final int t) {
		int drops = ApostleSilk.drops(move);
		int down = ApostleSilk.down(move);
		if (t < drops) {
			this.self.setDeltaMovement(Vec3.ZERO);
			return false;
		}
		if (t == drops) {
			Vec3 here = this.self.position();
			Vec3 to = this.aim(target, down - drops);
			Vec3 aside = to.subtract(here).multiply(1.0, 0.0, 1.0);
			double far = Math.max(0.0, Math.min(aside.length() - 1.4, DRIFT));
			Vec3 over = new Vec3(here.x, to.y, here.z).add(aside.normalize().scale(far));
			Vec3 floor = this.footing(over);
			floor = floor == null ? this.footing(new Vec3(here.x, to.y, here.z)) : floor;
			this.way = new Way(here, floor == null ? new Vec3(here.x, to.y, here.z) : floor, Vec3.ZERO, here.add(0.0, 1.6, 0.0), to);
			level.playSound(null, this.self.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.HOSTILE, 1.0F, 0.6F);
			this.tell(new ApostleLinePayload(this.self.getId(), -1, level.getGameTime() - t, 0, 0, drops, down, true, here, here, this.way.to, Vec3.ZERO, this.way.bug));
		}
		if (t < down && this.way != null) {
			double u = (t - drops + 1.0) / (down - drops);
			return this.fly(level, this.way.at(u * u));
		}
		if (t == down) {
			this.down(level);
			level.playSound(null, this.self.blockPosition(), SoundEvents.MACE_SMASH_GROUND, SoundSource.HOSTILE, 1.2F, 0.9F);
			level.sendParticles(ParticleTypes.CLOUD, this.self.getX(), this.self.getY() + 0.1, this.self.getZ(), 26, 1.1, 0.05, 1.1, 0.06);
		}
		return false;
	}

	/** 曳空・手繰: whether the bug bit them, and if it did, in they come; a swing of theirs or a line of their own is the way out of it. */
	private boolean reel(final ServerLevel level, final ServerPlayer target, final Way on, final ApostleSilk.Beat beat, final int t) {
		Vec3 chest = target.position().add(0.0, 1.1, 0.0);
		if (t == beat.bite()) {
			this.caught = chest.distanceTo(on.bug) < BITES && this.sees(chest) && !RollService.dodging(target) && SkytowService.bit(target) == null;
			if (this.caught) {
				level.playSound(null, target.blockPosition(), MistinnSounds.SKYTOW_CATCH, SoundSource.HOSTILE, 1.0F, 0.8F);
				this.tell(new ApostleLinePayload(this.self.getId(), target.getId(), level.getGameTime() - t, 0, 0, beat.pull(), beat.land(), false, this.self.position(), on.from, on.to,
					Vec3.ZERO, chest));
			} else {
				this.self.mind.came(ApostleMove.TOW_REEL, false);
			}
		}
		if (!this.caught) {
			return false;
		}
		if (t > beat.bite() && t < beat.land()) {
			if (target.isSwinging() && target.getSwingAnimation(0.0F) <= FRESH || SkytowService.bit(target) != null) {
				this.snap(level);
				return true;
			}
			Vec3 to = this.self.position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
			double left = to.length() - ApostleSilk.HAULED - this.pulled;
			if (t >= beat.pull()) {
				// less and less as they come: they are to stop at the blade's length, not to run into the one who pulls
				this.pulled = left <= 0.4 || t == beat.land() - 1 ? 0.0 : Math.min(1.2, left * 0.35);
				Vec3 haul = to.normalize().scale(this.pulled);
				target.setDeltaMovement(haul.x, target.onGround() && this.pulled > 0.0 ? 0.12 : Math.min(0.0, target.getDeltaMovement().y), haul.z);
				target.syncVelocity = true;
			}
		}
		return t == beat.land() + 1 && this.follow(target, ApostleMove.TOW_REEL);
	}

	// ── Off it ────────────────────────────────────────────────────────

	/** Whether there is silk between them and a bug this tick of a line, for a blow to snap. */
	private static boolean strung(final ApostleMove move, final int t) {
		ApostleSilk.Beat beat = ApostleSilk.beat(move);
		return move.tows() && t > beat.bite() && t <= (move.falls() ? ApostleSilk.drops(move) : beat.land());
	}

	/** A blow found them: on a line, it goes; one that ends them there lets them fall. */
	void struck(final DamageSource source, final float lost) {
		if (!this.self.isAlive()) {
			this.drop();
			return;
		}
		if (lost > 0.0F && this.self.move() != null && strung(this.self.move(), this.self.moveTicks)
			&& source.getEntity() instanceof LivingEntity && this.self.level() instanceof ServerLevel level) {
			this.snap(level);
		}
	}

	/** The silk goes: the bug, torn off with it, is as long again coming home, and they fall out of where they were. */
	private void snap(final ServerLevel level) {
		ApostleMove line = this.self.move();
		this.cut++;
		if (!this.away.isEmpty()) {
			this.away.set(this.away.size() - 1, this.away.getLast() + SkytowService.BACK_TICKS);
		}
		if (line != null) {
			this.self.mind.came(line, false);
		}
		level.playSound(null, this.self.blockPosition(), MistinnSounds.SKYTOW_SNAP, SoundSource.HOSTILE, 1.2F, 0.85F);
		Vec3 bug = this.way == null ? this.self.position().add(0.0, 2.0, 0.0) : this.way.bug;
		Vec3 here = this.self.position();
		this.tell(new ApostleLinePayload(this.self.getId(), -1, level.getGameTime(), 0, 0, 0, 0, false, here, here, here, Vec3.ZERO, bug));
		this.lift(false);
		this.self.begin(ApostleMove.TOW_SNAPPED);
		this.self.setDeltaMovement(this.going.x * 0.45, 0.12, this.going.z * 0.45);
		this.self.syncVelocity = true;
		this.way = null;
	}

	/** The bugs' clocks, and the weight given back the moment no line holds it. */
	void tick() {
		if (this.self.tickCount <= 1) {
			// one written down in mid-air comes back with their weight
			this.self.setNoGravity(false);
		}
		if (!this.awake) {
			return;
		}
		ApostleMove move = this.self.move();
		if (move == null || !move.tows()) {
			this.drop();
			this.going = Vec3.ZERO;
		}
		int out = this.away.size();
		this.away.replaceAll(left -> left - 1);
		this.away.removeIf(left -> left <= 0);
		if (this.away.size() < out) {
			this.show();
			this.self.level().playSound(null, this.self.blockPosition(), MistinnSounds.SKYTOW_BACK, SoundSource.HOSTILE, 0.6F, 1.2F);
		}
	}

	private void tell(final ApostleLinePayload line) {
		for (ServerPlayer watcher : PlayerLookup.tracking(this.self)) {
			ServerPlayNetworking.send(watcher, line);
		}
	}

	/** Test hook: lets go of this line now, for this blow, as if it had been weighed and taken. */
	public void go(final ApostleMove line, final @Nullable ApostleMove then) {
		this.blow = then;
		this.self.begin(line);
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(ApostleLinePayload.TYPE, ApostleLinePayload.CODEC);
	}
}
