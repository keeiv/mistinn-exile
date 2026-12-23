package life.shizune.mistinn.test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import life.shizune.mistinn.epic.EpicService;
import life.shizune.mistinn.epic.EpicState;
import life.shizune.mistinn.epic.EpicStep;
import life.shizune.mistinn.hardship.Hardship;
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
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The way to the last fight: once the tide is out, a hunter walks from the shore along the chain and up onto the crown's
 * deck, every step on ground, no higher than a jump, with room for their head and no water. The finale is not reached by
 * a test's teleport alone.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnEpicCrownTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		WorldMode.choose(WorldMode.EPIC);
		Hardship.choose(Hardship.HUNTER);
		int[] floorY = new int[1];
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setWorldType(
			new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(Udasru.PRESET))))
			.create()) {
			context.waitTicks(100);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				level.setAttached(EpicService.STATE, EpicState.FRESH.withTower(1).at(EpicStep.CROWN).with(EpicState.BRIDGE, true));
				build(server, "chain");
				int floor = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, UdasruPlaces.ANCHOR_CROWN.getX() + 3, UdasruPlaces.ANCHOR_CROWN.getZ() + 3) - 1;
				life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn epic crown] the deck's floor at y {}, the chain's walk at y {}", floor, 64);
				// from the shore, along the chain, onto the deck
				BlockPos start = stand(level, new BlockPos(UdasruPlaces.CHAIN_SHORE.getX(), 0, UdasruPlaces.CHAIN_SHORE.getZ() + 1));
				check(start != null, "the chain can be stood on at the shore");
				BlockPos reached = walk(level, start, floor);
				check(reached != null, "from the shore the chain walks up onto the crown's deck (floor at " + floor + ")");
				// the hunter steps onto the deck where the walk came up
				net.minecraft.server.level.ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
				player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 2400, 3));
				player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 2400, 2));
				player.teleportTo(level, reached.getX() + 0.5, reached.getY(), reached.getZ() + 0.5, Set.of(), 180.0F, 0.0F, true);
				floorY[0] = floor;
			});
			// the Helm stands up as the hunter comes onto the deck (cards put away: they pause the world)
			boolean[] risen = new boolean[1];
			for (int i = 0; i < 30 && !risen[0]; i++) {
				closeScreens(context);
				context.waitTicks(10);
				risen[0] = world.getServer().computeOnServer(server -> EpicService.state(server).has(EpicState.HELM_RISEN));
			}
			check(risen[0], "the Helm stands up as the hunter comes onto the deck");
			for (int i = 0; i < 12; i++) {
				closeScreens(context);
				context.waitTicks(10);
			}
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				java.util.List<life.shizune.mistinn.path.RustApostle> helms = level.getEntitiesOfClass(life.shizune.mistinn.path.RustApostle.class,
					new net.minecraft.world.phys.AABB(UdasruPlaces.ANCHOR_CROWN).inflate(30.0, 200.0, 30.0), a -> a.isAlive() && a.helm());
				check(helms.size() == 1, "one Helm: " + helms.size());
				life.shizune.mistinn.path.RustApostle helm = helms.getFirst();
				check(level.noCollision(helm), "it stands free, at " + helm.blockPosition());
				check(helm.getY() >= floorY[0], "and still on the crown after a while of fighting, at " + helm.blockPosition());
				net.minecraft.server.level.ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				float before = helm.getHealth();
				for (int i = 0; i < 20 && helm.getHealth() >= before; i++) {
					helm.damageCooldownTime = 0;
					player.resetAttackStrengthTicker();
					player.attack(helm);
				}
				check(helm.getHealth() < before, "a blow lands on the Helm: " + before + " to " + helm.getHealth());
			});
			// a hunter off the deck is not followed down: the Helm goes back to the middle, and the anchor takes their blows
			world.getServer().runOnServer(server -> {
				net.minecraft.server.level.ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos ledge = new BlockPos(UdasruPlaces.ANCHOR_CROWN.getX(), floorY[0] - 6, UdasruPlaces.ANCHOR_CROWN.getZ() - 16);
				for (int x = -1; x <= 1; x++) {
					for (int z = -1; z <= 1; z++) {
						server.overworld().setBlockAndUpdate(ledge.offset(x, 0, z), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
						for (int y = 1; y <= 3; y++) {
							server.overworld().setBlockAndUpdate(ledge.offset(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
						}
					}
				}
				player.teleportTo(server.overworld(), ledge.getX() + 0.5, ledge.getY() + 1, ledge.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			});
			fight(context, 16);
			world.getServer().runOnServer(server -> {
				life.shizune.mistinn.path.RustApostle helm = helm(server);
				double out = Math.hypot(helm.getX() - UdasruPlaces.ANCHOR_CROWN.getX() - 0.5, helm.getZ() - UdasruPlaces.ANCHOR_CROWN.getZ() - 0.5);
				check(out < 3.0 && helm.getY() >= floorY[0], "with the hunter off the deck it waits in the middle, " + out + " out at " + helm.getY());
				net.minecraft.server.level.ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				helm.damageCooldownTime = 0;
				float before = helm.getHealth();
				helm.hurtServer(server.overworld(), helm.damageSources().playerAttack(player), 100.0F);
				float took = before - helm.getHealth();
				check(took > 0.0F && took <= 100.0F * life.shizune.mistinn.path.ApostleTerms.HELM_TAKEN * 0.11F, "and the anchor takes most of a blow from there: " + took + " of 100");
				// off the deck itself, the chain hauls it back
				helm.teleportTo(player.getX(), player.getY(), player.getZ());
			});
			fight(context, 8);
			world.getServer().runOnServer(server -> {
				life.shizune.mistinn.path.RustApostle helm = helm(server);
				check(helm.getY() >= floorY[0] && Math.abs(helm.getZ() - UdasruPlaces.ANCHOR_CROWN.getZ()) < 8.0, "come off the deck, it is hauled back: " + helm.position());
				check(server.overworld().noCollision(helm), "and stands free there");
			});
		}
		WorldMode.choose(null);
		Hardship.choose(null);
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

	/** Lets the fight go on for this many half seconds, with any card that comes up put away. */
	private static void fight(final ClientGameTestContext context, final int halves) {
		for (int i = 0; i < halves; i++) {
			closeScreens(context);
			context.waitTicks(10);
		}
	}

	private static life.shizune.mistinn.path.RustApostle helm(final net.minecraft.server.MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(life.shizune.mistinn.path.RustApostle.class,
			new net.minecraft.world.phys.AABB(UdasruPlaces.ANCHOR_CROWN).inflate(60.0, 200.0, 60.0), a -> a.isAlive() && a.helm()).getFirst();
	}

	/** Where a hunter stands in this column, the highest such place over the chain or deck. */
	private static BlockPos stand(final ServerLevel level, final BlockPos column) {
		for (int y = 120; y > 30; y--) {
			BlockPos at = new BlockPos(column.getX(), y, column.getZ());
			if (standable(level, at)) {
				return at;
			}
		}
		return null;
	}

	/** Ground under the feet, nothing solid and no water at the feet or the head. */
	private static boolean standable(final ServerLevel level, final BlockPos feet) {
		BlockPos below = feet.below();
		return !level.getBlockState(below).getCollisionShape(level, below).isEmpty() && clear(level, feet) && clear(level, feet.above());
	}

	private static boolean clear(final ServerLevel level, final BlockPos at) {
		return level.getBlockState(at).getCollisionShape(level, at).isEmpty() && level.getFluidState(at).isEmpty();
	}

	/** A walk over standable places: a step to a side, up at most one, down at most three. Returns where it reached the deck. */
	private static BlockPos walk(final ServerLevel level, final BlockPos start, final int floor) {
		BlockPos crown = UdasruPlaces.ANCHOR_CROWN;
		ArrayDeque<BlockPos> open = new ArrayDeque<>();
		Set<BlockPos> seen = new HashSet<>();
		open.add(start);
		seen.add(start);
		while (!open.isEmpty()) {
			BlockPos at = open.poll();
			if (Math.abs(at.getX() - crown.getX()) <= 6 && Math.abs(at.getZ() - crown.getZ()) <= 6 && at.getY() == floor + 1) {
				return at;
			}
			for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				for (int dy = 1; dy >= -3; dy--) {
					BlockPos next = at.offset(d[0], dy, d[1]);
					if (Math.abs(next.getX() - crown.getX()) > 12 || next.getZ() < UdasruPlaces.CHAIN_SHORE.getZ() - 2 || next.getZ() > crown.getZ() + 10) {
						continue;
					}
					if (dy == 1 && !clear(level, at.above(2))) {
						continue;
					}
					if (standable(level, next)) {
						if (seen.add(next)) {
							open.add(next);
						}
						break;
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
		for (int cx = (site.minX() >> 4) - 1; cx <= (site.maxX() >> 4) + 1; cx++) {
			for (int cz = (site.minZ() >> 4) - 1; cz <= (site.maxZ() >> 4) + 1; cz++) {
				level.getChunk(cx, cz);
			}
		}
		for (int i = 0; i < 80 && !UdasruSites.built(server).contains(id); i++) {
			UdasruSites.tick(server);
		}
		check(UdasruSites.built(server).contains(id), "built " + id);
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
		life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn epic crown] ok: {}", what);
	}
}
