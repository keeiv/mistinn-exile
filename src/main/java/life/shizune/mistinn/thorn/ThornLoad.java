package life.shizune.mistinn.thorn;

import com.mojang.math.Transformation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** What it has carried off from hunters, spitted on the thorns of its back for them to look at. */
final class ThornLoad {
	/** A hand's breadth under the point of a thorn: to its left, up and ahead as it stands at rest, on the bone that has it. */
	private record Spike(String bone, float x, float y, float z) {
	}

	/** It goes when the one that has it goes, and a world that is left in between does not find it hanging there. */
	private static final class Hung extends Display.ItemDisplay {
		Hung(final ServerLevel level) {
			super(EntityTypes.ITEM_DISPLAY, level);
		}

		@Override
		public boolean shouldBeSaved() {
			return false;
		}
	}

	private static final List<Spike> SPIKES = List.of(new Spike("mane6", 0.0F, 7.3F, -5.7F), new Spike("mane4", 1.8F, 7.9F, -1.9F), new Spike("mane3", -1.7F, 8.9F, 2.6F),
		new Spike("mane5", 0.0F, 7.1F, -3.45F), new Spike("mane4", -1.8F, 7.9F, -1.9F), new Spike("mane3", 1.7F, 8.9F, 2.6F));
	private static final float LARGE = 1.35F;

	private final Thorncrown crown;
	private final List<Hung> hung = new ArrayList<>();

	ThornLoad(final Thorncrown crown) {
		this.crown = crown;
	}

	/** One of each kind of thing, as long as there is a thorn free. */
	void hangs(final ServerLevel level, final List<ItemStack> things) {
		for (ItemStack each : things) {
			if (this.hung.size() >= SPIKES.size() || each.isEmpty() || this.hung.stream().anyMatch(has -> ItemStack.isSameItem(has.getItemStack(), each))) {
				continue;
			}
			Hung shown = new Hung(level);
			shown.setItemStack(each.copyWithCount(1));
			shown.setItemTransform(ItemDisplayContext.FIXED);
			shown.setPosRotInterpolationDuration(2);
			shown.setViewRange(2.0F);
			shown.setTransformation(new Transformation(null, null, new Vector3f(LARGE, LARGE, LARGE), null));
			this.hung.add(shown);
			this.puts(this.hung.size() - 1);
			level.addFreshEntity(shown);
		}
	}

	int count() {
		return this.hung.size();
	}

	/** Whether any of it would still be there in a world that was left now. */
	boolean stays() {
		return this.hung.stream().anyMatch(Hung::shouldBeSaved);
	}

	void tick() {
		for (int i = 0; i < this.hung.size(); i++) {
			this.puts(i);
		}
	}

	private void puts(final int number) {
		Spike on = SPIKES.get(number);
		Vec3 at = this.crown.where(this.crown.body().pose.bones.find(on.bone), new Vector3f(on.x, on.y, on.z));
		this.hung.get(number).snapTo(at.x, at.y, at.z, Mth.wrapDegrees(this.crown.getYRot() + number * 57.0F), 0.0F);
	}

	void drops() {
		this.hung.forEach(Hung::discard);
		this.hung.clear();
	}
}
