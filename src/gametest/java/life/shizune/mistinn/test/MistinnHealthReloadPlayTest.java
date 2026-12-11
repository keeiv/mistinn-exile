package life.shizune.mistinn.test;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.fix.VanillaFixes;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * MC-17876 played through a real save: a husk, a zombie the sun leaves alone, in a chestplate that adds twenty to its
 * maximum is left at thirty-five beside the player; the world is closed and opened again, and the husk is read back
 * with its chunk. With the mend it comes back at thirty-five; with it off, at the bare twenty, as vanilla leaves it.
 * A player is no test of it here: the mod sets a player's health from the body's parts.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnHealthReloadPlayTest implements FabricClientGameTest {
	private static final String TAG = "mistinn_health_reload";

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			save = world.getWorldSave();
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule natural_health_regeneration false");
			context.waitTicks(20);
			wear(context, world);
		}

		VanillaFixes.set(VanillaFixes.HEALTH_RELOAD, true);
		float mended;
		try (TestSingleplayerContext world = save.open()) {
			context.waitTicks(20);
			mended = health(world);
			// ready the next round: back to thirty-five, and saved again on closing
			wear(context, world);
		}
		check(mended == 35.0F, "with the mend on, the zombie comes back at thirty-five (" + mended + ")");

		VanillaFixes.set(VanillaFixes.HEALTH_RELOAD, false);
		float vanilla;
		try (TestSingleplayerContext world = save.open()) {
			context.waitTicks(20);
			vanilla = health(world);
		} finally {
			VanillaFixes.set(VanillaFixes.HEALTH_RELOAD, true);
		}
		check(vanilla == 20.0F, "with the mend off, the zombie comes back cut to twenty (" + vanilla + ")");
	}

	/** Puts the chestplate on the zombie, summoning it first if it is not there, and leaves it at thirty-five of forty. */
	private static void wear(final ClientGameTestContext context, final TestSingleplayerContext world) {
		if (world.getServer().computeOnServer(server -> zombie(server) == null)) {
			world.getServer().runCommand("execute as @p at @s run summon husk ~2 ~ ~ {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"" + TAG + "\"]}");
			context.waitTicks(5);
		}
		world.getServer().runOnServer(server -> {
			ItemStack chest = new ItemStack(Items.IRON_CHESTPLATE);
			chest.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
				.add(Attributes.MAX_HEALTH, new AttributeModifier(Mistinn.id("test_health_reload"), 20.0, AttributeModifier.Operation.ADD_VALUE),
					EquipmentSlotGroup.CHEST)
				.build());
			zombie(server).setItemSlot(EquipmentSlot.CHEST, chest);
		});
		context.waitTicks(5);
		world.getServer().runOnServer(server -> zombie(server).setHealth(35.0F));
		context.waitTicks(5);
		float now = health(world);
		check(now == 35.0F, "the chestplate lets the zombie stand at thirty-five (" + now + ")");
	}

	private static float health(final TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> {
			Zombie zombie = zombie(server);
			return zombie == null ? -1.0F : zombie.getHealth();
		});
	}

	private static Zombie zombie(final MinecraftServer server) {
		ServerPlayer player = player(server);
		return player.level().getEntitiesOfClass(Zombie.class, player.getBoundingBox().inflate(16.0), e -> e.entityTags().contains(TAG))
			.stream().findFirst().orElse(null);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn health reload] ok: {}", what);
	}
}
