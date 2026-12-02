package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.client.gear.DetectorClient;
import life.shizune.mistinn.client.gear.NightVisionClient;
import life.shizune.mistinn.gear.NightVision;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.supply.SupplyService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import life.shizune.mistinn.grid.GridWear;

/**
 * The night-vision goggles held into the stalking mode: it costs them wear, the hunter moves quicker, whatever was after
 * them loses them and a creature close by takes no notice; a creature they strike takes it twice as hard and turns on
 * them, and its blows land twice as hard; the tube must cool after; when it ends all is as it was. Flames show white
 * through the goggles. And the station sells the goggles.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnNightVisionStalkTest implements FabricClientGameTest {
	private static final int Y = 200;
	private static final Path DIR = Path.of("night_vision");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			// an item is made only once a world has bound its components, so this waits for one
			check(SupplyService.offer("night_vision") != null && SupplyService.offer("night_vision").stack().is(MistinnItems.NIGHT_VISION),
				"the station sells the goggles");
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty easy");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 18000");
			context.waitTicks(20);
			BlockPos[] at = new BlockPos[1];
			Zombie[] zombies = new Zombie[3];
			float[] baseline = new float[2];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y);
				BlockPos p = at[0];
				for (int x = -10; x <= 10; x++) {
					for (int z = -10; z <= 12; z++) {
						level.setBlock(p.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
						for (int y = 0; y <= 4; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				// flames ahead: torches, a lantern, a campfire
				level.setBlock(p.offset(-2, 0, 6), Blocks.TORCH.defaultBlockState(), 2);
				level.setBlock(p.offset(2, 0, 6), Blocks.TORCH.defaultBlockState(), 2);
				level.setBlock(p.offset(0, 0, 8), Blocks.LANTERN.defaultBlockState(), 2);
				level.setBlock(p.offset(-4, 0, 9), Blocks.CAMPFIRE.defaultBlockState(), 2);
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
					player.setItemSlot(slot, ItemStack.EMPTY);
				}
				player.containerMenu.setCarried(new ItemStack(MistinnItems.NIGHT_VISION));
				GridWear.maskSlot(player);
				// zombies: one already after the hunter, one to strike, one standing close by
				for (int i = 0; i < 3; i++) {
					Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
					zombie.snapTo(p.getX() + 0.5 + (i - 1) * 3, Y, p.getZ() + 4.5, 180.0F, 0.0F);
					zombie.setPersistenceRequired();
					level.addFreshEntity(zombie);
					zombies[i] = zombie;
				}
				zombies[0].setTarget(player);
				check(zombies[0].getTarget() == player, "a zombie is after the hunter");
				// how hard a plain blow lands, both ways, before the mode
				float before = zombies[1].getHealth();
				zombies[1].hurtServer(level, player.damageSources().playerAttack(player), 2.0F);
				baseline[0] = before - zombies[1].getHealth();
				zombies[1].setHealth(zombies[1].getMaxHealth());
				zombies[1].setLastHurtByMob(null);
				zombies[1].setTarget(null);
				baseline[1] = torsoBlow(player, zombies[2]);
			});
			context.waitTicks(5);

			// held a moment: the stalking mode
			context.runOnClient(mc -> {
				DetectorClient.holdForTest(true);
				DetectorClient.used(mc);
			});
			context.waitTicks(DetectorClient.STALK_HOLD + 4);
			context.runOnClient(mc -> DetectorClient.holdForTest(false));
			context.waitTicks(4);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(NightVision.stalking(player), "held a moment, the goggles push into the stalking mode");
				check(!NightVision.on(player), "a hold is not a flick");
				check(GridService.get(player).mask().getDamageValue() == NightVision.STALK_COST, "it costs the goggles " + NightVision.STALK_COST + " of their wear");
				check(player.getAttributeValue(Attributes.MOVEMENT_SPEED) > player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) * 1.2,
					"the hunter moves quicker");
				check(zombies[0].getTarget() == null, "the zombie that was after them loses them");
			});
			check(context.computeOnClient(mc -> NightVisionClient.stalking(mc)), "the hunter is told");
			context.waitTicks(30);
			world.getServer().runOnServer(server -> {
				check(zombies[2].getTarget() == null && zombies[0].getTarget() == null, "zombies close by take no notice");
			});
			check(context.computeOnClient(mc -> NightVisionClient.flames()) >= 4, "torches, the lantern and the campfire show white: "
				+ context.computeOnClient(mc -> NightVisionClient.flames()));
			context.takeScreenshot(TestScreenshotOptions.of("stalk-view").disableCounterPrefix().withDestinationDir(DIR));

			// a creature struck takes it twice as hard and turns on the hunter; its blows land twice as hard
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				float before = zombies[1].getHealth();
				zombies[1].hurtServer(level, player.damageSources().playerAttack(player), 2.0F);
				float dealt = before - zombies[1].getHealth();
				check(dealt > baseline[0] * 1.8F, "a blow lands twice as hard: " + dealt + " against " + baseline[0]);
				float taken = torsoBlow(player, zombies[2]);
				check(Math.abs(taken - baseline[1] * 2.0F) < 0.01F, "and a zombie's blow on the hunter: " + taken + " against " + baseline[1]);
			});
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(zombies[1].getTarget() == player, "the zombie struck turns on the hunter");
				check(!NightVision.stalk(player), "pushed again at once, the tube is still cooling");
				// the end, a little early
				player.setAttached(NightVision.STALKING, player.level().getGameTime() + 2);
			});
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(!NightVision.stalking(player), "the mode ends");
				check(Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED)) < 1.0E-6,
					"and the hunter's pace is their own again");
			});
			check(context.computeOnClient(mc -> mc.player.getAttachedOrElse(MistinnAttachments.WORN_MASK, -1)) == NightVision.WORN,
				"the lenses go dark (they were never switched on)");
			context.waitTicks(60);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(zombies[0].getTarget() == player || zombies[2].getTarget() == player, "and the zombies about notice them again");
			});
		}
	}

	/** A zombie's blow aimed at the torso: how much of the torso's health it takes. */
	private static float torsoBlow(final ServerPlayer player, final Zombie zombie) {
		BodyService.aim(player, BodyService.Hit.on(BodyPart.TORSO, false));
		float before = BodyService.get(player).get(BodyPart.TORSO);
		player.damageCooldownTime = 0;
		player.hurtServer((ServerLevel) player.level(), player.damageSources().mobAttack(zombie), 2.0F);
		float taken = before - BodyService.get(player).get(BodyPart.TORSO);
		BodyService.set(player, BodyService.get(player).with(BodyPart.TORSO, before));
		return taken;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn stalk] ok: {}", what);
	}
}
