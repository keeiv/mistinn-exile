package life.shizune.mistinn.dev;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/**
 * One line of the developer panel, as both sides know it.
 *
 * <ul>
 *   <li>{@code page}: the page it is on</li>
 *   <li>{@code id}: what it is called in a command</li>
 *   <li>{@code title}: what it is called on the panel</li>
 *   <li>{@code note}: a few words more, or nothing</li>
 *   <li>{@code icon}: the item drawn beside it, or an empty string</li>
 *   <li>{@code turns}: whether it is a switch, which stands on or off</li>
 *   <li>{@code fresh}: whether the world had not met it before the mod last changed</li>
 * </ul>
 */
public record DevRow(String page, Identifier id, Component title, Component note, String icon, boolean turns, boolean fresh) {
	public static final StreamCodec<RegistryFriendlyByteBuf, DevRow> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.STRING_UTF8, DevRow::page,
		Identifier.STREAM_CODEC, DevRow::id,
		ComponentSerialization.STREAM_CODEC, DevRow::title,
		ComponentSerialization.STREAM_CODEC, DevRow::note,
		ByteBufCodecs.STRING_UTF8, DevRow::icon,
		ByteBufCodecs.BOOL, DevRow::turns,
		ByteBufCodecs.BOOL, DevRow::fresh,
		DevRow::new
	);

	/** The page and the id together: no two lines share it. */
	public String key() {
		return this.page + "/" + this.id;
	}

	DevRow fresh(final boolean now) {
		return new DevRow(this.page, this.id, this.title, this.note, this.icon, this.turns, now);
	}
}
