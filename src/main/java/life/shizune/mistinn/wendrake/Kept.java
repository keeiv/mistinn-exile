package life.shizune.mistinn.wendrake;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;

/**
 * What a hunter keeps of their own wendrake, wherever it is: which one it is, where it was last known to be, whether it
 * is on its way to them, and what it was like when last looked at, so that one the world has lost can be found again.
 * {@code turn} goes up each time it has had to be: an older one that turns up after all is no longer theirs.
 */
public record Kept(UUID id, int turn, GlobalPos at, boolean coming, CompoundTag body) {
	private static final Codec<Kept> CODEC = RecordCodecBuilder.create(i -> i.group(
		UUIDUtil.CODEC.fieldOf("id").forGetter(Kept::id),
		Codec.INT.optionalFieldOf("turn", 0).forGetter(Kept::turn),
		GlobalPos.CODEC.fieldOf("at").forGetter(Kept::at),
		Codec.BOOL.optionalFieldOf("coming", false).forGetter(Kept::coming),
		CompoundTag.CODEC.fieldOf("body").forGetter(Kept::body)
	).apply(i, Kept::new));

	/** On the hunter, kept through their death: it is what the wendrake comes back by. */
	public static final AttachmentType<Kept> KEPT = AttachmentRegistry.create(Mistinn.id("wendrake"), builder -> builder.persistent(CODEC).copyOnDeath());

	Kept now(final GlobalPos where, final boolean onItsWay) {
		return new Kept(this.id, this.turn, where, onItsWay, this.body);
	}

	Kept looking(final CompoundTag like) {
		return new Kept(this.id, this.turn, this.at, this.coming, like);
	}
}
