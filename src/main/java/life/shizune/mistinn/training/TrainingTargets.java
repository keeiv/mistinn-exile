package life.shizune.mistinn.training;

import life.shizune.mistinn.registry.MistinnEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import static life.shizune.mistinn.training.TrainingService.DUMMIES;
import static life.shizune.mistinn.training.TrainingService.DUMMY;
import static life.shizune.mistinn.training.TrainingService.SPARRING;

/** The training range's targets: the practice mobs set up for each lesson, the dummies and how often they were struck, and the sparring partner. */
public final class TrainingTargets {
	private TrainingTargets() {
	}

	static void target(final ServerLevel level, final BlockPos pos, final String tag, final boolean keeper) {
		AABB room = new AABB(pos).inflate(20.0);
		if (!level.getEntitiesOfClass(Mob.class, room, mob -> mob.entityTags().contains(tag)).isEmpty()) {
			return;
		}
		Mob target = keeper ? MistinnEntities.SNUFFER.create(level, EntitySpawnReason.STRUCTURE)
			: EntityTypes.HUSK.create(level, EntitySpawnReason.STRUCTURE);
		if (target != null) {
			target.addTag(tag);
			target.setCustomName(Component.translatable(keeper ? "training.mistinn.keeper" : "training.mistinn.target"));
			target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(keeper ? 42.0 : 12.0);
			target.setHealth(target.getMaxHealth());
			target.setPersistenceRequired();
			target.setNoAi(!keeper);
			target.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
			level.addFreshEntity(target);
		}
	}

	/** A practice husk of the station's: no wits, a lot of health, tagged for its lesson. */
	static @Nullable Mob practice(final ServerLevel level, final double x, final double y, final double z, final String tag,
		final String name, final boolean thinks) {
		Mob mob = EntityTypes.HUSK.create(level, EntitySpawnReason.STRUCTURE);
		if (mob == null) {
			return null;
		}
		mob.addTag(tag);
		mob.setCustomName(Component.translatable(name));
		mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
		mob.setHealth(mob.getMaxHealth());
		mob.setPersistenceRequired();
		mob.setNoAi(!thinks);
		mob.snapTo(x, y, z, 0.0F, 0.0F);
		level.addFreshEntity(mob);
		return mob;
	}

	static java.util.List<Mob> tagged(final ServerLevel level, final BlockPos near, final String tag) {
		return level.getEntitiesOfClass(Mob.class, new AABB(near).inflate(24.0), mob -> mob.entityTags().contains(tag));
	}

	/** Three dummies, close enough together to catch in one sweep at the forge or on the pier. */
	static void dummies(final ServerLevel level, final BlockPos spot, final String name) {
		if (!tagged(level, spot, DUMMY).isEmpty()) {
			return;
		}
		for (double[] at : DUMMIES) {
			Mob dummy = practice(level, spot.getX() + 0.5 + at[0], spot.getY(), spot.getZ() + 0.5 + at[1], DUMMY, name, false);
			if (dummy != null) {
				dummy.setYRot(180.0F);
				dummy.setYHeadRot(180.0F);
				dummy.setYBodyRot(180.0F);
			}
		}
	}

	/** How many of the dummies one blow has just hurt. */
	static int struck(final ServerLevel level, final BlockPos spot) {
		int hurt = 0;
		for (Mob dummy : tagged(level, spot, DUMMY)) {
			if (dummy.hurtTime >= 9) {
				hurt++;
			}
			dummy.setHealth(dummy.getMaxHealth());
		}
		return hurt;
	}

	/** The sparring husk: it hunts the hunter, winds up its blows, and is hard to kill. */
	static void sparring(final ServerLevel level, final BlockPos spot) {
		if (tagged(level, spot, SPARRING).isEmpty()) {
			practice(level, spot.getX() + 0.5, spot.getY(), spot.getZ() - 3.5, SPARRING, "training.mistinn.sparring", true);
		}
	}
}
