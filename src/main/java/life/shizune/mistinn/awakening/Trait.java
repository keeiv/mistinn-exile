package life.shizune.mistinn.awakening;

import com.mojang.serialization.Codec;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.bow.HuntingBowItem;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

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
	AFTERSHOCK(2),
	/** 拆甲: blows in a row on one part loosen it. */
	UNRIVETER(3),
	/** 逐傷: a blow on a broken part gives breath back. */
	OPEN_WOUND(3),
	/** 震髓: full blows into the beast's own break it off. */
	MARROW_QUAKE(3),
	/** 回天: a parry with no breath left gives half of it back. */
	SECOND_WIND(4),
	/** 奪命: blows soon after a wound take some of the blood back. */
	RECLAIM(4),
	/** 棄守: a roll out of a charge keeps it. */
	CAST_OFF(4),
	/** 逆鱗: two parries in a row, unhurt between, charge the next heavy blow in full. */
	REVERSED_SCALE(5),
	/** 追獵: once a part breaks, light blows can be followed with a sidestep. */
	RELENTLESS(5),
	/** 斷山: a full blow that breaks a part brings the beast down. */
	MOUNTAIN_BREAKER(5);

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

	/** The same for this weapon: one that is never charged gets something else out of what is told of charges, and of parries, and a bow has its own reading of all of it. */
	public Component told(final ItemStack weapon) {
		if (HuntingBowItem.material(weapon) != null) {
			return Component.translatable("trait.mistinn." + this.id() + ".desc.bow");
		}
		return switch (this) {
			case ROOTED, BORROWED_FORCE, AFTERSHOCK, CAST_OFF, REVERSED_SCALE, EDGE_TURNER, SECOND_WIND, MARROW_QUAKE, MOUNTAIN_BREAKER, RECLAIM ->
				WeaponStyle.of(weapon) == WeaponStyle.DRAW ? Component.translatable("trait.mistinn." + this.id() + ".desc.longsword") : this.told();
			default -> this.told();
		};
	}

	/** The three to choose from at this step. */
	public static List<Trait> at(final int step) {
		return Arrays.stream(values()).filter(trait -> trait.step == step).toList();
	}
}
