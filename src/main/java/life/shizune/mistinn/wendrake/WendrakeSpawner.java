package life.shizune.mistinn.wendrake;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Sets a wendrake or two down far out in open country round a hunter, now and then by day: they are few. */
public final class WendrakeSpawner {
	private static final int EVERY = 1200;
	private static final float CHANCE = 0.16F;
	public static final double NEAR = 128.0;
	private static final int CLOSEST = 48;
	private static final int FARTHEST = 80;
	/** One in so many of any coat is salt white, out of the snow. */
	private static final int WHITE = 24;

	/** The open country it keeps to, and what coat it has there. */
	private static final List<String> OPEN = List.of("udasru_bell_plains", "udasru_salt_flats", "udasru_anchor_hills", "udasru_rust_wastes", "udasru_frost_ridge",
		"ochre_spires", "terra_terraces");

	private WendrakeSpawner() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(WendrakeSpawner::tick);
	}

	private static void tick(final MinecraftServer server) {
		if (server.getTickCount() % EVERY != 600) {
			return;
		}
		for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
			ServerLevel level = hunter.level();
			if (level.dimensionType().hasSkyLight() && level.isBrightOutside() && !hunter.isSpectator() && level.getGameRules().get(GameRules.SPAWN_MOBS)
				&& hunter.getRandom().nextFloat() < CHANCE) {
				tryOnce(hunter);
			}
		}
	}

	private static ResourceKey<Biome> mist(final String name) {
		return ResourceKey.create(Registries.BIOME, Mistinn.id(name));
	}

	/** The coat of one from this country, or -1 where there are none. */
	static int coat(final Holder<Biome> biome, final RandomSource random) {
		boolean snow = biome.is(HuntKinds.common("is_snowy")) || biome.is(mist("udasru_frost_ridge"));
		boolean dry = biome.is(BiomeTags.IS_BADLANDS) || biome.is(BiomeTags.IS_SAVANNA) || biome.is(HuntKinds.common("is_desert"))
			|| biome.is(mist("ochre_spires")) || biome.is(mist("udasru_rust_wastes"));
		boolean open = snow || dry || biome.is(HuntKinds.common("is_plains")) || biome.is(HuntKinds.common("is_windswept")) || biome.is(HuntKinds.common("is_plateau"))
			|| OPEN.stream().anyMatch(name -> biome.is(mist(name)));
		if (!open || biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_FOREST)) {
			return -1;
		}
		return random.nextInt(WHITE) == 0 || snow && random.nextInt(3) > 0 ? 2 : dry ? 1 : 0;
	}

	/** One try at one or two somewhere round the hunter; how many there are (also a test hook). */
	public static int tryOnce(final ServerPlayer hunter) {
		ServerLevel level = hunter.level();
		if (!level.getEntitiesOfClass(Wendrake.class, hunter.getBoundingBox().inflate(NEAR), w -> !w.isTamed()).isEmpty()) {
			return 0;
		}
		RandomSource random = hunter.getRandom();
		for (int attempt = 0; attempt < 12; attempt++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double far = CLOSEST + random.nextDouble() * (FARTHEST - CLOSEST);
			BlockPos column = BlockPos.containing(hunter.getX() + Math.cos(angle) * far, 0.0, hunter.getZ() + Math.sin(angle) * far);
			if (!level.hasChunkAt(column)) {
				continue;
			}
			BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
			int coat = coat(level.getBiome(at), random);
			if (coat >= 0 && stands(level, at)) {
				int many = random.nextInt(3) == 0 ? 2 : 1;
				int down = 0;
				for (int i = 0; i < many; i++) {
					BlockPos spot = i == 0 ? at : level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, at.offset(3 + random.nextInt(3), 0, random.nextInt(7) - 3));
					down += stands(level, spot) && set(level, spot, coat, random) != null ? 1 : 0;
				}
				return down;
			}
		}
		return 0;
	}

	private static boolean stands(final ServerLevel level, final BlockPos at) {
		BlockState under = level.getBlockState(at.below());
		return (under.is(BlockTags.ANIMALS_SPAWNABLE_ON) || under.is(BlockTags.SAND) || under.is(BlockTags.SNOW) || under.is(BlockTags.TERRACOTTA) || under.is(BlockTags.DIRT)
			|| under.isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP) && !under.is(BlockTags.LEAVES))
			&& !level.getFluidState(at).is(FluidTags.WATER) && level.noCollision(MistinnEntities.WENDRAKE.getSpawnAABB(at.getX() + 0.5, at.getY(), at.getZ() + 0.5));
	}

	public static Wendrake set(final ServerLevel level, final BlockPos at, final int coat, final RandomSource random) {
		Wendrake self = MistinnEntities.WENDRAKE.create(level, EntitySpawnReason.EVENT);
		if (self != null) {
			Vec3 stand = Vec3.atBottomCenterOf(at);
			self.snapTo(stand.x, stand.y, stand.z, random.nextFloat() * 360.0F, 0.0F);
			self.setCoat(coat);
			level.addFreshEntity(self);
		}
		return self;
	}
}
