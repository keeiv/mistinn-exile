package life.shizune.mistinn.wendrake;

import java.util.EnumSet;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.team.DownService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What a wendrake does for the hunter it is with. */
final class Heed {
	private Heed() {
	}

	/** 羽哨: it has heard the whistle, and comes. */
	static final class Called extends Goal {
		static final int LASTS = 900;
		private static final double THERE = 3.4;
		private final Wendrake self;
		private final Wayfinder finder;
		private int ticks;
		private boolean whistled;

		Called(final Wendrake self) {
			this.self = self;
			this.finder = new Wayfinder(self);
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		void whistle() {
			this.whistled = true;
			this.ticks = 0;
		}

		@Override
		public boolean canUse() {
			ServerPlayer hunter = this.self.hunter();
			return this.whistled && hunter != null && hunter.level() == this.self.level() && !this.self.isVehicle() && !this.self.isComing();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			this.ticks = 0;
			this.self.setSleeping(false);
			this.finder.begin();
		}

		@Override
		public void stop() {
			this.whistled = false;
			this.self.claws(false);
			this.self.getNavigation().stop();
		}

		@Override
		public void tick() {
			ServerPlayer hunter = this.self.hunter();
			ServerLevel level = getServerLevel(this.self);
			if (hunter == null || ++this.ticks > LASTS) {
				this.whistled = false;
				return;
			}
			double off = this.self.distanceTo(hunter);
			if (off < THERE) {
				this.self.settle(hunter.blockPosition());
				this.self.getLookControl().setLookAt(hunter);
				this.whistled = false;
				return;
			}
			if (off < Wayfinder.REACH && this.ticks % 10 == 1) {
				Path way = this.self.getNavigation().createPath(hunter, 2);
				if (way != null && way.canReach()) {
					this.finder.rest();
					this.self.claws(false);
					this.self.getNavigation().moveTo(way, off > 12.0 ? 1.7 : 1.25);
					return;
				}
			}
			if (this.self.getNavigation().isDone()) {
				this.finder.go(level, hunter.blockPosition());
			}
		}
	}

	/** 叼走: its hunter lies downed with things about them, and it takes them by the collar and drags them out of it. */
	static final class Dragging extends Goal {
		static final double SEES = 24.0;
		private static final double HOLDS = 2.6;
		/** How far it takes them, and how clear of anything hostile is clear enough. */
		private static final double TAKES = 26.0;
		private static final double CLEAR = 18.0;
		private final Wendrake self;
		private @Nullable Vec3 from;
		private @Nullable BlockPos to;
		private final Wayfinder finder;
		private int ticks;

		Dragging(final Wendrake self) {
			this.self = self;
			this.finder = new Wayfinder(self);
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			ServerPlayer hunter = this.self.hunter();
			return hunter != null && DownService.isDown(hunter) && hunter.level() == this.self.level() && !this.self.isVehicle()
				&& this.self.distanceTo(hunter) < SEES;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			this.ticks = 0;
			this.from = null;
			this.to = null;
			this.self.setSleeping(false);
			this.self.cry(MistinnSounds.WENDRAKE_ALARM, 1.0F);
		}

		@Override
		public void stop() {
			this.self.claws(false);
			this.self.setCarrying(false);
			this.self.getNavigation().stop();
		}

		@Override
		public void tick() {
			ServerPlayer hunter = this.self.hunter();
			ServerLevel level = getServerLevel(this.self);
			if (hunter == null) {
				return;
			}
			this.ticks++;
			DownService.Down down = DownService.get(hunter);
			boolean seenTo = down != null && down.rescuer() >= 0;
			if (this.from == null) {
				if (this.self.distanceTo(hunter) < HOLDS && !seenTo) {
					this.from = hunter.position();
					this.to = away(level, hunter);
					this.finder.begin();
				} else if (this.ticks % 5 == 1) {
					this.self.getNavigation().moveTo(hunter, 1.8);
				}
				return;
			}
			double gone = hunter.position().distanceTo(this.from);
			boolean on = !seenTo && this.to != null && gone < TAKES && this.self.distanceTo(hunter) < 5.0 && this.ticks < 500;
			this.self.setCarrying(on);
			if (!on) {
				// a hand on them, or far enough: it stands over them and looks about
				this.self.getNavigation().stop();
				this.self.claws(false);
				LivingEntity foe = foe(level, this.self, CLEAR);
				if (foe != null) {
					this.self.getLookControl().setLookAt(foe);
					if (!seenTo && this.ticks % 60 == 0) {
						this.from = null;
					}
				} else {
					this.self.getLookControl().setLookAt(hunter);
				}
				return;
			}
			this.finder.go(level, this.to);
			pull(this.self, hunter);
		}

