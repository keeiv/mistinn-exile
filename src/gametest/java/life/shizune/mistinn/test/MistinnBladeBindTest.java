package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.path.ApostleBind;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.BladeBind;
import life.shizune.mistinn.path.Floored;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * 鎖刃 in the world. The step in catches a hunter's blade and not a hunter out of reach, rolling, or with nothing in
 * hand; held, they can do nothing of their own, and the keys that strike, guard and roll are answers and nothing
 * else. Answered every time with the real keys it is broken and their cut lands; answered wrongly they are cut;
 * not answered they are borne onto their back. Whatever else is sent comes to nothing and it is settled once; and
 * when the one who holds them falls or is gone, they are let go, on their feet, their own eye back.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBladeBindTest implements FabricClientGameTest {
	private static final String[] KEYS = {null, "key.mistinn.parry", "key.mistinn.roll"};

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		BladeBindChecks.run();
		System.out.println("[mistinn blade bind] ok: on paper");
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("time set noon");
			context.waitTicks(10);
			TestServerContext server = world.getServer();
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));

			// out of reach, the step in catches nothing
			server.runOnServer(s -> {
				RustApostle apostle = sparring(s, 6.0, BladeBind.Terms.SPAR);
				apostle.perform(ApostleMove.BIND);
			});
			context.waitTicks(ApostleMove.BIND.length + 2);
			server.runOnServer(s -> check(!BladeBind.is(player(s)), "a hunter out of reach is not caught"));

			// nothing in hand: only a cut
			float whole = server.computeOnServer(s -> {
				RustApostle apostle = sparring(s, 2.2, BladeBind.Terms.SPAR);
				player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				apostle.perform(ApostleMove.BIND);
				return player(s).getHealth();
			});
			context.waitTicks(ApostleBind.CATCH + 3);
			server.runOnServer(s -> check(!BladeBind.is(player(s)) && player(s).getHealth() < whole, "with nothing in hand to catch it is only a cut: " + player(s).getHealth()));
			context.waitTicks(20);

			// caught: the real move, the real keys, every asking answered
			int[] before = server.computeOnServer(s -> BladeBind.SETTLED.clone());
			float theirs = server.computeOnServer(s -> {
				RustApostle apostle = sparring(s, 3.3, BladeBind.Terms.SPAR);
				apostle.perform(ApostleMove.BIND);
				return apostle.getHealth();
			});
			context.waitTicks(ApostleBind.CATCH + 3);
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				check(BladeBind.is(player) && BladeBind.holds(player, apostle(s)), "a hunter in reach with a blade out is caught");
				check(apostle(s).move() == ApostleMove.BIND_HOLD, "and held: " + apostle(s).move());
				check(player.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0.0, "they cannot step out of it");
				check(Floored.helpless(player) && !ParryService.raise(player), "nor raise a guard of their own");
				check(!BladeBind.engage(player, apostle(s), BladeBind.Terms.SPAR), "nor be caught twice over");
			});
			check(context.computeOnClient(mc -> mc.options.getCameraType()) == CameraType.THIRD_PERSON_BACK, "the two of them are seen from outside");
			server.runOnServer(s -> {
				double apart = Math.sqrt(apostle(s).distanceToSqr(player(s)));
				check(Math.abs(apart - BladeBind.GAP) < 0.25, "caught from far off they have closed to where the edges cross before an answer counts: " + apart);
			});
			context.takeScreenshot("mistinn-bind-met");
			for (int asking = 0; asking < BladeBind.Terms.SPAR.asks(); asking++) {
				final int at = asking;
				int wanted = server.computeOnServer(s -> {
					BladeBind.State state = BladeBind.get(player(s));
					check(state != null && state.outcome() == BladeBind.HELD && state.index() == at, "asking " + at + " stands");
					return state.wanted();
				});
				context.waitTicks(BladeBind.OPEN + 5);
				context.takeScreenshot("mistinn-bind-asked-" + asking + "-" + new String[] {"push", "turn", "slip"}[wanted]);
				press(context, wanted);
				context.waitTicks(3);
			}
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				BladeBind.State state = BladeBind.get(player);
				check(BladeBind.SETTLED[BladeBind.BROKEN] == before[BladeBind.BROKEN] + 1, "answered every time with the keys themselves, it is broken");
				check(state != null && state.outcome() == BladeBind.BROKEN, "and what came of it is being played out");
				check(apostle(s).done.contains(ApostleMove.BIND_BROKEN), "they are thrown open");
				check(!ParryService.guarding(player) && !RollService.dodging(player), "the keys did nothing but answer: no guard went up, no roll was made");
				check(StaminaService.get(player) >= StaminaService.max(player) - 0.01F, "and nothing was spent on either: " + StaminaService.get(player));
			});
			context.waitTicks(BladeBind.COUNTER_AT);
			context.takeScreenshot("mistinn-bind-broken");
			context.waitTicks(BladeBind.AFTER);
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				check(apostle(s).getHealth() < theirs, "the hunter's own cut landed: " + apostle(s).getHealth() + " of " + theirs);
				check(!BladeBind.is(player) && player.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.0, "and then nothing holds them");
				check(BladeBind.SETTLED[BladeBind.BROKEN] == before[BladeBind.BROKEN] + 1 && BladeBind.SETTLED[BladeBind.LET_GO] == before[BladeBind.LET_GO],
					"it was settled once");
			});
			context.waitTicks(2);
			check(context.computeOnClient(mc -> mc.options.getCameraType()) == CameraType.FIRST_PERSON, "their own eye is given back");

			// whatever else is sent comes to nothing
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				int ignored = BladeBind.ignored;
				BladeBind.answer(player, 1, 0, BladeBind.PUSH);
				check(BladeBind.ignored == ignored + 1 && !BladeBind.is(player), "an answer with no blade held is nothing");
				RustApostle apostle = sparring(s, BladeBind.GAP, BladeBind.Terms.SPAR);
				check(BladeBind.engage(player, apostle, BladeBind.Terms.SPAR, BladeBind.PUSH | BladeBind.TURN << 2 | BladeBind.SLIP << 4), "caught again");
				apostle.perform(ApostleMove.BIND_HOLD);
				BladeBind.State state = BladeBind.get(player);
				BladeBind.answer(player, state.serial(), 0, BladeBind.TURN);
				check(BladeBind.get(player).outcome() == BladeBind.HELD, "a key down before the asking opens is nothing, even the wrong one");
			});
			context.waitTicks(BladeBind.OPEN + 1);
			float hale = server.computeOnServer(s -> {
				ServerPlayer player = player(s);
				BladeBind.State state = BladeBind.get(player);
				int cuts = BladeBind.SETTLED[BladeBind.CUT];
				BladeBind.answer(player, state.serial() + 1, 0, BladeBind.TURN);
				BladeBind.answer(player, state.serial(), 1, BladeBind.SLIP);
				BladeBind.answer(player, state.serial(), 0, 9);
				BladeBind.answer(player, state.serial(), 0, -3);
				check(BladeBind.get(player).equals(state), "another holding's answer, a later asking's, a key there is not: nothing changes");
				BladeBind.answer(player, state.serial(), 0, BladeBind.PUSH);
				check(BladeBind.get(player).index() == 1, "the right one moves it on");
				BladeBind.answer(player, state.serial(), 0, BladeBind.PUSH);
				BladeBind.answer(player, state.serial(), 0, BladeBind.TURN);
				check(BladeBind.get(player).index() == 1 && BladeBind.get(player).outcome() == BladeBind.HELD && BladeBind.SETTLED[BladeBind.CUT] == cuts,
					"sent again it does nothing, right or wrong");
				return player.getHealth();
			});
			// the wrong key, pressed
			context.waitTicks(BladeBind.OPEN + 3);
			press(context, BladeBind.SLIP);
			context.waitTicks(3);
			int cutsBefore = server.computeOnServer(s -> {
				ServerPlayer player = player(s);
				check(BladeBind.get(player) != null && BladeBind.get(player).outcome() == BladeBind.CUT, "the wrong key is a wrong answer");
				check(apostle(s).move() == ApostleMove.BIND_CUT, "their blade is wound off: " + apostle(s).move());
				BladeBind.State state = BladeBind.get(player);
				int cuts = BladeBind.SETTLED[BladeBind.CUT];
				BladeBind.answer(player, state.serial(), state.index(), BladeBind.TURN);
				check(!BladeBind.settle(player, BladeBind.HEAVED) && !BladeBind.settle(player, BladeBind.BROKEN) && BladeBind.SETTLED[BladeBind.CUT] == cuts,
					"settled, it is not settled again by anything");
				return cuts;
			});
			context.waitTicks(ApostleBind.CUT_AT);
			context.takeScreenshot("mistinn-bind-cut");
			context.waitTicks(BladeBind.AFTER);
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				check(player.getHealth() < hale, "and they are cut for it: " + player.getHealth() + " of " + hale);
				check(!BladeBind.is(player) && !Floored.is(player) && player.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.0, "on their feet, and free");
				check(BladeBind.SETTLED[BladeBind.CUT] == cutsBefore, "once");
			});

			// not answered
			float fresh = server.computeOnServer(s -> {
				ServerPlayer player = player(s);
				RustApostle apostle = sparring(s, BladeBind.GAP, BladeBind.Terms.NIGHTMARE);
				check(BladeBind.engage(player, apostle, BladeBind.Terms.NIGHTMARE), "caught on the hardest terms");
				apostle.perform(ApostleMove.BIND_HOLD);
				check(BladeBind.get(player).asks() == BladeBind.Terms.NIGHTMARE.asks() && BladeBind.get(player).window() == BladeBind.Terms.NIGHTMARE.window(), "which ask more and wait less");
				return player.getHealth();
			});
			// by the server's own count: the window is the server's, and the two clocks drift a few ticks apart
			int caught = server.computeOnServer(MinecraftServer::getTickCount);
			until(context, server, caught + BladeBind.Terms.NIGHTMARE.window() - 4);
			server.runOnServer(s -> check(BladeBind.get(player(s)) != null && BladeBind.get(player(s)).outcome() == BladeBind.HELD, "it waits its whole time"));
			context.takeScreenshot("mistinn-bind-too-late");
			until(context, server, caught + BladeBind.Terms.NIGHTMARE.window() + 2 + ApostleBind.HEAVE_AT + 2);
			context.takeScreenshot("mistinn-bind-heaved");
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				check(apostle(s).done.contains(ApostleMove.BIND_HEAVE), "not answered, they are borne down");
				check(Floored.is(player) && player.getHealth() < fresh, "onto their back, and hurt: " + player.getHealth());
			});
			context.waitTicks(ApostleBind.LAIN + 6);
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				check(!Floored.is(player) && !BladeBind.is(player) && player.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.0, "and get up, free");
			});

			// the one who holds them gone, or fallen
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				RustApostle apostle = sparring(s, BladeBind.GAP, BladeBind.Terms.SPAR);
				check(BladeBind.engage(player, apostle, BladeBind.Terms.SPAR), "caught");
				apostle.perform(ApostleMove.BIND_HOLD);
				apostle.discard();
			});
			context.waitTicks(3);
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				check(!BladeBind.is(player) && player.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.0, "the one who held them gone, they are let go");
				RustApostle apostle = sparring(s, BladeBind.GAP, BladeBind.Terms.SPAR);
				check(BladeBind.engage(player, apostle, BladeBind.Terms.SPAR), "caught");
				apostle.perform(ApostleMove.BIND_HOLD);
				apostle.kill(s.overworld());
			});
			context.waitTicks(3);
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				check(!BladeBind.is(player) && player.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.0, "the one who held them fallen, they are let go");
				// they are struck out of it by something else
				RustApostle apostle = sparring(s, BladeBind.GAP, BladeBind.Terms.SPAR);
				check(BladeBind.engage(player, apostle, BladeBind.Terms.SPAR), "caught");
				apostle.perform(ApostleMove.BIND_HOLD);
				apostle.perform(ApostleMove.FLICK);
			});
			context.waitTicks(3);
			check(context.computeOnClient(mc -> mc.options.getCameraType()) == CameraType.FIRST_PERSON, "and their own eye is back each time");
			server.runOnServer(s -> check(!BladeBind.is(player(s)), "the one who held them doing something else, they are let go"));

			// sent for the thing, they never do it
			server.runOnServer(s -> {
				RustApostle apostle = sparring(s, 2.6, null);
				apostle.bind.ready();
				player(s).addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 400, 4));
			});
			context.waitTicks(80);
			server.runOnServer(s -> check(!apostle(s).done.contains(ApostleMove.BIND) && !BladeBind.is(player(s)), "on terms that have none of it they never try it"));

			// a second fight, begun whole: they try it of themselves, and nothing is left over from the first
			server.runOnServer(s -> {
				RustApostle apostle = sparring(s, 2.6, BladeBind.Terms.SPAR);
				// fighting as they fight: nothing holds them off choosing
				apostle.rest(0);
				apostle.bind.ready();
				// what else they do meanwhile is not this test's: the hunter only has to be there for it
				player(s).addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 1200, 4));
			});
			boolean tried = false;
			for (int waited = 0; waited < 120 && !tried; waited++) {
				context.waitTicks(5);
				tried = server.computeOnServer(s -> apostle(s).done.contains(ApostleMove.BIND));
			}
			check(tried, "in a fight of their own choosing they try it");
			server.runOnServer(s -> {
				player(s).removeAllEffects();
				for (RustApostle old : s.overworld().getEntitiesOfClass(RustApostle.class, player(s).getBoundingBox().inflate(64.0))) {
					old.discard();
				}
			});
			context.waitTicks(3);
			server.runOnServer(s -> check(!BladeBind.is(player(s)) && player(s).getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.0, "and with them gone nothing is left held"));

			// dying while what a wrong answer earns is played out: the death takes the eye over, and gives the hunter's own back
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				RustApostle apostle = sparring(s, BladeBind.GAP, BladeBind.Terms.SPAR);
				check(BladeBind.engage(player, apostle, BladeBind.Terms.SPAR, BladeBind.PUSH | BladeBind.TURN << 2 | BladeBind.SLIP << 4), "caught, with little left");
				apostle.perform(ApostleMove.BIND_HOLD);
			});
			context.waitTicks(BladeBind.OPEN + 3);
			check(context.computeOnClient(mc -> life.shizune.mistinn.client.path.BindClient.holdsCamera()), "held, the eye is the holding's");
			press(context, BladeBind.SLIP);
			context.waitTicks(3);
			server.runOnServer(s -> {
				check(BladeBind.get(player(s)) != null && BladeBind.get(player(s)).outcome() == BladeBind.CUT, "answered wrongly");
				player(s).kill(s.overworld());
			});
			context.waitTicks(6);
			server.runOnServer(s -> check(!player(s).isAlive() && !BladeBind.is(player(s)), "a dead hunter is held by nothing"));
			check(context.computeOnClient(mc -> !life.shizune.mistinn.client.path.BindClient.holdsCamera()), "the holding has given the eye up");
			context.runOnClient(mc -> mc.player.respawn());
			context.waitTicks(60);
			server.runOnServer(s -> check(player(s).isAlive() && !BladeBind.is(player(s)) && player(s).getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.0, "back on their feet, free"));
			check(context.computeOnClient(mc -> mc.options.getCameraType()) == CameraType.FIRST_PERSON, "and the eye they are given back is their own, not the holding's");
		}
	}

	/** The key that answers this, pressed as a hunter presses it. */
	private static void press(final ClientGameTestContext context, final int key) {
		if (key == BladeBind.PUSH) {
			context.getInput().pressKey(options -> options.keyAttack);
		} else {
			context.getInput().pressKey(options -> java.util.Arrays.stream(options.keyMappings).filter(k -> k.getName().equals(KEYS[key])).findFirst().orElseThrow());
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static RustApostle apostle(final MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(RustApostle.class, player(server).getBoundingBox().inflate(64.0)).getFirst();
	}

	/** One of them on a wide flat floor, {@code off} blocks in front of a hunter with a blade out, in a fight between equals on these terms. */
	private static RustApostle sparring(final MinecraftServer server, final double off, final BladeBind.@org.jspecify.annotations.Nullable Terms terms) {
		ServerLevel level = server.overworld();
		ServerPlayer player = player(server);
		for (RustApostle old : level.getEntitiesOfClass(RustApostle.class, player.getBoundingBox().inflate(64.0))) {
			old.discard();
		}
		BlockPos floor = new BlockPos(player.getBlockX(), 200, player.getBlockZ());
		for (BlockPos stone : BlockPos.betweenClosed(floor.offset(-14, -1, -14), floor.offset(14, -1, 30))) {
			level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
		}
		player.teleportTo(level, floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
		BodyService.restoreAll(player);
		player.setHealth(player.getMaxHealth());
		player.setAttached(MistinnAttachments.STAMINA, StaminaService.max(player));
		player.getInventory().setSelectedSlot(0);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON)));
		RustApostle apostle = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
		check(apostle != null, "one of them can be made");
		apostle.snapTo(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5 + off, 180.0F, 0.0F);
		level.addFreshEntity(apostle);
		if (terms != null) {
			apostle.spar(player, 1.0F, 0.5F, Ferocity.MADE, terms, false);
		} else {
			apostle.hunt(player);
		}
		apostle.rest(2000);
		return apostle;
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
		System.out.println("[mistinn blade bind] ok: " + what.split(":")[0]);
	}

	/** Waits until the server has counted to this tick. */
	private static void until(final ClientGameTestContext context, final TestServerContext server, final int tick) {
		for (int i = 0; i < 2000 && server.computeOnServer(MinecraftServer::getTickCount) < tick; i++) {
			context.waitTick();
		}
	}
}
