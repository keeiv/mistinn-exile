package life.shizune.mistinn.client.team;

import java.util.List;
import life.shizune.mistinn.team.TeamPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** The other hunters as the server last reported them: who, their colour, and where. */
public final class TeamClient {
	private static volatile List<TeamPayload.Member> members = List.of();
	/** Set by the test hook: what the server says is not taken while the hook's own hunters are shown. */
	private static volatile boolean held;

	private TeamClient() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(TeamPayload.TYPE, (payload, context) -> {
			if (!held) {
				members = List.copyOf(payload.members());
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> members = List.of());
	}

	/** Test hook: the other hunters as if the server had told of them, held until the hook is given none again. */
	public static void show(final List<TeamPayload.Member> others) {
		members = List.copyOf(others);
		held = !others.isEmpty();
	}

	public static List<TeamPayload.Member> members() {
		return members;
	}
}
