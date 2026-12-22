package life.shizune.mistinn.edition;

import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * What went with the frostsilver edition when it closed. Its weapons and its high-carbon silver are every hunter's now;
 * the rest is no longer come by. A hunter keeps what they carry of it, and it still does what it did, but its story has
 * become one line; and what of it stands in a world turns to its gold counterpart as the land is loaded, so a world
 * brought over from that edition goes on as any other. Nothing here is taken out of the game: saves hold these ids.
 */
public final class Vanished {
	private static final int WIDTH = SectionPos.SECTION_SIZE;

	private Vanished() {
	}

	/** Its items, looked up once the registries are full. */
	private static final class Items {
		private static final Set<Item> ALL = Set.of(HuntItems.SILVER_ORE, HuntItems.DEEPSLATE_SILVER_ORE, HuntItems.RAW_SILVER, HuntItems.RAW_SILVER_BLOCK,
			HuntItems.SILVER_NUGGET, HuntItems.SILVER_INGOT, HuntItems.SILVER_BLOCK, MistinnItems.FROST_BELL, MistinnItems.RIME_SHARD, MistinnItems.CHIME_ARROW);

		private Items() {
		}
	}

	/** Its blocks, and what each turns to. */
	private static final class Gold {
		private static final Map<Block, Block> FOR = Map.of(HuntBlocks.SILVER_ORE, Blocks.GOLD_ORE, HuntBlocks.DEEPSLATE_SILVER_ORE, Blocks.DEEPSLATE_GOLD_ORE,
			HuntBlocks.RAW_SILVER_BLOCK, Blocks.RAW_GOLD_BLOCK, HuntBlocks.SILVER_BLOCK, Blocks.GOLD_BLOCK, MistinnBlocks.FROST_BELL, MistinnBlocks.GOLDEN_BELL);

		private Gold() {
		}
	}

	public static void register() {
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> gild(chunk));
	}

	/** Whether this is something no hunter comes by any more. */
	public static boolean is(final ItemStack stack) {
		return is(stack.getItem());
	}

	public static boolean is(final Item item) {
		return Items.ALL.contains(item);
	}

	/** Whether this is a creature no hunter meets any more: the rime hermit. */
	public static boolean is(final EntityType<?> type) {
		return type == MistinnEntities.RIME_HERMIT;
	}

	/** Turns what a chunk holds of the edition's blocks to gold, a bell keeping all it remembers; how many there were. */
	public static int gild(final LevelChunk chunk) {
		int turned = 0;
		LevelChunkSection[] sections = chunk.getSections();
		for (int i = 0; i < sections.length; i++) {
			LevelChunkSection section = sections[i];
			// the palette answers for the whole section, so land without any costs next to nothing
			if (section.hasOnlyAir() || !section.maybeHas(state -> Gold.FOR.containsKey(state.getBlock()))) {
				continue;
			}
			int bottom = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
			for (int at = 0; at < WIDTH * WIDTH * WIDTH; at++) {
				int x = at % WIDTH;
				int y = at / WIDTH / WIDTH;
				int z = at / WIDTH % WIDTH;
				BlockState was = section.getBlockState(x, y, z);
				Block gold = Gold.FOR.get(was.getBlock());
				if (gold == null) {
					continue;
				}
				BlockState now = gold.withPropertiesOf(was);
				section.setBlockState(x, y, z, now, false);
				BlockEntity kept = chunk.getBlockEntity(new BlockPos(chunk.getPos().getBlockX(x), bottom + y, chunk.getPos().getBlockZ(z)));
				if (kept != null) {
					kept.setBlockState(now);
				}
				turned++;
			}
		}
		if (turned > 0) {
			chunk.markUnsaved();
		}
		return turned;
	}
}
