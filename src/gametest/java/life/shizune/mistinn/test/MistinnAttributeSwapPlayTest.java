package life.shizune.mistinn.test;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.fix.VanillaFixes;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * MC-28289 played through a real client: a wooden axe held until charged, then the sword in the next slot taken up and
 * swung in the same tick, as the client sends it when the hotbar key and the attack come together. With the mend off
 * the golem takes the axe's blow; with it on, an uncharged sword's. A sword held and charged first still strikes in
 * full, so an ordinary blow is untouched.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnAttributeSwapPlayTest implements FabricClientGameTest {
	private static final String TAG = "mistinn_swap_target";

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

			VanillaFixes.set(VanillaFixes.ATTRIBUTE_SWAP, false);
			float vanilla = blow(context, world, 0, true);
			check(vanilla > 5.0F, "with the mend off, the swap carries the axe's blow (" + vanilla + ")");

			VanillaFixes.set(VanillaFixes.ATTRIBUTE_SWAP, true);
			float mended = blow(context, world, 20, true);
			check(mended > 0.0F && mended < 2.0F, "with the mend on, the sword strikes uncharged (" + mended + ")");

			float plain = blow(context, world, 40, false);
			check(plain >= 4.0F, "a sword held and charged strikes in full (" + plain + ")");
		}
	}

	/** One blow at a golem in a fresh lane; swap says whether the sword is taken up in the blow's own tick. */
	private static float blow(final ClientGameTestContext context, final TestSingleplayerContext world, final int lane, final boolean swap) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.teleportTo(lane + 0.5, player.getY(), 0.5);
			player.getInventory().setItem(0, new ItemStack(Items.WOODEN_AXE));
			player.getInventory().setItem(1, new ItemStack(Items.WOODEN_SWORD));
		});
		world.getServer().runCommand("execute as @p at @s run summon iron_golem ~ ~ ~2.5 {NoAI:1b,Silent:1b,Tags:[\"" + TAG + "\"]}");
		context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(swap ? 0 : 1));
		context.waitTicks(10);
		context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, target(mc.player).getBoundingBox().getCenter()));
		// long enough for either item to charge in full
		context.waitTicks(30);
		float before = health(world);
		context.runOnClient(mc -> {
			if (swap) {
				mc.player.getInventory().setSelectedSlot(1);
			}
			// the attack sends the changed slot first, then the blow: both land in one tick
			mc.gameMode.attack(mc.player, target(mc.player));
		});
		context.waitTicks(5);
		float lost = before - health(world);
		world.getServer().runCommand("kill @e[tag=" + TAG + "]");
		context.waitTicks(5);
		return lost;
	}

	private static Entity target(final Player player) {
		return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(8.0), e -> e != player).getFirst();
	}

	private static float health(final TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16.0),
				e -> e.entityTags().contains(TAG)).stream().findFirst().map(LivingEntity::getHealth).orElse(-1.0F);
		});
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn attribute swap] ok: {}", what);
	}
}
