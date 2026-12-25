package life.shizune.mistinn.test;

import static life.shizune.mistinn.registry.MistinnItems.WEAPONS;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import life.shizune.mistinn.client.anim.Carry;
import life.shizune.mistinn.client.anim.DrawPose;
import life.shizune.mistinn.client.anim.WeaponSwings;
import life.shizune.mistinn.client.flow.ScabbardLayer;
import life.shizune.mistinn.client.flow.ScabbardShape;
import life.shizune.mistinn.client.gear.HungLayer;
import life.shizune.mistinn.gear.Hung.Place;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * 拔刀要真: every weapon and tool is posed by the game's own code while it is taken from its place and hung up again. It has to leave from exactly where it
 * hung, never jump, never go through the head of whoever draws it, and come to rest in the way it is carried; a long sword has to slide along its scabbard
 * until it is clear of it, and then go edge first. Asked for by name, it writes down what it saw for pictures in flat colours.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnDrawTrueTest implements FabricClientGameTest {
	/** How large a hunter is drawn. */
	private static final float SIZE = 0.9375F;
	private static final int STEPS = 96;
	/** The middle of a fist, and how far from it the grip may ever be, in blocks. */
	private static final Vector3f FIST = new Vector3f(0.0F, -2.0F / 16.0F, 1.0F / 16.0F);
	private static final float LOOSE = 3.5F / 16.0F;
	/** How far off its place a thing may be when the hand has it, in blocks and in degrees. */
	private static final float APART = 0.06F;
	private static final float TURNED = 4.0F;
	/** How far off the scabbard's own line the blade may lie while it is in it. */
	private static final float ALONG = 8.0F;
	/** The furthest the point may go in a hundredth of the way: anything further is a jump and no movement. */
	private static final float JUMP = 0.35F;
	/** The cut a long sword leaves its scabbard in is meant to be the fastest of it all: from here to there of the way, and up to this far. */
	private static final float CUT_FROM = 0.34F;
	private static final float CUT_TO = 0.5F;
	private static final float CUT = 0.5F;
	private static final float EDGE = 40.0F;

	/** One moment: the body's boxes, and the thing from its grip to its point with the way its edge faces. */
	private record Moment(List<ClipProbe.Box> boxes, Vector3f grip, Vector3f tip, Vector3f along, Vector3f edge, Matrix4f item, AvatarRenderState state, float loose) {
	}

	private static Map<String, Item> things() {
		Map<String, Item> all = new TreeMap<>();
		for (WeaponStyle style : WeaponStyle.values()) {
			all.put(style.id, WEAPONS.get(style).get(WeaponMaterial.IRON));
		}
		all.putAll(Map.of("axe", Items.IRON_AXE, "pickaxe", Items.IRON_PICKAXE, "sword", Items.IRON_SWORD, "bow", Items.BOW, "trident", Items.TRIDENT, "iron_spear", Items.IRON_SPEAR,
			"mace", Items.MACE, "crossbow", Items.CROSSBOW, "shovel", Items.IRON_SHOVEL));
		return all;
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		List<String> wrong = new ArrayList<>();
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = MistinnCombatTest.player(server);
				hunter.getInventory().clearContent();
				GridService.set(hunter, GridService.get(hunter).withScabbard(new ItemStack(MistinnItems.SCABBARDS.get(WeaponMaterial.IRON))));
			});
			things().forEach((name, item) -> {
				world.getServer().runOnServer(server -> MistinnCombatTest.player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item)));
				// what it is measured against is the way it is carried once it is out
				context.waitTicks(25);
				wrong.addAll(context.computeOnClient(mc -> judge(mc, name)));
			});
			context.runOnClient(mc -> {
				DrawPose.preview = Float.NaN;
				DrawPose.previewAway = false;
			});
		}
		MistinnCombatTest.check(wrong.isEmpty(), "everything is drawn and hung up true: " + wrong);
	}

	private static List<String> judge(final Minecraft mc, final String name) {
		List<String> wrong = new ArrayList<>();
		Moment carried = at(mc, Float.NaN, false);
		for (boolean away : new boolean[] {false, true}) {
			String what = name + (away ? " hung up" : " drawn");
			List<Moment> all = new ArrayList<>();
			for (int i = 0; i <= STEPS; i++) {
				all.add(at(mc, Math.min(0.999F, (float) i / STEPS), away));
			}
			Moment first = all.getFirst();
			Moment last = all.getLast();
			AvatarRenderState state = first.state;
			Place place = state.getData(DrawPose.KEY).place();
			if (!away) {
				Matrix4f hung = hung(mc, first, place);
				float turned = hung.transformDirection(HungLayer.point(mc.player.getMainHandItem())).normalize().angle(first.along) * Mth.RAD_TO_DEG;
				say(wrong, turned > TURNED, "%s: %.1f degrees off how it hung on %s", what, turned, place);
				// where it meets its own line in the hand, against where that hung
				float apart = hung.transformPosition(new Matrix4f(first.item).invert().transformPosition(new Vector3f(first.grip))).distance(first.grip);
				say(wrong, apart > APART, "%s: %.2f blocks off where it hung", what, apart);
			}
			float jump = 0.0F;
			int where = 0;
			float deep = 0.0F;
			for (int i = 1; i <= STEPS; i++) {
				float gone = all.get(i).tip.distance(all.get(i - 1).tip);
				boolean cut = !away && place == Place.SCABBARD && i > STEPS * CUT_FROM && i < STEPS * CUT_TO;
				if (cut && gone > CUT) {
					say(wrong, true, "%s: its cut goes %.2f blocks at once at %.2f", what, gone, (float) i / STEPS);
				}
				if (!cut && gone > jump) {
					jump = gone;
					where = i;
				}
				deep = Math.max(deep, inHead(all.get(i)));
			}
			float loose = 0.0F;
			for (Moment now : all) {
				loose = Math.max(loose, now.loose);
			}
			say(wrong, loose > LOOSE, "%s: its grip as far as %.2f blocks from the fist", what, loose);
			say(wrong, jump > JUMP, "%s: its point goes %.2f blocks at once at %.2f", what, jump, (float) where / STEPS);
			say(wrong, deep > 0.1F, "%s: %.2f blocks of it inside the head", what, deep);
			say(wrong, last.tip.distance(carried.tip) > 0.12F, "%s: %.2f blocks from how it is carried", what, last.tip.distance(carried.tip));
			if (place == Place.SCABBARD) {
				sword(wrong, what, all, away);
			}
			if (Boolean.parseBoolean(System.getProperty("mistinn.drawtrue.write", "true"))) {
				write(what.replace(' ', '-'), all);
			}
		}
		return wrong;
	}

	/** The long sword: along its scabbard while it is in it, edge first where it is fastest once it is out. */
	private static void sword(final List<String> wrong, final String what, final List<Moment> all, final boolean away) {
		float off = 0.0F;
		int top = 1;
		float fastest = 0.0F;
		for (int i = 0; i <= STEPS; i++) {
			Moment now = all.get(i);
			Matrix4f in = body(now).mul(ScabbardShape.sword(now.state.getData(ScabbardLayer.KEY), held(now), 1, false));
			Vector3f mouth = in.transformPosition(held(now).add(new Vector3f(1.0F, 1.0F, 0.0F).normalize(5.0F / 16.0F)));
			Vector3f line = in.transformDirection(new Vector3f(1.0F, 1.0F, 0.0F)).normalize();
			// its point is past the mouth, and still down the scabbard
			if (new Vector3f(now.tip).sub(mouth).dot(line) > 0.12F && i < STEPS * 0.41F) {
				off = Math.max(off, line.angle(now.along) * Mth.RAD_TO_DEG);
			}
			if (i > STEPS * 0.35F && i < STEPS * 0.55F && !away) {
				float speed = sweep(all, i).length();
				if (speed > fastest) {
					fastest = speed;
					top = i;
				}
			}
		}
		say(wrong, off > ALONG, "%s: %.1f degrees off its scabbard while it is in it", what, off);
		if (!away) {
			float edge = sweep(all, top).angle(all.get(top).edge) * Mth.RAD_TO_DEG;
			say(wrong, edge > EDGE, "%s: %.0f degrees off its edge where it is fastest, at %.2f", what, edge, (float) top / STEPS);
		}
	}

	private static Vector3f sweep(final List<Moment> all, final int i) {
		Moment now = all.get(i);
		Vector3f gone = middle(all.get(i + 1)).sub(middle(all.get(i - 1)));
		return gone.sub(new Vector3f(now.along).mul(gone.dot(now.along)));
	}

	private static Vector3f middle(final Moment now) {
		return new Vector3f(now.grip).lerp(now.tip, 0.66F);
	}

	private static void say(final List<String> wrong, final boolean bad, final String how, final Object... with) {
		String said = String.format(Locale.ROOT, how, with);
		System.out.println("DRAW " + (bad ? "BAD " : "") + said);
		if (bad) {
			wrong.add(said);
		}
	}

	/** Where the thing hangs, in the same space as the moment. */
	private static Matrix4f hung(final Minecraft mc, final Moment now, final Place place) {
		if (place == Place.SCABBARD) {
			return body(now).mul(ScabbardShape.sword(now.state.getData(ScabbardLayer.KEY), held(now), 1, false));
		}
		boolean back = place == Place.BACK || place == Place.BACK_OFF;
		return body(now).mul(HungLayer.placed(mc.player, mc.player.getMainHandItem(), place, now.state, back));
	}

	/** The point of the thing's model that a fist closes round. */
	private static Vector3f held(final Moment now) {
		return HungLayer.model(now.state.rightHandItemState).invert().transformPosition(new Vector3f(FIST));
	}

	/** The body's own space, from its box: the neck is six pixels up it from the middle. */
	private static Matrix4f body(final Moment now) {
		ClipProbe.Box box = part(now.boxes, "/body");
		return space(box).translate(0.0F, -6.0F / 16.0F, 0.0F);
	}

	private static Matrix4f space(final ClipProbe.Box box) {
		return new Matrix4f().setColumn(0, new Vector4f(box.axes()[0], 0.0F)).setColumn(1, new Vector4f(box.axes()[1], 0.0F)).setColumn(2, new Vector4f(box.axes()[2], 0.0F))
			.setColumn(3, new Vector4f(box.center(), 1.0F)).scale(SIZE);
	}

	private static ClipProbe.Box part(final List<ClipProbe.Box> boxes, final String path) {
		return boxes.stream().filter(box -> box.path().equals(path)).findFirst().orElseThrow();
	}

	/** How much of the thing's length is inside the head, in blocks. */
	private static float inHead(final Moment now) {
		ClipProbe.Box head = part(now.boxes, "/head");
		int in = 0;
		for (int i = 0; i <= 40; i++) {
			Vector3f from = new Vector3f(now.grip).lerp(now.tip, i / 40.0F).sub(head.center());
			boolean inside = true;
			for (int axis = 0; axis < 3; axis++) {
				inside &= Math.abs(from.dot(head.axes()[axis])) < head.half()[axis] - 0.03F;
			}
			in += inside ? 1 : 0;
		}
		return in / 40.0F * now.grip.distance(now.tip);
	}

	private static Moment at(final Minecraft mc, final float drawn, final boolean away) {
		DrawPose.preview = drawn;
		DrawPose.previewAway = away;
		AvatarRenderState[] posed = new AvatarRenderState[1];
		List<ClipProbe.Box> boxes = ClipProbe.boxes(mc, mc.player, Vec3.ZERO, 0.0F, state -> posed[0] = (AvatarRenderState) state, false, null, null);
		ClipProbe.Box arm = part(boxes, "/right_arm");
		PoseStack stack = new PoseStack();
		// the arm's own space again: the shoulder is four pixels up it from the middle, and one across
		stack.last().pose().set(space(arm).translate((arm.half()[0] > 0.1F * SIZE ? 1.0F : 0.5F) / 16.0F, -4.0F / 16.0F, 0.0F));
		// as the game puts an item in a hand, and this mod turns it there
		stack.rotate(Axis.XP.rotationDegrees(-90.0F));
		stack.rotate(Axis.YP.rotationDegrees(180.0F));
		stack.translate(1.0F / 16.0F, 0.125F, -0.625F);
		Vector3f fist = stack.last().pose().transformPosition(new Vector3f(FIST));
		if (!DrawPose.item(posed[0], stack)) {
			WeaponSwings.turnInHand(stack, Carry.grip(posed[0]));
		}
		Vector3f held = stack.last().pose().transformPosition(new Vector3f(FIST)).sub(fist);
		Matrix4f item = new Matrix4f(stack.last().pose()).mul(HungLayer.model(posed[0].rightHandItemState));
		boolean trident = mc.player.getMainHandItem().is(Items.TRIDENT);
		Vector3f grip = item.transformPosition(trident ? new Vector3f(0.0F, 1.2F, 0.0F) : corner(0.2F));
		Vector3f tip = item.transformPosition(trident ? new Vector3f(0.0F, -0.2F, 0.0F) : corner(1.0F));
		Vector3f along = new Vector3f(tip).sub(grip).normalize();
		// a haft may run through the fist, but not leave it
		float through = Mth.clamp(held.dot(along), -0.5F, 0.0F);
		float loose = held.sub(new Vector3f(along).mul(through)).length();
		return new Moment(boxes, grip, tip, along, item.transformDirection(new Vector3f(-1.0F, 1.0F, 0.0F)).normalize(), item, posed[0], loose);
	}

	/** Along a picture from its lower left to its upper right. */
	private static Vector3f corner(final float far) {
		return new Vector3f(far, far, 0.5F);
	}

	private static void write(final String name, final List<Moment> all) {
		JsonArray out = new JsonArray();
		for (Moment now : all) {
			JsonObject one = new JsonObject();
			JsonArray boxes = new JsonArray();
			now.boxes.stream().filter(box -> !ClipProbe.overlay(box.path())).forEach(box -> boxes.add(box.json()));
			one.add("boxes", boxes);
			JsonArray item = new JsonArray();
			float[] all16 = now.item.get(new float[16]);
			for (float each : all16) {
				item.add(each);
			}
			one.add("item", item);
			if (now.state.getData(ScabbardLayer.KEY) != null) {
				JsonArray scabbard = new JsonArray();
				for (float each : body(now).mul(ScabbardShape.sword(now.state.getData(ScabbardLayer.KEY), held(now), 1, false)).get(new float[16])) {
					scabbard.add(each);
				}
				one.add("scabbard", scabbard);
			}
			out.add(one);
		}
		try {
			Files.createDirectories(Path.of("drawtrue"));
			Files.writeString(Path.of("drawtrue", name + ".json"), out.toString());
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}
}
