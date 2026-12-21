package life.shizune.mistinn.training;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import static life.shizune.mistinn.training.TrainingService.LESSON;
import static life.shizune.mistinn.training.TrainingService.POD_SEAT;
import static life.shizune.mistinn.training.TrainingService.SEAT;
import static life.shizune.mistinn.training.TrainingService.announce;

/** The drop pod at the end of training: the seat a recruit boards and the move down to the world below. */
public final class TrainingPod {
	private TrainingPod() {
	}

	static boolean inSeat(final ServerPlayer player) {
		Entity vehicle = player.getVehicle();
		return vehicle != null && vehicle.entityTags().contains(POD_SEAT);
	}

	static void board(final ServerPlayer player) {
		ServerLevel level = player.level();
		ArmorStand seat = level.getEntitiesOfClass(ArmorStand.class, new AABB(SEAT).inflate(1.0),
			stand -> stand.entityTags().contains(POD_SEAT)).stream().findFirst().orElseGet(() -> createSeat(level));
		if (seat == null || !move(player, level, SEAT) || !player.startRiding(seat, true, true)) {
			return;
		}
		if (player.getAttached(LESSON) != TrainingLesson.DEPLOY) {
			level.playSound(null, SEAT, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 0.7F);
			announce(player, TrainingLesson.DEPLOY);
		}
	}

	private static @Nullable ArmorStand createSeat(final ServerLevel level) {
		ArmorStand seat = EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.STRUCTURE);
		if (seat != null) {
			seat.addTag(POD_SEAT);
			seat.setInvisible(true);
			seat.setNoGravity(true);
			seat.noPhysics = true;
			seat.snapTo(SEAT.getX() + 0.5, SEAT.getY() - 0.2, SEAT.getZ() + 0.5, 180.0F, 0.0F);
			level.addFreshEntity(seat);
		}
		return seat;
	}

	static boolean move(final ServerPlayer player, final ServerLevel destination, final BlockPos pos) {
		// face the bunk exit on arrival, the pen on a retry and the front of the pod when boarding
		float yaw = pos.equals(TrainingGround.ENTRY) ? -90.0F : pos.equals(TrainingGround.SNEAK_START) ? -110.0F : 180.0F;
		return player.teleportTo(destination, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), yaw, 0.0F, true);
	}
}
