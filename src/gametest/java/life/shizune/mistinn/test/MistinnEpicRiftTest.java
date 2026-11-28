package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.epic.EpicService;
import life.shizune.mistinn.epic.EpicState;
import life.shizune.mistinn.epic.EpicStep;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.udasru.Udasru;
import life.shizune.mistinn.udasru.UdasruPlaces;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Holding the capital as the epic means it: at the second great bell the sky tears beside the capital (outside its
 * walls); a hunter who goes there is met by the rift's waves, and when the last is down the rift seals and the road goes
 * back to the bells. No test hook seals it: the waves are fought down.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnEpicRiftTest implements FabricClientGameTest {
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
			world.getServer().runOnServer(server -> {
				EpicState two = EpicState.FRESH.withTower(1).at(EpicStep.BELLS);
				for (UdasruPlaces.GreatBell bell : new UdasruPlaces.GreatBell[] {UdasruPlaces.GreatBell.SALT, UdasruPlaces.GreatBell.WOODS}) {
					two = two.withBeast(bell.bit()).withBell(bell.bit());
				}
				server.overworld().setAttached(EpicService.STATE, two);
				go(player(server), new BlockPos(0, 0, 40));
			});
			// the second bell has rung: the epic tears the sky beside the capital
			for (int i = 0; i < 20 && world.getServer().computeOnServer(server -> EpicService.state(server).at()) != EpicStep.DEFEND; i++) {
				closeScreens(context);
				context.waitTicks(10);
			}
			BlockPos[] centre = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				check(EpicService.state(server).at() == EpicStep.DEFEND, "at the second bell the capital must be held");
				Domain rift = open(server);
				check(rift != null, "a rift is open beside the capital");
				double off = Math.hypot(rift.centre().getX() - UdasruPlaces.CAPITAL.getX(), rift.centre().getZ() - UdasruPlaces.CAPITAL.getZ());
				check(off > UdasruPlaces.CAPITAL_RADIUS, "outside the walls: " + off + " from the capital's heart");
				centre[0] = rift.centre();
				ServerPlayer player = player(server);
				player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 6000, 4));
				player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 6000, 3));
				go(player, centre[0].offset(6, 0, 6));
			});
			// the waves fall out of it and are brought down, one after another
			int downed = 0;
			for (int i = 0; i < 120 && world.getServer().computeOnServer(server -> EpicService.state(server).at()) == EpicStep.DEFEND; i++) {
				closeScreens(context);
				context.waitTicks(20);
				downed += world.getServer().computeOnServer(server -> {
					ServerLevel level = server.overworld();
					ServerPlayer player = player(server);
					player.setHealth(player.getMaxHealth());
					int n = 0;
					for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(centre[0]).inflate(96.0, 128.0, 96.0), m -> m.isAlive()
						&& (m instanceof life.shizune.mistinn.rift.RiftWalker || m instanceof life.shizune.mistinn.rift.RiftHound
						|| m instanceof life.shizune.mistinn.rift.RiftHerald))) {
						mob.damageCooldownTime = 0;
						mob.hurtServer(level, player.damageSources().playerAttack(player), 10000.0F);
						if (!mob.isAlive()) {
							n++;
						}
					}
					return n;
				});
			}
			int fought = downed;
			world.getServer().runOnServer(server -> {
				check(fought > 0, "the rift's waves came and were fought down: " + fought);
				EpicState state = EpicService.state(server);
				check(state.at() == EpicStep.BELLS && state.has(EpicState.RIFTED) && !state.has(EpicState.RIFT_OPEN),
					"the rift sealed, the capital held, and the road back to the bells: " + state);
				check(open(server) == null, "no rift left open by the capital");
			});
		}
		WorldMode.choose(null);
		Hardship.choose(null);
	}

	private static Domain open(final MinecraftServer server) {
		for (Domain domain : DomainService.of(server, Domain.Kind.RIFT)) {
			if (domain.open() && domain.distance(UdasruPlaces.CAPITAL.getX(), UdasruPlaces.CAPITAL.getZ()) < 400) {
				return domain;
			}
		}
		return null;
	}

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

	private static void go(final ServerPlayer player, final BlockPos at) {
		ServerLevel level = player.level();
		for (int cx = (at.getX() >> 4) - 4; cx <= (at.getX() >> 4) + 4; cx++) {
			for (int cz = (at.getZ() >> 4) - 4; cz <= (at.getZ() >> 4) + 4; cz++) {
				level.getChunk(cx, cz);
			}
		}
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
		player.teleportTo(level, at.getX() + 0.5, y, at.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
		life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn epic rift] ok: {}", what);
	}
}
