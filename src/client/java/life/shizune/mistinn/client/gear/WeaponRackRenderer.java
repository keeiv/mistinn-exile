package life.shizune.mistinn.client.gear;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import life.shizune.mistinn.block.WeaponRackBlock;
import life.shizune.mistinn.block.WeaponRackBlockEntity;
import life.shizune.mistinn.weapon.Weapons;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The weapons standing in a rack: as large as on a hunter's back, their low end on the foot of it, leaned on its rail. */
public final class WeaponRackRenderer implements BlockEntityRenderer<WeaponRackBlockEntity, WeaponRackRenderer.State> {
	/** The middles of the three places between the pegs, from the left of whoever stands before it, in the block's pixels off its middle. */
	private static final float[] ACROSS = {-4.5F, 0.0F, 4.5F};
	/** The top of the foot, how far before the middle a weapon stands on it, and how far back it leans to touch the rail. */
	private static final float FOOT = 1.8F;
	private static final float BEFORE = 0.8F;
	private static final float LEAN = 10.5F;
	/** A little before one another, so that two broad heads side by side do not share a plane. */
	private static final float STEP = 0.35F;

	private final ItemModelResolver items;

	/** What there is to draw of one. */
	public static final class State extends BlockEntityRenderState {
		private Direction facing = Direction.NORTH;
		private final @Nullable Standing[] standing = new Standing[WeaponRackBlockEntity.PLACES];
	}

	private record Standing(ItemStackRenderState item, float size, boolean headUp, boolean framed) {
	}

	public WeaponRackRenderer(final BlockEntityRendererProvider.Context context) {
		this.items = context.itemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final WeaponRackBlockEntity rack, final State state, final float partialTicks, final Vec3 cameraPosition,
		final ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(rack, state, partialTicks, cameraPosition, breakProgress);
		state.facing = rack.getBlockState().getValue(WeaponRackBlock.FACING);
		List<ItemStack> weapons = rack.getItems();
		for (int i = 0; i < state.standing.length; i++) {
			ItemStack stack = weapons.get(i);
			if (stack.isEmpty()) {
				state.standing[i] = null;
				continue;
			}
			boolean ours = Weapons.profile(stack) != null;
			ItemStackRenderState item = new ItemStackRenderState();
			this.items.updateForTopItem(item, stack, ours ? ItemDisplayContext.NONE : ItemDisplayContext.FIXED, rack.getLevel(), null, i);
			state.standing[i] = new Standing(item, HungLayer.stood(stack), HungLayer.stoodHeadUp(stack), !ours);
		}
	}

	@Override
	public void submit(final State state, final PoseStack pose, final SubmitNodeCollector collector, final CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0.5F, 0.0F, 0.5F);
		// from here the rack looks at the viewer along z, and x runs from their left to their right
		pose.rotateDegrees(Axis.YP, -state.facing.toYRot());
		for (int i = 0; i < state.standing.length; i++) {
			Standing one = state.standing[i];
			if (one == null) {
				continue;
			}
			pose.pushPose();
			pose.translate(ACROSS[i] / 16.0F, FOOT / 16.0F, (BEFORE + (i == 1 ? STEP : 0.0F)) / 16.0F);
			pose.rotateDegrees(Axis.XP, -LEAN);
			pose.scale(one.size(), one.size(), one.size());
			pose.translate(0.0F, HungLayer.LENGTH / 32.0F, 0.0F);
			// a picture has its grip low on the left and its point high on the right
			pose.rotateDegrees(Axis.ZP, one.headUp() ? 45.0F : 225.0F);
			if (one.framed()) {
				pose.rotateDegrees(Axis.YP, 180.0F);
			}
			one.item().submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
		pose.popPose();
	}
}
