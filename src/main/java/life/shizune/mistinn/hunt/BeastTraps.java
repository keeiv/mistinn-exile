package life.shizune.mistinn.hunt;

import life.shizune.mistinn.living.LivingBeast;
import life.shizune.mistinn.registry.MistinnAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One great beast and the traps it has trodden on. Caught, it does nothing of its own until it has worked itself free, and
 * the next of the same kind it is out of in half the time. For a while after, it looks where it treads.
 */
public final class BeastTraps {
	/** What each time before leaves of the time one holds it, and the least that ever leaves. */
	public static final float SOONER = 0.5F;
	public static final int LEAST = 40;
	/** Ticks after it is out in which it steps over whatever is set for it. */
	public static final int WARY = 200;
	/** What is left of the time for a beast that is at home in what holds it: under the ground, or with thunder in it. */
	public static final float AT_HOME = 0.5F;
	/** How deep one that goes into the ground stands in it, against how tall it is. */
	public static final float DEEP = 0.36F;
	/** The share of the way to the middle of the trap it is drawn each tick. */
	private static final double DRAWN = 0.18;
	private static final int REST = 14;

	/** What comes of a beast treading on one: it goes on as if there were none, it is held, or it is too much for any trap. */
	public enum Tread {
		PAST, HELD, CRUSHED
	}

	private final GreatBeast beast;
	private final int[] times = new int[Trap.values().length];
	private @Nullable Trap in;
	private Vec3 middle = Vec3.ZERO;
	private int left;
	private int wary;

	BeastTraps(final GreatBeast beast) {
		this.beast = beast;
	}

	/** It has come onto one, whose middle is here. */
	public Tread tread(final ServerLevel level, final Trap trap, final Vec3 at) {
		if (!this.beast.isAlive() || this.beast.sleeping() || this.in != null || this.wary > 0 || BeastAilment.holding(this.beast) != null
			|| !this.beast.onGround() || this.beast.isNoGravity()) {
			return Tread.PAST;
		}
		if (crushes(this.beast)) {
			this.tell(level, "crushed", trap);
			return Tread.CRUSHED;
		}
		if (this.beast instanceof HuntBeast hunted) {
			// whatever it was at, or had in its claws, it lets go of
			hunted.reset();
		}
		this.in = trap;
		this.middle = at;
		this.left = this.holds(trap);
		this.times[trap.ordinal()]++;
		this.beast.getNavigation().stop();
		this.beast.begin(BeastTrips.dazed(this.beast), this.left);
		this.beast.setAttached(MistinnAttachments.BEAST_HELD, trap.held());
		this.beast.playSound(SoundEvents.RAVAGER_STUNNED, 2.5F, 0.7F);
		if (trap == Trap.STORMWIRE) {
			BeastElement.THUNDER.sound(level, this.beast.position(), 2.5F);
			this.crackle(level, 40);
		} else {
			this.throwEarth(level, 60);
		}
		this.tell(level, this.beast.ailments().capture().weak() ? "weak" : trap.id(), trap);
		return Tread.HELD;
	}

	/** Whether this one is too much for any trap: a beast with a will of its own, an elder, or one that is riven. */
	public static boolean crushes(final GreatBeast beast) {
		return beast instanceof LivingBeast || beast instanceof Elder || Frenzy.of(beast) > 0;
	}

	/** How long one of these would hold it now, in ticks. */
	public int holds(final Trap trap) {
		float home = this.atHome(trap) ? AT_HOME : 1.0F;
		return Math.max(LEAST, Math.round(trap.holds() * this.beast.ailments().wind().held() * home * (float) Math.pow(SOONER, this.times[trap.ordinal()])));
	}

	private boolean atHome(final Trap trap) {
		return switch (trap) {
			case SINKSTAKE -> this.beast instanceof Grindmaw;
			case STORMWIRE -> this.beast instanceof HuntBeast hunted && (hunted.beastKind().element() == BeastElement.THUNDER || hunted.beastKind().second() == BeastElement.THUNDER);
		};
	}

	/** Which one it is in, if any. */
	public @Nullable Trap in() {
		return this.in;
	}

	/** Each tick; whether one has hold of it. */
	boolean tick(final ServerLevel level) {
		this.wary = Math.max(0, this.wary - 1);
		if (this.in == null) {
			return false;
		}
		this.beast.getNavigation().stop();
		Vec3 way = this.middle.subtract(this.beast.position()).scale(DRAWN);
		this.beast.setDeltaMovement(way.x, Math.min(0.0, this.beast.getDeltaMovement().y), way.z);
		if (this.in == Trap.STORMWIRE) {
			if (this.left % 3 == 0) {
				this.crackle(level, 4);
			}
			if (this.left % 22 == 0) {
				BeastElement.THUNDER.sound(level, this.beast.position(), 1.2F);
			}
		} else if (this.left % 9 == 0) {
			this.throwEarth(level, 12);
			this.beast.playSound(SoundEvents.ROOTED_DIRT_BREAK, 1.6F, 0.6F);
		}
		if (--this.left <= 0) {
			this.free(level);
		}
		return true;
	}

	/** It is let go of where it is, and nothing is thrown about: it has gone under in it. */
	void let() {
		this.in = null;
		this.beast.setAttached(MistinnAttachments.BEAST_HELD, 0);
	}

	/** Out of it, with whatever it was in thrown about. */
	private void free(final ServerLevel level) {
		Trap was = this.in;
		this.in = null;
		this.wary = WARY;
		this.beast.setAttached(MistinnAttachments.BEAST_HELD, 0);
		if (was == Trap.STORMWIRE) {
			this.crackle(level, 30);
		} else {
			this.throwEarth(level, 80);
		}
		this.beast.playSound(SoundEvents.RAVAGER_ATTACK, 2.5F, 0.6F);
		this.beast.end(REST);
	}

	private void crackle(final ServerLevel level, final int count) {
		Vec3 middle = this.beast.position().add(0.0, this.beast.getBbHeight() * 0.45, 0.0);
		BeastElement.THUNDER.trail(level, middle, count, this.beast.getBbWidth() * 0.5);
	}

	private void throwEarth(final ServerLevel level, final int count) {
		BlockState ground = this.beast.getBlockStateOn();
		if (!ground.isAir()) {
			double wide = this.beast.getBbWidth() * 0.45;
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), this.beast.getX(), this.beast.getY() + 0.2, this.beast.getZ(), count, wide, 0.25, wide, 0.25);
		}
	}

	private void tell(final ServerLevel level, final String what, final Trap trap) {
		Component said = Component.translatable("message.mistinn.trap." + what, this.beast.getDisplayName(), Component.translatable("block.mistinn." + trap.id())).withStyle(ChatFormatting.GOLD);
		for (ServerPlayer hunter : level.getEntitiesOfClass(ServerPlayer.class, this.beast.getBoundingBox().inflate(48.0))) {
			hunter.sendOverlayMessage(said);
		}
	}

	/** How far below where it stands the body of this one is, in blocks: a beast that has gone into the ground is struck where it is seen. */
	public static double sunk(final Entity beast) {
		return beast instanceof GreatBeast great && Trap.holding(great) == Trap.SINKSTAKE ? great.getBbHeight() * DEEP : 0.0;
	}
}
