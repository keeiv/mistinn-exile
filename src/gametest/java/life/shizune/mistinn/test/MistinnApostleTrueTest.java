package life.shizune.mistinn.test;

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
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.client.anim.WeaponSwings;
import life.shizune.mistinn.client.duel.DuelStage;
import life.shizune.mistinn.client.flow.ScabbardShape;
import life.shizune.mistinn.client.gear.HungLayer;
import life.shizune.mistinn.client.path.ApostleRenderState;
import life.shizune.mistinn.client.path.RustApostleRenderer;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.ApostleSilk;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * 3412 and the long sword, posed by the game's own code: every cut goes edge first when it lands, the blade follows its scabbard's line for as long as it is
 * in it and is nowhere else when the hand lets it go, it never leaves the fist, and its point is never under the floor. What was seen is written down for
 * pictures in flat colours.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnApostleTrueTest implements FabricClientGameTest {
	/** The middle of a fist, and a step of the measuring, in ticks. */
	private static final Vector3f FIST = new Vector3f(0.0F, -2.0F / 16.0F, 1.0F / 16.0F);
	private static final float STEP = 0.25F;
	private static final float OPENING = 130.0F;
	/** How far off its edge a cut may land, and how far off the scabbard's line the blade may be in it, in degrees. */
	private static final float EDGE = 40.0F;
	private static final float ALONG = 10.0F;
	/** How far the blade may shift as the hand lets it go or takes it, in blocks. */
	private static final float APART = 0.1F;
	private static final float UNDER = -0.06F;
	/** Everything they have a way of their own to do with it. */
	private static final List<ApostleMove> MOVES = List.of(ApostleMove.SWALLOW_CUT, ApostleMove.SPIRIT_STRING, ApostleMove.FADE_CUT, ApostleMove.FORESIGHT,
		ApostleMove.HELM_FALL, ApostleMove.STILL, ApostleMove.IAI_CUT, ApostleMove.RIPOSTE, ApostleMove.IAI, ApostleMove.DRAW, ApostleMove.GUARD, ApostleMove.FLICK,
		ApostleMove.SWAP, ApostleMove.TOW_WHEEL, ApostleMove.TOW_PASS, ApostleMove.TOW_RETURN);

	private record Moment(float tick, List<ClipProbe.Box> boxes, Matrix4f item, Matrix4f scabbard, boolean home) {
		Vector3f along() {
			return this.item.transformDirection(new Vector3f(1.0F, 1.0F, 0.0F)).normalize();
		}

		Vector3f at(final float far) {
			return this.item.transformPosition(new Vector3f(far, far, 0.5F));
		}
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
				RustApostle apostle = MistinnEntities.RUST_APOSTLE.create(server.overworld(), EntitySpawnReason.COMMAND);
				apostle.snapTo(hunter.getX() + 3.0, hunter.getY(), hunter.getZ(), 0.0F, 0.0F);
				apostle.setNoAi(true);
				server.overworld().addFreshEntity(apostle);
			});
			context.waitTicks(20);
			context.runOnClient(mc -> {
				RustApostle apostle = apostle(mc);
				RustApostleRenderer.previewStyle = WeaponStyle.DRAW;
				RustApostleRenderer.previewMove = ApostleMove.SWALLOW_CUT;
				Matrix4f[] model = new Matrix4f[1];
				ClipProbe.boxes(mc, apostle, Vec3.ZERO, 0.0F, state -> model[0] = HungLayer.model(((ApostleRenderState) state).rightHandItemState), false, null, null);
				for (ApostleMove move : MOVES) {
					List<Moment> all = new ArrayList<>();
					for (float t = 0.0F; t <= move.length; t += STEP) {
						RustApostleRenderer.previewMove = move;
						RustApostleRenderer.previewTicks = Math.min(t, move.length - 0.01F);
						all.add(at(mc, apostle, t, model[0]));
					}
					judge(wrong, move.id, move.hits, all);
					write("longsword-" + move.id, all);
				}
				RustApostleRenderer.previewMove = null;
				RustApostleRenderer.previewStyle = null;
				// a fight's opening, from where they go down over the hilt, and how they stand on the list
				for (String name : List.of("foe", "portrait")) {
					Clip clip = Clip.get("duel/apostle/" + name);
					float length = clip.number("length", 1.0F);
					List<Moment> all = new ArrayList<>();
					for (float t = name.equals("foe") ? OPENING : 0.0F; t <= length; t += STEP) {
						DuelStage.portrait(apostle, new DuelStage.Pose(clip, t, length, 0.0F, false, false));
						all.add(at(mc, apostle, t, model[0]));
					}
					judge(wrong, name, name.equals("foe") ? List.of(new ApostleMove.Hit((int) (169 - OPENING), 4.0, 140.0F, 0.0F, 0.0, 0.0)) : List.of(), all);
					write("longsword-" + name, all);
				}
				DuelStage.portrait(null, null);
			});
		}
		MistinnCombatTest.check(wrong.isEmpty(), "3412 handles the long sword true: " + wrong);
	}

	private static RustApostle apostle(final Minecraft mc) {
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (entity instanceof RustApostle apostle) {
				return apostle;
			}
		}
		throw new AssertionError("no apostle to be seen");
	}

	private static Moment at(final Minecraft mc, final RustApostle apostle, final float tick, final Matrix4f model) {
		ApostleRenderState[] seen = new ApostleRenderState[1];
		List<ClipProbe.Box> boxes = ClipProbe.boxes(mc, apostle, Vec3.ZERO, 0.0F, state -> seen[0] = (ApostleRenderState) state, false, null, null);
		ApostleRenderState state = seen[0];
		MistinnCombatTest.check(state.scabbard != null, "the scabbard is worn");
		ClipProbe.Box body = part(boxes, "/body");
		float size = body.half()[0] * 4.0F;
		Vector3f grip = new Matrix4f(model).invert().transformPosition(new Vector3f(FIST));
		Matrix4f scabbard = space(body, size).translate(0.0F, -6.0F / 16.0F, 0.0F).mul(ScabbardShape.sword(state.scabbard, grip, 1, false));
		boolean home = state.home();
		MistinnCombatTest.check(home == (state.scabbard.blade() != null) && home == state.rightHandItemState.isEmpty(), "the blade is in the hand or in the scabbard, not in both");
		if (home) {
			return new Moment(tick, boxes, scabbard, scabbard, true);
		}
		ClipProbe.Box arm = part(boxes, "/right_arm");
		PoseStack stack = new PoseStack();
		stack.last().pose().set(space(arm, size).translate((arm.half()[0] > 0.1F * size ? 1.0F : 0.5F) / 16.0F, -4.0F / 16.0F, 0.0F));
		stack.rotate(Axis.XP.rotationDegrees(-90.0F));
		stack.rotate(Axis.YP.rotationDegrees(180.0F));
		stack.translate(1.0F / 16.0F, 0.125F, -0.625F);
		WeaponSwings.turnInHand(stack, state.arm("item_x"), state.arm("item_roll"));
		WeaponSwings.within(stack, ScabbardShape.fit(state.rightHandItemState), state.sheath[ApostleRenderState.WITHIN]);
		return new Moment(tick, boxes, new Matrix4f(stack.last().pose()).mul(model), scabbard, false);
	}

	private static void judge(final List<String> wrong, final String id, final List<ApostleMove.Hit> hits, final List<Moment> all) {
		float low = 1.0F;
		float off = 0.0F;
		float apart = 0.0F;
		for (int i = 0; i < all.size(); i++) {
			Moment now = all.get(i);
			// high over the floor all through this one's turn, which a pose alone does not know
			boolean up = id.equals(ApostleMove.TOW_WHEEL.id) && now.tick > ApostleSilk.beat(ApostleMove.TOW_WHEEL).pull() && now.tick < ApostleSilk.down(ApostleMove.TOW_WHEEL);
			low = up ? low : Math.min(low, now.at(1.0F).y);
			if (i > 0 && now.home != all.get(i - 1).home) {
				Moment out = now.home ? all.get(i - 1) : now;
				apart = Math.max(apart, Math.max(out.at(0.3F).distance(new Moment(0.0F, List.of(), out.scabbard, out.scabbard, true).at(0.3F)),
					out.at(1.0F).distance(new Moment(0.0F, List.of(), out.scabbard, out.scabbard, true).at(1.0F))));
			}
			Moment in = new Moment(0.0F, List.of(), now.scabbard, now.scabbard, true);
			// its point is past the mouth, on the scabbard's own line
			Vector3f deep = now.at(1.0F).sub(in.at(0.45F));
			float down = deep.dot(in.along());
			if (!now.home && down > 0.15F && deep.sub(in.along().mul(down)).length() < 0.2F) {
				off = Math.max(off, in.along().angle(now.along()) * Mth.RAD_TO_DEG);
			}
		}
		say(wrong, low < UNDER, "%s: its point %.2f blocks over the floor at its lowest", id, low);
		say(wrong, off > ALONG, "%s: %.1f degrees off its scabbard while it is in it", id, off);
		say(wrong, apart > APART, "%s: %.2f blocks between the hand and the scabbard as it goes from one to the other", id, apart);
		for (ApostleMove.Hit hit : hits) {
			int i = Math.round(hit.tick() / STEP);
			float most = 0.0F;
			float faces = 0.0F;
			// the fastest of the cut, wherever within two ticks of its landing that is
			for (int k = i - 8; k <= i + 4; k++) {
				if (k < 1 || k >= all.size() - 1 || all.get(k).home) {
					continue;
				}
				Vector3f gone = all.get(k + 1).at(0.72F).sub(all.get(k - 1).at(0.72F));
				Vector3f along = all.get(k).along();
				gone.sub(along.mul(gone.dot(along)));
				if (gone.length() > most) {
					most = gone.length();
					faces = gone.angle(all.get(k).item.transformDirection(new Vector3f(-1.0F, 1.0F, 0.0F))) * Mth.RAD_TO_DEG;
				}
			}
			boolean thrust = hit.arc() < 40.0F;
			say(wrong, !thrust && faces > EDGE, "%s: its cut at %d goes %.2f blocks a tick, %.0f degrees off its edge", id, hit.tick(), most / (2.0F * STEP), faces);
		}
	}

	private static void say(final List<String> wrong, final boolean bad, final String how, final Object... with) {
		String said = String.format(Locale.ROOT, how, with);
		System.out.println("TACHI " + (bad ? "BAD " : "") + said);
		if (bad) {
			wrong.add(said);
		}
	}

	private static Matrix4f space(final ClipProbe.Box box, final float size) {
		return new Matrix4f().setColumn(0, new Vector4f(box.axes()[0], 0.0F)).setColumn(1, new Vector4f(box.axes()[1], 0.0F)).setColumn(2, new Vector4f(box.axes()[2], 0.0F))
			.setColumn(3, new Vector4f(box.center(), 1.0F)).scale(size);
	}

	private static ClipProbe.Box part(final List<ClipProbe.Box> boxes, final String path) {
		return boxes.stream().filter(box -> box.path().equals(path)).findFirst().orElseThrow();
	}

	private static void write(final String name, final List<Moment> all) {
		JsonArray out = new JsonArray();
		for (Moment now : all) {
			JsonObject one = new JsonObject();
			JsonArray boxes = new JsonArray();
			now.boxes.stream().filter(box -> !ClipProbe.overlay(box.path())).forEach(box -> boxes.add(box.json()));
			one.add("boxes", boxes);
			one.add("item", ClipProbe.floats(now.item.get(new float[16])));
			one.add("scabbard", ClipProbe.floats(now.scabbard.get(new float[16])));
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
