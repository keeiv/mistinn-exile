package life.shizune.mistinn.rouge;

import java.util.Map;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.registry.RougeSounds;
import life.shizune.mistinn.wits.Guess;
import life.shizune.mistinn.wits.Lie;
import life.shizune.mistinn.wits.Quarry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What the rougeveil is after, and what comes of the moves it makes for it beyond the blows of its body: where its flowers are
 * set, where it goes as petals, what its song does to whoever hears the end of it, and when all of it stands open.
 */
final class RougeWill {
	/** The shares of its health at which it goes on to the next stretch of a fight. */
	private static final float[] STAGES = {0.75F, 0.5F, 0.25F};
	/** When in each of these it does what it does, in seconds. */
	static final float SETS = 0.75F;
	static final float GOES = 0.72F;
	static final float COMES = 1.70F;
	private static final float SUNG = 5.0F;
	private static final float OPENS = 1.60F;
	/** How soon after they have been set its flowers come up, in ticks: three of them one after another, and each of the nine. */
	private static final int[] THREE = {13, 17, 21};
	private static final int EACH = 15;
	/** When the first of the nine is set, and how long it is from one to the next, in seconds. */
	private static final float FIRST = 1.0F;
	private static final float BETWEEN = 0.42F;
	private static final float HARM = 12.0F;
	private static final float HARM_NINE = 13.0F;
	/** How long what it has sung stays with them, in ticks, and how near somebody has to have been. */
	private static final int DREAMS = 440;
	private static final double HEARD = 40.0;
	/** How much room there has to be about it for it to come open in front of them, and how long it waits for that. */
	private static final double ROOM = 6.0;
	private static final int WANTS_ROOM = 50;

	private final Rougeveil rouge;
	private final Lie lie;
	private final RougeTails tails;
	private final RougeFlowers flowers;
	private final RougeHollows hollows;
	private final RougeMind mind;
	private final RougeAlone alone;
	private final RougeErrand errand;
	private int seen = -1;
	private int step;
	private int stage;
	private int dreams;
	private int brims;
	private boolean credited;
	private @Nullable Vec3 place;
	private @Nullable Vec3 last;

	RougeWill(final Rougeveil rouge) {
		this.rouge = rouge;
		this.lie = new Lie(rouge);
		this.tails = new RougeTails(rouge);
		this.flowers = new RougeFlowers(rouge, this.lie);
		this.hollows = new RougeHollows(rouge, this.lie);
		this.mind = new RougeMind(rouge, this, this.lie);
		this.alone = new RougeAlone(rouge, this.mind, this.lie);
		this.errand = new RougeErrand(rouge, this, this.lie);
	}

	RougeTails tails() {
		return this.tails;
	}

	RougeMind mind() {
		return this.mind;
	}

	RougeAlone alone() {
		return this.alone;
	}

	/** What it has come for, when it has come to a hunt that is not its own. */
	RougeErrand errand() {
		return this.errand;
	}

	RougeHollows hollows() {
		return this.hollows;
	}

	/** Whether whoever is there is still hearing what it has sung. */
	boolean dreams() {
		return this.rouge.tickCount < this.dreams;
	}

	/** How far the fight has gone: 0 at first, 3 at the last. */
	int stage() {
		float share = this.rouge.summons().share();
		int stage = 0;
		while (stage < STAGES.length && share <= STAGES[stage]) {
			stage++;
		}
		return stage;
	}

	void tick(final ServerLevel level) {
		boolean fell = this.mind.watch(level);
		Quarry foe = this.mind.foe();
		boolean fights = this.rouge.visiting() ? this.errand.tick(foe) : this.alone.tick(foe, fell);
		this.rouge.setTarget(fights && foe != null ? foe.who : null);
		int now = this.stage();
		if (now > this.stage) {
			this.stage = now;
			this.tails.goesOn();
		}
		this.goesOn(level, foe);
		this.flowers.tick(level);
		this.hollows.tick();
		if (fights) {
			this.mind.tick(level);
		}
	}

	// ── What its moves do besides striking ─────────────────────────

	/** It has just begun on this. */
	void begun(final RougeThought.Option option, final RougeSight sight) {
		this.credited = false;
		this.place = option.place;
		if (!this.errand.holdsBack() && (this.dreams() || this.rouge.open())) {
			this.hollows.beside(option, sight, this.rouge.open() ? 2 : 1);
		}
	}

