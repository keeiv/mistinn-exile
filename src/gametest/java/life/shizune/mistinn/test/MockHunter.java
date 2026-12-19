package life.shizune.mistinn.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;

/**
 * A stand-in hunter joined to the test's level the way a real one is, through the player list and over a connection
 * that goes nowhere, so whatever is sent to them is sent and dropped. The game's own helper for this is on its way
 * out; this keeps the tests that need a hunter in the world from going with it.
 */
final class MockHunter {
	private MockHunter() {
	}

	/** A new hunter in creative, placed in the test's level. */
	static ServerPlayer in(final GameTestHelper helper) {
		return in(helper, GameType.CREATIVE);
	}

	/** A new hunter in {@code mode}: survival for one a keeper is to count as a hunter in its room. */
	static ServerPlayer in(final GameTestHelper helper, final GameType mode) {
		return in(helper.getLevel(), mode);
	}

	/** A new hunter in {@code mode} in {@code level}, for a test with a world of its own (a client test's teammate). */
	static ServerPlayer in(final ServerLevel level, final GameType mode) {
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-mock-player"), false);
		ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation()) {
			@Override
			public GameType gameMode() {
				return mode;
			}
		};
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		// the channel only gives the connection somewhere to write; nothing reads it
		new EmbeddedChannel(connection);
		level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		// what it may do follows the mode too: a survival hunter is no longer untouchable, and is seen as an enemy
		mode.updatePlayerAbilities(player.getAbilities());
		player.onUpdateAbilities();
		return player;
	}
}
