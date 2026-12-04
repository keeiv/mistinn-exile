package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.gear.DetectorClient;
import life.shizune.mistinn.client.gear.FlashbangClient;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.gear.Flashbang;
import life.shizune.mistinn.gear.NightVision;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.tier.Tier;
import life.shizune.mistinn.tier.Tiers;
import life.shizune.mistinn.tool.ThrowService;
import life.shizune.mistinn.tool.ThrownTool;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import life.shizune.mistinn.grid.GridWear;

/**
 * The flashbang: it is a throwable of its own (not a salt bomb), tier II, with a recipe; gone off in front of a hunter
 * it whitens their view, more looked at than looked away from, and not at all behind a wall; through goggles switched
 * on the glare is clamped; thrown by a hunter it rocks back a creature that sees it and makes it lose its target; and one
 * of the walking dead that carries one hisses and throws it at the hunter.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnFlashbangTest implements FabricClientGameTest {
	private static final int Y = 200;
	private static final Path DIR = Path.of("flashbang");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		float chance = Flashbang.carryChance;
		Flashbang.carryChance = 0.0F;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty easy");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 18000");
			context.waitTicks(20);
			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y);
				for (int x = -10; x <= 10; x++) {
					for (int z = -6; z <= 14; z++) {
						level.setBlock(at[0].offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
						for (int y = 0; y <= 4; y++) {
							level.setBlock(at[0].offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				player.teleportTo(level, at[0].getX() + 0.5, Y, at[0].getZ() + 0.5, Set.of(), 0.0F, 10.0F, true);
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				ItemStack one = new ItemStack(MistinnItems.FLASHBANG);
				check(ThrowService.Kind.of(one) == ThrowService.Kind.FLASHBANG, "a flashbang is its own throwable");
				check(Tiers.of(one) == Tier.II, "tier II");
				check(server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Mistinn.id("flashbang"))).isPresent(), "with a recipe");
			});
			context.waitTicks(5);

			// in front, looked at: the view goes white
			land(world, at, 0, 4, true);
			context.waitTicks(2);
			float full = context.computeOnClient(mc -> FlashbangClient.now(mc, 0.0F));
			check(full > 0.6F && !context.computeOnClient(mc -> FlashbangClient.suppressed()), "looked at from four blocks, the view goes white: " + full);
			context.takeScreenshot(TestScreenshotOptions.of("flash").disableCounterPrefix().withDestinationDir(DIR));
			context.waitTicks(Flashbang.LONGEST + 5);
			check(context.computeOnClient(mc -> FlashbangClient.now(mc, 0.0F)) == 0.0F, "and comes back");

			// behind the hunter: weaker
			land(world, at, 0, -4, false);
			context.waitTicks(2);
			float behind = context.computeOnClient(mc -> FlashbangClient.now(mc, 0.0F));
			check(behind > 0.0F && behind < full * 0.6F, "behind them, weaker: " + behind);
			context.waitTicks(Flashbang.LONGEST + 5);

			// behind a wall: nothing
			world.getServer().runOnServer(server -> {
				for (int x = -2; x <= 2; x++) {
					for (int y = 0; y <= 3; y++) {
						server.overworld().setBlock(at[0].offset(x, y, 2), Blocks.STONE.defaultBlockState(), 2);
					}
				}
			});
			context.waitTicks(2);
			land(world, at, 0, 4, false);
			context.waitTicks(2);
			check(context.computeOnClient(mc -> FlashbangClient.now(mc, 0.0F)) == 0.0F, "behind a wall, nothing");
			world.getServer().runOnServer(server -> {
				for (int x = -2; x <= 2; x++) {
					for (int y = 0; y <= 3; y++) {
						server.overworld().setBlock(at[0].offset(x, y, 2), Blocks.AIR.defaultBlockState(), 2);
					}
				}
			});

			// thrown by the hunter: a zombie that sees it is rocked back and loses them
			int[] dazed = new int[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
				zombie.snapTo(at[0].getX() + 0.5, Y, at[0].getZ() + 8.5, 180.0F, 0.0F);
				zombie.setPersistenceRequired();
				level.addFreshEntity(zombie);
				zombie.setTarget(player(server));
				dazed[0] = zombie.getId();
				ThrowService.land(level, ThrowService.Kind.FLASHBANG, Vec3.atBottomCenterOf(at[0].offset(0, 0, 6)), at[0].offset(0, 0, 6), null, player(server));
				check(StaggerService.staggered(zombie) && zombie.getTarget() == null, "a zombie that sees it is rocked back and loses its target");
				check(!Flashbang.carries(zombie), "with no chance, the zombie carries none");
				zombie.discard();
			});
			context.waitTicks(Flashbang.LONGEST + 5);

			// through goggles switched on: the glare is clamped
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.containerMenu.setCarried(new ItemStack(MistinnItems.NIGHT_VISION));
				GridWear.maskSlot(player);
			});
			context.waitTicks(5);
			context.runOnClient(DetectorClient::used);
			check(eventually(context, () -> context.computeOnClient(mc -> NightVision.on(mc.player))), "goggles on");
			context.waitTicks(20);
			land(world, at, 0, 4, false);
			context.waitTicks(2);
			float clamped = context.computeOnClient(mc -> FlashbangClient.now(mc, 0.0F));
			check(context.computeOnClient(mc -> FlashbangClient.suppressed()) && clamped < full * 0.4F, "through the goggles, clamped: " + clamped);
			context.takeScreenshot(TestScreenshotOptions.of("glare-cut").disableCounterPrefix().withDestinationDir(DIR));
			context.waitTicks(Flashbang.LONGEST + 5);
			context.runOnClient(DetectorClient::used);
			context.waitTicks(20);

			// a zombie carrying one: it hisses and throws
			Flashbang.carryChance = 1.0F;
			int[] thrower = new int[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
				zombie.snapTo(at[0].getX() + 0.5, Y, at[0].getZ() + 9.5, 180.0F, 0.0F);
				zombie.setPersistenceRequired();
				level.addFreshEntity(zombie);
				check(Flashbang.carries(zombie), "a zombie can carry one in the off hand");
				// whatever trick came at the hunter earlier in the test has had its turn
				life.shizune.mistinn.cunning.Budget.forgetAll();
				zombie.setTarget(player(server));
				thrower[0] = zombie.getId();
			});
			Flashbang.carryChance = 0.0F;
			context.waitTicks(4);
			context.takeScreenshot(TestScreenshotOptions.of("carrier").disableCounterPrefix().withDestinationDir(DIR));
			boolean thrown = false;
			for (int i = 0; i < 120 && !thrown; i++) {
				context.waitTick();
				thrown = world.getServer().computeOnServer(server -> {
					Zombie zombie = (Zombie) server.overworld().getEntity(thrower[0]);
					zombie.setTarget(player(server));
					return !Flashbang.carries(zombie);
				});
			}
			check(thrown, "the zombie throws it");
			boolean flew = world.getServer().computeOnServer(server -> !server.overworld().getEntitiesOfClass(ThrownTool.class,
				player(server).getBoundingBox().inflate(16.0)).isEmpty());
			boolean dazzled = false;
			for (int i = 0; i < 40 && !dazzled; i++) {
				context.waitTick();
				dazzled = context.computeOnClient(mc -> FlashbangClient.now(mc, 0.0F)) > 0.0F;
			}
			check(flew || dazzled, "it flies at the hunter");
			check(dazzled, "and goes off in their sight");
			context.takeScreenshot(TestScreenshotOptions.of("thrown-at").disableCounterPrefix().withDestinationDir(DIR));
		} finally {
			Flashbang.carryChance = chance;
		}
	}

	/** One goes off {@code dz} blocks ahead of the hunter (thrown by them or by nobody). */
	private static void land(final TestSingleplayerContext world, final BlockPos[] at, final int dx, final int dz, final boolean byHunter) {
		world.getServer().runOnServer(server -> {
			BlockPos to = at[0].offset(dx, 0, dz);
			ThrowService.land(server.overworld(), ThrowService.Kind.FLASHBANG, Vec3.atBottomCenterOf(to), to, null, byHunter ? player(server) : null);
		});
	}

	private static boolean eventually(final ClientGameTestContext context, final java.util.function.BooleanSupplier test) {
		for (int i = 0; i < 20; i++) {
			if (test.getAsBoolean()) {
				return true;
			}
			context.waitTick();
		}
		return test.getAsBoolean();
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn flashbang] ok: {}", what);
	}
}
