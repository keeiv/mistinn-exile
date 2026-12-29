package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import life.shizune.mistinn.client.anim.SwingChain;
import life.shizune.mistinn.client.flow.FlowClient;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.skytow.SilkArts;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.flow.Flow;
import life.shizune.mistinn.weapon.flow.FlowMove;
import life.shizune.mistinn.weapon.flow.FlowService;
import life.shizune.mistinn.weapon.flow.Spirit;
import life.shizune.mistinn.weapon.flow.SpiritService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;
import static life.shizune.mistinn.test.MistinnCombatTest.check;
import static life.shizune.mistinn.test.MistinnCombatTest.husk;
import static life.shizune.mistinn.test.MistinnCombatTest.iron;
import static life.shizune.mistinn.test.MistinnCombatTest.lost;
import static life.shizune.mistinn.test.MistinnCombatTest.mob;
import static life.shizune.mistinn.test.MistinnCombatTest.player;
import static life.shizune.mistinn.test.MistinnCombatTest.stand;

/** The long sword through the hunter's own keys: what follows what, what it costs, and what it gives way to. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnLongswordTest implements FabricClientGameTest {
	private static final int GUARD = InputConstants.KEY_Z;
	private static final int ROLL = InputConstants.KEY_LALT;
	private static final Function<Options, KeyMapping> USE = options -> options.keyUse;
	private static final Function<Options, KeyMapping> SNEAK = options -> options.keyShift;
	private static final Function<Options, KeyMapping> AHEAD = options -> options.keyUp;

	/** One thing to be tried, on its own ground. */
	private interface Part {
		void run(ClientGameTestContext context, TestSingleplayerContext world, BlockPos floor);
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String command : List.of("gamemode survival @a", "difficulty easy", "time set noon", "gamerule advance_time false", "gamerule spawn_mobs false", "weather clear")) {
				world.getServer().runCommand(command);
			}
			context.waitTicks(10);
			BlockPos floor = world.getServer().computeOnServer(MistinnCombatTest::arena);
			List<String> wrong = new ArrayList<>();
			for (Part part : List.<Part>of(
				MistinnLongswordTest::theFourCuts, MistinnLongswordTest::nothingInTheScabbard, MistinnLongswordTest::readAndAnswered,
				MistinnLongswordTest::drawnIntoABlow, MistinnLongswordTest::goingAway, MistinnLongswordTest::upOffTheThrust,
				MistinnLongswordTest::upOnTheSilk, MistinnLongswordTest::whatItHasNot, MistinnLongswordTest::whatEndsIt, MistinnLongswordTest::handsKeptForTheWorld,
				MistinnLongswordTest::aSwingOnTheHeelsOfAMove)) {
				try {
					part.run(context, world, floor);
				} catch (AssertionError e) {
					// every part starts afresh, so one that is wrong hides none of the others
					int line = Arrays.stream(e.getStackTrace()).filter(at -> at.getClassName().endsWith("LongswordTest")).findFirst().map(StackTraceElement::getLineNumber).orElse(0);
					wrong.add(e.getMessage() + " (line " + line + ")");
					for (int key : new int[] {GUARD, ROLL}) {
						context.getInput().releaseKey(key);
					}
					for (Function<Options, KeyMapping> key : List.of(USE, SNEAK, AHEAD)) {
						context.getInput().releaseKey(key);
					}
					context.waitTicks(50);
				}
			}
			check(wrong.isEmpty(), String.join("; ", wrong));
		}
	}

	/** Four presses of the use key after a plain swing: each cut follows the last, and the sweep that lands sharpens the edge. */
	private static void theFourCuts(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		int foe = ready(context, world, floor, new Spirit(100.0F, 0, 0L));
		context.getInput().pressKey(options -> options.keyAttack);
		until(context, world, FlowMove.LIGHT);
		context.waitTicks(4);
		cuts(context, world, FlowMove.SPIRIT_1, FlowMove.SPIRIT_2, FlowMove.SPIRIT_3, FlowMove.WHIRL);
		context.waitTicks(4);
		Spirit after = spirit(world);
		check(after.level() == 1, "a sweep that lands sharpens the edge: " + after);
		check(after.gauge() >= 49.0F && after.gauge() <= 67.0F, "four cuts cost what they say: " + after);
		check(lost(world, foe) > 20.0F, "five blows are felt: " + lost(world, foe));
		context.waitTicks(20);
		check(world.getServer().computeOnServer(server -> FlowService.of(player(server))) == null, "and then it is over");
		// the same sweep at nothing sharpens nothing
		world.getServer().runOnServer(server -> {
			mob(server, foe).discard();
			SpiritService.set(player(server), new Spirit(100.0F, 0, 0L));
		});
		cuts(context, world, FlowMove.SPIRIT_1, FlowMove.SPIRIT_2, FlowMove.SPIRIT_3, FlowMove.WHIRL);
		context.waitTicks(4);
		check(spirit(world).level() == 0, "a sweep at nothing sharpens nothing");
	}

	/** With no spirit the use key still cuts, only weakly, and a key held down is one press. */
	private static void nothingInTheScabbard(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		int foe = ready(context, world, floor, Spirit.NONE);
		context.getInput().holdKey(USE);
		until(context, world, FlowMove.FALTER);
		context.waitTicks(24);
		context.getInput().releaseKey(USE);
		context.waitTicks(2);
		check(world.getServer().computeOnServer(server -> FlowService.of(player(server))) == null, "a key held is one press");
		check(lost(world, foe) > 0.0F && spirit(world).gauge() == 0.0F, "it lands, and gives no spirit");
	}

	/** The guard key among the blows: the blow goes past, and the use key then gives the great sweep. */
	private static void readAndAnswered(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		int foe = ready(context, world, floor, new Spirit(60.0F, 0, 0L));
		context.getInput().pressKey(options -> options.keyAttack);
		until(context, world, FlowMove.LIGHT);
		context.waitTicks(4);
		context.getInput().pressKey(GUARD);
		until(context, world, FlowMove.FORESIGHT);
		check(spirit(world).gauge() == 0.0F, "reading a blow takes all there is");
		context.waitTicks(2);
		check(!struck(world, foe), "the blow goes past");
		context.waitTicks(9);
		check(spirit(world).gauge() >= 40.0F, "and what was given comes back: " + spirit(world));
		context.getInput().pressKey(USE);
		until(context, world, FlowMove.WHIRL);
		context.waitTicks(32);
		// with nothing to read it by it is only a step back, blade home
		context.getInput().pressKey(options -> options.keyAttack);
		until(context, world, FlowMove.LIGHT);
		world.getServer().runOnServer(server -> SpiritService.set(player(server), Spirit.NONE));
		context.waitTicks(4);
		context.getInput().pressKey(GUARD);
		until(context, world, FlowMove.BACKSTEP);
	}

	/** A step back, and the draw into a blow as it comes. */
	private static void drawnIntoABlow(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		int foe = ready(context, world, floor, new Spirit(0.0F, 1, Long.MAX_VALUE));
		context.getInput().pressKey(GUARD);
		until(context, world, FlowMove.BACKSTEP);
		double back = world.getServer().computeOnServer(server -> player(server).getZ());
		context.waitTicks(12);
		double now = world.getServer().computeOnServer(server -> player(server).getZ());
		check(now < back - 0.5, "the step carries the hunter back: " + back + " to " + now);
		check(world.getServer().computeOnServer(server -> FlowService.looms(player(server))) != null, "a wary foe sees them wait");
		context.getInput().pressKey(USE);
		until(context, world, FlowMove.IAI_SPIRIT);
		context.waitTicks(1);
		check(!struck(world, foe), "the draw is out of the blow's way");
		context.waitTicks(10);
		check(spirit(world).level() == 2, "a blow met sharpens the edge: " + spirit(world));
		context.waitTicks(30);
		// and across, with the attack key
		world.getServer().runOnServer(server -> player(server).teleportTo(server.overworld(), floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true));
		context.waitTicks(4);
		float before = lost(world, foe);
		context.getInput().pressKey(options -> options.keyAttack);
		until(context, world, FlowMove.LIGHT);
		context.waitTicks(3);
		context.getInput().holdKey(SNEAK);
		context.waitTicks(1);
		context.getInput().pressKey(USE);
		until(context, world, FlowMove.SHEATHE);
		check(context.computeOnClient(mc -> !mc.player.isCrouching()), "crouch among the blows is the move's, not a crouch");
		context.waitTicks(2);
		context.getInput().releaseKey(SNEAK);
		context.waitTicks(8);
		context.getInput().pressKey(options -> options.keyAttack);
		until(context, world, FlowMove.IAI);
		context.waitTicks(8);
		check(lost(world, foe) > before, "the draw lands");
		float gauge = spirit(world).gauge();
		context.waitTicks(20);
		check(spirit(world).gauge() > gauge, "and spirit goes on gathering");
	}

	/** Crouch and the attack key: a cut struck going away, to the side that is held. */
	private static void goingAway(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		int foe = ready(context, world, floor, Spirit.NONE);
		// crouched since before the blow: only a crouch
		context.getInput().holdKey(SNEAK);
		context.waitTicks(4);
		check(context.computeOnClient(mc -> mc.player.isCrouching()), "the hunter crouches as ever");
		context.getInput().pressKey(options -> options.keyAttack);
		until(context, world, FlowMove.LIGHT);
		check(context.computeOnClient(mc -> mc.player.isCrouching()), "and strikes from it");
		context.getInput().releaseKey(SNEAK);
		context.waitTicks(7);
		context.getInput().holdKey(SNEAK);
		context.waitTicks(1);
		double from = world.getServer().computeOnServer(server -> player(server).getZ());
		context.getInput().pressKey(options -> options.keyAttack);
		until(context, world, FlowMove.FADE);
		context.getInput().releaseKey(SNEAK);
		context.waitTicks(10);
		check(world.getServer().computeOnServer(server -> player(server).getZ()) < from - 0.4, "the cut carries the hunter away");
		check(lost(world, foe) > 0.0F, "and lands");
		context.getInput().pressKey(USE);
		until(context, world, FlowMove.SPIRIT_2);
		context.waitTicks(24);
	}

	/** Forward with it, on a sharpened edge: a thrust, and once it bites the hunter comes down through the foe. */
	private static void upOffTheThrust(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		int foe = ready(context, world, floor, new Spirit(0.0F, 2, Long.MAX_VALUE));
		context.getInput().pressKey(options -> options.keyAttack);
		until(context, world, FlowMove.LIGHT);
		context.waitTicks(4);
		context.getInput().holdKey(AHEAD);
		context.getInput().holdKey(SNEAK);
		context.waitTicks(1);
		context.getInput().pressKey(options -> options.keyAttack);
		until(context, world, FlowMove.THRUST);
		context.getInput().releaseKey(SNEAK);
		context.getInput().releaseKey(AHEAD);
		until(context, world, FlowMove.FALL);
		check(spirit(world).level() == 1, "it spends a step of the edge");
		float before = lost(world, foe);
		context.waitTicks(9);
		check(world.getServer().computeOnServer(server -> player(server).getY()) > floor.getY() + 0.8, "the hunter is up in the air");
		context.waitTicks(13);
		check(lost(world, foe) > before + 8.0F, "and comes down hard: " + (lost(world, foe) - before));
		check(world.getServer().computeOnServer(server -> player(server).getHealth() >= player(server).getMaxHealth()), "unhurt by the fall");
		context.waitTicks(16);
	}

	/** The skytow key over the sheathed blade. */
	private static void upOnTheSilk(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		int foe = ready(context, world, floor, new Spirit(0.0F, 1, Long.MAX_VALUE));
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = player(server);
			hunter.getInventory().setItem(1, new ItemStack(MistinnItems.SKYTOW_CASE));
			hunter.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, List.of(), 0));
		});
		context.waitTicks(6);
		context.getInput().pressKey(GUARD);
		until(context, world, FlowMove.BACKSTEP);
		context.waitTicks(11);
		context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
		until(context, world, FlowMove.SILK_FALL);
		check(world.getServer().computeOnServer(server -> Skytow.of(player(server)).ready()) == SkytowService.BUGS - SilkArts.LIFTS, "two bugs go for it");
		check(spirit(world).level() == 0, "and a step of the edge");
		context.waitTicks(24);
		check(world.getServer().computeOnServer(server -> player(server).onGround()), "the hunter is down again");
		check(lost(world, foe) >= 0.0F, "whoever was under it");
		context.waitTicks(16);
		// a dull edge does not go up, and the bugs stay home
		int bugs = world.getServer().computeOnServer(server -> Skytow.of(player(server)).ready());
		context.getInput().pressKey(GUARD);
		until(context, world, FlowMove.BACKSTEP);
		context.waitTicks(11);
		context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
		context.waitTicks(4);
		check(world.getServer().computeOnServer(server -> Skytow.of(player(server)).ready()) >= bugs, "no bug goes for nothing");
		context.waitTicks(30);
	}

	/** No heavy blow, no guard and no shield. */
	private static void whatItHasNot(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		ready(context, world, floor, Spirit.NONE);
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = player(server);
			hunter.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
			check(!ParryService.raise(hunter), "a long sword does not guard");
		});
		context.waitTicks(2);
		context.getInput().holdKey(USE);
		context.waitTicks(6);
		check(context.computeOnClient(mc -> !mc.player.isUsingItem()), "neither a charge nor the shield comes up");
		context.getInput().releaseKey(USE);
		context.waitTicks(20);
		world.getServer().runOnServer(server -> player(server).setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY));
	}

	/** Another weapon in the hand, a lack of breath, and a hunter in creative. */
	private static void whatEndsIt(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		int foe = ready(context, world, floor, new Spirit(100.0F, 0, 0L));
		world.getServer().runOnServer(server -> player(server).getInventory().setItem(2, new ItemStack(iron(WeaponStyle.CLEAVE))));
		context.waitTicks(2);
		context.getInput().pressKey(USE);
		until(context, world, FlowMove.SPIRIT_1);
		context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(2));
		context.waitTicks(4);
		check(world.getServer().computeOnServer(server -> FlowService.of(player(server))) == null, "another weapon ends the move");
		check(context.computeOnClient(mc -> !FlowClient.moving()), "in the hunter's own eyes too");
		check(lost(world, foe) == 0.0F, "blow and all");
		context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
		context.waitTicks(10);
		world.getServer().runOnServer(server -> StaminaService.spend(player(server), StaminaService.get(player(server)) - 2.0F));
		context.waitTicks(2);
		context.getInput().pressKey(USE);
		context.waitTicks(2);
		check(world.getServer().computeOnServer(server -> FlowService.of(player(server))) == null, "no breath, no cut");
		world.getServer().runCommand("gamemode creative @a");
		context.waitTicks(4);
		context.getInput().pressKey(GUARD);
		until(context, world, FlowMove.BACKSTEP);
		context.waitTicks(46);
		world.getServer().runCommand("gamemode survival @a");
		context.waitTicks(4);
		// a roll out of a cut that is done with, and no cut out of the middle of one
		world.getServer().runOnServer(server -> StaminaService.restore(player(server), 200.0F));
		context.waitTicks(2);
		context.getInput().pressKey(USE);
		until(context, world, FlowMove.SPIRIT_1);
		context.getInput().pressKey(ROLL);
		context.waitTicks(2);
		check(world.getServer().computeOnServer(server -> !RollService.rolling(player(server))), "no roll out of the middle of a cut");
		context.waitTicks(40);
	}

	/** What stands before the hunter still has the use key, and stone is dug and not cut at. */
	private static void handsKeptForTheWorld(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		int foe = ready(context, world, floor, new Spirit(100.0F, 0, 0L));
		world.getServer().runOnServer(server -> {
			mob(server, foe).discard();
			server.overworld().setBlockAndUpdate(floor.offset(0, 1, 2), Blocks.CRAFTING_TABLE.defaultBlockState());
		});
		context.waitTicks(4);
		context.getInput().pressKey(options -> options.keyAttack);
		context.waitTicks(2);
		check(world.getServer().computeOnServer(server -> FlowService.of(player(server))) == null, "a block struck is not a blow");
		context.getInput().pressKey(USE);
		context.waitTicks(4);
		check(context.computeOnClient(mc -> mc.gui.screen() != null), "the table opens");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(4);
		check(context.computeOnClient(mc -> mc.gui.screen() == null), "and closes");
		// a torch in the other hand goes on the ground looked at, and a cut goes out where there is none
		world.getServer().runOnServer(server -> {
			server.overworld().setBlockAndUpdate(floor.offset(0, 1, 2), Blocks.AIR.defaultBlockState());
			player(server).setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TORCH, 4));
		});
		context.runOnClient(mc -> mc.player.setXRot(50.0F));
		context.waitTicks(6);
		context.getInput().pressKey(USE);
		context.waitTicks(4);
		check(world.getServer().computeOnServer(server -> player(server).getOffhandItem().getCount()) == 3, "the torch is put down");
		check(world.getServer().computeOnServer(server -> FlowService.of(player(server))) == null, "and nothing is cut");
		context.runOnClient(mc -> mc.player.setXRot(-20.0F));
		context.waitTicks(6);
		context.getInput().pressKey(USE);
		until(context, world, FlowMove.SPIRIT_1);
		context.waitTicks(30);
		// what does nothing to a block does not keep the cut from going out at one
		world.getServer().runOnServer(server -> player(server).setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING)));
		context.runOnClient(mc -> mc.player.setXRot(65.0F));
		context.waitTicks(6);
		context.getInput().pressKey(USE);
		until(context, world, FlowMove.SPIRIT_1);
		context.waitTicks(30);
		world.getServer().runOnServer(server -> player(server).setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TORCH, 3)));
		context.waitTicks(4);
		check(world.getServer().computeOnServer(server -> player(server).getOffhandItem().getCount()) == 3, "the torches stay in hand");
		context.waitTicks(20);
		world.getServer().runOnServer(server -> player(server).setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY));
	}

	/** A move that has run out but is not put away yet, and just then the arm swings for something else. */
	private static void aSwingOnTheHeelsOfAMove(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		for (int late : new int[] {0, 3, 6}) {
			ready(context, world, floor, new Spirit(100.0F, 0, 0L));
			context.getInput().pressKey(USE);
			until(context, world, FlowMove.SPIRIT_1);
			for (int i = 0; i < 80 && context.computeOnClient(mc -> FlowClient.own() != null); i++) {
				context.waitTicks(1);
			}
			context.waitTicks(late);
			boolean seen = context.computeOnClient(mc -> {
				mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
				return SwingChain.sample(mc.player, 0.0F) != null;
			});
			check(seen, "the arm is seen to swing " + late + " ticks after a cut has run out");
			context.waitTicks(20);
		}
	}

	/** Presses the use key for each of these in turn, as the one before it lands: early, and kept until it may follow. */
	private static void cuts(final ClientGameTestContext context, final TestSingleplayerContext world, final FlowMove... moves) {
		for (FlowMove move : moves) {
			context.getInput().pressKey(USE);
			until(context, world, move);
			context.waitTicks(move.beat.land() + 2);
		}
	}

	// ── The ground and the foe ────────────────────────────────────

	/** A hunter fresh on the ground with an iron long sword, this much spirit and a husk two blocks before them. */
	private static int ready(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor, final Spirit spirit) {
		for (int i = 0; i < 60 && context.computeOnClient(mc -> FlowClient.own() != null); i++) {
			context.waitTicks(1);
		}
		stand(context, world, floor, iron(WeaponStyle.DRAW), Skills.EMPTY);
		int foe = husk(world, floor, 0.0, 2.0);
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = player(server);
			hunter.setHealth(hunter.getMaxHealth());
			hunter.setInvulnerableTime(0);
			SpiritService.gain(hunter, 1.0F);
			SpiritService.set(hunter, spirit);
		});
		context.waitTicks(16);
		context.runOnClient(mc -> {
			mc.player.setYRot(0.0F);
			mc.player.setXRot(0.0F);
		});
		return foe;
	}

	private static Spirit spirit(final TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> Spirit.of(player(server)));
	}

	/** Has the husk strike the hunter; whether it hurt them. */
	private static boolean struck(final TestSingleplayerContext world, final int foe) {
		return world.getServer().computeOnServer(server -> {
			ServerPlayer hunter = player(server);
			hunter.setInvulnerableTime(0);
			float health = hunter.getHealth();
			hunter.hurtServer(server.overworld(), server.overworld().damageSources().mobAttack(mob(server, foe)), 4.0F);
			return hunter.getHealth() < health;
		});
	}

	/** Waits for the server to have the hunter in this move, a press kept for it included. */
	private static void until(final ClientGameTestContext context, final TestSingleplayerContext world, final FlowMove move) {
		Flow flow = null;
		for (int i = 0; i < 20; i++) {
			flow = world.getServer().computeOnServer(server -> FlowService.of(player(server)));
			if (flow != null && flow.move == move) {
				return;
			}
			context.waitTicks(1);
		}
		check(false, "in " + move + " but in " + (flow == null ? "nothing" : flow.move) + ", shown " + context.computeOnClient(mc -> FlowClient.own() == null ? "nothing" : FlowClient.own().move)
			+ " with " + spirit(world));
	}
}
