package life.shizune.mistinn.test;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.block.GoldenBellBlock;
import life.shizune.mistinn.edition.Edition;
import life.shizune.mistinn.edition.Vanished;
import life.shizune.mistinn.net.Mirror;
import life.shizune.mistinn.net.Mnp;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.shore.ShoreSpawner;
import life.shizune.mistinn.world.Builder;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * One edition, where there were two. A world made by this (the gilded) build is gilded and keeps it in its save, and one
 * made in the frostsilver edition is taken over: what stands of its silver turns to gold. A hunter makes the gear once
 * kept to either edition at a crafting table. The mist gives up no rime hermits. And what the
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
				check(Mnp.peer(player) != null && Mnp.edition(player) == Edition.GOLD, "the host of a world of their own answered the protocol at login too");
				for (String name : List.of("bell_greatsword", "anchor_blade", "bell_lure", "shock_arrow", "tide_maul", "mist_spear", "salt_fang", "frost_arrow")) {
					check(made(level, player, recipe(server, name)), "a hunter makes " + name + ", whichever edition it was once kept to");
				}

				// one made in the other edition is taken over as it is opened, and its land goes on as any other's
				level.setAttached(Edition.WORLD, Edition.SILVER);
				Edition.forget();
				Edition.remember(server);
				check(Edition.of(server) == Edition.GOLD && level.getAttached(Edition.WORLD) == Edition.GOLD, "a frostsilver world becomes a gilded one");
				check(new Builder(level, player.blockPosition(), RandomSource.create(7)).bell() == MistinnBlocks.GOLDEN_BELL, "and its buildings hold the golden bell");
				gilding(level, player.blockPosition());

				int[] mist = new int[5];
				for (int i = 0; i < 100; i++) {
					mist[slot(ShoreSpawner.kind((i + 0.5F) / 100.0F))]++;
				}
				check(mist[0] == 30 && mist[1] == 20 && mist[3] == 15 && mist[2] == 35, "the mist gives up lamps, shades, gilt moths and corpses");
				check(mist[4] == 0, "and never a rime hermit");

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

	/** Whether a crafting table finds this recipe for the hunter when what it asks for lies in the grid. */
	private static boolean made(final ServerLevel level, final ServerPlayer player, final RecipeHolder<?> holder) {
		List<ItemStack> laid = new ArrayList<>();
		int width = 3;
		if (holder.value() instanceof ShapedRecipe shaped) {
			width = shaped.getWidth();
			shaped.getIngredients().forEach(one -> laid.add(one.map(MistinnEditionTest::first).orElse(ItemStack.EMPTY)));
		} else {
			holder.value().placementInfo().ingredients().forEach(one -> laid.add(first(one)));
			while (laid.size() % width != 0) {
				laid.add(ItemStack.EMPTY);
			}
		}
		CraftingMenu menu = new CraftingMenu(0, player.getInventory(), ContainerLevelAccess.create(level, player.blockPosition()));
		for (int i = 0; i < laid.size(); i++) {
			menu.getInputGridSlots().get(i / width * 3 + i % width).set(laid.get(i));
		}
		ItemStack out = menu.getResultSlot().getItem().copy();
		menu.getInputGridSlots().forEach(slot -> slot.set(ItemStack.EMPTY));
		return BuiltInRegistries.ITEM.getKey(out.getItem()).equals(holder.id().identifier());
	}

	private static ItemStack first(final Ingredient ingredient) {
		return new ItemStack(ingredient.items().findFirst().orElseThrow());
	}

	/** What stands of the other edition's blocks turns to gold as its chunk is loaded; a bell keeps what it remembers. */
	private static void gilding(final ServerLevel level, final BlockPos by) {
		BlockPos at = by.above(20);
		Block[][] pairs = {{HuntBlocks.SILVER_ORE, Blocks.GOLD_ORE}, {HuntBlocks.DEEPSLATE_SILVER_ORE, Blocks.DEEPSLATE_GOLD_ORE},
			{HuntBlocks.RAW_SILVER_BLOCK, Blocks.RAW_GOLD_BLOCK}, {HuntBlocks.SILVER_BLOCK, Blocks.GOLD_BLOCK}};
		LevelChunk chunk = level.getChunkAt(at);
		Vanished.gild(chunk);
		BlockPos corner = chunk.getPos().getBlockAt(3, at.getY(), 5);
		for (int i = 0; i < pairs.length; i++) {
			level.setBlockAndUpdate(corner.above(i), pairs[i][0].defaultBlockState());
		}
		BlockPos bell = corner.offset(4, 0, 0);
		level.setBlockAndUpdate(bell, MistinnBlocks.FROST_BELL.defaultBlockState().setValue(GoldenBellBlock.OILED, true));
		BlockEntity remembers = level.getBlockEntity(bell);
		check(Vanished.gild(chunk) == pairs.length + 1, "four kinds of silver and a bell are turned");
		for (int i = 0; i < pairs.length; i++) {
			check(level.getBlockState(corner.above(i)).is(pairs[i][1]), pairs[i][0] + " turns to " + pairs[i][1]);
			level.removeBlock(corner.above(i), false);
		}
		BlockState now = level.getBlockState(bell);
		check(now.is(MistinnBlocks.GOLDEN_BELL) && now.getValue(GoldenBellBlock.OILED), "a frostsilver bell turns to a golden one, oiled as it was");
		check(remembers != null && level.getBlockEntity(bell) == remembers && remembers.getBlockState() == now, "and it is the same bell, with all it remembers");
		check(Vanished.gild(chunk) == 0, "there is nothing left to turn");
		level.removeBlock(bell, false);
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
