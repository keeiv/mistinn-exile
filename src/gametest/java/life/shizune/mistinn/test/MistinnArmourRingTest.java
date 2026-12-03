package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.enemy.ArmourRing;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import org.jspecify.annotations.Nullable;

/**
 * Steel rings when it is struck. A hunter's blow on a zombie in an iron chestplate rings off the metal; a blow on a
 * zombie in leather, or in nothing, does not. Picture: the sparks off the iron (armour-ring.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnArmourRingTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("time set 6000");
			context.waitTicks(20);

			Mob[] iron = new Mob[1];
			Mob[] leather = new Mob[1];
			Mob[] bare = new Mob[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				player.setGameMode(GameType.CREATIVE);
				iron[0] = zombie(level, player.getX() + 2.5, player.getY(), player.getZ() + 0.5, Items.IRON_CHESTPLATE);
				leather[0] = zombie(level, player.getX() + 2.5, player.getY(), player.getZ() + 2.5, Items.LEATHER_CHESTPLATE);
				bare[0] = zombie(level, player.getX() + 2.5, player.getY(), player.getZ() - 1.5, null);
				check(ArmourRing.hard(iron[0]), "an iron chestplate is hard armour");
				check(!ArmourRing.hard(leather[0]), "a leather one is not");
				check(!ArmourRing.hard(bare[0]), "nor is nothing at all");
				player.teleportTo(level, player.getX(), player.getY(), player.getZ(), Set.of(), -90.0F, 10.0F, true);
			});
			context.waitTicks(20);

			int before = world.getServer().computeOnServer(server -> ArmourRing.rings());
			world.getServer().runOnServer(server -> {
				leather[0].hurtServer(server.overworld(), server.overworld().damageSources().playerAttack(player(server)), 3.0F);
				bare[0].hurtServer(server.overworld(), server.overworld().damageSources().playerAttack(player(server)), 3.0F);
			});
			check(world.getServer().computeOnServer(server -> ArmourRing.rings()) == before, "blows on leather and on bare flesh do not ring");
			world.getServer().runOnServer(server -> iron[0].hurtServer(server.overworld(),
				server.overworld().damageSources().playerAttack(player(server)), 8.0F));
			check(world.getServer().computeOnServer(server -> ArmourRing.rings()) == before + 1, "a blow on the iron rings");
			context.waitTicks(12);
			world.getServer().runOnServer(server -> iron[0].hurtServer(server.overworld(),
				server.overworld().damageSources().generic(), 8.0F));
			check(world.getServer().computeOnServer(server -> ArmourRing.rings()) == before + 1, "only a hunter's blow rings it");
			context.waitTicks(12);
			context.runOnClient(mc -> mc.gui.hud.toggle());
			world.getServer().runOnServer(server -> iron[0].hurtServer(server.overworld(),
				server.overworld().damageSources().playerAttack(player(server)), 8.0F));
			context.waitTicks(2);
			context.takeScreenshot(TestScreenshotOptions.of("armour-ring").disableCounterPrefix().withDestinationDir(Path.of("photos")));
			context.runOnClient(mc -> mc.gui.hud.toggle());
		}
	}

	private static Mob zombie(final ServerLevel level, final double x, final double y, final double z, final @Nullable Item chest) {
		Mob mob = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
		mob.snapTo(x, y, z, 90.0F, 0.0F);
		mob.setNoAi(true);
		if (chest != null) {
			mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(chest));
		}
		mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
		mob.setHealth(200.0F);
		level.addFreshEntity(mob);
		return mob;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn armour ring] ok: " + what);
	}
}
