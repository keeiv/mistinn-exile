package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.List;
import life.shizune.mistinn.block.LanternMossBlock;
import life.shizune.mistinn.block.LanternReedBlock;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.wild.FenShaper;
import life.shizune.mistinn.wild.SpireShaper;
import life.shizune.mistinn.wild.WildService;
import life.shizune.mistinn.wild.WildTravel;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The wilds: a world settles three lantern fens and three stands of ochre spires far out from spawn, clear of the
 * highlands. One of each laid down near the hunter takes its biome and ground: the fen peat under moss and lantern
 * reeds with pools among them and mire at their edges, the spires chalk pillars over ochre grit. The travel command takes the hunter into the
 * middle of the nearest of each, standing on the ground (never inside a pillar). Pictures of both (wilds-fen.png,
 * wilds-spires.png; {@code -Dmistinn.wilds} keeps copies in a folder past the run).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnWildsTest implements FabricClientGameTest {
	private static final int RADIUS = 48;
	private static final int OFF = 70;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("time set day");
			context.waitTicks(20);

			// three of each, far out, clear of every other place
			world.getServer().runOnServer(server -> {
				BlockPos spawn = server.overworld().getRespawnData().pos();
				for (Domain.Kind kind : new Domain.Kind[] {Domain.Kind.FEN, Domain.Kind.SPIRES}) {
					List<Domain> wilds = DomainService.of(server, kind);
					check(wilds.size() == WildService.COUNT, "a world holds three of " + kind + ": " + wilds.size());
					for (Domain a : wilds) {
						double out = Math.hypot(a.centre().getX() - spawn.getX(), a.centre().getZ() - spawn.getZ());
						check(out >= WildService.NEAREST - 1 && out <= WildService.FARTHEST + 1, kind + " far out from spawn: " + out);
						for (Domain b : DomainService.all(server)) {
							if (a.id() != b.id()) {
								double gap = a.distance(b.centre().getX() + 0.5, b.centre().getZ() + 0.5) - a.radius() - b.radius();
								check(gap >= WildService.GAP - 1, kind + " clear of " + b.kind() + ": " + gap);
							}
						}
					}
				}
			});

			BlockPos fen = lay(context, world, Domain.Kind.FEN, OFF, 0);
			BlockPos spires = lay(context, world, Domain.Kind.SPIRES, -OFF, 0);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				check(level.getBiome(fen).is(FenShaper.FEN), "the fen's middle is the lantern fen");
				check(level.getBiome(spires).is(SpireShaper.SPIRES), "the spires' middle is the ochre spires");
				int peat = 0;
				int water = 0;
				int moss = 0;
				int reeds = 0;
				int grit = 0;
				int mire = 0;
				int tall = 0;
				for (int dx = -36; dx <= 36; dx++) {
					for (int dz = -36; dz <= 36; dz++) {
						if (Math.hypot(dx, dz) > RADIUS - 10) {
							continue;
						}
						BlockPos f = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fen.offset(dx, 0, dz));
						BlockState under = level.getBlockState(f.below());
						BlockState on = level.getBlockState(f);
						peat += under.is(MistinnBlocks.FEN_PEAT) || under.is(MistinnBlocks.FEN_MIRE) || on.is(MistinnBlocks.LANTERN_MOSS) ? 1 : 0;
						mire += under.is(MistinnBlocks.FEN_MIRE) ? 1 : 0;
						water += under.is(Blocks.WATER) ? 1 : 0;
						moss += on.is(MistinnBlocks.LANTERN_MOSS) ? 1 : 0;
						reeds += on.is(MistinnBlocks.LANTERN_REED) || under.is(MistinnBlocks.LANTERN_REED) ? 1 : 0;
						BlockPos s = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spires.offset(dx, 0, dz));
						BlockState top = level.getBlockState(s.below());
						grit += top.is(MistinnBlocks.OCHRE_GRIT) || top.is(MistinnBlocks.CHALK_STONE) || top.is(MistinnBlocks.BANDED_CHALK) ? 1 : 0;
						if ((top.is(MistinnBlocks.CHALK_STONE) || top.is(MistinnBlocks.BANDED_CHALK)) && s.getY() - spires.getY() >= 10) {
							tall++;
						}
					}
				}
				System.out.println("[mistinn wilds] fen: peat " + peat + ", mire " + mire + ", pools " + water + ", moss " + moss + ", reeds " + reeds
					+ "; spires: ochre or chalk tops " + grit + ", columns of tall pillars " + tall);
				check(peat > 1500, "most of the fen is peat or moss: " + peat);
				check(water > 150, "the fen has pools: " + water);
				check(mire > 80 && mire < peat / 2, "mire lies by the pools, not over the whole fen: " + mire + " of " + peat);
				check(moss > 300, "moss lies over the peat: " + moss);
				check(reeds > 20, "lantern reeds stand by the water: " + reeds);
				check(grit > 2500, "most of the spires' ground is ochre grit or chalk: " + grit);
				check(tall > 25, "tall chalk pillars stand: " + tall);
			});

			// the travel command: into the middle of the nearest, standing on the ground
			for (Domain.Kind kind : new Domain.Kind[] {Domain.Kind.FEN, Domain.Kind.SPIRES}) {
				BlockPos[] landed = new BlockPos[1];
				world.getServer().runOnServer(server -> landed[0] = WildTravel.travel(player(server), kind));
				check(landed[0] != null, kind + ": the hunter is taken somewhere");
				context.waitTicks(40);
				world.getServer().runOnServer(server -> {
					ServerPlayer player = player(server);
					ServerLevel level = server.overworld();
					BlockPos feet = player.blockPosition();
					check(level.getBlockState(feet).isAir() || level.getBlockState(feet).canBeReplaced(), kind + ": the hunter's feet are free: " + level.getBlockState(feet));
					check(level.getBlockState(feet.above()).isAir(), kind + ": and their head");
					check(!level.getBlockState(feet.below()).isAir() || !level.getFluidState(feet.below()).isEmpty(), kind + ": and they stand on something");
					Domain at = DomainService.at(server, player.getX(), player.getZ());
					check(at != null && at.kind() == kind, kind + ": inside one: " + at);
				});
				// and the air there is its own
				net.minecraft.sounds.SoundEvent air = kind == Domain.Kind.FEN ? MistinnSounds.AMBIENT_FEN_LOOP : MistinnSounds.AMBIENT_SPIRES_LOOP;
				check(context.computeOnClient(mc -> mc.level.environmentAttributes().getValue(net.minecraft.world.attribute.EnvironmentAttributes.AMBIENT_SOUNDS,
					mc.player.position()).loop().map(sound -> sound.value() == air).orElse(false)), kind + ": the air sounds of the place");
				net.minecraft.sounds.SoundEvent tune = kind == Domain.Kind.FEN ? MistinnSounds.MUSIC_FEN : MistinnSounds.MUSIC_SPIRES;
				check(context.computeOnClient(mc -> mc.level.environmentAttributes().getValue(net.minecraft.world.attribute.EnvironmentAttributes.BACKGROUND_MUSIC,
					mc.player.position()).defaultMusic().map(music -> music.sound().value() == tune).orElse(false)), kind + ": and its own music");
			}
			// a hunter without cheats cannot use it
			check(world.getServer().computeOnServer(server -> {
				ServerPlayer player = player(server);
				return server.getCommands().getDispatcher().getRoot().getChild("eco").getChild("tp").canUse(player.createCommandSourceStack()
					.withPermission(net.minecraft.server.permissions.PermissionSet.NO_PERMISSIONS));
			}) == Boolean.FALSE, "the travel command is for those allowed to cheat");

			picture(context, world, fen, "wilds-fen");
			picture(context, world, spires, "wilds-spires");

			// the fen after dark, from among the reeds: motes of light come loose from the seed heads and the moss
			world.getServer().runCommand("time set 18000");
			// above first, so the ground there is loaded before it is read
			world.getServer().runOnServer(server -> player(server).teleportTo(server.overworld(), fen.getX() - 7.5, fen.getY() + 30, fen.getZ() - 7.5,
				java.util.Set.of(), -45.0F, 15.0F, true));
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				BlockPos ground = server.overworld().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fen.offset(-8, 0, -8));
				player.teleportTo(server.overworld(), ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, java.util.Set.of(), -45.0F, 10.0F, true);
			});
			context.waitTicks(100);
			world.getConnection().waitForChunksRender();
			// motes come loose by the world's clock, far more after dark, and the moss lets them go only then
			check(LanternReedBlock.dark(18000L) && !LanternReedBlock.dark(6000L), "midnight is dark by the clock, noon is not");
			net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(20261203L);
			int night = 0;
			int day = 0;
			int mossNight = 0;
			int mossDay = 0;
			for (int i = 0; i < 4000; i++) {
				night += LanternReedBlock.drifts(18000L, random) ? 1 : 0;
				day += LanternReedBlock.drifts(6000L, random) ? 1 : 0;
				mossNight += LanternMossBlock.lifts(18000L, random) ? 1 : 0;
				mossDay += LanternMossBlock.lifts(6000L, random) ? 1 : 0;
			}
			System.out.println("[mistinn wilds] reed motes night " + night + ", day " + day + "; moss night " + mossNight + ", day " + mossDay);
			check(night > day * 5 && day > 0, "reeds let motes go far more often after dark: " + night + " to " + day);
			check(mossNight > 0 && mossDay == 0, "the moss lets them go only after dark: " + mossNight + " to " + mossDay);
			context.takeScreenshot(TestScreenshotOptions.of("wilds-fen-night").disableCounterPrefix().withDestinationDir(Path.of("photos")));
		}
	}

	private static BlockPos lay(final ClientGameTestContext context, final TestSingleplayerContext world, final Domain.Kind kind, final int dx, final int dz) {
		BlockPos[] centre = new BlockPos[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			BlockPos column = player(server).blockPosition().offset(dx, 0, dz);
			centre[0] = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
			WildService.settleAt(level, kind, centre[0], RADIUS);
		});
		for (int i = 0; i < 80; i++) {
			context.waitTicks(10);
			if (world.getServer().computeOnServer(server -> DomainService.waiting() == 0) && i > 3) {
				break;
			}
		}
		context.waitTicks(20);
		return centre[0];
	}

	private static void picture(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos centre, final String name) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			// hovering over the edge, looking in
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
			player.teleportTo(server.overworld(), centre.getX() + 0.5 - 30, centre.getY() + 22, centre.getZ() + 0.5 - 30, java.util.Set.of(), -45.0F, 25.0F, true);
		});
		context.waitTicks(60);
		world.getConnection().waitForChunksRender();
		Path shot = context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("photos")));
		String keep = System.getProperty("mistinn.wilds");
		if (keep != null && !keep.isBlank()) {
			try {
				java.nio.file.Files.createDirectories(Path.of(keep));
				java.nio.file.Files.copy(shot, Path.of(keep, name + ".png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			} catch (java.io.IOException e) {
				throw new AssertionError("failed: could not keep " + name + " in " + keep, e);
			}
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
	}
}