	/** It is to come up out of its petals here. */
	void bound(final Vec3 to) {
		this.place = to;
	}

	/** One of the nine is to come up here. */
	void sets(final Vec3 at) {
		this.flowers.sets(at, EACH, HARM_NINE);
	}

	/** What it began on is what it will do: its flower is lit, and that is heard as well as seen. */
	void rings() {
		if (!this.rouge.isSilent()) {
			Vec3 at = this.rouge.where("head");
			this.rouge.level().playSound(null, at.x, at.y, at.z, RougeSounds.CLINKS, SoundSource.HOSTILE, 1.0F, 1.35F);
		}
	}

	private void goesOn(final ServerLevel level, final @Nullable Quarry foe) {
		if (this.rouge.times() != this.seen) {
			this.seen = this.rouge.times();
			this.step = 0;
			this.last = null;
		}
		RougeMove move = this.rouge.doing();
		float moment = this.rouge.moment();
		switch (move) {
			case SCATTER -> {
				if (foe != null && this.passes(0, moment, SETS)) {
					this.scatters(foe);
				}
			}
			case VEIL -> this.goesAsPetals(level, moment, foe);
			case SONG -> {
				if (this.passes(0, moment, SUNG)) {
					this.sung(level);
				}
			}
			case OPEN -> {
				if (this.passes(0, moment, OPENS)) {
					this.tails.opens(this.stage());
					petals(level, this.rouge.where("chest"), 120, 5.0);
				}
			}
			case NINE -> {
				if (foe != null && this.step < RougeTails.ALL && this.passes(this.step, moment, FIRST + this.step * BETWEEN)) {
					this.nine(foe, this.step - 1);
				}
			}
			case SPENT -> {
				if (this.passes(0, moment, 0.1F)) {
					this.tails.falls();
					petals(level, this.rouge.where("back1"), 90, 4.0);
				}
			}
			default -> {
			}
		}
	}

	/** Whether this step of a move is to be taken now, and has not been. */
	private boolean passes(final int number, final float moment, final float at) {
		if (this.step != number || moment < at) {
			return false;
		}
		this.step++;
		return true;
	}

	/** Where somebody would be by then who did the nth of what they most often do at the look of this. */
	private Vec3 habit(final Quarry foe, final RougeMove move, final int nth, final float soon) {
		RougeSight sight = RougeSight.of(this.rouge, foe, this.lie, this.rouge.level().getGameTime(), false);
		Response answer = foe.model().responses(move.family(), sight.near()).entrySet().stream().filter(each -> each.getKey() != Response.STAY && each.getKey() != Response.TRADE)
			.sorted(Map.Entry.<Response, Double>comparingByValue().reversed().thenComparing(Map.Entry::getKey)).skip(nth).map(Map.Entry::getKey).findFirst().orElse(Response.ROLL_LEFT);
		double[] at = new double[3];
		Guess.way(answer, sight.stand(), soon, false).at(soon, at);
		return sight.world(at[0], at[2]).with(net.minecraft.core.Direction.Axis.Y, foe.at().y);
	}

	/** Three flowers: one where they are, and one at each of the two places they would sooner be. */
	private void scatters(final Quarry foe) {
		this.flowers.sets(foe.at(this.rouge.level().getGameTime(), 3), THREE[0], HARM);
		this.flowers.sets(this.habit(foe, RougeMove.SCATTER, 0, THREE[1] * 0.05F), THREE[1], HARM);
		this.flowers.sets(this.habit(foe, RougeMove.SCATTER, 1, THREE[2] * 0.05F), THREE[2], HARM);
	}

	/** One of the nine: where they are going, and every other time where they always go instead. It is set, and does not follow them. */
	private void nine(final Quarry foe, final int nth) {
		Vec3 at = nth % 2 == 0 ? foe.at(this.rouge.level().getGameTime(), EACH - 2) : this.habit(foe, RougeMove.NINE, nth / 2 % 2, EACH * 0.05F);
		if (this.last != null && this.last.subtract(at).horizontalDistance() < 1.4) {
			at = this.habit(foe, RougeMove.NINE, (nth + 1) % 3, EACH * 0.05F);
		}
		this.last = at;
		this.sets(at);
	}

