package life.shizune.mistinn.hunt;

import java.util.UUID;
import life.shizune.mistinn.living.LivingBeast;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.team.PartyScale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What has got into one great beast ({@link BeastAilment}). It is the beast that keeps count and not whoever shot it, so a
 * party's arrows add up. Each time one has told, it takes more of it to tell again, and for a while after, none gets in.
 */
public final class BeastAilments {
	/** How much of one it takes to tell, how much harder it is each time after, and how much more for each hunter past the first. */
	public static final float NEEDS = 6.0F;
	public static final float HARDER = 1.7F;
	public static final float EACH_HUNTER = 0.5F;
	/** Of what a beast carries itself, the share that gets into it. */
	public static final float USED_TO = 0.5F;
	/** Ticks after one has let go before any more gets in. */
	public static final int QUIET = 160;
	/** The share of its life one poisoning takes, and how many ticks apart. It never takes the last of it. */
	public static final float VENOM = 0.03F;
	public static final int VENOM_EVERY = 20;
	/** How much harder the blow that wakes it lands. */
	public static final float ASLEEP = 1.5F;
	/** Ticks of falling asleep before its weight is on the ground, and its rest once it is let go. */
	private static final int DOWN = 24;
	private static final int REST = 12;

	private final GreatBeast beast;
	private final BeastTraps traps;
	private final Capture capture;
	private final BeastWind wind;
	private final BeastMeal meal;
	private final BeastTracks tracks;
	private final float[] built = new float[BeastAilment.values().length];
	private final int[] times = new int[BeastAilment.values().length];
	private final int[] quiet = new int[BeastAilment.values().length];
	private @Nullable BeastAilment holds;
	private int left;
	private int sick;
	private @Nullable UUID poisoner;

	BeastAilments(final GreatBeast beast) {
		this.beast = beast;
		this.traps = new BeastTraps(beast);
		this.capture = new Capture(beast);
		this.wind = new BeastWind(beast);
		this.meal = new BeastMeal(beast);
		this.tracks = new BeastTracks(beast);
	}

	/** The traps it has trodden on: they hold it as paralysis and sleep do, and one of them all at a time. */
	public BeastTraps traps() {
		return this.traps;
	}

	/** What of the smoke that takes it alive is in it. */
	public Capture capture() {
		return this.capture;
	}

	/** How much breath it has left. */
	public BeastWind wind() {
		return this.wind;
	}

	/** The prints it leaves. */
	public BeastTracks tracks() {
		return this.tracks;
	}

	/** The meat it has smelled, and is at. */
	public BeastMeal meal() {
		return this.meal;
	}

	/** Puts this much of one into it, 1 for a shot worth calling one; returns whether that was enough. */
	public boolean build(final ServerLevel level, final BeastAilment ailment, final float amount, final @Nullable ServerPlayer by) {
		int at = ailment.ordinal();
		if (!this.takes() || this.quiet[at] > 0 || ailment.holds() && (this.holds != null || this.traps.in() != null)) {
			return false;
		}
		this.built[at] += this.carries(ailment.element()) ? amount * USED_TO : amount;
		if (this.built[at] < this.needs(ailment) || ailment.holds() && this.beast instanceof Grindmaw && this.beast.isNoGravity()) {
			// under the ground, or in the middle of its leap: it tells with the next
			return false;
		}
		this.built[at] = 0.0F;
		this.times[at]++;
		if (ailment.holds()) {
			this.hold(ailment);
		} else {
			this.sick = ailment.lasts();
			this.poisoner = by == null ? null : by.getUUID();
			this.quiet[at] = ailment.lasts() + QUIET;
		}
		ailment.element().sound(level, this.middle(), 2.0F);
		ailment.element().trail(level, this.middle(), 40, this.beast.getBbWidth() * 0.6);
		Component said = Component.translatable("message.mistinn.hunt.ailment." + ailment.id(), this.beast.getDisplayName()).withStyle(ChatFormatting.GOLD);
		for (ServerPlayer hunter : level.getEntitiesOfClass(ServerPlayer.class, this.beast.getBoundingBox().inflate(48.0))) {
			hunter.sendOverlayMessage(said);
		}
		return true;
	}

	/** Whether any of them gets into it: a beast with a body and a will of its own shrugs them off, and one asleep in its lair is left to it. */
	public boolean takes() {
		return this.beast.isAlive() && !this.beast.sleeping() && !(this.beast instanceof LivingBeast);
	}

