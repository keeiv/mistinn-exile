package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.client.wild.DustStormClient;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.gear.NightVision;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.wild.ChalkScorpion;
import life.shizune.mistinn.wild.ChalkTortoise;
import life.shizune.mistinn.wild.DustStorm;
import life.shizune.mistinn.wild.OchreVulture;
import life.shizune.mistinn.wild.WildService;
import life.shizune.mistinn.wild.WildWeather;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * A dust storm over a stand of ochre spires: none comes of itself in a test world; one gathers (the hunter's client is
 * told, and the brown haze creeps in), then breaks; while it blows the vulture on its pillar stays put even over a
 * badly hurt hunter, and the haze closes in; it passes, the client clears, the spires keep calm a while, and the
 * vulture takes to the air again. A chalk tortoise draws in as soon as it gathers. Switched-on night-vision goggles see
 * further through the dust than the bare eye. Picture: the storm at its height among the pillars (wild-dust-storm.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnDustStormTest implements FabricClientGameTest {
	private static final int Y = 100;
	private static final int PILLAR = 12;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule natural_health_regeneration false");
			world.getServer().runCommand("time set 6000");
			context.waitTicks(20);

			// a floor of grit far out with a few chalk pillars on it, made a stand of spires
			BlockPos[] at = new BlockPos[1];
			Domain[] spires = new Domain[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y).offset(0, 0, 200);
				BlockPos p = at[0];
				for (int x = -24; x <= 24; x++) {
					for (int z = -24; z <= 24; z++) {
						level.setBlock(p.offset(x, -1, z), MistinnBlocks.OCHRE_GRIT.defaultBlockState(), 2);
						for (int y = 0; y <= 40; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				pillar(level, p.offset(5, 0, 5), PILLAR);
				pillar(level, p.offset(-9, 0, 10), 9);
				pillar(level, p.offset(12, 0, -4), 15);
				pillar(level, p.offset(-20, 0, 20), 10);
				spires[0] = WildService.settleAt(level, Domain.Kind.SPIRES, p, 40);
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() - 6.5, Set.of(), 0.0F, 0.0F, true);
				check(DustStorm.WEATHER.storm(server, spires[0].id()) == null, "no dust storm comes of itself in a test world");
			});
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();

			// a vulture on the tallest pillar near it
			OchreVulture[] bird = new OchreVulture[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos p = at[0];
				OchreVulture v = MistinnEntities.OCHRE_VULTURE.create(level, EntitySpawnReason.EVENT);
				v.snapTo(p.getX() + 3.5, Y, p.getZ() + 3.5, 0.0F, 0.0F);
				check(v.findRoost(), "the vulture finds a pillar");
				v.settle();
				v.setPersistenceRequired();
				level.addFreshEntity(v);
				bird[0] = v;
			});

			// a chalk tortoise plodding about on the grit
			ChalkTortoise[] tortoise = new ChalkTortoise[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos p = at[0];
				tortoise[0] = MistinnEntities.CHALK_TORTOISE.create(level, EntitySpawnReason.EVENT);
				tortoise[0].snapTo(p.getX() - 6.5, Y, p.getZ() - 2.5, 0.0F, 0.0F);
				tortoise[0].setPersistenceRequired();
				level.addFreshEntity(tortoise[0]);
			});
			// and a chalk scorpion on a far pillar
			ChalkScorpion[] scorpion = new ChalkScorpion[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos p = at[0];
				scorpion[0] = MistinnEntities.CHALK_SCORPION.create(level, EntitySpawnReason.EVENT);
				scorpion[0].snapTo(p.getX() - 18.5, Y, p.getZ() + 18.5, 0.0F, 0.0F);
				scorpion[0].setPersistenceRequired();
				check(scorpion[0].settle(), "a scorpion settles on a far pillar");
				level.addFreshEntity(scorpion[0]);
			});
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				check(!tortoise[0].isTucked(), "a chalk tortoise plods about in the calm");
				check(scorpion[0].clinging() && !scorpion[0].prowling(), "by day in the calm the scorpion keeps to its pillar");
			});

			// it gathers
			world.getServer().runOnServer(server -> {
				DustStorm.WEATHER.gather(server.overworld(), spires[0], 40);
				check(DustStorm.WEATHER.storm(server, spires[0].id()).coming(), "a dust storm gathers");
			});
			context.waitTicks(25);
			check(world.getServer().computeOnServer(server -> DustStorm.WEATHER.sky(player(server)) == WildWeather.Stage.GATHERING), "the hunter is told it gathers");
			check(context.computeOnClient(mc -> DustStormClient.haze() > 0.0F), "and the haze begins to creep in");
			world.getServer().runOnServer(server -> check(tortoise[0].isTucked(), "the tortoise feels it coming and draws in"));

			// it breaks; a badly hurt hunter below, and the vulture keeps to its pillar all the same
			// (the hunter is told what the sky does once a second, so it may be a second late)
			waitForStage(context, world, DustStorm.WEATHER, WildWeather.Stage.RAGING);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(DustStorm.WEATHER.sky(player) == WildWeather.Stage.RAGING, "it breaks");
				check(DustStorm.raging(server.overworld(), player.getX(), player.getZ()), "and blows where the hunter stands");
				check(!DustStorm.raging(server.overworld(), player.getX() + 400.0, player.getZ()), "but not beyond the spires");
				server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "gamemode survival @a");
				strength(player, 0.25F);
			});
			context.waitTicks(80);
			world.getServer().runOnServer(server -> {
				OchreVulture v = bird[0];
				check(v.quarry() == null && v.mode() == OchreVulture.Mode.PERCH, "the vulture cannot ride the storm and keeps to its pillar: " + v.mode());
			});

			// under cover of the dust the scorpion comes down and roams, though its shell does not glow by day
			boolean down = false;
			for (int i = 0; i < 600 && !down; i++) {
				context.waitTick();
				down = world.getServer().computeOnServer(server -> !scorpion[0].clinging());
			}
			check(down, "in the storm the scorpion comes down off its pillar");
			world.getServer().runOnServer(server -> check(scorpion[0].prowling() && !scorpion[0].glowing()
				&& scorpion[0].notices() == ChalkScorpion.PROWL, "and roams the grit under cover of the dust, unlit"));

			// the picture: the storm at its height among the pillars
			boolean thick = false;
			for (int i = 0; i < 240 && !thick; i++) {
				context.waitTick();
				thick = context.computeOnClient(mc -> DustStormClient.haze() > 0.95F);
			}
			check(thick, "the haze closes right in");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				BlockPos p = at[0];
				player.teleportTo(server.overworld(), p.getX() - 2.5, Y, p.getZ() - 6.5, Set.of(), -20.0F, -12.0F, true);
			});
			context.waitTicks(20);
			context.takeScreenshot(TestScreenshotOptions.of("wild-dust-storm").disableCounterPrefix().withDestinationDir(Path.of("photos")));

			// switched-on night-vision goggles read through the dust further than the eye
			check(context.computeOnClient(mc -> DustStormClient.sight()) < 20.0F, "with the bare eye the world ends close");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				GridService.set(player, GridService.get(player).withMask(new ItemStack(MistinnItems.NIGHT_VISION)));
				check(NightVision.flick(player), "the hunter flicks their goggles on");
			});
			context.waitTicks(40);
			check(context.computeOnClient(mc -> DustStormClient.sight()) > 30.0F, "through the goggles it reaches further: "
				+ context.computeOnClient(mc -> DustStormClient.sight()));
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				NightVision.flick(player);
				GridService.set(player, GridService.get(player).withMask(ItemStack.EMPTY));
			});

			// it passes, and the spires keep calm a while
			world.getServer().runOnServer(server -> DustStorm.WEATHER.stop(server.overworld(), spires[0]));
			context.waitTicks(45);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				WildWeather.Storm storm = DustStorm.WEATHER.storm(server, spires[0].id());
				check(!storm.coming(), "the dust storm passes");
				check(storm.next() >= level.getGameTime() + DustStorm.WEATHER.spec().calm() - 100, "and the spires keep calm a while");
				check(DustStorm.WEATHER.sky(player(server)) == WildWeather.Stage.CALM, "the hunter is told it has passed");
				strength(player(server), 0.25F);
			});
			context.waitTicks(120);
			check(context.computeOnClient(mc -> DustStormClient.haze() < 0.5F), "and the haze clears");
			world.getServer().runOnServer(server -> check(!tortoise[0].isTucked(), "and the tortoise puts its head out again"));

			// with the air clear again the vulture comes for the hurt hunter
			boolean back = false;
			for (int i = 0; i < 300 && !back; i++) {
				context.waitTick();
				back = world.getServer().computeOnServer(server -> bird[0].quarry() == player(server));
			}
			check(back, "once it has passed the vulture takes to the air for the hurt hunter: " + bird[0].mode());
			world.getServer().runOnServer(server -> strength(player(server), 1.0F));
		}
	}

	private static void pillar(final ServerLevel level, final BlockPos base, final int height) {
		for (int y = 0; y < height; y++) {
			for (int x = 0; x <= 1; x++) {
				for (int z = 0; z <= 1; z++) {
					level.setBlock(base.offset(x, y, z), (y % 3 == 0 ? MistinnBlocks.BANDED_CHALK : MistinnBlocks.CHALK_STONE).defaultBlockState(), 2);
				}
			}
		}
	}

	/** Leaves the hunter with this share of their strength, every part of the body alike (health follows the body). */
	private static void strength(final ServerPlayer player, final float share) {
		BodyService.set(player, Body.whole(BodyService.max(player) * share));
	}

	/** Waits, at most two seconds and a half, until the hunter is told the sky has come to this stage. */
	private static void waitForStage(final ClientGameTestContext context, final TestSingleplayerContext world, final WildWeather weather,
		final WildWeather.Stage stage) {
		for (int i = 0; i < 50; i++) {
			if (world.getServer().computeOnServer(server -> weather.sky(player(server)) == stage)) {
				return;
			}
			context.waitTick();
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn dust storm] ok: " + what);
	}
}
