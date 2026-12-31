package life.shizune.mistinn.test;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Where a body really is as it is drawn, corner by corner, whatever its box says. */
public final class DrawnBody {
	private DrawnBody() {
	}

	/** One corner after another, in the place's own measure. */
	private static final class Corners implements VertexConsumer {
		private final List<Vec3> all = new ArrayList<>();
		private final Vec3 from;

		private Corners(final Vec3 from) {
			this.from = from;
		}

		@Override
		public VertexConsumer addVertex(final float x, final float y, final float z) {
			this.all.add(this.from.add(x, y, z));
			return this;
		}

		@Override
		public VertexConsumer setColor(final int r, final int g, final int b, final int a) {
			return this;
		}

		@Override
		public VertexConsumer setColor(final int color) {
			return this;
		}

		@Override
		public VertexConsumer setUv(final float u, final float v) {
			return this;
		}

		@Override
		public VertexConsumer setUv1(final int u, final int v) {
			return this;
		}

		@Override
		public VertexConsumer setUv2(final int u, final int v) {
			return this;
		}

		@Override
		public VertexConsumer setUv3(final float u, final float v) {
			return this;
		}

		@Override
		public VertexConsumer setNormal(final float x, final float y, final float z) {
			return this;
		}

		@Override
		public VertexConsumer setLineWidth(final float width) {
			return this;
		}
	}

	/** Every corner of a body as it would be drawn now, with the middle of each side as well. */
	@SuppressWarnings({"unchecked", "rawtypes"})
	public static List<Vec3> corners(final Minecraft mc, final Entity body) {
		EntityRenderState state = mc.getEntityRenderDispatcher().extractEntity(body, 1.0F);
		Vec3 origin = body.position();
		Corners into = new Corners(origin);
		InvocationHandler takes = new InvocationHandler() {
			@Override
			public Object invoke(final Object proxy, final java.lang.reflect.Method method, final Object[] with) throws Throwable {
				switch (method.getName()) {
					case "order" -> {
						return proxy;
					}
					case "submitModel" -> {
						if (method.isDefault()) {
							return InvocationHandler.invokeDefault(proxy, method, with);
						}
						Model model = (Model) with[0];
						model.setupAnim(with[1]);
						model.renderToBuffer((PoseStack) with[2], into, 0, 0, -1);
						return null;
					}
					case "submitCustomGeometry" -> {
						((SubmitNodeCollector.CustomGeometryRenderer) with[2]).render(((PoseStack) with[0]).last(), into);
						return null;
					}
					default -> {
						return method.isDefault() && !method.getName().equals("submitModelPart") && !method.getName().equals("submitCrumblingOverlay")
							? InvocationHandler.invokeDefault(proxy, method, with) : null;
					}
				}
			}
		};
		SubmitNodeCollector collector = (SubmitNodeCollector) Proxy.newProxyInstance(DrawnBody.class.getClassLoader(), new Class<?>[] {SubmitNodeCollector.class}, takes);
		mc.getEntityRenderDispatcher().submit(state, new CameraRenderState(), 0.0, 0.0, 0.0, new PoseStack(), collector);
		List<Vec3> all = into.all;
		List<Vec3> with = new ArrayList<>(all);
		for (int i = 0; i + 3 < all.size(); i += 4) {
			with.add(all.get(i).add(all.get(i + 2)).scale(0.5));
		}
		return with;
	}
}
