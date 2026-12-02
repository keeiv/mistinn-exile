package life.shizune.mistinn.story;

import life.shizune.mistinn.keeper.Snuffer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import static life.shizune.mistinn.story.StoryAnchor.end;
import static life.shizune.mistinn.story.StorySaltRoad.ensureRoad;
import static life.shizune.mistinn.story.StoryService.active;
import static life.shizune.mistinn.story.StoryService.advanceTeam;
import static life.shizune.mistinn.story.StoryService.complete;
import static life.shizune.mistinn.story.StoryService.completed;
import static life.shizune.mistinn.story.StoryService.get;
import static life.shizune.mistinn.story.StoryService.places;
import static life.shizune.mistinn.story.StoryService.play;

/** What completes the story's other objectives: the radio mended, the delivery, the rest, the keeper down. */
public final class StoryObjectives {
	private StoryObjectives() {
	}

	/** A working radio was used. Before the first call, this is the call. Returns whether it was. */
	public static boolean radioMended(final ServerPlayer player) {
		StoryProgress progress = get(player);
		if (!active(player.level().getServer()) || progress == null || progress.step().ordinal() > StoryStep.RADIO.ordinal()) {
			return false;
		}
		play(player, advanceTeam(player, StoryStep.LIGHTHOUSE), StoryScript.FIRST_CALL, -1, StoryScript.LIGHTHOUSE.id());
		return true;
	}

	/** The salt block was put into a station's pod. Returns whether the story took it. */
	public static boolean deliver(final ServerPlayer player) {
		StoryProgress progress = get(player);
		MinecraftServer server = player.level().getServer();
		if (active(server) && progress != null && progress.step() == StoryStep.CHOOSE) {
			return end(player, StoryEnding.ANCHOR);
		}
		if (!active(server) || progress == null || progress.step() != StoryStep.DELIVER) {
			return false;
		}
		// one keeper leaves one salt block; a late hunter gets the same radio call without paying again
		boolean first = !completed(server, StoryStep.DELIVER);
		complete(server, StoryStep.DELIVER);
		finishDelivery(player);
		return first;
	}

	static void finishDelivery(final ServerPlayer player) {
		// nothing answers; the road is laid out now, for the night the bell is heard
		ensureRoad(player.level().getServer());
		play(player, advanceTeam(player, StoryStep.LISTEN), StoryScript.NO_ANSWER, -1, StoryScript.UNANSWERED.id());
	}

	/** The hunter rested at a golden bell. */
	public static void rested(final ServerPlayer player) {
		StoryProgress progress = get(player);
		if (progress != null && progress.step() == StoryStep.BELL) {
			advanceTeam(player, StoryStep.LAMP_ROOM);
		} else if (progress != null && progress.step() == StoryStep.BELL_REST) {
			advanceTeam(player, StoryStep.BELFRY);
		} else if (progress != null && progress.step() == StoryStep.WORKS_BELL) {
			advanceTeam(player, StoryStep.YARD);
		} else if (progress != null && progress.step() == StoryStep.ENDED) {
			StoryDeep.rested(player);
		}
	}

	/** A keeper fell: everyone near it who was after it sees its last moments, then moves on. */
	static void keeperDown(final Snuffer keeper) {
		if (!(keeper.level() instanceof ServerLevel level) || !active(level.getServer())) {
			return;
		}
		StoryPlaces places = places(level.getServer());
		if (level == level.getServer().overworld() && places != null
			&& keeper.distanceToSqr(Vec3.atCenterOf(places.lampRoom())) <= 48.0 * 48.0) {
			complete(level.getServer(), StoryStep.SNUFFER);
		}
		for (ServerPlayer player : level.players()) {
			StoryProgress progress = get(player);
			if (progress == null || player.distanceToSqr(keeper) > 64.0 * 64.0) {
				continue;
			}
			int step = progress.step().ordinal();
			// a hunter who climbed straight up (or found another lighthouse) still counts
			if (step >= StoryStep.LIGHTHOUSE.ordinal() && step <= StoryStep.SNUFFER.ordinal()) {
				play(player, advanceTeam(player, StoryStep.DELIVER), StoryScript.SNUFFER_END, keeper.getId(), "");
			}
		}
	}
}
