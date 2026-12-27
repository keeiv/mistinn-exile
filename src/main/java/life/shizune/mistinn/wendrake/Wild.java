package life.shizune.mistinn.wendrake;

import java.util.EnumSet;
import java.util.UUID;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.wild.Airs;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What a wendrake that is nobody's does about hunters: it winds them and is off, and it bolts with one on its back. */
final class Wild {
	/** How far down the wind it knows a hunter by their smell, and how far it lets one it sees come: running, walking, crouched. */
	static final double WINDS = 34.0;
	private static final double RUNNING = 18.0;
	private static final double WALKING = 11.0;
	private static final double CROUCHED = 3.2;

	private Wild() {
	}

	/** The hunter this one would run from now, if any. */
	static @Nullable ServerPlayer shies(final Wendrake self, final ServerLevel level) {
		for (ServerPlayer player : level.players()) {
			if (!player.isAlive() || player.isSpectator() || player.isCreative() || self.knows(player)) {
				continue;
			}
			double far = self.distanceTo(player);
			if (far > WINDS) {
				continue;
			}
			// down the wind of them, by smell; and else by sight, less so of one who holds out food
			boolean winded = far > 3.0 && Airs.down(level, player.position(), self.position()) > 0.6;
			double near = player.isSprinting() ? RUNNING : player.isShiftKeyDown() ? CROUCHED : WALKING;
			boolean food = self.isFood(player.getMainHandItem()) || self.isFood(player.getOffhandItem());
			if (winded || far < near * (food && !player.isSprinting() ? 0.25 : 1.0) && self.hasLineOfSight(player)) {
				return player;
			}
		}
		return null;
	}

	/** 看風: it puts its head up and cries out first, and then it is gone. */
	static final class Shy extends Goal {
		private static final int STARES = 22;
		private final Wendrake self;
		private @Nullable ServerPlayer from;
		private int ticks;

		Shy(final Wendrake self) {
			this.self = self;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (this.self.isTamed() || this.self.isVehicle() || this.self.tickCount % 5 != 0 || !(this.self.level() instanceof ServerLevel level)) {
				return false;
			}
			this.from = shies(this.self, level);
			return this.from != null;
		}

		@Override
		public boolean canContinueToUse() {
			return this.from != null && this.from.isAlive() && !this.self.isVehicle() && this.from.level() == this.self.level()
				&& (this.ticks < STARES + 6 || !this.self.getNavigation().isDone() || this.self.distanceTo(this.from) < WINDS + 4.0 && this.ticks < 400);
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			this.ticks = 0;
			this.self.getNavigation().stop();
			this.self.setSleeping(false);
			this.self.cry(MistinnSounds.WENDRAKE_ALARM, 1.2F);
		}

		@Override
		public void tick() {
			this.ticks++;
			if (this.ticks < STARES) {
				this.self.getLookControl().setLookAt(this.from);
				return;
			}
			if (this.self.getNavigation().isDone() && this.ticks % 4 == 0) {
				// well away: the furthest from them of a few places
				Vec3 away = null;
				for (int i = 0; i < 5; i++) {
					Vec3 other = DefaultRandomPos.getPosAway(this.self, 22, 8, this.from.position());
					if (other != null && (away == null || other.distanceToSqr(this.from.position()) > away.distanceToSqr(this.from.position()))) {
						away = other;
					}
				}
				if (away != null) {
					this.self.getNavigation().moveTo(away.x, away.y, away.z, 1.7);
				}
			}
		}

		@Override
		public void stop() {
			this.from = null;
			this.self.getNavigation().stop();
		}
	}

	/** 跟著牠跑: with a hunter on its back for the first time it runs where it likes, and throws one who does not go with it. */
	static final class Bolting extends Goal {
		/** How long it runs, how far off its line the rider may look, and for how long in all, in ticks. */
		static final int RUNS = 240;
		static final float WITH = 42.0F;
		static final int SLIPS = 34;
		private final Wendrake self;
		private int ticks;
		private int slips;
		private int turns;
		private float heading;

		Bolting(final Wendrake self) {
			this.self = self;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return !this.self.isTamed() && this.self.getFirstPassenger() instanceof ServerPlayer;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			this.ticks = 0;
			this.slips = 0;
			this.turns = 34;
			this.heading = this.self.getYRot();
			this.self.cry(MistinnSounds.WENDRAKE_CRY, 1.0F);
		}

		@Override
		public void tick() {
			if (!(this.self.getFirstPassenger() instanceof ServerPlayer rider)) {
				return;
			}
			this.ticks++;
			if (--this.turns <= 0) {
				this.turns = 26 + this.self.getRandom().nextInt(22);
				float by = 45.0F + this.self.getRandom().nextFloat() * 60.0F;
				this.heading += this.self.getRandom().nextBoolean() ? by : -by;
			}
			if (this.ticks % 4 == 0) {
				this.run();
			}
			float off = Math.abs(Mth.wrapDegrees(rider.getYRot() - this.self.yBodyRot));
			// the first moments are for getting hold of it
			if (this.ticks > 20) {
				this.slips = off > WITH ? this.slips + 1 : Math.max(0, this.slips - (this.ticks % 3 == 0 ? 1 : 0));
			}
			if (this.ticks % 10 == 0) {
				boolean loose = this.slips > SLIPS / 2;
				rider.sendOverlayMessage(Component.translatable(loose ? "message.mistinn.wendrake.slipping" : "message.mistinn.wendrake.hold_on")
					.withStyle(loose ? ChatFormatting.RED : ChatFormatting.GRAY));
			}
			if (this.slips >= SLIPS) {
				this.self.throwOff(rider, true);
			} else if (this.ticks >= RUNS) {
				this.self.takesTo(rider);
			}
		}

		/** On along its line, or as near to it as there is a way. */
		private void run() {
			Vec3 at = this.self.position();
			for (int i = 0; i < 7; i++) {
				float yaw = this.heading + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * 35.0F;
				Vec3 to = at.add(Vec3.directionFromRotation(0.0F, yaw).scale(9.0));
				if (this.self.getNavigation().moveTo(to.x, to.y, to.z, 1.55)) {
					this.heading = yaw;
					return;
				}
			}
			this.heading += 180.0F;
		}

		@Override
		public void stop() {
			this.self.getNavigation().stop();
		}
	}

	/** Whether {@code who} is the one it has taken food from. */
	static boolean same(final @Nullable UUID kept, final Entity who) {
		return who instanceof Player && who.getUUID().equals(kept);
	}
}