	/** It is no more than petals, and then it is itself, somewhere else. Where they go can be seen. */
	private void goesAsPetals(final ServerLevel level, final float moment, final @Nullable Quarry foe) {
		if (this.place == null) {
			return;
		}
		if (this.passes(0, moment, GOES)) {
			petals(level, this.rouge.where("chest"), 90, 3.5);
			this.last = this.rouge.position();
		}
		if (moment > GOES && moment < COMES && this.last != null) {
			double gone = (moment - GOES) / (COMES - GOES);
			Vec3 at = this.last.lerp(this.place, gone);
			level.sendParticles(RougeFlowers.RED, at.x, at.y + 0.5, at.z, 22, 1.1, 0.3, 1.1, 0.01);
			level.sendParticles(ParticleTypes.CHERRY_LEAVES, at.x, at.y + 1.0, at.z, 6, 1.2, 0.3, 1.2, 0.0);
		}
		if (this.passes(1, moment, (GOES + COMES) * 0.5F)) {
			Vec3 them = foe == null ? this.place.add(0.0, 0.0, 1.0) : foe.at(level.getGameTime(), 10);
			this.rouge.comesUp(this.place, RougeSteps.yaw(this.place, them));
			this.rouge.aimAt(them.add(0.0, 1.0, 0.0));
		}
		if (this.passes(2, moment, COMES)) {
			petals(level, this.rouge.where("chest"), 90, 3.5);
		}
	}

	/** Whoever has heard all of it hears it for a while yet, and there is more than one of it. */
	private void sung(final ServerLevel level) {
		boolean any = false;
		for (ServerPlayer each : level.players()) {
			if (RougeBlows.hurts(each) && each.distanceTo(this.rouge) < HEARD) {
				each.sendSystemMessage(Component.translatable("message.mistinn.rougeveil.dream").withStyle(ChatFormatting.LIGHT_PURPLE), true);
				any = true;
			}
		}
		if (any) {
			this.dreams = this.rouge.tickCount + DREAMS;
		}
		petals(level, this.rouge.where("head"), 110, 6.0);
	}

	/** With all of its tails open it wants no more than the room to open the rest; and while that lasts it ends it in its own time. Whether it has begun on either. */
	boolean opens(final RougeSight sight) {
		if (this.errand.holdsBack()) {
			return false;
		}
		if (this.tails.closes() && !sight.up()) {
			this.rouge.aimAt(sight.them().add(0.0, 1.0, 0.0));
			this.rouge.perform(RougeMove.NINE);
			return true;
		}
		if (!this.tails.full(this.stage())) {
			this.brims = 0;
			return false;
		}
		if (sight.near() < ROOM && ++this.brims < WANTS_ROOM) {
			return false;
		}
		this.brims = 0;
		this.rouge.aimAt(sight.them().add(0.0, 1.0, 0.0));
		this.rouge.perform(RougeMove.OPEN);
		return true;
	}

	static void petals(final ServerLevel level, final Vec3 at, final int many, final double wide) {
		level.sendParticles(RougeFlowers.RED, at.x, at.y, at.z, many, wide * 0.4, 1.4, wide * 0.4, 0.02);
		level.sendParticles(RougeFlowers.PALE, at.x, at.y, at.z, many / 3, wide * 0.4, 1.2, wide * 0.4, 0.02);
		level.sendParticles(ParticleTypes.CHERRY_LEAVES, at.x, at.y + 1.0, at.z, many / 2, wide * 0.5, 1.0, wide * 0.5, 0.0);
	}

	// ── What it hears of ───────────────────────────────────────────

	void harmed(final LivingEntity victim) {
		this.mind.harmed(victim);
		if (!(victim instanceof Player) || this.credited) {
			return;
		}
		if (this.mind.turned()) {
			// they went by what they were shown
			this.credited = true;
			this.tails.fooled();
		}
	}

	/** A blow has done it this much harm. */
	void wounded(final DamageSource source, final float harm) {
		Quarry one = this.mind.of(source.getEntity());
		if (harm > 0.0F && source.getEntity() instanceof Player hunter) {
			this.alone.struck();
			this.errand.struck(hunter, harm);
			if (one != null) {
				one.dealt(harm, this.rouge.level().getGameTime());
			}
		}
	}

	/** It is over, for this time, and the hunters had the better of it or not: what it has learned of them is kept. */
	void over(final boolean won) {
		this.mind.keeps(won);
		this.flowers.wither();
		this.hollows.scatter();
		this.dreams = 0;
	}
}
