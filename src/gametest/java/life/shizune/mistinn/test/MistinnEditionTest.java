package life.shizune.mistinn.test;

import io.netty.buffer.Unpooled;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.edition.Edition;
import life.shizune.mistinn.edition.Exclusives;
import life.shizune.mistinn.net.Mirror;
import life.shizune.mistinn.net.Mnp;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.shore.ShoreSpawner;
import life.shizune.mistinn.world.Builder;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * The two editions. A world made by this (the gilded) build is gilded and keeps it in its save. A gilded hunter makes
 * the bell's and the anchor's gear and not the tide's, the mist's and the frost's, and a frostsilver one the other way
 * round. A gilded world raises every lighthouse and none of the second round of fog-bell stations; a frostsilver one
 * raises that second round and about half the lighthouses, and its buildings hold the frostsilver bell. The mist gives
 * up more shades and fewer lamps round a frostsilver hunter than round a gilded one. And what the
 * protocol's mirror writes for a client on another loader reads back the same.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnEditionTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				check(Edition.build() == Edition.GOLD, "this build is the gilded edition");
				check(Edition.of(server) == Edition.GOLD && level.getAttached(Edition.WORLD) == Edition.GOLD, "a world it makes is gilded, and keeps that in its save");

				ServerPlayer player = player(server);
				check(Exclusives.canMake(player, recipe(server, "bell_greatsword")) && Exclusives.canMake(player, recipe(server, "shock_arrow")),
					"a gilded hunter makes the bell's and the anchor's gear");
				check(!Exclusives.canMake(player, recipe(server, "tide_maul")) && !Exclusives.canMake(player, recipe(server, "frost_arrow")),
					"but not the tide's and the frost's");
				check(Exclusives.canMake(player, recipe(server, "iron_blade")), "and everything else, like anyone");
				check(Mnp.peer(player) != null && Mnp.edition(player) == Edition.GOLD, "the host of a world of their own answered the protocol at login too");
				check(Exclusives.allows(Edition.SILVER, recipe(server, "tide_maul").id()) && !Exclusives.allows(Edition.SILVER, recipe(server, "bell_greatsword").id()),
					"a frostsilver hunter the other way round");

				RandomSource random = RandomSource.create(7);
				boolean every = true;
				for (int i = 0; i < 40; i++) {
					every &= Exclusives.stands("lighthouse", level, random);
				}
				check(every && !Exclusives.stands("bell_tower_frost", level, random), "a gilded world raises every lighthouse, and no second round of fog-bell stations");
				BlockPos at = player.blockPosition();
				check(new Builder(level, at, random).bell() == MistinnBlocks.GOLDEN_BELL, "and its buildings hold the golden bell");

				Edition.remember(server, Edition.SILVER);
				try {
					int raised = 0;
					for (int i = 0; i < 400; i++) {
						raised += Exclusives.stands("lighthouse", level, random) ? 1 : 0;
					}
					check(raised > 140 && raised < 260, "a frostsilver world raises about half the lighthouses (" + raised + " of 400)");
					check(Exclusives.stands("bell_tower_frost", level, random), "and the second round of fog-bell stations");
					check(new Builder(level, at, random).bell() == MistinnBlocks.FROST_BELL, "and its buildings hold the frostsilver bell");
				} finally {
					Edition.remember(server, Edition.GOLD);
				}

				int[] gilded = new int[5];
				int[] frost = new int[5];
				for (int i = 0; i < 100; i++) {
					gilded[slot(ShoreSpawner.kind(Edition.GOLD, i / 100.0F))]++;
					frost[slot(ShoreSpawner.kind(Edition.SILVER, i / 100.0F))]++;
				}
				check(gilded[0] == 30 && gilded[1] == 20 && gilded[3] == 15 && gilded[2] == 35,
					"the mist round a gilded hunter gives up lamps, shades, its own gilt moths and corpses");
				check(gilded[4] == 0, "and never a rime hermit");
				check(frost[0] == 15 && frost[1] == 35 && frost[4] == 15 && frost[2] == 35,
					"round a frostsilver hunter more shades, fewer lamps, its own rime hermits and corpses");
				check(frost[3] == 0, "and never a gilt moth");

				Mirror.Payload sent = new Mirror.Payload(List.of(new Mirror.Change(false, 42, Mistinn.id("salt"), new byte[] {1, 2, 3}),
					new Mirror.Change(true, 0, Mistinn.id("squall_sky"), null)));
				RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess());
				Mirror.Payload.CODEC.encode(buf, sent);
				Mirror.Payload read = Mirror.Payload.CODEC.decode(buf);
				check(read.changes().size() == 2 && read.changes().get(0).entity() == 42 && read.changes().get(0).value().length == 3
					&& read.changes().get(1).world() && read.changes().get(1).value() == null, "what the mirror writes reads back the same");
			});
		}
	}

	private static RecipeHolder<?> recipe(final MinecraftServer server, final String name) {
		return server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(Mistinn.MOD_ID, name)))
			.orElseThrow(() -> new AssertionError("failed: no recipe " + name));
	}

	/** Lamp thrall, shade, salt corpse, gilt moth or rime hermit, as 0 to 4. */
	private static int slot(final net.minecraft.world.entity.EntityType<?> kind) {
		if (kind == MistinnEntities.GILT_MOTH) {
			return 3;
		}
		if (kind == MistinnEntities.RIME_HERMIT) {
			return 4;
		}
		return kind == MistinnEntities.LAMP_THRALL ? 0 : kind == MistinnEntities.MIST_SHADE ? 1 : 2;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn edition] ok: " + what);
	}
}