	/** How much of this one it takes to tell now. */
	public float needs(final BeastAilment ailment) {
		int hunters = Math.max(1, this.beast.getAttachedOrElse(PartyScale.HUNTERS, 1));
		return NEEDS * (1.0F + EACH_HUNTER * (hunters - 1)) * (float) Math.pow(HARDER, this.times[ailment.ordinal()]);
	}

	/** How near this one is to telling, 0 to 1. */
	public float built(final BeastAilment ailment) {
		return this.built[ailment.ordinal()] / this.needs(ailment);
	}

	/** Whether poison is at work in it. */
	public boolean poisoned() {
		return this.sick > 0;
	}

	private boolean carries(final BeastElement element) {
		return this.beast instanceof HuntBeast hunted && (hunted.beastKind().element() == element || hunted.beastKind().second() == element);
	}

	private void hold(final BeastAilment ailment) {
		if (this.beast instanceof HuntBeast hunted) {
			// whatever it was at, or had in its claws, it lets go of
			hunted.reset();
		}
		this.holds = ailment;
		this.left = ailment.lasts();
		this.beast.getNavigation().stop();
		this.beast.setDeltaMovement(0.0, Math.min(0.0, this.beast.getDeltaMovement().y), 0.0);
		if (ailment == BeastAilment.PARALYSIS) {
			this.beast.begin(BeastTrips.dazed(this.beast), ailment.lasts());
		} else {
			this.beast.setMove(0);
			this.beast.playSound(SoundEvents.RAVAGER_STUNNED, 2.0F, 0.5F);
		}
		this.beast.setAttached(MistinnAttachments.BEAST_HELD, ailment.ordinal() + 1);
	}

	/** Lets it go, and neither of the two that hold it gets in for a while. */
	private void free() {
		this.holds = null;
		this.quiet[BeastAilment.PARALYSIS.ordinal()] = QUIET;
		this.quiet[BeastAilment.SLEEP.ordinal()] = QUIET;
		this.beast.setAttached(MistinnAttachments.BEAST_HELD, 0);
		this.beast.end(REST);
	}

	/** Each tick it is up; whether something holds it, and it does nothing of its own. */
	boolean tick(final ServerLevel level) {
		this.tracks.walks(level);
		if (this.capture.tick(level)) {
			return true;
		}
		for (int i = 0; i < this.quiet.length; i++) {
			this.quiet[i] = Math.max(0, this.quiet[i] - 1);
		}
		this.sicken(level);
		if (this.traps.tick(level)) {
			this.meal.leave();
			return true;
		}
		if (this.holds == null) {
			if (this.meal.tick(level, this.beast.getTarget())) {
				return true;
			}
			this.wind.tick(level, this.beast.getTarget());
			return this.wind.stopped();
		}
		this.meal.leave();
		this.beast.getNavigation().stop();
		if (this.left % 4 == 0) {
			this.holds.element().trail(level, this.holds == BeastAilment.SLEEP ? this.beast.ahead(this.beast.length() * 0.35, 1.2) : this.middle(), 3,
				this.holds == BeastAilment.SLEEP ? 0.4 : this.beast.getBbWidth() * 0.5);
		}
		if (this.holds == BeastAilment.SLEEP && this.left == this.holds.lasts() - DOWN) {
			this.beast.playSound(SoundEvents.HEAVY_CORE_FALL, 2.5F, 0.5F);
		}
		if (--this.left <= 0) {
			this.free();
		}
		return true;
	}

	private void sicken(final ServerLevel level) {
		if (this.sick <= 0) {
			return;
		}
		this.sick--;
		if (this.sick % 5 == 0) {
			BeastElement.POISON.trail(level, this.middle(), 2, this.beast.getBbWidth() * 0.5);
		}
		// taken straight from its life: a wound this small must not have the next blow glance off
		float bite = Math.min(this.beast.getMaxHealth() * VENOM * VENOM_EVERY / BeastAilment.POISON.lasts(), this.beast.getHealth() - 1.0F);
		if (this.sick % VENOM_EVERY != 0 || bite <= 0.0F) {
			return;
		}
		this.beast.setHealth(this.beast.getHealth() - bite);
		if (this.poisoner != null) {
			this.beast.dealt.merge(this.poisoner, bite, Float::sum);
		}
	}

	/** Wakes it, if it was put to sleep. */
	void wake() {
		this.wind.recover();
		if (this.holds == BeastAilment.SLEEP) {
			this.free();
		}
	}

	private Vec3 middle() {
		return this.beast.position().add(0.0, this.beast.getBbHeight() * 0.6, 0.0);
	}
}
