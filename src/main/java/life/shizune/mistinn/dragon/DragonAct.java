package life.shizune.mistinn.dragon;

import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What it has made up its mind to do: a move, who and what place it is meant for, how far and how far round it is carried
 * beside what it usually is, the way the lane goes if it is a bow, and which lamps are let go, how long after it begins.
 */
record DragonAct(DragonMove move, @Nullable LivingEntity meant, Vec3 at, float stride, float swing, float lane, List<Send> sends) {
	/** One lamp set to swell this many ticks after the move begins, and how fast it goes for its kind. */
	record Send(DragonLamp lamp, int after, double pace) {
	}

	static DragonAct of(final DragonMove move, final @Nullable LivingEntity meant, final Vec3 at) {
		return new DragonAct(move, meant, at, 1.0F, 1.0F, SaltFire.NONE, List.of());
	}

	DragonAct with(final List<Send> let) {
		return new DragonAct(this.move, this.meant, this.at, this.stride, this.swing, this.lane, let);
	}
}
