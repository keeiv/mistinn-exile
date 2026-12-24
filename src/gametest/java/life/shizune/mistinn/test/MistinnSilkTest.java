package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.List;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.skytow.SilkArt;
import life.shizune.mistinn.skytow.SilkArts;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.HeavyNumbers;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import static life.shizune.mistinn.test.MistinnCombatTest.check;
import static life.shizune.mistinn.test.MistinnCombatTest.husk;
import static life.shizune.mistinn.test.MistinnCombatTest.iron;
import static life.shizune.mistinn.test.MistinnCombatTest.lost;
import static life.shizune.mistinn.test.MistinnCombatTest.mob;
import static life.shizune.mistinn.test.MistinnCombatTest.player;
import static life.shizune.mistinn.test.MistinnCombatTest.stand;

/** Silk arts on the practice ground, through the hunter's own keys. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnSilkTest implements FabricClientGameTest {
	private static final Path OUT = Path.of("silk");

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
			refusals(context, world, floor);
			for (WeaponStyle style : WeaponStyle.values()) {
				// a long sword has no charge for an art to go with
				if (style != WeaponStyle.DRAW) {
					exercise(context, world, floor, style);
				}
			}
			tooFew(context, world, floor);
			stoppedByStone(context, world, floor);
		}
	}

	/** The server decides from the hunter's state at the press, even between two counts of the case. */
	private static void refusals(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		setUp(context, world, floor, WeaponStyle.CLEAVE);
		int anchor = SilkArt.ANCHOR.ordinal();
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = player(server);
			check(!SilkArts.cast(hunter, anchor), "no art without a charge");
			hunter.startUsingItem(InteractionHand.MAIN_HAND);
			check(!SilkArts.cast(hunter, anchor), "a partial charge is not enough");
			hunter.stopUsingItem();
			check(SilkArt.of(new ItemStack(MistinnItems.LANTERN_STAFF)) == null, "a relic keeps its own art");
			check(SilkArt.of(new ItemStack(MistinnItems.ANCHOR_BLADE)) == SilkArt.SHEAR, "a named blade still cuts arrows");
		});
		charge(context, world, WeaponStyle.CLEAVE);
		try {
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = player(server);
				check(!SilkArts.cast(hunter, -1) && !SilkArts.cast(hunter, SilkArt.GATHER.ordinal()), "only the art of the weapon in hand");
				Skytow bugs = Skytow.of(hunter);
				hunter.setAttached(Skytow.BUGS, bugs.spend(100));
				check(!SilkArts.cast(hunter, anchor), "a single bug cannot guide the greatsword");
				hunter.setAttached(Skytow.BUGS, bugs);
				ItemStack box = hunter.getInventory().getItem(1);
				hunter.getInventory().setItem(1, ItemStack.EMPTY);
				check(!SilkArts.cast(hunter, anchor), "no case since the last count");
				hunter.getInventory().setItem(1, box);
				StaminaService.spend(hunter, 1000.0F);
				StaminaService.restore(hunter, 1.0F);
				check(!SilkArts.cast(hunter, anchor), "a breath is not a full heavy blow");
				StaminaService.restore(hunter, 100.0F);
				check(hunter.isUsingItem() && Skytow.of(hunter).equals(bugs) && hunter.getMainHandItem().getDamageValue() == 0, "refusals take nothing");
				check(SilkArts.cast(hunter, anchor) && !SilkArts.cast(hunter, anchor), "one charge gives only one strike");
			});
		} finally {
			context.getInput().releaseKey(options -> options.keyUse);
		}
		context.waitTicks(22);
	}

	/** Both hands and a case, facing south with a fresh weapon. */
	private static void setUp(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor, final WeaponStyle style) {
		stand(context, world, floor, iron(style), Skills.EMPTY);
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = player(server);
			hunter.getInventory().setItem(1, new ItemStack(MistinnItems.SKYTOW_CASE));
			hunter.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, List.of(), 0));
		});
		context.waitTicks(6);
		context.runOnClient(mc -> {
			mc.player.setYRot(0.0F);
			mc.player.setXRot(0.0F);
		});
	}

	private static void charge(final ClientGameTestContext context, final TestSingleplayerContext world, final WeaponStyle style) {
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(style.chargeTicks + 5);
		check(world.getServer().computeOnServer(server -> player(server).getTicksUsingItem() >= HeavyNumbers.chargeTicks(player(server), style)),
			"holding the use key charges the " + style);
	}

	private static void cast(final ClientGameTestContext context, final WeaponStyle style) {
		try {
			context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
			context.waitTicks(3);
			shot(context, style.id + "-cast");
		} finally {
			context.getInput().releaseKey(options -> options.keyUse);
		}
		context.waitTicks(3);
		shot(context, style.id + "-hit");
	}

	private static void exercise(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor, final WeaponStyle style) {
		setUp(context, world, floor, style);
		double x = switch (style) {
			case SLASH -> 3.0;
			case CLEAVE -> 1.8;
			case THRUST, FLURRY, SMASH -> 0.0;
			case REAP, DRAW -> 2.4;
		};
		double z = switch (style) {
			case SLASH -> 0.5;
			case CLEAVE -> 5.5;
			case THRUST -> 7.5;
			case FLURRY -> 2.2;
			case SMASH -> -3.0;
			case REAP, DRAW -> 5.0;
		};
		int cost = switch (style) {
			case SLASH, THRUST, FLURRY -> 1;
			case CLEAVE, SMASH, REAP, DRAW -> 2;
		};
		int home = switch (style) {
			case SLASH -> 140;
			case CLEAVE -> 240;
			case THRUST -> 180;
			case FLURRY -> 120;
			case SMASH -> 220;
			case REAP, DRAW -> 200;
		};
		int target = husk(world, floor, x, z);
		if (style == WeaponStyle.SMASH || style == WeaponStyle.REAP) {
			// no AI freezes travel too: leave the legs free to be pushed, but give the husk no walking speed
			world.getServer().runOnServer(server -> {
				Mob mark = (Mob) mob(server, target);
				mark.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
				mark.setNoAi(false);
			});
		}
		int far = husk(world, floor, 0.0, 12.0);
		int beside = style == WeaponStyle.THRUST ? husk(world, floor, 2.0, 6.5) : -1;
		charge(context, world, style);
		shot(context, style.id + "-ready");
		// a shaft coming in, one flying away and one of the hunter's own
		int[] arrows = new int[3];
		if (style == WeaponStyle.SLASH) {
			world.getServer().runOnServer(server -> {
				for (int i = 0; i < arrows.length; i++) {
					LivingEntity owner = i == 2 ? player(server) : mob(server, target);
					Arrow arrow = new Arrow(server.overworld(), owner, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
					arrow.setPos(floor.getX() + 0.5 + (i - 1) * 1.1, floor.getY() + 1.3, floor.getZ() + 3.8);
					arrow.setNoGravity(true);
					arrow.setDeltaMovement(0.0, 0.0, i == 1 ? 0.12 : -0.12);
					server.overworld().addFreshEntity(arrow);
					arrows[i] = arrow.getId();
				}
			});
		}
		double before = world.getServer().computeOnServer(server -> player(server).getZ());
		float rested = world.getServer().computeOnServer(server -> StaminaService.get(player(server)));
		cast(context, style);
		if (style == WeaponStyle.SLASH) {
			world.getServer().runOnServer(server -> {
				check(server.overworld().getEntity(arrows[0]) == null, "the sweep cuts an incoming arrow");
				check(server.overworld().getEntity(arrows[1]) != null && server.overworld().getEntity(arrows[2]) != null, "the hunter's own arrow and a departing shaft fly on");
			});
		}
		Skytow bugs = world.getServer().computeOnServer(server -> Skytow.of(player(server)));
		check(bugs.ready() == 2 - cost && bugs.away().size() == cost && bugs.away().stream().allMatch(t -> t <= home && t >= home - 16),
			style + " takes " + cost + " for " + home + " ticks, got " + bugs);
		check(context.computeOnClient(mc -> Skytow.of(mc.player).ready()) == 2 - cost, "the case agrees on both sides");
		check(world.getServer().computeOnServer(server -> StaminaService.get(player(server))) < rested - SkytowService.COST, "the heavy blow costs stamina");
		check(world.getServer().computeOnServer(server -> player(server).getMainHandItem().getDamageValue()) == HeavyService.DURABILITY,
			"letting go after an art does not strike twice");
		context.waitTicks(9);
		check(lost(world, target) > 0.0F, "the " + style + " reaches its own ground");
		check(lost(world, far) == 0.0F && (beside < 0 || lost(world, beside) == 0.0F), "only on the silk's path");
		double after = world.getServer().computeOnServer(server -> player(server).getZ());
		check(style == WeaponStyle.FLURRY ? after < before - 0.35 : Math.abs(after - before) < 0.15, "only the paired cuts carry the hunter back: " + style + " " + (after - before));
		if (style == WeaponStyle.REAP) {
			double distance = world.getServer().computeOnServer(server -> mob(server, target).distanceTo(player(server))).doubleValue();
			check(distance < 4.25, "the hook gathers a distant mark: " + distance);
		} else if (style == WeaponStyle.SMASH) {
			double behind = world.getServer().computeOnServer(server -> mob(server, target).getZ()) - before;
			check(behind < -3.4, "the hammer opens space behind the hunter: " + behind);
		}
		context.waitTicks(6);
	}

	/** The last bug stays put when a pair is needed. The hunter can still let go normally. */
	private static void tooFew(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		setUp(context, world, floor, WeaponStyle.CLEAVE);
		world.getServer().runOnServer(server -> player(server).setAttached(Skytow.BUGS, new Skytow(2, List.of(150), 0)));
		int target = husk(world, floor, 0.0, 2.5);
		charge(context, world, WeaponStyle.CLEAVE);
		try {
			context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
			context.waitTicks(5);
			shot(context, "one-left");
			check(world.getServer().computeOnServer(server -> Skytow.of(player(server)).ready() == 1 && player(server).isUsingItem()), "one left: the charge and bug are kept");
		} finally {
			context.getInput().releaseKey(options -> options.keyUse);
		}
		context.waitTicks(12);
		check(lost(world, target) > 0.0F && world.getServer().computeOnServer(server -> Skytow.of(player(server)).ready()) == 1, "a plain heavy blow still lands");
	}

	private static void stoppedByStone(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		setUp(context, world, floor, WeaponStyle.THRUST);
		int target = husk(world, floor, 0.0, 6.0);
		world.getServer().runOnServer(server -> {
			for (int dy = 0; dy < 3; dy++) {
				server.overworld().setBlockAndUpdate(floor.offset(0, dy, 3), Blocks.STONE.defaultBlockState());
			}
		});
		charge(context, world, WeaponStyle.THRUST);
		cast(context, WeaponStyle.THRUST);
		context.waitTicks(10);
		check(lost(world, target) == 0.0F, "even the long stitch is stopped by a wall");
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).withDestinationDir(OUT));
	}
}
