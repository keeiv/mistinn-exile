package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.client.gear.FlashbangClient;
import life.shizune.mistinn.gear.Detector;
import life.shizune.mistinn.gear.FlashBlind;
import life.shizune.mistinn.gear.Flashbang;
import life.shizune.mistinn.gear.NightVision;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.tool.ThrowService;
import life.shizune.mistinn.weapon.ElementArrow;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Things that answer one another, light against the eyes that gather it: a flare burning in sight glares in goggles
 * that are on and wears their tube, and a tube worn through bursts on the face; a flare's light shows up a stalking
 * hunter; salt smothers a burning flare; a flash scorches a detector's eye; and the flash a creature throws gives a
 * stalking hunter away, where their own does not.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnCountersTest implements FabricClientGameTest {
	private static final int Y = 200;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 18000");
			context.waitTicks(20);
			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y);
				for (int x = -8; x <= 8; x++) {
					for (int z = -4; z <= 12; z++) {
						level.setBlock(at[0].offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
						for (int y = 0; y <= 4; y++) {
							level.setBlock(at[0].offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				// facing south, down the platform
				player.teleportTo(level, at[0].getX() + 0.5, Y, at[0].getZ() + 0.5, Set.of(), 0.0F, 10.0F, true);
				goggles(player, 0);
				player.setAttached(NightVision.ON, true);
			});
			context.waitTicks(10);

			// a flare burning in sight glares in goggles that are on, and wears their tube
			world.getServer().runOnServer(server -> land(server, at[0], 4, ThrowService.Kind.FLARE));
			context.waitTicks(2);
			check(context.computeOnClient(mc -> FlashbangClient.now(mc, 0.0F)) > 0.0F, "a flare in sight glares in goggles that are on");
			world.getServer().runOnServer(server -> check(GridService.get(player(server)).mask().getDamageValue() == 1,
				"and its glare wears the tube"));

			// a tube worn through bursts on the face
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				goggles(player, new ItemStack(MistinnItems.NIGHT_VISION).getMaxDamage() - 1);
				NightVision.strain(player, 1);
				check(GridService.get(player).mask().isEmpty() && FlashBlind.blind(player), "worn through by glare, the tube bursts on the face");
				player.removeAttached(FlashBlind.UNTIL);
			});
			context.waitTicks(30);

			// a flare's light shows up a stalking hunter
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				goggles(player, 0);
				player.setAttached(NightVision.STALKING, player.level().getGameTime() + 400L);
				land(server, at[0], 6, ThrowService.Kind.FLARE);
				check(!NightVision.stalking(player), "a flare's light shows up a stalking hunter");
			});

			// salt smothers a burning flare
			world.getServer().runOnServer(server -> {
				int before = ThrowService.lingering();
				land(server, at[0], 5, ThrowService.Kind.SALT_BOMB);
				check(ThrowService.lingering() < before, "a salt bomb smothers the flares burning by it: " + before + " to " + ThrowService.lingering());
			});
			context.waitTicks(Flashbang.LONGEST);

			// a flash scorches a detector's eye
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				GridService.set(player, GridService.get(player).withMask(new ItemStack(MistinnItems.DETECTOR)));
				player.removeAttached(Detector.READY);
				land(server, at[0], 4, ThrowService.Kind.FLASHBANG);
				long ready = player.getAttachedOrElse(Detector.READY, 0L) - player.level().getGameTime();
				check(ready >= Detector.SCORCHED - 5, "a flash scorches a detector's eye: it rests " + ready + " ticks");
			});
			context.waitTicks(Flashbang.LONGEST + 5);

			// the flash a creature throws gives a stalking hunter away; their own does not
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				ServerLevel level = server.overworld();
				goggles(player, 0);
				player.setAttached(NightVision.STALKING, level.getGameTime() + 400L);
				Flashbang.burst(level, Vec3.atBottomCenterOf(at[0].offset(0, 0, 4)), null, player);
				check(NightVision.stalking(player), "the hunter's own flash leaves them hidden");
				Flashbang.burst(level, Vec3.atBottomCenterOf(at[0].offset(0, 0, 4)), null, null);
				check(!NightVision.stalking(player), "a flash thrown at them gives a stalking hunter away");
			});
			context.waitTicks(Flashbang.LONGEST + 5);

			// a blast shatters one frozen stiff (and thaws it); a current runs through ice the harder
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				float[] hurt = new float[4];
				for (int i = 0; i < 4; i++) {
					net.minecraft.world.entity.monster.zombie.Zombie zombie = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(level,
						net.minecraft.world.entity.EntitySpawnReason.COMMAND);
					zombie.snapTo(at[0].getX() - 6.5 + i * 4.0, Y, at[0].getZ() + 10.5, 0.0F, 0.0F);
					zombie.setNoAi(true);
					level.addFreshEntity(zombie);
					boolean freeze = i % 2 == 1;
					if (freeze) {
						arrow(level, player, ElementArrow.Kind.FROST).struck(level, zombie);
						zombie.damageCooldownTime = 0;
					}
					float before = zombie.getHealth();
					// where the arrow strikes it, as it does when shot
					ElementArrow shot = arrow(level, player, i < 2 ? ElementArrow.Kind.BLAST : ElementArrow.Kind.SHOCK);
					shot.setPos(zombie.getX(), zombie.getY(0.5), zombie.getZ());
					shot.struck(level, zombie);
					hurt[i] = before - zombie.getHealth();
					if (i == 1) {
						check(!ElementArrow.frozen(zombie), "a blast thaws one frozen stiff");
					}
					zombie.discard();
				}
				check(hurt[1] > hurt[0] + 1.0F, "and shatters it, hurting it the more: " + hurt[0] + " then " + hurt[1]);
				check(hurt[3] > hurt[2], "a current runs through ice the harder: " + hurt[2] + " then " + hurt[3]);
			});

			// heavy plate carries a surge; a plate over the mouth is a plate over the breath
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				net.minecraft.world.item.Item heavy = MistinnItems.ARMORS.stream()
					.filter(a -> life.shizune.mistinn.gear.GearBurden.line(new ItemStack(a)) == life.shizune.mistinn.gear.Gear.Line.HEAVY).findFirst().orElseThrow();
				net.minecraft.world.item.Item light = MistinnItems.ARMORS.stream()
					.filter(a -> life.shizune.mistinn.gear.GearBurden.line(new ItemStack(a)) == life.shizune.mistinn.gear.Gear.Line.LIGHT).findFirst().orElseThrow();
				player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(heavy));
				check(life.shizune.mistinn.gear.GearBurden.metal(player), "heavy body armour is plate a current runs through");
				player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(light));
				check(!life.shizune.mistinn.gear.GearBurden.metal(player), "light armour is not");
				player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, ItemStack.EMPTY);
				GridService.set(player, GridService.get(player).withMask(ItemStack.EMPTY));
				float open = life.shizune.mistinn.stamina.StaminaService.rate(player);
				GridService.set(player, GridService.get(player).withMouth(new ItemStack(MistinnItems.MOUTH_PLATE)));
				float plated = life.shizune.mistinn.stamina.StaminaService.rate(player);
				check(Math.abs(plated - open * life.shizune.mistinn.gear.MouthPlate.BREATH) < 1.0E-4F, "behind a mouth plate breath comes back slower: " + open + " to " + plated);
			});
		}
	}

	private static ElementArrow arrow(final ServerLevel level, final ServerPlayer player, final ElementArrow.Kind kind) {
		return new ElementArrow(kind, player, level, new ItemStack(kind.item()), null);
	}

	private static void goggles(final ServerPlayer player, final int damage) {
		ItemStack goggles = new ItemStack(MistinnItems.NIGHT_VISION);
		goggles.setDamageValue(damage);
		GridService.set(player, GridService.get(player).withMask(goggles));
	}

	private static void land(final MinecraftServer server, final BlockPos at, final int south, final ThrowService.Kind kind) {
		BlockPos to = at.offset(0, 0, south);
		ThrowService.land(server.overworld(), kind, Vec3.atBottomCenterOf(to), to, null, player(server));
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn counters] ok: " + what);
	}
}
