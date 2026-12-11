package life.shizune.mistinn.test;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.fix.VanillaFixes;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * MC-310858 played as a hunter plays it: the use key held with an iron spear, standing still before a pig long enough
 * for the charge to wind up, then the forward and sprint keys held to run it home. With the mend off the pig comes away
 * unhurt, the still charge having held it off; with the mend on the run strikes it.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnSpearChargePlayTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("time set day");
			context.waitTicks(20);

			VanillaFixes.set(VanillaFixes.SPEAR_CONTACT, false);
			float vanilla = charge(context, world, 0);
			check(vanilla == 0.0F, "with the mend off, the run after a still wind-up leaves the pig unhurt (" + vanilla + ")");

			VanillaFixes.set(VanillaFixes.SPEAR_CONTACT, true);
			float mended = charge(context, world, 40);
			check(mended > 0.0F, "with the mend on, the same run strikes the pig (" + mended + ")");
		}
	}

	/** One charge down a fresh lane: what the pig lost. */
	private static float charge(final ClientGameTestContext context, final TestSingleplayerContext world, final int lane) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.teleportTo(lane + 0.5, player.getY(), 0.5);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SPEAR));
			player.getFoodData().setFoodLevel(20);
		});
		world.getServer().runCommand("execute as @p at @s run summon pig ~ ~ ~4 {NoAI:1b,Silent:1b,Tags:[\"mistinn_spear_target\"]}");
		context.waitTicks(10);
		context.runOnClient(mc -> {
			Entity pig = mc.level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(8.0),
				e -> e != mc.player).getFirst();
			mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, pig.getBoundingBox().getCenter());
		});
		context.waitTicks(2);
		float before = pigHealth(world);

		// wind up standing still, the pig in reach
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(16);
		// then run at it, still charging
		context.getInput().holdKey(options -> options.keyUp);
		context.getInput().holdKey(options -> options.keySprint);
		context.waitTicks(12);
		context.getInput().releaseKey(options -> options.keySprint);
		context.getInput().releaseKey(options -> options.keyUp);
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(5);

		float lost = before - pigHealth(world);
		world.getServer().runCommand("kill @e[tag=mistinn_spear_target]");
		context.waitTicks(5);
		return lost;
	}

	private static float pigHealth(final TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16.0),
				e -> e.entityTags().contains("mistinn_spear_target")).stream().findFirst().map(LivingEntity::getHealth).orElse(-1.0F);
		});
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn spear charge] ok: {}", what);
	}
}
