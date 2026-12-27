package life.shizune.mistinn.wendrake;

import java.util.EnumSet;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Input;
import org.jspecify.annotations.Nullable;

/**
 * 放韁: a rider who marks a place from the saddle lets go of the reins, and it takes them there by itself while they have
 * both hands for something else. Any key that would ride it takes the reins up again.
 */
public final class Errand extends Goal {
	private static final double THERE = 3.5;
	/** How long it may come no nearer before it gives the reins back. */
	private static final int BAFFLED = 260;

	private final Wendrake self;
	private final Wayfinder finder;
	private @Nullable BlockPos to;
	private double nearest;
	private int waited;
	/** The keys the rider still has a hand to from before they let go of the reins. */
	private int held;

	Errand(final Wendrake self) {
		this.self = self;
		this.finder = new Wayfinder(self);
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	/** The rider marked a place: if it is their own that they ride, it goes there. Returns whether it does. */
	public static boolean marked(final ServerPlayer rider, final BlockPos place) {
		if (!(rider.getVehicle() instanceof Wendrake self) || !self.isTamed() || !self.isSaddled() || self.getFirstPassenger() != rider || Trail.flat(place, self.blockPosition()) < THERE) {
			return false;
		}
		self.errand().send(place, keys(rider));
		rider.sendOverlayMessage(Component.translatable("message.mistinn.wendrake.loose", self.getDisplayName()).withStyle(ChatFormatting.GRAY));
		return true;
	}

	void send(final BlockPos place, final int keys) {
		this.held = keys;
		this.to = place;
		this.nearest = Double.MAX_VALUE;
		this.waited = 0;
		this.finder.begin();
		this.self.setLoose(true);
	}

	@Nullable BlockPos to() {
		return this.to;
	}

	void end() {
		this.to = null;
		this.self.setLoose(false);
		this.self.claws(false);
	}

	/** Whether the rider has taken up the reins: a hand newly put to any of the keys that ride. */
	private boolean taken(final ServerPlayer rider) {
		int keys = keys(rider);
		this.held &= keys;
		return (keys & ~this.held) != 0;
	}

	private static int keys(final ServerPlayer rider) {
		Input keys = rider.getLastClientInput();
		return (keys.forward() ? 1 : 0) | (keys.backward() ? 2 : 0) | (keys.left() ? 4 : 0) | (keys.right() ? 8 : 0) | (keys.jump() ? 16 : 0);
	}

	@Override
	public boolean canUse() {
		return this.to != null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void stop() {
		this.self.getNavigation().stop();
		this.end();
	}

	@Override
	public void tick() {
		if (this.to == null || !(this.self.getFirstPassenger() instanceof ServerPlayer rider)) {
			this.end();
			return;
		}
		if (this.taken(rider)) {
			this.end();
			return;
		}
		double off = Trail.flat(this.self.blockPosition(), this.to);
		if (off < THERE) {
			this.end();
			rider.sendOverlayMessage(Component.translatable("message.mistinn.wendrake.there").withStyle(ChatFormatting.GRAY));
			return;
		}
		if (off < this.nearest - 2.0) {
			this.nearest = off;
			this.waited = 0;
		} else if (++this.waited > BAFFLED) {
			this.end();
			rider.sendOverlayMessage(Component.translatable("message.mistinn.wendrake.baffled").withStyle(ChatFormatting.GRAY));
			return;
		}
		this.finder.go((ServerLevel) this.self.level(), this.to);
	}
}
