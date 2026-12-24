package life.shizune.mistinn.awakening;

import com.mojang.serialization.Codec;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** 特性: what a liberated weapon can be awakened to, three to choose from at each step and one of them kept. */
public enum Trait implements StringRepresentable {
	/** 截鋒: the blow after a parry breaks harder. */
	EDGE_TURNER(1),
	/** 掠影: a light blow after a slipped one lunges. */
	AFTERSTEP(1),
	/** 沉樁: a charge begun standing still holds against a shove. */
	ROOTED(1),
	/** 借勢: a charge after a parry begins half drawn. */
	BORROWED_FORCE(2),
	/** 游刃: a roll after a light blow costs half. */
	SLIP(2),
	/** 續震: a charge after a full one that landed is quicker. */
	AFTERSHOCK(2);

	public static final Codec<Trait> CODEC = StringRepresentable.fromEnum(Trait::values);
	public static final StreamCodec<io.netty.buffer.ByteBuf, Trait> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[i], Trait::ordinal);

	/** The step of the awakening it is chosen at, from one. */
	public final int step;

	Trait(final int step) {
		this.step = step;
	}

	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	@Override
	public String getSerializedName() {
		return this.id();
	}

	public Component title() {
		return Component.translatable("trait.mistinn." + this.id());
	}

	/** What it does, in a sentence. */
	public Component told() {
		return Component.translatable("trait.mistinn." + this.id() + ".desc");
	}

	/** The three to choose from at this step. */
	public static List<Trait> at(final int step) {
		return Arrays.stream(values()).filter(trait -> trait.step == step).toList();
	}
}
