package life.shizune.mistinn.gear;

import life.shizune.mistinn.elite.Gloomfed;
import life.shizune.mistinn.registry.MistinnItems;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.CampfireBlock;

/**
 * How bright a light something carries is: a lantern, a torch or a flare in either hand gives what it would set down, a
 * flare as bright as anything and the lantern on a staff a little less, and anything on fire burns bright. A torch held
 * under water goes out; a lantern does not. The same on both sides: the client lights the ground with it, and the server
 * knows a lit hunter can be seen from afar in the dark.
 */
public final class CarriedLight {
	/** A flare burns as bright as anything; the lantern on a staff a little less; fire as bright as a flare. */
	public static final int FLARE = 15;
	public static final int LANTERN_STAFF = 13;
	public static final int FIRE = 15;

	private CarriedLight() {
	}

	/** How bright a thing gives light when carried: the light it would give set down (0 for none). */
	public static int bright(final ItemStack stack, final boolean underWater) {
		if (stack.isEmpty()) {
			return 0;
		}
		if (stack.is(MistinnItems.FLARE)) {
			return FLARE;
		}
		if (stack.is(MistinnItems.LANTERN_STAFF)) {
			return LANTERN_STAFF;
		}
		if (stack.is(Items.LAVA_BUCKET)) {
			return underWater ? 0 : FIRE;
		}
		if (stack.getItem() instanceof BlockItem item) {
			// a flame in the open goes out under water; a lantern's is behind glass
			if (underWater && (item.getBlock() instanceof BaseTorchBlock || item.getBlock() instanceof CampfireBlock)) {
				return 0;
			}
			return item.getBlock().defaultBlockState().getLightEmission();
		}
		return 0;
	}

	/** How bright the light a thing carries shines: as it burns, unless something near is drinking it ({@link Gloomfed}). */
	public static int bright(final Entity entity) {
		return Gloomfed.left(entity, burning(entity));
	}

	/** How bright the light a thing carries burns: in either hand, lying on the ground, in flight, or on fire. */
	public static int burning(final Entity entity) {
		if (entity.isOnFire() && !entity.isInWater()) {
			return FIRE;
		}
		boolean underWater = entity.isUnderWater();
		if (entity instanceof LivingEntity living) {
			return Math.max(bright(living.getMainHandItem(), underWater), bright(living.getOffhandItem(), underWater));
		}
		if (entity instanceof ItemEntity item) {
			return bright(item.getItem(), underWater);
		}
		if (entity instanceof ItemSupplier thrown) {
			return bright(thrown.getItem(), underWater);
		}
		return 0;
	}
}