		/** The way there is least about to follow. */
		private static BlockPos away(final ServerLevel level, final ServerPlayer hunter) {
			Vec3 push = Vec3.ZERO;
			for (Monster foe : level.getEntitiesOfClass(Monster.class, hunter.getBoundingBox().inflate(SEES), Monster::isAlive)) {
				Vec3 off = hunter.position().subtract(foe.position()).multiply(1.0, 0.0, 1.0);
				push = push.add(off.normalize().scale(1.0 / Math.max(1.0, off.length())));
			}
			Vec3 way = push.lengthSqr() < 1.0E-4 ? hunter.getForward().multiply(-1.0, 0.0, -1.0) : push;
			way = way.normalize().scale(TAKES + 6.0);
			return BlockPos.containing(hunter.position().add(way));
		}

		/** Along behind its beak, over a step as over the flat. */
		private static void pull(final Wendrake self, final ServerPlayer hunter) {
			Vec3 beak = self.position().add(Vec3.directionFromRotation(0.0F, self.yBodyRot).scale(-1.3));
			Vec3 off = beak.subtract(hunter.position());
			if (off.horizontalDistance() < 0.3) {
				return;
			}
			double pace = Math.min(0.55, off.horizontalDistance() * 0.4);
			Vec3 way = off.multiply(1.0, 0.0, 1.0).normalize().scale(pace);
			double up = hunter.horizontalCollision || off.y > 0.6 ? 0.3 : hunter.getDeltaMovement().y;
			hunter.setDeltaMovement(way.x, up, way.z);
			hunter.syncVelocity = true;
			hunter.resetFallDistance();
		}
	}

	/** 守夜: by night it lies down where it is, and is up again with a low cry before anything hostile has come near. */
	static final class Watching extends Goal {
		static final double HEARS = 22.0;
		private final Wendrake self;
		private int up;

		Watching(final Wendrake self) {
			this.self = self;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			if (this.up > 0) {
				this.up--;
				return false;
			}
			return this.self.level() instanceof ServerLevel level && Homeward.dark(level) && !this.self.isVehicle() && !this.self.isComing()
				&& this.self.onGround() && !this.self.isInWater() && !this.self.isLeashed() && this.self.hurtTime == 0 && this.self.getRandom().nextInt(30) == 0
				&& foe(level, this.self, HEARS) == null;
		}

		@Override
		public boolean canContinueToUse() {
			return this.up == 0 && this.self.level() instanceof ServerLevel level && Homeward.dark(level) && !this.self.isVehicle() && this.self.hurtTime == 0
				&& !this.self.isInWater();
		}

		@Override
		public void start() {
			this.self.getNavigation().stop();
			this.self.setSleeping(true);
		}

		@Override
		public void stop() {
			this.self.setSleeping(false);
			this.up = Math.max(this.up, 120);
		}

		@Override
		public void tick() {
			if (this.self.tickCount % 10 > 1 || !(this.self.level() instanceof ServerLevel level)) {
				return;
			}
			LivingEntity foe = foe(level, this.self, HEARS);
			if (foe == null) {
				return;
			}
			this.up = 260;
			this.self.setSleeping(false);
			this.self.getLookControl().setLookAt(foe);
			this.self.cry(MistinnSounds.WENDRAKE_ALARM, 1.3F);
			ServerPlayer hunter = this.self.hunter();
			if (hunter != null && hunter.level() == level && hunter.distanceTo(this.self) < 32.0F) {
				hunter.sendOverlayMessage(Component.translatable("message.mistinn.wendrake.watch", this.self.getDisplayName()).withStyle(ChatFormatting.GOLD));
			}
		}
	}

	/** The nearest hostile thing it would hear coming: on its own level and with no more than a wall between. */
	static @Nullable LivingEntity foe(final ServerLevel level, final Wendrake self, final double within) {
		AABB about = self.getBoundingBox().inflate(within, 6.0, within);
		return level.getNearestEntity(level.getEntitiesOfClass(LivingEntity.class, about, e -> e instanceof Enemy && e.isAlive() && !e.isSpectator()),
			TargetingConditions.forNonCombat().range(within), self, self.getX(), self.getY(), self.getZ());
	}
}
