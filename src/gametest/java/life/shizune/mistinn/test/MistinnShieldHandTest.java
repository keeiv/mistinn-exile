package life.shizune.mistinn.test;

import java.util.function.BooleanSupplier;
import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponItem;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A shield beside one of the mod's weapons: the use key raises the shield, the attack key pressed behind it puts it down
 * for a heavy blow, and the hunter's own game and the server never disagree on which of the two is in use. Anything else in
 * the off hand has the use key when it is only tapped.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnShieldHandTest implements FabricClientGameTest {
	/** Ticks the shield is given to come up, the game's own delay and the way to the server and back. */
	private static final int RAISING = 12;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set 6000");
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			// out on the grass: a door in front would have the use key first
			world.getServer().runCommand("execute as @a at @s run tp @s ~40 ~ ~40 0 0");
			world.getConnection().waitForChunksRender();
			hands(world, new ItemStack(Items.SHIELD));
			int foe = world.getServer().computeOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				ServerLevel level = hunter.level();
				Mob husk = EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
				husk.snapTo(hunter.getX(), hunter.getY(), hunter.getZ() + 2.0, 180.0F, 0.0F);
				husk.setNoAi(true);
				level.addFreshEntity(husk);
				return husk.getId();
			});
			context.waitTicks(20);

			use(context, true);
			context.waitTicks(RAISING);
			picture(context, "raised");
			inHand(context, world, true, "the use key raises the shield");
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				float before = hunter.getHealth();
				hunter.hurtServer(hunter.level(), hunter.damageSources().mobAttack((LivingEntity) hunter.level().getEntity(foe)), 6.0F);
				check(hunter.isBlocking() && hunter.getHealth() == before, "and it stops a blow from in front");
			});

			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(3);
			inHand(context, world, false, "the attack key puts it down for a heavy blow");
			context.waitTicks(40);
			picture(context, "drawn");
			float before = health(world, foe);
			use(context, false);
			context.waitTicks(2);
			check(context.computeOnClient(mc -> HeavyClient.sample(mc.player, 0.0F) instanceof HeavyClient.Pose pose && pose.phase() == HeavyClient.Phase.STRIKE && pose.charge() >= 1.0F),
				"the use key let go, the full blow is struck");
			context.waitTicks(20);
			check(health(world, foe) < before, "and lands");

			use(context, true);
			context.waitTicks(RAISING);
			inHand(context, world, true, "the next press raises the shield again");
			use(context, false);
			context.waitTicks(5);

			// the guard wants both hands, and the shield is back as soon as it comes down
			use(context, true);
			context.waitTicks(RAISING);
			context.runOnClient(mc -> net.minecraft.client.KeyMapping.click(net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(
				java.util.Arrays.stream(mc.options.keyMappings).filter(key -> key.getName().equals("key.mistinn.parry")).findFirst().orElseThrow())));
			context.waitTicks(4);
			picture(context, "guard");
			check(world.getServer().computeOnServer(server -> life.shizune.mistinn.weapon.ParryService.guarding(server.getPlayerList().getPlayers().getFirst())), "the guard is up");
			check(context.computeOnClient(mc -> !mc.player.isUsingItem()) && world.getServer().computeOnServer(server -> !server.getPlayerList().getPlayers().getFirst().isUsingItem()),
				"with the shield down on both sides");
			context.waitTicks(RAISING + 20);
			inHand(context, world, true, "then the shield comes up again by itself");
			use(context, false);
			context.waitTicks(5);

			// out of breath: no heavy blow, but the shield stays where it is
			world.getServer().runOnServer(server -> StaminaService.spend(server.getPlayerList().getPlayers().getFirst(), 1000.0F));
			context.waitTicks(3);
			use(context, true);
			context.waitTicks(RAISING);
			world.getServer().runOnServer(server -> StaminaService.spend(server.getPlayerList().getPlayers().getFirst(), 1000.0F));
			context.waitTicks(3);
			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(3);
			inHand(context, world, true, "out of breath the shield is raised and stays up");
			use(context, false);
			world.getServer().runOnServer(server -> StaminaService.restore(server.getPlayerList().getPlayers().getFirst(), 1000.0F));
			context.waitTicks(5);

			// the hunter's own game still takes them for rolling when the server no longer does
			BooleanSupplier busy = HeavyService.clientBusy;
			context.runOnClient(mc -> HeavyService.clientBusy = () -> true);
			use(context, true);
			context.waitTicks(RAISING);
			inHand(context, world, true, "at the end of a roll both sides have the shield up");
			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(3);
			inHand(context, world, true, "and neither puts it down alone");
			use(context, false);
			context.runOnClient(mc -> HeavyService.clientBusy = busy);
			context.waitTicks(5);

			hands(world, ItemStack.EMPTY);
			context.waitTicks(5);
			use(context, true);
			context.waitTicks(RAISING);
			inHand(context, world, false, "with no shield the use key charges as ever");
			use(context, false);
			context.waitTicks(10);

			tapped(context, world);
			watched(context, world);
		}
	}

	/** A tap of the use key is for the other hand; held, it is the weapon's, whatever the other hand has. */
	private static void tapped(final ClientGameTestContext context, final TestSingleplayerContext world) {
		hands(world, new ItemStack(Items.TORCH, 8));
		world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 180 60");
		context.waitTicks(10);
		use(context, true);
		context.waitTicks(25);
		inHand(context, world, false, "with a torch in the other hand a held key charges");
		check(torches(world) == 8, "and sets no torch");
		use(context, false);
		context.waitTicks(25);
		check(torches(world) == 8, "nor does the blow let go");
		use(context, true);
		context.waitTicks(3);
		use(context, false);
		context.waitTicks(8);
		check(torches(world) == 7 && context.computeOnClient(mc -> mc.player.getOffhandItem().getCount()) == 7, "a tap sets one, on both sides");
		picture(context, "torch");
		check(context.computeOnClient(mc -> HeavyClient.sample(mc.player, 0.0F)) == null, "and strikes no blow");

		// the working arm gone, with something still in its place on the hotbar: the hand that is left sets its torch all the same
		lose(world, true);
		world.getServer().runCommand("execute as @a at @s run tp @s ~3 ~ ~ 180 60");
		context.waitTicks(10);
		use(context, true);
		context.waitTicks(3);
		use(context, false);
		context.waitTicks(8);
		check(torches(world) == 6 && context.computeOnClient(mc -> mc.player.getOffhandItem().getCount()) == 6, "the hand that is left sets one, on both sides");
		lose(world, false);

		hands(world, new ItemStack(Items.SNOWBALL, 8));
		world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 180 -30");
		context.waitTicks(10);
		use(context, true);
		context.waitTicks(3);
		use(context, false);
		context.waitTicks(5);
		check(torches(world) == 7, "a tap at the sky throws what can be thrown");
		hands(world, ItemStack.EMPTY);
		context.waitTicks(5);
	}

	private static void lose(final TestSingleplayerContext world, final boolean lost) {
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
			hunter.setAttached(LostLimbs.LOST, lost ? 1 << LostLimbs.arm(hunter.getMainArm()).ordinal() : 0);
			hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		});
	}

	private static int torches(final TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getOffhandItem().getCount());
	}

	/** What those looking on see when another hunter goes from shield to charge within one tick. */
	private static void watched(final ClientGameTestContext context, final TestSingleplayerContext world) {
		int other = world.getServer().computeOnServer(server -> {
			ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
			Mannequin stand = EntityTypes.MANNEQUIN.create(hunter.level(), EntitySpawnReason.COMMAND);
			stand.snapTo(hunter.getX() + 2.0, hunter.getY(), hunter.getZ() + 2.0, 180.0F, 0.0F);
			stand.setItemInHand(InteractionHand.MAIN_HAND, weapon());
			stand.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
			hunter.level().addFreshEntity(stand);
			return stand.getId();
		});
		context.waitTicks(5);
		world.getServer().runOnServer(server -> ((LivingEntity) server.overworld().getEntity(other)).startUsingItem(InteractionHand.OFF_HAND));
		context.waitTicks(30);
		world.getServer().runOnServer(server -> {
			LivingEntity stand = (LivingEntity) server.overworld().getEntity(other);
			stand.stopUsingItem();
			stand.startUsingItem(InteractionHand.MAIN_HAND);
		});
		context.waitTicks(4);
		check(context.computeOnClient(mc -> HeavyClient.sample(mc.level.getEntity(other), 0.0F) instanceof HeavyClient.Pose pose && pose.phase() == HeavyClient.Phase.CHARGE && pose.charge() < 0.6F),
			"those looking on see the charge begin, not the shield still up");
	}

	private static ItemStack weapon() {
		return new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON));
	}

	private static void hands(final TestSingleplayerContext world, final ItemStack off) {
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
			hunter.setItemInHand(InteractionHand.MAIN_HAND, weapon());
			hunter.setItemInHand(InteractionHand.OFF_HAND, off);
		});
	}

	private static void use(final ClientGameTestContext context, final boolean down) {
		if (down) {
			context.getInput().holdKey(options -> options.keyUse);
		} else {
			context.getInput().releaseKey(options -> options.keyUse);
		}
	}

	private static float health(final TestSingleplayerContext world, final int entity) {
		return world.getServer().computeOnServer(server -> server.overworld().getEntity(entity) instanceof LivingEntity living ? living.getHealth() : 0.0F);
	}

	/** Both sides have the same thing in use: the shield, or the weapon being drawn back. */
	private static void inHand(final ClientGameTestContext context, final TestSingleplayerContext world, final boolean shield, final String what) {
		String own = context.computeOnClient(mc -> using(mc.player));
		String theirs = world.getServer().computeOnServer(server -> using(server.getPlayerList().getPlayers().getFirst()));
		String wanted = shield ? "shield" : "weapon";
		check(own.equals(wanted) && theirs.equals(wanted), what + " (own game: " + own + ", server: " + theirs + ")");
	}

	private static String using(final Player hunter) {
		return !hunter.isUsingItem() ? "nothing" : hunter.getUseItem().is(Items.SHIELD) ? "shield" : hunter.getUseItem().getItem() instanceof WeaponItem ? "weapon" : "other";
	}

	private static void picture(final ClientGameTestContext context, final String what) {
		context.takeScreenshot(TestScreenshotOptions.of("shield-" + what).disableCounterPrefix());
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn shield] ok: " + what);
	}
}
