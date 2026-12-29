package life.shizune.mistinn.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * How much breath a great beast has left. Every blow it throws takes some, and in a rage it goes faster. Out of it, the
 * beast is tired for a while: the rage goes out of it, it walks slowly and rests long between its blows, and at first, and
 * again after every {@link #BLOWS} of them, it stands with its head down and gets its breath back. One the mist has eaten never tires, nor one
 * making its last stand, nor any on the duel ground.
 */
public final class BeastWind {
	/** Ticks of its own blows it has breath for, and how much faster a rage goes through it. */
	public static final int BREATH = 900;
	public static final float RAGING = 1.5F;
	/** How much longer it lasts in one that has lived through many hunts, in an elder, and for each level of a frenzy. */
	private static final float SEASONED = 1.4F;
	private static final float ELDER = 1.4F;
	private static final float EACH_LEVEL = 0.04F;
	/** How long it is tired for, in ticks, and how much sooner one that fights with its head is over it. */
	public static final int TIRED = 340;
	private static final float SOONER = 0.7F;
	/** Its rests and its pace while it is tired, against its own. */
	public static final float RESTS = 1.7F;
	private static final double SLOWER = -0.4;
	/** After this many blows it has to stop, for this many ticks. */
	public static final int BLOWS = 2;
	public static final int STOPS = 54;
	/** How much longer a trap holds a tired one. */
	public static final float HELD = 1.25F;
	/** Ticks between one breath and the next, tired and stopped. */
	private static final int BREATHES = 30;
	private static final int GASPS = 17;
	private static final Identifier PACE = Mistinn.id("weary");

	/** What one sees of it: nothing, that it is tired, that it has stopped for breath, or that it is at a meal. */
	public enum State {
		FRESH, TIRED, STOPPED, EATING
	}

	/** Its state's place in the list, sent to everyone so that it can be drawn. */
	public static final AttachmentType<Integer> STATE = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("beast_wind"), builder -> builder
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);

	private final GreatBeast beast;
	private float spent;
	private int left;
	private int stops;
	private int blows;

	BeastWind(final GreatBeast beast) {
		this.beast = beast;
	}

	/** The class is loaded, and its data registered with it. */
	public static void register() {
	}

	/** What one sees of this beast's breath, on both sides. */
	public static State of(final @Nullable Entity beast) {
		int at = beast instanceof GreatBeast ? beast.getAttachedOrElse(STATE, 0) : 0;
		return at > 0 && at < State.values().length ? State.values()[at] : State.FRESH;
	}

	/** Whether it is one that tires at all, as it is now. */
	public boolean tires() {
		if (!(this.beast instanceof HuntBeast || this.beast instanceof Cinderback || this.beast instanceof Grindmaw)) {
			return false;
		}
		boolean lastStand = this.beast.mind().standing()
			|| Frenzy.of(this.beast) >= FrenzyMoves.STAND_FROM && this.beast.getHealth() < this.beast.getMaxHealth() * FrenzyMoves.STAND_AT;
		return this.beast.mark() != BeastMark.MISTBITTEN && !lastStand && !DuelService.practice(this.beast.level());
	}

	/** Ticks of blows this one has breath for. */
	public float breath() {
		float lasts = BREATH * (1.0F + EACH_LEVEL * Frenzy.of(this.beast));
		lasts *= this.beast.mark() == BeastMark.VETERAN ? SEASONED : 1.0F;
		return this.beast instanceof Elder ? lasts * ELDER : lasts;
	}

	/** A move of this many ticks has begun: a blow takes breath. */
	void spend(final int move, final int time) {
		if (this.left == 0 && BeastTrips.blow(this.beast, move)) {
			this.spent += time * (this.beast.angry() ? RAGING : 1.0F);
		}
	}

	public boolean tired() {
		return this.left > 0;
	}

	/** Whether it has stopped for breath, and does nothing whatever is in front of it. */
	public boolean stopped() {
		return this.stops > 0;
	}

	/** How much longer than another a trap holds it. */
	float held() {
		return this.tired() ? HELD : 1.0F;
	}

	/** The rest it takes after the move now ending, from the one it would have taken. */
	int rest(final int ending, final int plain) {
		if (!this.tired()) {
			return plain;
		}
		int longer = Math.round(plain * RESTS);
		if (!BeastTrips.blow(this.beast, ending) || ++this.blows < BLOWS) {
			return longer;
		}
		this.stop();
		return plain;
	}

	/** Each tick it is up and about. */
	void tick(final ServerLevel level, final @Nullable LivingEntity target) {
		if (this.left > 0) {
			this.tired(level);
			return;
		}
		if (target == null) {
			this.spent = Math.max(0.0F, this.spent - 1.0F);
		} else if (this.beast.move() == 0 && this.spent >= this.breath() && this.tires()) {
			this.tire(level);
		}
	}

	/** It is out of breath now. */
	public void tire(final ServerLevel level) {
		this.spent = 0.0F;
		this.left = Math.round(TIRED * (this.beast.mind().active() ? SOONER : 1.0F));
		this.stop();
		this.beast.playSound(SoundEvents.RAVAGER_STUNNED, 2.0F, 0.75F);
		Component said = Component.translatable("message.mistinn.hunt.tired", this.beast.getDisplayName()).withStyle(ChatFormatting.GOLD);
		for (ServerPlayer hunter : level.getEntitiesOfClass(ServerPlayer.class, this.beast.getBoundingBox().inflate(48.0))) {
			hunter.sendOverlayMessage(said);
		}
	}

	private void stop() {
		this.blows = 0;
		this.beast.getNavigation().stop();
		this.stops = STOPS;
		this.show(State.STOPPED);
	}

	private void tired(final ServerLevel level) {
		if (!this.tires() || --this.left <= 0) {
			this.recover();
			return;
		}
		if (this.stops > 0 && --this.stops == 0) {
			this.show(State.TIRED);
		}
		int each = this.stops > 0 ? GASPS : BREATHES;
		if (this.left % each == 0 && !this.beast.limping()) {
			Vec3 mouth = this.beast.ahead(this.beast.length() * 0.45, this.beast.getBbHeight() / this.beast.size() * 0.45);
			level.sendParticles(ParticleTypes.CLOUD, mouth.x, mouth.y, mouth.z, this.stops > 0 ? 7 : 4, 0.22, 0.12, 0.22, 0.015);
			this.beast.playSound(SoundEvents.HORSE_BREATHE, 1.8F, this.stops > 0 ? 0.5F : 0.55F);
		}
	}

	/** It has its breath back: over it, asleep, or past caring. */
	void recover() {
		this.left = 0;
		this.stops = 0;
		this.blows = 0;
		this.spent = 0.0F;
		this.show(State.FRESH);
	}

	/** It has its head down to a meal, or has left it. */
	void eats(final boolean at) {
		this.show(at ? State.EATING : this.tired() ? State.TIRED : State.FRESH);
	}

	private void show(final State state) {
		if (of(this.beast) == state) {
			return;
		}
		this.beast.setAttached(STATE, state.ordinal());
		AttributeInstance speed = this.beast.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed != null) {
			speed.removeModifier(PACE);
			if (state != State.FRESH) {
				speed.addTransientModifier(new AttributeModifier(PACE, state == State.TIRED ? SLOWER : -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			}
		}
	}
}
