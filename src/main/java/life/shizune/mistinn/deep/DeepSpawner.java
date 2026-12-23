package life.shizune.mistinn.deep;

import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import org.jspecify.annotations.Nullable;

/**
 * The deep places' own creatures, set down a few at a time round a hunter inside them: salt mimics lying hidden on the
 * Salt Embers' floor, out where a hunter might walk, and rust jellies drifting in the open air of the Rust Reef, over
 * the islands. They keep their own counts and take nothing from the Nether's or the End's.
 */
public final class DeepSpawner {
	private static final int EVERY = 160;
	private static final float CHANCE = 0.45F;
	/** At most this many of each this close round a hunter. */
	public static final int CAP = 3;
	public static final double NEAR = 48.0;
	/** How far from the hunter one is set down. */
	public static final int CLOSEST = 12;
	public static final int FARTHEST = 28;
	/** How far below a jelly ground must lie, so that it drifts over the islands and not out in the open void. */
	public static final int OVER = 14;

	private DeepSpawner() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(DeepSpawner::tick);
	}

	private static void tick(final MinecraftServer server) {
		if (server.getTickCount() % EVERY != 0) {
			return;
		}
		for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
			if (hunter.level().getDifficulty() != Difficulty.PEACEFUL && hunter.level().isSpawningMonsters()
				&& hunter.isAlive() && !hunter.isSpectator() && !hunter.isCreative() && hunter.getRandom().nextFloat() < CHANCE) {
				tryOnce(hunter);
			}
		}
	}

	/** One try at setting a creature of the place the hunter stands in down round them (also a test hook); it, or null. */
	public static @Nullable Object tryOnce(final ServerPlayer hunter) {
		ServerLevel level = hunter.level();
		DeepPlaces.Place place = DeepService.at(level, hunter.getX(), hunter.getZ());
		if (place == null) {
			return null;
		}
		return place.kind() == DeepPlaces.Kind.SALT_EMBERS ? mimic(level, hunter, place) : jelly(level, hunter, place);
	}

	private static @Nullable SaltMimic mimic(final ServerLevel level, final ServerPlayer hunter, final DeepPlaces.Place place) {
		if (level.getEntitiesOfClass(SaltMimic.class, hunter.getBoundingBox().inflate(NEAR)).size() >= CAP) {
			return null;
		}
		RandomSource random = hunter.getRandom();
		for (int attempt = 0; attempt < 12; attempt++) {
			BlockPos column = round(hunter, random);
			if (column == null || place.distance(column.getX(), column.getZ()) > place.radius()) {
				continue;
			}
			// the floor nearest the hunter's own height, so that it lies where they might walk
			for (int dy = 0; dy <= 12; dy++) {
				for (int sign : new int[] {-1, 1}) {
					BlockPos feet = column.atY(hunter.getBlockY() + sign * dy);
					if (floor(level, feet)) {
						SaltMimic mimic = MistinnEntities.SALT_MIMIC.create(level, EntitySpawnReason.EVENT);
						if (mimic == null) {
							return null;
						}
						mimic.snapTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
						level.addFreshEntity(mimic);
						return mimic;
					}
				}
			}
		}
		return null;
	}

	private static boolean floor(final ServerLevel level, final BlockPos feet) {
		BlockPos below = feet.below();
		return level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir()
			&& level.getFluidState(below).isEmpty() && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
			&& level.noCollision(MistinnEntities.SALT_MIMIC.getSpawnAABB(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5));
	}

	private static @Nullable RustJelly jelly(final ServerLevel level, final ServerPlayer hunter, final DeepPlaces.Place place) {
		if (level.getEntitiesOfClass(RustJelly.class, hunter.getBoundingBox().inflate(NEAR)).size() >= CAP) {
			return null;
		}
		RandomSource random = hunter.getRandom();
		for (int attempt = 0; attempt < 12; attempt++) {
			BlockPos column = round(hunter, random);
			if (column == null || place.distance(column.getX(), column.getZ()) > place.radius()) {
				continue;
			}
			BlockPos at = column.atY(hunter.getBlockY() + random.nextInt(10) - 2);
			if (!open(level, at) || !overGround(level, at)) {
				continue;
			}
			RustJelly jelly = MistinnEntities.RUST_JELLY.create(level, EntitySpawnReason.EVENT);
			if (jelly == null) {
				return null;
			}
			jelly.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
			level.addFreshEntity(jelly);
			return jelly;
		}
		return null;
	}

	/** Whether the bell and the tendrils under it have room. */
	private static boolean open(final ServerLevel level, final BlockPos at) {
		for (int dy = -2; dy <= 1; dy++) {
			if (!level.getBlockState(at.above(dy)).isAir()) {
				return false;
			}
		}
		return level.noCollision(MistinnEntities.RUST_JELLY.getSpawnAABB(at.getX() + 0.5, at.getY(), at.getZ() + 0.5));
	}

	private static boolean overGround(final ServerLevel level, final BlockPos at) {
		for (int dy = 3; dy <= OVER; dy++) {
			if (!level.getBlockState(at.below(dy)).isAir()) {
				return true;
			}
		}
		return false;
	}

	/** A loaded column at the edge of the hunter's sight, or null. */
	private static @Nullable BlockPos round(final ServerPlayer hunter, final RandomSource random) {
		double angle = random.nextDouble() * Math.PI * 2.0;
		double distance = CLOSEST + random.nextDouble() * (FARTHEST - CLOSEST);
		int x = (int) Math.floor(hunter.getX() + Math.cos(angle) * distance);
		int z = (int) Math.floor(hunter.getZ() + Math.sin(angle) * distance);
		BlockPos column = new BlockPos(x, hunter.getBlockY(), z);
		return hunter.level().hasChunkAt(column) ? column : null;
	}
}
