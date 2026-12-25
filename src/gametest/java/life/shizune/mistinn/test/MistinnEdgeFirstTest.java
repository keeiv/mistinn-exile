package life.shizune.mistinn.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import life.shizune.mistinn.client.anim.Blow;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.client.anim.WeaponSwings;
import life.shizune.mistinn.client.view.OwnBody;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 刀刃先到: every blow of a bladed branch is posed by the game's own code, as others see it and as its hunter does, and through
 * the stroke an edge has to face the way the weapon is going. The long sword and the scythe have one edge and no other will do;
 * a blade with two may lead with either, so long as it does not come flat. The long sword's thrusts have to go in point first.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnEdgeFirstTest implements FabricClientGameTest {
	private static final List<String> FLOWS = List.of("spirit_1", "spirit_2", "spirit_3", "whirl", "falter", "fade", "foresight", "iai", "iai_spirit", "thrust", "fall", "silk_fall");
	private static final float STEP = 1.0F / 16.0F;
	/** How far off its line the edge may be where the blade is fastest, and anywhere past half that speed. */
	private static final float FASTEST = 25.0F;
	private static final float ANYWHERE = 40.0F;
	/** How near its own tick a cut is at its fastest: any earlier and it is the weapon being raised. */
	private static final float NEAR = 1.2F;
	/** How far from straight ahead a thrust's blade may lie on its way in. */
	private static final float POINTED = 20.0F;
	/** How far off its line a two-edged blade may be where it is fastest: nearer its edge than its flat. */
	private static final float NOT_FLAT = 45.0F;

	/** How large a hunter is drawn. */
	private static final float SIZE = 0.9375F;

	/** The blade at one moment: a point two thirds up it, its tip, the way it runs, and the way its edge faces. */
	private record Blade(Vector3f middle, Vector3f tip, Vector3f along, Vector3f edge) {
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			List<String> wrong = context.computeOnClient(MistinnEdgeFirstTest::all);
			MistinnCombatTest.check(wrong.isEmpty(), "every blade meets what it hits with its edge: " + wrong);
		}
	}

	private static List<String> all(final Minecraft mc) {
		List<String> wrong = new ArrayList<>();
		for (WeaponStyle style : WeaponStyle.values()) {
			if (style == WeaponStyle.SMASH) {
				continue;
			}
			Matrix4f held = display(style);
			boolean sword = style == WeaponStyle.DRAW;
			boolean twoEdged = !sword && style != WeaponStyle.REAP;
			for (int step = 0; step < WeaponSwings.steps(style); step++) {
				blows(mc, style + " swing " + (step + 1), WeaponSwings.clip(style, step), held, twoEdged, sword, wrong);
			}
			if (!sword) {
				blows(mc, style + " heavy", HeavyClient.strikeClip(style), held, twoEdged, false, wrong);
				continue;
			}
			for (String flow : FLOWS) {
				blows(mc, flow, Clip.get("flow/" + flow), held, false, true, wrong);
			}
		}
		return wrong;
	}

	private static void blows(final Minecraft mc, final String name, final Clip clip, final Matrix4f held, final boolean twoEdged, final boolean thrusts,
		final List<String> wrong) {
		MistinnCombatTest.check(clip.number("cuts", 0.0F) >= 1.0F, name + " says when it cuts");
		for (int cut = 0; cut < clip.number("cuts", 0.0F); cut++) {
			for (boolean own : new boolean[] {false, true}) {
				String what = name + (own ? ", own eyes" : "");
				float at = clip.number("cut" + cut + "_at", 0.0F);
				boolean line = clip.flag("cut" + cut + "_line");
				if (line && !thrusts) {
					continue;
				}
				String fault = line ? thrust(mc, what, clip, at, held, own) : stroke(mc, what, clip, at, held, twoEdged, own);
				if (fault != null) {
					wrong.add(fault);
				}
			}
		}
	}

	private static String stroke(final Minecraft mc, final String what, final Clip clip, final float at, final Matrix4f held, final boolean twoEdged,
		final boolean own) {
		// through the hunter's own eyes the weapon is taken home out of view as soon as the cut is through
		float until = own ? Math.min(at + 2.4F, clip.number("own_from", at + 2.4F) - 2.0F * STEP) : at + 2.4F;
		int n = Math.round((until - at + 2.4F) / STEP);
		float[] speed = new float[n];
		float[] off = new float[n];
		int top = Math.round(2.4F / STEP);
		Blade before = blade(mc, clip, at - 2.4F - STEP, held, own);
		Blade now = blade(mc, clip, at - 2.4F, held, own);
		for (int i = 0; i < n; i++) {
			float tick = at - 2.4F + i * STEP;
			Blade after = blade(mc, clip, tick + STEP, held, own);
			Vector3f gone = new Vector3f(after.middle).sub(before.middle).div(2.0F * STEP);
			gone.sub(new Vector3f(now.along).mul(gone.dot(now.along)));
			speed[i] = gone.length();
			off[i] = speed[i] < 1.0E-4F ? 0.0F : gone.angle(now.edge) * Mth.RAD_TO_DEG;
			if (twoEdged) {
				off[i] = Math.min(off[i], 180.0F - off[i]);
			}
			if (Math.abs(tick - at) <= NEAR && speed[i] > speed[top]) {
				top = i;
			}
			before = now;
			now = after;
		}
		float worst = 0.0F;
		for (int way : new int[] {-1, 1}) {
			for (int i = top; i >= 0 && i < n && speed[i] > speed[top] / 2.0F; i += way) {
				worst = Math.max(worst, off[i]);
			}
		}
		String said = String.format(Locale.ROOT, "%s: %.0f off at its fastest, %.0f at worst", what, off[top], worst);
		System.out.println("EDGE " + said);
		return twoEdged ? off[top] > NOT_FLAT ? said : null : off[top] > FASTEST || worst > ANYWHERE ? said : null;
	}

	private static String thrust(final Minecraft mc, final String what, final Clip clip, final float at, final Matrix4f held, final boolean own) {
		Vector3f ahead = new Vector3f(0.0F, 0.0F, 1.0F);
		Blade in = blade(mc, clip, at, held, own);
		float furthest = 0.0F;
		float lies = in.along.angle(ahead);
		float worst = lies;
		for (float back = STEP; back <= 3.0F; back += STEP) {
			Blade was = blade(mc, clip, at - back, held, own);
			lies = Math.max(lies, was.along.angle(ahead));
			if (in.tip.z - was.tip.z > furthest) {
				furthest = in.tip.z - was.tip.z;
				worst = lies;
			}
		}
		String said = String.format(Locale.ROOT, "%s: goes in %.2f, lying %.0f off", what, furthest, worst * Mth.RAD_TO_DEG);
		System.out.println("EDGE " + said);
		return furthest < 0.8F || worst * Mth.RAD_TO_DEG > POINTED ? said : null;
	}

	private static Blade blade(final Minecraft mc, final Clip clip, final float tick, final Matrix4f held, final boolean own) {
		Blow blow = new Blow(clip, Mth.clamp(tick, 0.0F, clip.number("length", 1.0F)), null, 0.0F, 1.0F, 1.0F, false, 0.0F, 1);
		HumanoidRenderState[] posed = new HumanoidRenderState[1];
		ClipProbe.Box arm = ClipProbe.boxes(mc, mc.player, Vec3.ZERO, 0.0F, state -> {
			state.setData(Blow.KEY, blow);
			if (own) {
				state.setData(OwnBody.KEY, true);
			}
			posed[0] = (HumanoidRenderState) state;
			// the whole body goes round with the hips, which the renderer adds as it reads the hunter
			float hips = blow.hips(posed[0]);
			state.bodyRot += hips;
			state.yRot -= hips;
		}, false, null, null).stream().filter(box -> box.path().equals("/right_arm")).findFirst().orElseThrow();
		// the arm's own space again, from its box: the shoulder is four pixels up it from the middle, and one across
		Matrix4f hand = new Matrix4f().setColumn(0, new org.joml.Vector4f(arm.axes()[0], 0.0F)).setColumn(1, new org.joml.Vector4f(arm.axes()[1], 0.0F))
			.setColumn(2, new org.joml.Vector4f(arm.axes()[2], 0.0F)).setColumn(3, new org.joml.Vector4f(arm.center(), 1.0F))
			.scale(SIZE).translate((arm.half()[0] > 0.1F * SIZE ? 1.0F : 0.5F) / 16.0F, -4.0F / 16.0F, 0.0F);
		PoseStack stack = new PoseStack();
		stack.last().pose().set(hand);
		// as the game puts an item in a hand, and this mod turns it there
		stack.rotate(Axis.XP.rotationDegrees(-90.0F));
		stack.rotate(Axis.YP.rotationDegrees(180.0F));
		stack.translate(1.0F / 16.0F, 0.125F, -0.625F);
		blow.item(posed[0], stack);
		Matrix4f item = new Matrix4f(stack.last().pose()).mul(held);
		Vector3f tip = item.transformPosition(new Vector3f(1.0F, 1.0F, 0.5F));
		Vector3f along = item.transformDirection(new Vector3f(1.0F, 1.0F, 0.0F)).normalize();
		// the picture's upper left: the outside of the long sword's bow, and the side the scythe's blade stands out on
		Vector3f edge = item.transformDirection(new Vector3f(-1.0F, 1.0F, 0.0F)).normalize();
		return new Blade(item.transformPosition(new Vector3f(0.82F, 0.82F, 0.5F)), tip, along, edge);
	}

	/** The held model's own place in the hand. */
	private static Matrix4f display(final WeaponStyle style) {
		try (Reader in = new InputStreamReader(Objects.requireNonNull(MistinnEdgeFirstTest.class.getResourceAsStream("/assets/mistinn/models/item/iron_" + style.id + "_in_hand.json")),
			StandardCharsets.UTF_8)) {
			JsonObject place = JsonParser.parseReader(in).getAsJsonObject().getAsJsonObject("display").getAsJsonObject("thirdperson_righthand");
			Vector3f turn = three(place, "rotation").mul(Mth.DEG_TO_RAD);
			return new Matrix4f().translate(three(place, "translation").div(16.0F)).rotate(new Quaternionf().rotationXYZ(turn.x, turn.y, turn.z)).scale(three(place, "scale"))
				.translate(-0.5F, -0.5F, -0.5F);
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Vector3f three(final JsonObject place, final String name) {
		JsonArray of = place.getAsJsonArray(name);
		return new Vector3f(of.get(0).getAsFloat(), of.get(1).getAsFloat(), of.get(2).getAsFloat());
	}
}
