package life.shizune.mistinn.test;

import static life.shizune.mistinn.registry.MistinnItems.WEAPONS;

import java.util.List;
import java.util.function.Predicate;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.client.anim.InHand;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** A weapon can be used once it is out and held true, another slot is reached once it hangs again, a broken arm is slow at both, and nothing keeps the hands for good. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnDrawPlayTest implements FabricClientGameTest {
	private static final int HEAVY = 0;
	private static final int LIGHT = 1;
	private static final int BREAD = 2;
	private static final int AXE = 3;
	private static final int BOW = 4;
	private static final int SNOW = 5;
	/** No draw or hanging up may last longer than this, in ticks, whatever happens. */
	private static final int LONGEST = 60;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String command : List.of("gamerule spawn_mobs false", "difficulty peaceful")) {
				world.getServer().runCommand(command);
			}
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = MistinnCombatTest.player(server);
				hunter.setGameMode(GameType.SURVIVAL);
				hunter.setXRot(-60.0F);
				hunter.connection.teleport(hunter.getX(), hunter.getY(), hunter.getZ(), 0.0F, -60.0F);
				fill(hunter);
			});
			context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(BREAD));
			context.waitTicks(10);
			drawn(context);
			hungUp(context, world);
			slowWhenHurt(context, world);
			interrupted(context, world);
		}
	}

	private static void fill(final ServerPlayer hunter) {
		int slot = 0;
		for (Item item : List.of(WEAPONS.get(WeaponStyle.CLEAVE).get(WeaponMaterial.IRON), WEAPONS.get(WeaponStyle.FLURRY).get(WeaponMaterial.IRON),
				Items.BREAD, Items.IRON_AXE, Items.BOW, Items.SNOWBALL)) {
			hunter.getInventory().setItem(slot++, new ItemStack(item));
		}
		hunter.getInventory().setItem(20, new ItemStack(Items.ARROW, 16));
	}

	/** From bread to a greatsword: it is in the hand at once, and strikes only when it is true. */
	private static void drawn(final ClientGameTestContext context) {
		press(context, HEAVY);
		check(slot(context) == HEAVY && busy(context), "a weapon chosen from bread is on its way out at once");
		context.getInput().pressKey(options -> options.keyAttack);
		context.waitTicks(3);
		check(busy(context) && !is(context, mc -> mc.player.isSwinging()), "nothing is swung before it is held true");
		int ticks = 0;
		while (!is(context, mc -> mc.player.isSwinging()) && ticks++ < LONGEST) {
			context.waitTick();
		}
		check(ticks < 20 && !busy(context), "the blow pressed meanwhile is struck as soon as it is: " + ticks);
		context.waitTicks(25);
	}

	/** And back to bread: the slot is asked for, and had once the weapon hangs. */
	private static void hungUp(final ClientGameTestContext context, final TestSingleplayerContext world) {
		press(context, BREAD);
		check(slot(context) == HEAVY && chosen(context) == BREAD, "the weapon is still in the hand, and the hotbar shows what was asked for");
		context.waitTicks(2);
		check(world.getServer().computeOnServer(server -> MistinnCombatTest.player(server).getAttachedOrElse(MistinnAttachments.STOWING, false)), "others see it being hung up");
		int ticks = settle(context, BREAD);
		check(ticks >= 2 && ticks < 12, "it takes its time to hang, and no longer: " + ticks);
		context.waitTicks(3);
		check(!world.getServer().computeOnServer(server -> MistinnCombatTest.player(server).getAttachedOrElse(MistinnAttachments.STOWING, false)), "and others know that it hangs");
		press(context, HEAVY);
		settle(context, HEAVY);
		press(context, BREAD);
		context.waitTicks(2);
		press(context, HEAVY);
		check(slot(context) == HEAVY && chosen(context) == HEAVY, "thought better of, it stays in the hand");
		check(settle(context, HEAVY) < 10, "and is true again soon");
		// the wheel goes on from what was asked for, not from what is still in the hand
		context.getInput().scroll(-1.0);
		context.waitTick();
		context.getInput().scroll(-1.0);
		context.waitTick();
		check(chosen(context) == BREAD, "two steps of the wheel are two slots: " + chosen(context));
		settle(context, BREAD);
		// a use tapped while the weapon is still being hung up is for what comes next
		press(context, HEAVY);
		settle(context, HEAVY);
		press(context, SNOW);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTick();
		check(slot(context) == HEAVY && !is(context, mc -> mc.player.getInventory().getItem(SNOW).isEmpty()), "a snowball not yet in the hand is not thrown");
		settle(context, SNOW);
		context.waitTicks(4);
		check(is(context, mc -> mc.player.getInventory().getItem(SNOW).isEmpty()), "and is as soon as it is there");
		press(context, BREAD);
		settle(context, BREAD);
		// a bow's string waits for the bow, with the key held from before
		press(context, BOW);
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(2);
		check(!is(context, mc -> mc.player.isUsingItem()), "a bow not yet held is not drawn");
		context.waitTicks(16);
		check(is(context, mc -> mc.player.isUsingItem()), "and is once it is, the key still down");
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(3);
		press(context, BREAD);
		settle(context, BREAD);
	}

	private static void slowWhenHurt(final ClientGameTestContext context, final TestSingleplayerContext world) {
		press(context, LIGHT);
		int light = settle(context, LIGHT);
		press(context, BREAD);
		settle(context, BREAD);
		press(context, HEAVY);
		int sound = settle(context, HEAVY);
		check(light < sound, "a dagger is out sooner than a greatsword: " + light + " " + sound);
		press(context, BREAD);
		settle(context, BREAD);
		world.getServer().runOnServer(server -> BodyService.set(MistinnCombatTest.player(server), Body.FULL.with(BodyPart.RIGHT_ARM, 0.0F)));
		context.waitTicks(10);
		press(context, HEAVY);
		int broken = settle(context, HEAVY);
		check(broken > sound * 1.4F && broken < LONGEST, "a broken arm takes much longer over it: " + sound + " " + broken);
		press(context, BREAD);
		settle(context, BREAD);
		world.getServer().runOnServer(server -> BodyService.set(MistinnCombatTest.player(server), Body.FULL));
		context.waitTicks(10);
	}

	/** Whatever comes between, the hands are free again by themselves. */
	private static void interrupted(final ClientGameTestContext context, final TestSingleplayerContext world) {
		for (String what : List.of("dropped", "taken away", "swapped", "rolled", "screen", "spectator", "dead")) {
			world.getServer().runOnServer(server -> fill(MistinnCombatTest.player(server)));
			context.waitTicks(4);
			press(context, HEAVY);
			settle(context, HEAVY);
			press(context, AXE);
			context.waitTick();
			switch (what) {
				case "dropped" -> context.getInput().pressKey(options -> options.keyDrop);
				case "taken away" -> world.getServer().runOnServer(server -> MistinnCombatTest.player(server).getInventory().setItem(HEAVY, ItemStack.EMPTY));
				case "swapped" -> context.getInput().pressKey(options -> options.keySwapOffhand);
				case "rolled" -> context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_LALT);
				case "screen" -> context.getInput().pressKey(options -> options.keyInventory);
				case "spectator" -> world.getServer().runOnServer(server -> MistinnCombatTest.player(server).setGameMode(GameType.SPECTATOR));
				default -> world.getServer().runOnServer(server -> MistinnCombatTest.player(server).kill(server.overworld()));
			}
			context.waitTicks(LONGEST);
			check(!busy(context) && !world.getServer().computeOnServer(server -> MistinnCombatTest.player(server).getAttachedOrElse(MistinnAttachments.STOWING, false)),
				"the hands are free again after being " + what);
			check(what.equals("dead") || slot(context) == AXE, "and have what was asked for after being " + what + ": " + slot(context));
			context.runOnClient(mc -> {
				if (!mc.player.isAlive()) {
					mc.player.respawn();
				}
				mc.gui.setScreen(null);
			});
			world.getServer().runOnServer(server -> MistinnCombatTest.player(server).setGameMode(GameType.SURVIVAL));
			context.waitTicks(10);
			press(context, BREAD);
			settle(context, BREAD);
		}
	}

	private static void press(final ClientGameTestContext context, final int slot) {
		context.getInput().pressKey(options -> options.keyHotbarSlots[slot]);
		context.waitTick();
	}

	/** Waits until that slot is in the hand and ready, and tells how many ticks it took. */
	private static int settle(final ClientGameTestContext context, final int slot) {
		int ticks = 0;
		while (slot(context) != slot || busy(context)) {
			check(ticks++ < LONGEST, "slot " + slot + " comes to the hand, which has " + slot(context));
			context.waitTick();
		}
		return ticks;
	}

	private static int slot(final ClientGameTestContext context) {
		return context.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot());
	}

	private static int chosen(final ClientGameTestContext context) {
		return context.computeOnClient(mc -> InHand.chosen(mc.player.getInventory().getSelectedSlot()));
	}

	private static boolean busy(final ClientGameTestContext context) {
		return is(context, mc -> InHand.busy());
	}

	private static boolean is(final ClientGameTestContext context, final Predicate<Minecraft> what) {
		return context.computeOnClient(what::test);
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
	}
}
