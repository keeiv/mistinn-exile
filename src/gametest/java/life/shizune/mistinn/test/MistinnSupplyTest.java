package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.client.guide.HunterGuideScreen;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.supply.SupplyService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Supply drops: an order is paid for in salt and only one may be on its way; a hunter short of
 * salt is turned away; the barrel comes down near the hunter with what was bought in it, loud
 * enough that a zombie nearby hears it, and the minimap marks it; from the guide's supply page an
 * offer is chosen with one click and ordered with the second.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnSupplyTest implements FabricClientGameTest {
	private static final int DELAY = SupplyService.FALL + 40;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("time set day");
			world.getServer().runOnServer(server -> {
				player(server).addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100000, 4, false, false));
				// unseen, so the zombie below has nothing to chase and is free to listen
				player(server).addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100000, 0, false, false));
				SupplyService.fixedDelay = DELAY;
				// this barrel carries a trade from the other edition; the flares' later on carry none
				SupplyService.fixedTrade = 0.0F;
			});
			context.waitTicks(20);

			// short of salt: turned away, nothing taken
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				SaltService.set(player, 30);
				check(SupplyService.order(player, "tourniquet") == SupplyService.Result.POOR, "thirty salt does not buy two tourniquets");
				check(SaltService.get(player) == 30 && !player.hasAttached(SupplyService.ORDER), "and nothing is taken or ordered");
				check(SupplyService.order(player, "no_such_thing") == SupplyService.Result.UNKNOWN, "the station does not sell what it does not have");
			});

			// ordered: paid for, and the same barrel takes two things more, but no fourth
			BlockPos[] zombieAt = new BlockPos[1];
			Zombie[] zombie = new Zombie[1];
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				SaltService.set(player, 1000);
				check(SupplyService.order(player, "tourniquet") == SupplyService.Result.ORDERED, "two tourniquets ordered");
				check(SaltService.get(player) == 940, "for sixty salt: " + SaltService.get(player));
				long due = player.getAttached(SupplyService.ORDER).due();
				check(SupplyService.order(player, "splint") == SupplyService.Result.ORDERED
					&& SupplyService.order(player, "tourniquet") == SupplyService.Result.ORDERED, "two things more go in the same barrel");
				check(player.getAttached(SupplyService.ORDER).due() == due, "which comes no later for it");
				check(SupplyService.order(player, "flare") == SupplyService.Result.PENDING, "and then it is full");
				check(SaltService.get(player) == 830, "and what did not go in is not charged: " + SaltService.get(player));
				// a zombie within earshot of wherever it lands, idle
				ServerLevel level = server.overworld();
				zombieAt[0] = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition().offset(0, 0, 6));
				zombie[0] = EntityTypes.ZOMBIE.spawn(level, zombieAt[0], EntitySpawnReason.COMMAND);
				zombie[0].addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100000, 0, false, false));
				zombie[0].addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100000, 9, false, false));
			});
			context.waitTicks(5);
			check(context.computeOnClient(mc -> mc.player.hasAttached(SupplyService.ORDER)), "the client knows an order is on its way");

			// the streak begins: the spot is chosen and marked
			context.waitTicks(DELAY - SupplyService.FALL + 5);
			BlockPos at = world.getServer().computeOnServer(server -> {
				ServerPlayer player = player(server);
				SupplyService.Drop drop = player.getAttached(SupplyService.DROP);
				check(drop != null, "the drop is marked while it falls");
				double distance = Math.hypot(drop.at().getX() + 0.5 - player.getX(), drop.at().getZ() + 0.5 - player.getZ());
				check(distance <= SupplyService.FAR + 2, "it comes down near the hunter: " + distance);
				check(!player.level().getBlockState(drop.at()).is(Blocks.BARREL), "not landed yet");
				// the zombie is on no errand yet
				NoiseService.forget(zombie[0]);
				zombie[0].setTarget(null);
				// someone plants a sign right where it will land: the barrel must not break it
				player.level().setBlock(drop.at(), Blocks.OAK_SIGN.defaultBlockState(), 3);
				return drop.at();
			});

			// landed: the barrel holds what was bought, and the zombie heard it
			context.waitTicks(SupplyService.FALL + 5);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				ServerLevel level = server.overworld();
				check(!player.hasAttached(SupplyService.ORDER), "the order is done");
				check(level.getBlockState(at).is(Blocks.OAK_SIGN), "the sign in the way is left standing");
				SupplyService.Drop drop = player.getAttached(SupplyService.DROP);
				check(drop != null && drop.at().equals(at.above()), "the minimap marks the barrel where it came to rest: " + (drop == null ? null : drop.at()));
				check(level.getBlockState(at.above()).is(Blocks.BARREL), "a barrel on top of it");
				check(level.getBlockEntity(at.above()) instanceof BarrelBlockEntity barrel && barrel.countItem(MistinnItems.TOURNIQUET) == 4
					&& barrel.countItem(MistinnItems.SPLINT) == 1, "with all that was ordered in it");
				check(level.getBlockEntity(at.above()) instanceof BarrelBlockEntity barrel && barrel.countItem(MistinnItems.RIME_SHARD) == 1,
					"and a rime bell shard a frostsilver hunter left at the station in trade");
				SupplyService.fixedTrade = 1.0F;
				check(zombie[0].distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(at)) > SupplyService.HEARD * SupplyService.HEARD
					|| NoiseService.heard(zombie[0]) != null, "a zombie within earshot comes to look");
			});

			// emptied, the mark goes
			world.getServer().runOnServer(server -> {
				if (server.overworld().getBlockEntity(at.above()) instanceof BarrelBlockEntity barrel) {
					barrel.clearContent();
				}
			});
			context.waitTicks(25);
			check(world.getServer().computeOnServer(server -> player(server).getAttached(SupplyService.DROP) == null), "an empty barrel is no longer marked");
			check(world.getServer().computeOnServer(server -> life.shizune.mistinn.achievement.AchievementService.has(player(server),
				life.shizune.mistinn.achievement.Achievement.SUPPLY_DROP)), "and what was sent down is remembered");

			// from the guide: a click chooses, the second orders
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.teleportTo(server.overworld(), player.getX(), player.getY(), player.getZ(), Set.of(), 0.0F, 60.0F, true);
			});
			world.getServer().runCommand("item replace entity @a weapon.mainhand with mistinn:hunter_guide");
			context.waitTicks(5);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitForScreen(HunterGuideScreen.class);
			HunterGuideScreen screen = context.computeOnClient(mc -> (HunterGuideScreen) mc.gui.screen());
			click(context, context.computeOnClient(mc -> screen.tabCentre(HunterGuideScreen.Tab.SUPPLY)));
			check(context.computeOnClient(mc -> screen.tab()) == HunterGuideScreen.Tab.SUPPLY, "the supply bookmark opens the station's list");
			int flare = SupplyService.index("flare");
			double[] row = context.computeOnClient(mc -> screen.offerCentre(flare));
			click(context, row);
			context.waitTicks(3);
			check(world.getServer().computeOnServer(server -> !player(server).hasAttached(SupplyService.ORDER)), "one click only chooses");
			context.takeScreenshot(TestScreenshotOptions.of("guide-supply-armed").disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("guide")));
			click(context, row);
			context.waitTicks(5);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				SupplyService.Order order = player.getAttached(SupplyService.ORDER);
				check(order != null && order.offer().equals("flare"), "the second click orders the flares");
				// (the first drop collected paid its achievement's salt)
				int had = 830 + life.shizune.mistinn.achievement.Achievement.SUPPLY_DROP.reward;
				check(SaltService.get(player) == had - SupplyService.OFFERS.get(flare).price(), "and pays for them: " + SaltService.get(player));
			});
			context.waitTicks(5);
			context.takeScreenshot(TestScreenshotOptions.of("guide-supply").disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("guide")));
			// more offers than a spread holds: the arrow turns to the rest, each row clear of the order's status below
			if (SupplyService.OFFERS.size() > 14) {
				click(context, context.computeOnClient(mc -> screen.nextPage()));
				context.waitTicks(2);
				check(context.computeOnClient(mc -> life.shizune.mistinn.client.guide.GuideSupplyPage.spread()) == 1, "the arrow turns to the rest of the list");
				double foot = context.computeOnClient(mc -> screen.previousPage()[1]) - 40.0;
				double rightPage = context.computeOnClient(mc -> screen.previousPage()[0]) + 140.0;
				for (int i = 0; i < SupplyService.OFFERS.size(); i++) {
					int index = i;
					double[] centre = context.computeOnClient(mc -> screen.offerCentre(index));
					double bottom = centre[1] + 8.0;
					// the status stands under the right-hand page only
					check(centre[0] < rightPage || bottom <= foot, "offer " + SupplyService.OFFERS.get(i).id() + " ends above the status line: " + bottom + " > " + foot);
				}
				context.takeScreenshot(TestScreenshotOptions.of("guide-supply-more").disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("guide")));
				click(context, context.computeOnClient(mc -> screen.previousPage()));
				context.waitTicks(2);
				check(context.computeOnClient(mc -> life.shizune.mistinn.client.guide.GuideSupplyPage.spread()) == 0, "and the other back");
			}
			context.runOnClient(mc -> mc.gui.setScreen(null));

			// the flares' spot walled in, eight high: nowhere to stand, so they land loose
			BlockPos[] walled = new BlockPos[1];
			for (int i = 0; i < DELAY && walled[0] == null; i += 5) {
				context.waitTicks(5);
				walled[0] = world.getServer().computeOnServer(server -> {
					SupplyService.Order order = player(server).getAttached(SupplyService.ORDER);
					SupplyService.Drop drop = player(server).getAttached(SupplyService.DROP);
					return order != null && drop != null && drop.lands() == order.due() ? drop.at() : null;
				});
			}
			check(walled[0] != null, "the flares begin to fall");
			world.getServer().runOnServer(server -> {
				for (int up = 0; up < 8; up++) {
					server.overworld().setBlock(walled[0].above(up), Blocks.CHEST.defaultBlockState(), 3);
				}
			});
			context.waitTicks(SupplyService.FALL + 5);
			context.takeScreenshot(TestScreenshotOptions.of("supply-landed").disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("guide")));
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				ServerLevel level = server.overworld();
				check(!player.hasAttached(SupplyService.ORDER), "the flares land too");
				for (int up = 0; up < 8; up++) {
					check(level.getBlockState(walled[0].above(up)).is(Blocks.CHEST), "no chest is broken: " + up);
				}
				int loose = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(walled[0]).inflate(3.0, 12.0, 3.0),
					e -> e.getItem().is(MistinnItems.FLARE)).stream().mapToInt(e -> e.getItem().getCount()).sum();
				check(loose == 2, "the two flares lie loose on the ground: " + loose);
				check(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(walled[0]).inflate(3.0, 12.0, 3.0),
					e -> e.getItem().is(MistinnItems.RIME_SHARD)).isEmpty(), "and with no trade this time, nothing else");
				check(player.getAttached(SupplyService.DROP) == null, "and nothing is marked");
			});
		} finally {
			SupplyService.fixedDelay = 0;
			SupplyService.fixedTrade = -1.0F;
		}
	}

	private static void click(final ClientGameTestContext context, final double[] gui) {
		double scale = context.computeOnClient(mc -> mc.getWindow().getGuiScale());
		context.getInput().setCursorPos(gui[0] * scale, gui[1] * scale);
		context.waitTicks(2);
		context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
	}
}
