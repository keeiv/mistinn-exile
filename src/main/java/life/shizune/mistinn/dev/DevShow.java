package life.shizune.mistinn.dev;

import com.mojang.serialization.DynamicOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityProcessor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;

/** Names in the air and items on show, as the game's own display entities; each is marked as an exhibit, so it goes when its gallery does. */
final class DevShow {
	private DevShow() {
	}

	/** Words that turn to whoever reads them; {@code range} is how far off they are drawn, one being 64 blocks. */
	static void label(final ServerLevel level, final double x, final double y, final double z, final Component text, final float scale, final float range) {
		CompoundTag tag = display("center", scale, range);
		ComponentSerialization.CODEC.encodeStart(ops(level), text).ifSuccess(words -> tag.put("text", words));
		put(level, EntityTypes.TEXT_DISPLAY, tag, x, y, z);
	}

	/** An item, turning to whoever looks at it. */
	static void item(final ServerLevel level, final double x, final double y, final double z, final ItemStack stack) {
		CompoundTag tag = display("vertical", 0.8F, 0.75F);
		ItemStack.CODEC.encodeStart(ops(level), stack).ifSuccess(item -> tag.put("item", item));
		tag.putString("item_display", "gui");
		put(level, EntityTypes.ITEM_DISPLAY, tag, x, y, z);
	}

	private static DynamicOps<Tag> ops(final ServerLevel level) {
		return level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
	}

	private static CompoundTag display(final String billboard, final float scale, final float range) {
		CompoundTag tag = new CompoundTag();
		tag.putString("billboard", billboard);
		tag.putFloat("view_range", range);
		CompoundTag shape = new CompoundTag();
		shape.put("translation", floats(0.0F, 0.0F, 0.0F));
		shape.put("left_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
		shape.put("scale", floats(scale, scale, scale));
		shape.put("right_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
		tag.put("transformation", shape);
		return tag;
	}

	private static ListTag floats(final float... values) {
		ListTag list = new ListTag();
		for (float value : values) {
			list.add(FloatTag.valueOf(value));
		}
		return list;
	}

	private static void put(final ServerLevel level, final EntityType<?> type, final CompoundTag tag, final double x, final double y, final double z) {
		Entity entity = EntityType.loadEntityRecursive(type, tag, level, EntitySpawnReason.LOAD, EntityProcessor.NOP);
		if (entity != null) {
			entity.snapTo(x, y, z, 0.0F, 0.0F);
			entity.setAttached(DevWorld.EXHIBIT, true);
			level.addFreshEntity(entity);
		}
	}
}
