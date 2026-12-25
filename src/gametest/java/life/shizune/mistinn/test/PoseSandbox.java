package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import life.shizune.mistinn.client.anim.Blow;
import life.shizune.mistinn.client.anim.Carry;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.client.anim.DrawPose;
import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.client.anim.WeaponSwings;
import life.shizune.mistinn.client.combat.ParryClient;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * 姿勢檢查: every pose a weapon puts the hunter in, measured on the model itself: a heavy blow, a light swing, a guard,
 * the way it is carried and the way it is taken in hand. Part of the combat test.
 */
@SuppressWarnings("UnstableApiUsage")
final class PoseSandbox {
	private PoseSandbox() {
	}

	/** Poses the hunter's model through every heavy blow, swing, guard, carry and draw, frame by frame: nothing sinks into the floor, and neither arm runs into the head or torso. */
	static void run(final ClientGameTestContext context, final TestSingleplayerContext world) {
		List<String> faults = new ArrayList<>();
		for (WeaponStyle style : WeaponStyle.values()) {
			world.getServer().runOnServer(server -> MistinnCombatTest.player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(style).get(WeaponMaterial.IRON))));
			// out of its place on the body first
			context.waitTicks(25);
			List<String> found = context.computeOnClient(mc -> {
				List<String> out = new ArrayList<>();
				for (int i = 0; i <= 14; i++) {
					float p = i / 14.0F;
					measure(mc, style + " charge", p, out, state -> state.setData(HeavyClient.KEY, new HeavyClient.Pose(HeavyClient.Phase.CHARGE, style, p, p, 0.0F)));
				}
				for (int i = 0; i <= 28; i++) {
					float p = i / 28.0F;
					measure(mc, style + " carried, walk to sprint", p, out, state -> state.setData(Carry.KEY, new Carry.State(style, 1.0F, p)));
					measure(mc, style + " strike", p, out, state -> state.setData(HeavyClient.KEY, new HeavyClient.Pose(HeavyClient.Phase.STRIKE, style, p, 1.0F, 0.0F)));
				}
				// a guard held, and then what each kind of blow met does to it
				for (int i = 0; i <= 30; i++) {
					float tick = i / 3.0F;
					measure(mc, style + " guard", tick, out, state -> state.setData(ParryClient.KEY, ParryClient.posed(ParryService.RAISED, tick, -1.0F)));
					for (int kind : new int[] {ParryService.PARRIED, ParryService.BLOCKED_BLOW}) {
						String met = kind == ParryService.PARRIED ? " guard, parried" : " guard, blocked";
						measure(mc, style + met, tick, out, state -> state.setData(ParryClient.KEY, ParryClient.posed(kind, tick + 3.0F, tick)));
					}
				}
				// each weapon taken from its place on the body, and hung up there again
				for (boolean away : new boolean[] {false, true}) {
					DrawPose.previewAway = away;
					for (int i = away ? 0 : -8; i < 20; i++) {
						float drawn = i < 0 ? i / 8.0F : i / 20.0F;
						DrawPose.preview = drawn;
						measure(mc, style + (away ? " hung up" : " drawn"), drawn, out, state -> { });
					}
				}
				DrawPose.preview = Float.NaN;
				DrawPose.previewAway = false;
				// every light swing of the branch's chain as well, and each setting out from the last one's follow-through
				for (int step = 0; step < WeaponSwings.steps(style); step++) {
					Clip clip = WeaponSwings.clip(style, step);
					Clip last = step == 0 ? null : WeaponSwings.clip(style, step - 1);
					float length = clip.number("length", 1.0F);
					for (int i = 1; i <= 40; i++) {
						float p = i / 41.0F;
						float taken = last == null ? 1.0F : Math.min(1.0F, p * length / 1.5F);
						Blow blow = new Blow(clip, p * length, last, style.swingTicks + 1.0F, taken, 1.0F, true, 0.0F, 1);
						measure(mc, style + " swing " + (step + 1), p, out, state -> state.setData(Blow.KEY, blow));
					}
				}
				return out;
			});
			faults.addAll(found);
		}
		world.getServer().runOnServer(server -> MistinnCombatTest.player(server).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
		MistinnCombatTest.check(faults.isEmpty(), "every heavy blow, swing, guard and carry stays clear of the floor, the head and the torso: " + faults);
	}

	/** A weapon changed for another is drawn, seen from outside: the hand goes for it empty, and that is what the hunter sees of it as well. */
	static void swapped(final ClientGameTestContext context, final TestSingleplayerContext world) {
		for (CameraType view : new CameraType[] {CameraType.THIRD_PERSON_BACK, CameraType.FIRST_PERSON}) {
			context.runOnClient(mc -> mc.options.setCameraType(view));
			take(context, world, WeaponStyle.SLASH, 20);
			MistinnCombatTest.check(hunter(context, state -> state.getData(DrawPose.KEY) == null), "a weapon held a while is carried");
			take(context, world, WeaponStyle.THRUST, 0);
			boolean emptied = false;
			boolean drawing = false;
			for (int tick = 0; tick < 6; tick++) {
				context.waitTick();
				drawing |= hunter(context, state -> state.getData(DrawPose.KEY) != null);
				emptied |= hunter(context, state -> state.rightHandItemState.isEmpty());
			}
			MistinnCombatTest.check(drawing, "a weapon just taken in hand is being drawn, " + view);
			MistinnCombatTest.check(emptied, "the hand goes for it empty, " + view);
			context.waitTicks(20);
			MistinnCombatTest.check(hunter(context, state -> state.getData(DrawPose.KEY) == null), "and then it is carried, " + view);
		}
		world.getServer().runOnServer(server -> MistinnCombatTest.player(server).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
		context.waitTicks(3);
	}

	private static void take(final ClientGameTestContext context, final TestSingleplayerContext world, final WeaponStyle style, final int ticks) {
		world.getServer().runOnServer(server -> MistinnCombatTest.player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(style).get(WeaponMaterial.IRON))));
		if (ticks > 0) {
			context.waitTicks(ticks);
		}
	}

	/** Something of the hunter as the picture has them now. */
	private static <T> T hunter(final ClientGameTestContext context, final Function<AvatarRenderState, T> asked) {
		return context.computeOnClient(mc -> asked.apply((AvatarRenderState) mc.getEntityRenderDispatcher().getRenderer(mc.player).createRenderState(mc.player, 1.0F)));
	}

	private static void measure(final Minecraft mc, final String what, final float p, final List<String> faults,
		final java.util.function.Consumer<net.minecraft.client.renderer.entity.state.LivingEntityRenderState> prepare) {
		List<ClipProbe.Box> boxes = ClipProbe.boxes(mc, mc.player, Vec3.ZERO, 0.0F, prepare, false, null, null);
		float lowest = Float.MAX_VALUE;
		for (ClipProbe.Box box : boxes) {
			lowest = Math.min(lowest, bottom(box));
		}
		ClipProbe.Box head = part(boxes, "/head");
		ClipProbe.Box body = part(boxes, "/body");
		float worst = 0.0F;
		String where = "";
		for (String arm : new String[] {"/right_arm", "/left_arm"}) {
			ClipProbe.Box box = part(boxes, arm);
			// the shoulder joint sits against the torso by build; elbow to hand must stay out of both
			ClipProbe.Box forearm = slice(box, 1.0F / 3.0F, 2.0F / 3.0F);
			ClipProbe.Box shoulder = slice(box, -2.0F / 3.0F, 1.0F / 3.0F);
			float[] depths = {ClipProbe.depth(forearm, head), ClipProbe.depth(forearm, body), ClipProbe.depth(shoulder, head)};
			String[] names = {" forearm in head", " forearm in body", " upper arm in head"};
			for (int i = 0; i < depths.length; i++) {
				if (depths[i] > worst) {
					worst = depths[i];
					where = arm + names[i];
				}
			}
		}
		System.out.println(String.format("HEAVY %s p=%.3f lowest %.3f worst %.3f %s", what, p, lowest, worst, where));
		if (lowest < -MistinnClipTest.TOLERANCE) {
			faults.add(String.format("%s p=%.2f sinks %.3f", what, p, lowest));
		}
		if (worst > MistinnClipTest.TOLERANCE) {
			faults.add(String.format("%s p=%.2f %s by %.3f", what, p, where, worst));
		}
	}

	/**
	 * Part of an arm's box along its length: the arm's cube runs from 2 px above the shoulder pivot to 10
	 * below, its local +y toward the hand. {@code shift} moves the centre by that share of the half length,
	 * {@code keep} is the share of the length kept: (1/3, 2/3) is elbow to hand, (-2/3, 1/3) the upper arm.
	 */
	private static ClipProbe.Box slice(final ClipProbe.Box box, final float shift, final float keep) {
		org.joml.Vector3f centre = new org.joml.Vector3f(box.axes()[1]).mul(box.half()[1] * shift).add(box.center());
		float[] half = box.half().clone();
		half[1] *= keep;
		return new ClipProbe.Box(box.path(), centre, box.axes(), half);
	}

	private static float bottom(final ClipProbe.Box box) {
		return box.center().y - (box.half()[0] * Math.abs(box.axes()[0].y) + box.half()[1] * Math.abs(box.axes()[1].y) + box.half()[2] * Math.abs(box.axes()[2].y));
	}

	private static ClipProbe.Box part(final List<ClipProbe.Box> boxes, final String path) {
		for (ClipProbe.Box box : boxes) {
			if (box.path().equals(path)) {
				return box;
			}
		}
		throw new AssertionError("no " + path + " among " + boxes.stream().map(ClipProbe.Box::path).toList());
	}
}
