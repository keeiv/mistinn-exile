package life.shizune.mistinn.client.bow;

import com.mojang.serialization.MapCodec;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.comrade.Comrade;
import life.shizune.mistinn.weapon.bow.BowDraw;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** {@code mistinn:bow_draw}: how far a hunting bow is drawn, in ticks of an ordinary draw, whoever draws it and however quickly. */
public record BowDrawProperty() implements RangeSelectItemModelProperty {
	private static final MapCodec<BowDrawProperty> CODEC = MapCodec.unit(new BowDrawProperty());

	public static void register() {
		RangeSelectItemModelProperties.ID_MAPPER.put(Mistinn.id("bow_draw"), CODEC);
	}

	@Override
	public float get(final ItemStack stack, final @Nullable ClientLevel level, final @Nullable ItemOwner owner, final int seed) {
		if (owner != null && owner.asLivingEntity() instanceof Comrade ally) {
			return ally.drawn;
		}
		if (owner == null || !(owner.asLivingEntity() instanceof Player hunter)) {
			return 0.0F;
		}
		BowVolleyClient.Pose volley = hunter.getMainHandItem() == stack ? BowVolleyClient.sample(hunter.getId()) : null;
		return volley != null ? volley.drawn() : hunter.getUseItem() == stack ? BowDraw.drawn(hunter, 0.0F) : 0.0F;
	}

	@Override
	public MapCodec<BowDrawProperty> type() {
		return CODEC;
	}
}
