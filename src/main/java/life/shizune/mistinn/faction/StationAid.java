package life.shizune.mistinn.faction;

import com.mojang.serialization.Codec;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.team.RescueService;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The station looks after its own: a hunter with nobody else to help, struck down near a patrol of theirs, goes down instead of dying,
 * however often it has happened. One of the patrol comes over, the medic if there is one, kneels, binds what bleeds and brings them back;
 * the rest stand guard. While one of them is near, the time a downed hunter has does not run.
 */
public final class StationAid {
	/** How near a patrol must be to see a hunter fall, and how far off they lose them again. */
	public static final double SEES = 32.0;
	private static final double LOSES = 48.0;
	/** Ticks one of them tries to walk over before getting there some way of their own. */
	private static final int TRIES = 260;

	/** A hunter who went down with only the station to help: with the patrol gone, their time runs, and they are not dead at once. Death ends it. */
	public static final AttachmentType<Boolean> LONE = AttachmentRegistry.<Boolean>create(Mistinn.id("station_aid"), builder -> builder
		.persistent(Codec.BOOL));

	private StationAid() {
	}

	/** Those of the station's patrol within {@code range}, on either side of the wire. */
	private static List<FactionFighter> patrol(final Player player, final double range) {
		return player.level().getEntitiesOfClass(FactionFighter.class, player.getBoundingBox().inflate(range),
			fighter -> fighter.getType() == MistinnEntities.STATION_PATROL && fighter.isAlive() && !fighter.isNoAi() && !Bands.beaten(fighter) && fighter.distanceTo(player) <= range);
	}

	/** Whether one of the patrol is near enough to help: to one already down, a little further off. */
	public static boolean near(final Player player) {
		return !patrol(player, DownService.isDown(player) ? LOSES : SEES).isEmpty();
	}

	/** Who goes to this hunter: whoever is at it already, or the medic, or the nearest. */
	private static @Nullable FactionFighter helper(final Player casualty, final DownService.Down down) {
		return patrol(casualty, LOSES).stream().min(Comparator.<FactionFighter>comparingInt(fighter -> fighter.getId() == down.rescuer() ? 0 : fighter.look() == FactionLook.PATROL_2 ? 1 : 2)
			.thenComparingDouble(fighter -> fighter.distanceToSqr(casualty))).orElse(null);
	}

	/** The downed hunter this one of the patrol is seeing to, or null. */
	public static @Nullable ServerPlayer patient(final FactionFighter fighter) {
		if (fighter.getType() != MistinnEntities.STATION_PATROL) {
			return null;
		}
		for (Player player : fighter.level().players()) {
			DownService.Down down = DownService.get(player);
			if (down != null && player instanceof ServerPlayer casualty && casualty.isAlive() && casualty.hasAttached(LONE)
				&& (down.rescuer() < 0 || down.rescuer() == fighter.getId()) && helper(casualty, down) == fighter) {
				return casualty;
			}
		}
		return null;
	}

	/** What bleeds is bound before they are let up. */
	public static void bind(final ServerPlayer player) {
		for (BodyPart part : BodyPart.values()) {
			if (WoundService.drains(player, part)) {
				WoundService.treat(player, part);
			}
		}
	}

	/** Over to a downed hunter, down beside them, and at it until they are up. */
	static final class AidGoal extends Goal {
		private final FactionFighter self;
		private @Nullable ServerPlayer patient;
		private int tried;

		AidGoal(final FactionFighter self) {
			this.self = self;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			this.patient = patient(this.self);
			return this.patient != null;
		}

		@Override
		public boolean canContinueToUse() {
			return this.canUse();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			this.tried = 0;
		}

		@Override
		public void stop() {
			this.patient = null;
			this.self.getNavigation().stop();
		}

		@Override
		public void tick() {
			if (this.patient == null) {
				return;
			}
			this.self.setTarget(null);
			this.self.getLookControl().setLookAt(this.patient, 40.0F, 40.0F);
			if (this.self.distanceTo(this.patient) <= RescueService.REACH - 0.7) {
				this.tried = 0;
				this.self.getNavigation().stop();
				RescueService.aid(this.self, this.patient);
				return;
			}
			if (this.tried++ % 10 == 0) {
				this.self.getNavigation().moveTo(this.patient, 1.35);
			}
			if (this.tried > TRIES) {
				// a ledge or a ditch between them: there is always some way down
				this.tried = 0;
				this.across(this.patient);
			}
		}

		/** Beside the hunter, where there is room to stand, or right where they lie. */
		private void across(final ServerPlayer to) {
			Vec3 at = to.position();
			for (BlockPos spot : BlockPos.betweenClosed(to.blockPosition().offset(-1, 0, -1), to.blockPosition().offset(1, 0, 1))) {
				Vec3 stand = Vec3.atBottomCenterOf(spot);
				if (!spot.equals(to.blockPosition()) && !this.self.level().getBlockState(spot.below()).getCollisionShape(this.self.level(), spot.below()).isEmpty()
					&& this.self.level().noCollision(this.self, this.self.getType().getDimensions().makeBoundingBox(stand))) {
					at = stand;
					break;
				}
			}
			this.self.teleportTo(at.x, at.y, at.z);
		}
	}
}
