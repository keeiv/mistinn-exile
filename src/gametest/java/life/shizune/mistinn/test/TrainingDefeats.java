package life.shizune.mistinn.test;

import life.shizune.mistinn.training.TrainingLesson;
import life.shizune.mistinn.training.TrainingService;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

/** How MistinnTrainingTest brings a lesson's practice creatures down. */
final class TrainingDefeats {
	private TrainingDefeats() {
	}

	static void defeat(final ClientGameTestContext context, final TrainingLesson lesson, final String tag) {
		MistinnTrainingTest.server(context, player -> {
			net.minecraft.server.level.ServerLevel level = player.level();
			Mob mob = level.getEntitiesOfClass(Mob.class, new AABB(lesson.target).inflate(12), entity ->
				entity.entityTags().contains(tag)).getFirst();
			mob.hurtServer(level, level.damageSources().playerAttack(player), 200.0F);
			MistinnTrainingTest.check(!mob.isAlive(), "the training target was defeated");
		});
	}

	/**
	 * Brings the lesson's target down until the lesson moves on to {@code next}: a target struck in the moment it is put
	 * out, or before the hunter is counted at the lesson, does not count, so the next one is struck as the lesson puts it
	 * out again. Three tries; the last failure says where the hunter and the targets were.
	 */
	static void defeatInto(final ClientGameTestContext context, final TrainingLesson lesson, final String tag, final TrainingLesson next) {
		for (int tries = 0; tries < 3; tries++) {
			boolean[] out = new boolean[1];
			for (int wait = 0; wait < 40 && !out[0]; wait++) {
				MistinnTrainingTest.server(context, player -> out[0] = !player.level().getEntitiesOfClass(Mob.class, new AABB(lesson.target).inflate(12),
					e -> e.isAlive() && e.entityTags().contains(tag)).isEmpty());
				if (!out[0]) {
					context.waitTicks(5);
				}
			}
			defeat(context, lesson, tag);
			try {
				context.waitFor(mc -> mc.player != null && mc.player.getAttached(TrainingService.LESSON) == next, 60);
				return;
			} catch (AssertionError again) {
				// struck too soon: the lesson puts out another
			}
		}
		String[] where = new String[1];
		MistinnTrainingTest.server(context, player -> where[0] = "lesson " + player.getAttached(TrainingService.LESSON) + ", "
			+ Math.round(Math.sqrt(player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(lesson.target)))) + " blocks from the target, "
			+ player.level().getEntitiesOfClass(Mob.class, new AABB(lesson.target).inflate(12), e -> e.entityTags().contains(tag)).size() + " targets");
		throw new AssertionError("Did not reach the training lesson " + next.id + ": " + where[0]);
	}
}
