package life.shizune.mistinn.shore;

import life.shizune.mistinn.edition.Edition;
import life.shizune.mistinn.net.Mnp;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.world.ShoreMist;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * The dead come up out of the shore mist. A hunter inside a lighthouse's mist now and then finds
 * something a little way off in it: a salt corpse, on its feet or lying where it fell, waiting; a
 * lamp thrall, its lantern a blue point in the grey; or a shade, half there. Never more than a few
 * round one hunter;
 * never in the open land, never for a hunter who cannot be hurt.
 */
public final class ShoreSpawner {
	private static final int EVERY = 100;
	private static final float CHANCE = 0.6F;
	/** At most this many of the mist's creatures this close round a hunter. */
	public static final int CAP = 3;
	public static final double NEAR = 48.0;
	/** How far off they come up: out of sight in the thick of the mist, not at the hunter's elbow. */
	public static final int CLOSEST = 18;
	public static final int FARTHEST = 32;
	/** The share of them that are lamp thralls, and that are shades; the rest are corpses. */
	private static final float THRALLS = 0.3F;
	private static final float SHADES = 0.2F;
	/**
	 * Round a hunter of the frostsilver edition the mist gives up more of its shades and fewer of its lamps: as the
	 * creatures round a player of one of a pair of games are that game's, what comes up round a hunter is their own
	 * edition's mix ({@link Edition}). Every kind still comes, in either.
	 */
	private static final float FROST_THRALLS = 0.15F;
	private static final float FROST_SHADES = 0.35F;
	/**
	 * And each edition has one creature of the mist that only its own hunters meet, as each of a pair of games keeps a
	 * few creatures to itself: round a gilded hunter the gilt moth, drawn to their light; round a frostsilver hunter
	 * the rime hermit, dug into the shore in its frosted bell. They take their share from the corpses.
	 */
	private static final float OWN = 0.15F;
	/** How often a gilt moth brings a second up with it. */
	public static final float PAIRED = 0.5F;

	private ShoreSpawner() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(ShoreSpawner::tick);
	}

	private static void tick(final MinecraftServer server) {
		if (server.getTickCount() % EVERY != 0) {
			return;
		}
		ServerLevel overworld = server.overworld();
		if (overworld.getDifficulty() == Difficulty.PEACEFUL) {
			return;
		}
		for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
			if (hunter.level() == overworld && !hunter.isSpectator() && !hunter.isCreative() && hunter.getRandom().nextFloat() < CHANCE) {
				tryOnce(hunter);
			}
		}
	}

	/** One try at bringing one of them up in the mist round the hunter; what came up, or null. */
	public static @Nullable Mob tryOnce(final ServerPlayer hunter) {
		return tryOnce(hunter, kind(Mnp.edition(hunter), hunter.getRandom().nextFloat()));
	}

	/** Which of the mist's creatures a roll brings up round a hunter of an edition. */
	public static EntityType<? extends Mob> kind(final Edition edition, final float roll) {
		boolean silver = edition == Edition.SILVER;
		float thralls = silver ? FROST_THRALLS : THRALLS;
		float shades = silver ? FROST_SHADES : SHADES;
		if (roll < thralls) {
			return MistinnEntities.LAMP_THRALL;
		}
		if (roll < thralls + shades) {
			return MistinnEntities.MIST_SHADE;
		}
		if (roll < thralls + shades + OWN) {
			return own(edition);
		}
		return MistinnEntities.SALT_CORPSE;
	}

	/** The mist's creature only hunters of an edition meet. */
	public static EntityType<? extends Mob> own(final Edition edition) {
		return edition == Edition.SILVER ? MistinnEntities.RIME_HERMIT : MistinnEntities.GILT_MOTH;
	}

	/** One try at bringing one of this kind up in the mist round the hunter (also a test hook). */
	public static @Nullable Mob tryOnce(final ServerPlayer hunter, final EntityType<? extends Mob> kind) {
		ServerLevel level = hunter.level();
		if (!level.dimension().equals(Level.OVERWORLD) || !inMist(level, hunter.getX(), hunter.getZ())) {
			return null;
		}
		if (round(level, hunter) >= CAP) {
			return null;
		}
		RandomSource random = hunter.getRandom();
		for (int attempt = 0; attempt < 8; attempt++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double distance = CLOSEST + random.nextDouble() * (FARTHEST - CLOSEST);
			int x = (int) Math.floor(hunter.getX() + Math.cos(angle) * distance);
			int z = (int) Math.floor(hunter.getZ() + Math.sin(angle) * distance);
			if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
				continue;
			}
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			BlockPos feet = new BlockPos(x, y, z);
			if (!level.getFluidState(feet.below()).isEmpty() || !level.getFluidState(feet).isEmpty()
				|| !level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP)) {
				continue;
			}
			if (!level.noCollision(MistinnEntities.SALT_CORPSE.getSpawnAABB(x + 0.5, y, z + 0.5))) {
				continue;
			}
			Mob creature = kind.create(level, EntitySpawnReason.EVENT);
			if (creature == null) {
				return null;
			}
			// a moth comes up on the wing, a little above the ground; a hermit lies dug in where it is
			creature.snapTo(x + 0.5, y + (creature instanceof GiltMoth ? 1.5 : 0.0), z + 0.5, random.nextFloat() * 360.0F, 0.0F);
			if (creature instanceof SaltCorpse corpse && random.nextBoolean()) {
				corpse.lieDormant(false);
			}
			level.addFreshEntity(creature);
			// moths often come in twos: half the time a second rises with the first, if the round has room and the air is clear
			if (creature instanceof GiltMoth && random.nextFloat() < PAIRED && round(level, hunter) < CAP) {
				Mob second = kind.create(level, EntitySpawnReason.EVENT);
				if (second != null) {
					second.snapTo(x + 0.5 + random.nextDouble() * 2.0 - 1.0, y + 1.8, z + 0.5 + random.nextDouble() * 2.0 - 1.0, random.nextFloat() * 360.0F, 0.0F);
					if (level.noCollision(second)) {
						level.addFreshEntity(second);
					}
				}
			}
			return creature;
		}
		return null;
	}

	/** How many of the mist's creatures are round the hunter. */
	public static int round(final ServerLevel level, final ServerPlayer hunter) {
		return level.getEntitiesOfClass(Mob.class, hunter.getBoundingBox().inflate(NEAR),
			mob -> mob instanceof SaltCorpse || mob instanceof LampThrall || mob instanceof MistShade || mob instanceof GiltMoth
				|| mob instanceof RimeHermit).size();
	}

	/** Whether a place is inside some lighthouse's mist. */
	public static boolean inMist(final ServerLevel level, final double x, final double z) {
		for (BlockPos lighthouse : ShoreMist.lighthouses(level)) {
			if (Math.hypot(lighthouse.getX() + 0.5 - x, lighthouse.getZ() + 0.5 - z) <= ShoreMist.REACH) {
				return true;
			}
		}
		return false;
	}
}
