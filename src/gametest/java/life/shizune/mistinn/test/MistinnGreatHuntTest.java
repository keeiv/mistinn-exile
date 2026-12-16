package life.shizune.mistinn.test;

import java.util.List;
import java.util.Set;
import life.shizune.mistinn.forge.CarbonFurnaceBlockEntity;
import life.shizune.mistinn.forge.CarbonFurnaceRecipes;
import life.shizune.mistinn.forge.MountedGoggles;
import life.shizune.mistinn.gear.NightVision;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.hunt.Cinderback;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.Grindmaw;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The great hunts and the forge after them: the carbon furnace makes high-carbon gold over its minutes and keeps the rest;
 * goggles lashed to a helmet work as worn ones; the smithing steps up to the liberated set are there; a cinderback breaks
 * apart part by part, dropping what the part held, and brought down pays the hunter; a grindmaw dug in under the hunter
 * cannot be struck there, and bursts up in a while.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnGreatHuntTest implements FabricClientGameTest {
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
				ServerPlayer player = player(server);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100000, 4, false, false));
				player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100000, 3, false, false));
			});
			furnace(world);
			goggles(world);
			screens(context, world);
			smithing(world);
			cinderback(context, world);
			grindmaw(context, world);
		}
	}

	/** Gold, a cinderback's heart and coal, fed and lit: in its time, one ingot of high-carbon gold, and what is left kept. */
	private static void furnace(final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			BlockPos at = player(server).blockPosition().offset(3, 0, 0);
			level.setBlockAndUpdate(at, HuntBlocks.CARBON_FURNACE.defaultBlockState());
			CarbonFurnaceBlockEntity forge = (CarbonFurnaceBlockEntity) level.getBlockEntity(at);
			check(forge != null, "the carbon furnace has its block entity");
			forge.setItem(CarbonFurnaceBlockEntity.BASE, new ItemStack(Items.GOLD_BLOCK, 2));
			forge.setItem(CarbonFurnaceBlockEntity.CATALYST, new ItemStack(HuntItems.CINDER_HEART, 1));
			forge.setItem(CarbonFurnaceBlockEntity.ADDITIVE, new ItemStack(Items.COAL_BLOCK, 5));
			forge.setItem(CarbonFurnaceBlockEntity.FUEL, new ItemStack(Items.COAL_BLOCK, 64));
			for (int i = 0; i < CarbonFurnaceRecipes.CARBON_GOLD_TIME - 1; i++) {
				CarbonFurnaceBlockEntity.tick(level, at, level.getBlockState(at), forge);
			}
			check(forge.getItem(CarbonFurnaceBlockEntity.OUTPUT).isEmpty(), "nothing comes out before its time");
			for (int i = 0; i < 4; i++) {
				CarbonFurnaceBlockEntity.tick(level, at, level.getBlockState(at), forge);
			}
			ItemStack out = forge.getItem(CarbonFurnaceBlockEntity.OUTPUT);
			check(out.is(HuntItems.CARBON_GOLD) && out.getCount() == 1, "one ingot of high-carbon gold: " + out);
			check(forge.getItem(CarbonFurnaceBlockEntity.BASE).getCount() == 1, "one gold block used, one kept");
			check(forge.getItem(CarbonFurnaceBlockEntity.CATALYST).isEmpty(), "the heart is spent");
			check(forge.getItem(CarbonFurnaceBlockEntity.ADDITIVE).getCount() == 1, "four coal blocks used");
			check(forge.getItem(CarbonFurnaceBlockEntity.FUEL).getCount() < 64, "and it burnt fuel");
			level.removeBlock(at, false);
		});
	}

	/** Goggles lashed to a helmet see in the dark as worn ones do, and come off with the helmet. */
	private static void goggles(final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			ItemStack helmet = new ItemStack(Items.IRON_HELMET);
			check(MountedGoggles.takes(helmet), "an iron helmet takes goggles");
			ItemStack lashed = MountedGoggles.mount(helmet, new ItemStack(MistinnItems.NIGHT_VISION));
			check(!MountedGoggles.takes(lashed), "but not a second pair");
			player.setItemSlot(EquipmentSlot.HEAD, lashed);
			check(NightVision.has(player), "the lashed goggles count as worn");
			player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
			check(!NightVision.has(player), "and the helmet off, they are gone");
		});
	}

	/** Both screens open from their blocks, the furnace's mid-burn, so the slots, flame and arrow can be seen on the picture. */
	private static void screens(final ClientGameTestContext context, final TestSingleplayerContext world) {
		BlockPos[] at = new BlockPos[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			at[0] = player.blockPosition().offset(2, 0, 2);
			level.setBlockAndUpdate(at[0], HuntBlocks.CARBON_FURNACE.defaultBlockState());
			CarbonFurnaceBlockEntity forge = (CarbonFurnaceBlockEntity) level.getBlockEntity(at[0]);
			forge.setItem(CarbonFurnaceBlockEntity.BASE, new ItemStack(Items.GOLD_BLOCK, 2));
			forge.setItem(CarbonFurnaceBlockEntity.CATALYST, new ItemStack(HuntItems.CINDER_HEART, 1));
			forge.setItem(CarbonFurnaceBlockEntity.ADDITIVE, new ItemStack(Items.COAL_BLOCK, 5));
			forge.setItem(CarbonFurnaceBlockEntity.FUEL, new ItemStack(Items.COAL_BLOCK, 8));
			for (int i = 0; i < CarbonFurnaceRecipes.CARBON_GOLD_TIME / 2; i++) {
				CarbonFurnaceBlockEntity.tick(level, at[0], level.getBlockState(at[0]), forge);
			}
			level.getBlockState(at[0]).useWithoutItem(level, player, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at[0]),
				net.minecraft.core.Direction.UP, at[0], false));
		});
		context.waitTicks(10);
		check(context.computeOnClient(client -> client.gui.screen() != null && client.gui.screen().getClass().getSimpleName().equals("CarbonFurnaceScreen")),
			"the carbon furnace opens its screen");
		context.takeScreenshot(TestScreenshotOptions.of("carbon_furnace_screen").disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("hunt")));
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			player.closeContainer();
			level.removeBlock(at[0], false);
			level.setBlockAndUpdate(at[0], HuntBlocks.GOGGLE_BENCH.defaultBlockState());
			level.getBlockState(at[0]).useWithoutItem(level, player, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at[0]),
				net.minecraft.core.Direction.UP, at[0], false));
		});
		context.waitTicks(10);
		check(context.computeOnClient(client -> client.gui.screen() != null && client.gui.screen().getClass().getSimpleName().equals("GoggleBenchScreen")),
			"the goggle bench opens its screen");
		context.takeScreenshot(TestScreenshotOptions.of("goggle_bench_screen").disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("hunt")));
		world.getServer().runOnServer(server -> {
			player(server).closeContainer();
			server.overworld().removeBlock(at[0], false);
		});
		context.waitTicks(5);
	}

	/** Every step up the smithing table: netherite to high-carbon gold, high-carbon gold to liberated. */
	private static void smithing(final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			for (String piece : List.of("helmet", "chestplate", "leggings", "boots", "blade", "greatsword", "spear", "dagger", "hammer", "scythe")) {
				for (String step : List.of("carbon_gold_", "liberated_")) {
					ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> key = ResourceKey.create(Registries.RECIPE,
						Identifier.fromNamespaceAndPath("mistinn", step + piece + "_smithing"));
					check(server.getRecipeManager().byKey(key).isPresent(), "the smithing step " + key.identifier());
				}
			}
		});
	}

	private static void cinderback(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Cinderback[] beast = new Cinderback[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			GridService.set(player, GridInventory.EMPTY);
			BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition().offset(0, 0, 14));
			beast[0] = HuntEntities.CINDERBACK.create(level, EntitySpawnReason.EVENT);
			beast[0].snapTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, 180.0F, 0.0F);
			beast[0].finalizeSpawn(level, level.getCurrentDifficultyAt(ground), EntitySpawnReason.EVENT, null);
			level.addFreshEntity(beast[0]);
			check(beast[0].size() >= GreatBeast.SMALLEST && beast[0].size() <= GreatBeast.LARGEST, "it comes in a size of its own");
		});
		context.waitTicks(40);
		photo(context, world, beast[0], "cinderback");
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			// its head breaks: the horns gone, the head's drops thrown down
			beast[0].breakPart(level, 0);
			check(beast[0].broken("head"), "its head breaks");
			check(beast[0].angry(), "and breaking it angers it");
			int scales = level.getEntitiesOfClass(ItemEntity.class, beast[0].getBoundingBox().inflate(6.0), e -> e.getItem().is(HuntItems.CINDER_SCALE))
				.stream().mapToInt(e -> e.getItem().getCount()).sum();
			check(scales >= 2, "the broken head drops its scales: " + scales);
			level.getEntitiesOfClass(ItemEntity.class, beast[0].getBoundingBox().inflate(8.0)).forEach(ItemEntity::discard);
			// brought down, it pays the hunter who did the work
			beast[0].hurtServer(level, level.damageSources().playerAttack(player(server)), 100000.0F);
			check(!beast[0].isAlive(), "the cinderback falls");
		});
		context.waitTicks(5);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			// the reward goes where a pickup would: the hotbar first, then the grid, else at the hunter's feet
			int paid = 0;
			for (int i = 0; i < net.minecraft.world.entity.player.Inventory.getSelectionSize(); i++) {
				paid += player.getInventory().getItem(i).is(HuntItems.CINDER_SCALE) || player.getInventory().getItem(i).is(HuntItems.CINDER_HEART)
					|| player.getInventory().getItem(i).is(HuntItems.CINDER_GEM) ? 1 : 0;
			}
			for (Area area : GridService.ORDER) {
				paid += GridService.get(player).items(area).size();
			}
			paid += server.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(6.0)).size();
			check(paid > 0, "the hunter is paid");
		});
	}

	private static void grindmaw(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Grindmaw[] beast = new Grindmaw[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			BlockPos under = player.blockPosition().offset(8, -5, 0);
			beast[0] = HuntEntities.GRINDMAW.create(level, EntitySpawnReason.EVENT);
			beast[0].snapTo(under.getX() + 0.5, under.getY(), under.getZ() + 0.5, 0.0F, 0.0F);
			beast[0].finalizeSpawn(level, level.getCurrentDifficultyAt(under), EntitySpawnReason.EVENT, null);
			level.addFreshEntity(beast[0]);
			beast[0].dig(player);
			check(beast[0].buried(), "it starts under the ground");
			float before = beast[0].getHealth();
			beast[0].hurtServer(level, level.damageSources().playerAttack(player), 20.0F);
			check(beast[0].getHealth() == before, "and cannot be struck there");
		});
		boolean up = false;
		for (int i = 0; i < 20 && !up; i++) {
			context.waitTicks(10);
			up = world.getServer().computeOnServer(server -> !beast[0].buried() && !beast[0].isInvisible());
		}
		check(up, "in a while it bursts up");
		check(world.getServer().computeOnServer(server -> beast[0].position().distanceTo(player(server).position()) < 6.0),
			"under the hunter it was digging toward");
		context.waitTicks(20);
		photo(context, world, beast[0], "grindmaw");
		world.getServer().runOnServer(server -> beast[0].discard());
	}

	private static void photo(final ClientGameTestContext context, final TestSingleplayerContext world, final GreatBeast beast, final String name) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			beast.setNoAi(true);
			Vec3 at = beast.position();
			Vec3 from = new Vec3(at.x - 7.0, at.y + 1.0, at.z - 5.0);
			double dx = at.x - from.x;
			double dz = at.z - from.z;
			double dy = at.y + 1.2 - (from.y + 1.62);
			player.teleportTo(server.overworld(), from.x, from.y, from.z, Set.of(), (float) Math.toDegrees(Math.atan2(-dx, dz)),
				(float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))), true);
		});
		context.waitTicks(20);
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("hunt")));
		world.getServer().runOnServer(server -> beast.setNoAi(false));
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
