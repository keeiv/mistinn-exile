package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.epic.EpicService;
import life.shizune.mistinn.epic.EpicState;
import life.shizune.mistinn.epic.EpicStep;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.keeper.Keeper;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.udasru.Udasru;
import life.shizune.mistinn.udasru.UdasruPlaces;
import life.shizune.mistinn.udasru.UdasruSites;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The great beasts in their own grounds, grown to the epic's size: each stands free (not in a wall), rouses at a hunter
 * who comes in and starts on them, and can be struck. The grounds were drawn round the keepers' first measure; this is
 * the proof they still hold the beasts at the larger one.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnEpicBeastsTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		WorldMode.choose(WorldMode.EPIC);
		Hardship.choose(Hardship.HUNTER);
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setWorldType(
			new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(Udasru.PRESET))))
			.create()) {
			context.waitTicks(100);
			world.getServer().runCommand("time set noon");
			world.getServer().runOnServer(server -> server.overworld().setAttached(EpicService.STATE, EpicState.FRESH.withTower(1).at(EpicStep.BELLS)));
			fight(context, world, UdasruPlaces.GreatBell.SALT, MistinnEntities.SUNKEN_BELL);
			fight(context, world, UdasruPlaces.GreatBell.WOODS, MistinnEntities.SNUFFER);
			fight(context, world, UdasruPlaces.GreatBell.RUST, MistinnEntities.RUST_WHEEL);
		}
		WorldMode.choose(null);
		Hardship.choose(null);
	}

	private static void fight(final ClientGameTestContext context, final TestSingleplayerContext world, final UdasruPlaces.GreatBell bell,
		final EntityType<? extends Keeper> type) {
		String name = bell.id;
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
			build(server, "arena_" + name);
			ServerLevel level = server.overworld();
			player.teleportTo(level, bell.x + 24.5, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bell.x + 24, bell.z) + 1,
				bell.z + 0.5, Set.of(), 0.0F, 0.0F, true);
		});
		// the epic grows its beasts as it looks round (a story card up would pause the world: put away first)
		closeScreens(context);
		context.waitTicks(40);
		int[] id = new int[1];
		Vec3[] first = new Vec3[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			var found = level.getEntitiesOfClass(Keeper.class, new net.minecraft.world.phys.AABB(new BlockPos(bell.x, 64, bell.z)).inflate(80.0, 200.0, 80.0),
				k -> k.getType() == type && k.isAlive());
			check(!found.isEmpty(), name + ": the beast keeps its ground");
			Keeper beast = found.getFirst();
			check(beast.entityTags().contains("mistinn.epic_grown") && Math.abs(beast.getAttributeValue(Attributes.SCALE) - EpicService.beastScale(bell)) < 0.01,
				name + ": grown to the epic's size for its ground: " + beast.getAttributeValue(Attributes.SCALE));
			check(level.noCollision(beast), name + ": standing free, not in a wall, at " + beast.blockPosition());
			BlockPos spot = spot(level, beast);
			check(spot != null, name + ": there is room to come at it");
			ServerPlayer player = player(server);
			player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
			player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200, 3));
			player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 1200, 2));
			player.teleportTo(level, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			id[0] = beast.getId();
			first[0] = beast.position();
		});
		boolean[] roused = new boolean[1];
		for (int i = 0; i < 30 && !roused[0]; i++) {
			closeScreens(context);
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				if (server.overworld().getEntity(id[0]) instanceof Keeper beast) {
					roused[0] |= beast.currentMove() != null || beast.position().distanceTo(first[0]) > 1.5 || beast.getTarget() == player(server);
				}
			});
		}
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			check(roused[0], name + ": it rouses at the hunter and comes at them");
			Keeper beast = (Keeper) level.getEntity(id[0]);
			check(beast != null && beast.isAlive(), name + ": still standing to be fought");
			check(level.noCollision(beast), name + ": still free of the walls, at " + beast.blockPosition());
			ServerPlayer player = player(server);
			float before = beast.getHealth();
			for (int i = 0; i < 20 && beast.getHealth() >= before; i++) {
				beast.damageCooldownTime = 0;
				player.resetAttackStrengthTicker();
				player.attack(beast);
			}
			check(beast.getHealth() < before, name + ": a blow lands: " + before + " to " + beast.getHealth());
			player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
			beast.discard();
		});
	}

	/** Puts away whatever card is up (a card pauses a single-player world) until none is left. */
	private static void closeScreens(final ClientGameTestContext context) {
		for (int quiet = 0; quiet < 5;) {
			boolean clear = context.computeOnClient(mc -> {
				if (mc.gui.screen() != null) {
					mc.gui.screen().onClose();
				}
				return mc.gui.screen() == null && life.shizune.mistinn.client.story.StoryClient.idle();
			});
			quiet = clear ? quiet + 1 : 0;
			context.waitTicks(1);
		}
	}

	/** Somewhere a hunter can stand five to nine blocks from the beast, about its height, in its sight. */
	private static BlockPos spot(final ServerLevel level, final Keeper beast) {
		Vec3 eye = beast.getEyePosition();
		for (int r = 5; r <= 9; r++) {
			for (int a = 0; a < 16; a++) {
				double angle = a * Math.PI / 8.0;
				for (int dy = -2; dy <= 2; dy++) {
					BlockPos at = BlockPos.containing(beast.getX() + Math.cos(angle) * r, beast.getY() + dy, beast.getZ() + Math.sin(angle) * r);
					BlockPos below = at.below();
					if (level.getBlockState(below).getCollisionShape(level, below).isEmpty() || !level.getBlockState(at).getCollisionShape(level, at).isEmpty()
						|| !level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty() || !level.getFluidState(at).isEmpty()) {
						continue;
					}
					Vec3 head = Vec3.atBottomCenterOf(at).add(0.0, 1.6, 0.0);
					if (level.clip(new ClipContext(head, eye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, beast)).getType() == HitResult.Type.MISS) {
						return at;
					}
				}
			}
		}
		return null;
	}

	private static void build(final MinecraftServer server, final String id) {
		UdasruSites.Site site = UdasruSites.sites().get(id);
		ServerLevel level = server.overworld();
		for (String before : site.after()) {
			build(server, before);
		}
		for (int cx = (site.minX() >> 4) - 2; cx <= (site.maxX() >> 4) + 2; cx++) {
			for (int cz = (site.minZ() >> 4) - 2; cz <= (site.maxZ() >> 4) + 2; cz++) {
				level.getChunk(cx, cz);
			}
		}
		for (int i = 0; i < 4 && !UdasruSites.built(server).contains(id); i++) {
			UdasruSites.tick(server);
		}
		check(UdasruSites.built(server).contains(id), "built " + id);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
		life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn epic beasts] ok: {}", what);
	}
}
