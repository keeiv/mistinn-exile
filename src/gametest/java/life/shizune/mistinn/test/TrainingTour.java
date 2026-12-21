package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.client.station.StationTalkScreen;
import life.shizune.mistinn.client.training.StationAmbience;
import life.shizune.mistinn.client.training.TrainingClient;
import life.shizune.mistinn.station.StaffRole;
import life.shizune.mistinn.station.StationHand;
import life.shizune.mistinn.training.TrainingGround;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import static life.shizune.mistinn.test.MistinnTrainingTest.check;
import static life.shizune.mistinn.test.MistinnTrainingTest.has;
import static life.shizune.mistinn.test.MistinnTrainingTest.move;
import static life.shizune.mistinn.test.MistinnTrainingTest.server;

/** The training test's walk around the station: the overview from above, and the crew at their work. */
public final class TrainingTour {
	private TrainingTour() {
	}

	/** The station from the places it is meant to be seen from, HUD hidden, then back to the barracks. */
	static void overview(final ClientGameTestContext context) {
		double[][] views = {
			// camera x, y, z, then the point it looks at
			{0.5, 66.62, 26.5, -3.5, 68, 8.5},
			{17.5, 78.62, -34.5, 5.5, 84, -34.5},
			{-16, 80, -36, 6, 96, -34},
			{-58.5, 78.62, -88.5, -47.5, 79, -80.5},
			{-38.5, 92.62, -114.5, -26.5, 101.5, -129.5},
			{44, 124, 4, -4, 91, -44},
			{15.5, 66.62, -12.5, 6, 66, -38},
			{-5.5, 66.62, -6.5, 6, 64, -36},
			{20.5, 78.62, -54.5, 20.5, 79.5, -24},
			{9, 93, -8, 22, 77, -31},
			{43.5, 78.62, -20.5, 43, 78, -39},
			{31.5, 78.62, -69.5, 31.5, 79, -84},
			{-27.5, 78.62, -5.5, -26.5, 79, -21},
			{-27, 92.62, -112, -27, 93, -128},
			{-21, 66.62, 17, -8, 66, 16},
			{5.5, 66.62, 8.5, -8, 68, 7},
		};
		// held in the air for the shots: no gravity, so the hunter neither falls nor lands in the sea
		server(context, player -> player.setNoGravity(true));
		context.runOnClient(mc -> mc.gui.hud.toggle());
		try {
			for (int i = 0; i < views.length; i++) {
				double[] v = views[i];
				double dx = v[3] - v[0];
				double dy = v[4] - v[1];
				double dz = v[5] - v[2];
				float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
				float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
				server(context, player -> {
					player.teleportTo(player.level(), v[0], v[1] - player.getEyeHeight(), v[2], Set.of(), yaw, pitch, true);
					player.setDeltaMovement(Vec3.ZERO);
				});
				context.waitTicks(i == 0 ? 60 : 30);
				context.takeScreenshot("training-station-" + (i + 1));
			}
		} finally {
			context.runOnClient(mc -> mc.gui.hud.toggle());
			server(context, player -> {
				player.setNoGravity(false);
				move(player, TrainingGround.ENTRY);
			});
		}
	}

	/**
	 * The station is busy: everyone is at their post, Helm's first announcement has come over the
	 * speakers, the cook calls out to a hunter who comes near, and the dock hands are on the move.
	 */
	static void crewAtWork(final ClientGameTestContext context) {
		java.util.Set<StaffRole> posted = new java.util.HashSet<>();
		for (TrainingGround.Post post : TrainingGround.POSTS) {
			posted.add(post.role());
		}
		context.waitFor(mc -> mc.level.getEntitiesOfClass(StationHand.class, mc.player.getBoundingBox().inflate(256.0))
			.stream().map(StationHand::role).collect(java.util.stream.Collectors.toSet()).containsAll(posted), 400);
		context.waitFor(mc -> TrainingClient.lastBroadcast() == 0, 600);
		server(context, player -> {
			StationHand cook = player.level().getEntitiesOfClass(StationHand.class, player.getBoundingBox().inflate(256.0),
				h -> h.role() == StaffRole.COOK).getFirst();
			move(player, cook.blockPosition().relative(cook.getDirection(), 3));
		});
		context.waitFor(mc -> mc.level.getEntitiesOfClass(StationHand.class, mc.player.getBoundingBox().inflate(8.0),
			h -> h.role() == StaffRole.COOK && h.isCustomNameVisible() && h.getCustomName() != null
				&& h.getCustomName().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
				&& t.getKey().startsWith(StaffRole.COOK.key() + ".bark.")).size() == 1, 200);
		context.takeScreenshot("training-cook-bark");
		server(context, player -> {
			StationHand cook = player.level().getEntitiesOfClass(StationHand.class, player.getBoundingBox().inflate(8.0),
				h -> h.role() == StaffRole.COOK).getFirst();
			cook.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
			check(has(player, life.shizune.mistinn.registry.MistinnItems.FOODS.get(life.shizune.mistinn.food.StationFood.OFFAL_SOUP)), "the cook hands over the bowl of fish soup the greeting offers");
		});
		context.waitFor(mc -> mc.gui.screen() instanceof StationTalkScreen, 100);
		context.runOnClient(mc -> mc.gui.setScreen(null));
		int heard = context.computeOnClient(mc -> StationAmbience.played());
		// the hand may finish a whole round between two snapshots, so follow a loaded trip
		Carry carry = new Carry();
		for (int elapsed = 0; elapsed < 600 && (elapsed < 200 || !carry.moved); elapsed += 10) {
			context.waitTicks(10);
			server(context, player -> carry.observe(player.level().getEntitiesOfClass(StationHand.class, player.getBoundingBox().inflate(256.0),
				h -> h.role() == StaffRole.DOCK_WORKER_1).getFirst()));
		}
		check(context.computeOnClient(mc -> StationAmbience.played()) > heard, "by the mess the kitchen is heard at work");
		check(carry.moved, "the dock hand carries a barrel along the quay");
		server(context, player -> move(player, TrainingGround.ENTRY));
	}

	private static final class Carry {
		private Vec3 start = Vec3.ZERO;
		private boolean loaded;
		private boolean moved;

		void observe(final StationHand hand) {
			if (!hand.getMainHandItem().is(net.minecraft.world.item.Items.BARREL)) {
				this.loaded = false;
			} else if (!this.loaded) {
				this.start = hand.position();
				this.loaded = true;
			} else if (Math.hypot(hand.getX() - this.start.x, hand.getZ() - this.start.z) > 3.0) {
				this.moved = true;
			}
		}
	}
}
