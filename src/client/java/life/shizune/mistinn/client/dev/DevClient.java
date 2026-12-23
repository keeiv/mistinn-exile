package life.shizune.mistinn.client.dev;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.map.MinimapHud;
import life.shizune.mistinn.client.team.TeamHud;
import life.shizune.mistinn.dev.DevPayloads;
import life.shizune.mistinn.dev.DevRow;
import life.shizune.mistinn.dev.DevWorld;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The developer world on the client: what the server says there is, the key to its panel, and the inspector's lines. */
public final class DevClient implements HudElement {
	private static final int RECENT = 24;
	private static final List<DevRow> ROWS = new ArrayList<>();
	private static final Set<String> ON = new HashSet<>();
	/** The tools used last, latest first. */
	private static final LinkedHashSet<String> USED = new LinkedHashSet<>();
	private static List<Component> reading = List.of();
	private static KeyMapping key;

	private DevClient() {
	}

	public static void register(final KeyMapping.Category category) {
		key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mistinn.dev_panel", InputConstants.KEY_F8, category));
		DevWorld.clientHere = DevClient::here;
		ClientPlayNetworking.registerGlobalReceiver(DevPayloads.Rows.TYPE, (payload, context) -> {
			if (payload.first()) {
				ROWS.clear();
			}
			ROWS.addAll(payload.rows());
		});
		ClientPlayNetworking.registerGlobalReceiver(DevPayloads.State.TYPE, (payload, context) -> {
			ON.clear();
			ON.addAll(payload.on());
		});
		ClientPlayNetworking.registerGlobalReceiver(DevPayloads.Reading.TYPE, (payload, context) -> reading = payload.lines());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ROWS.clear();
			ON.clear();
			reading = List.of();
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (key.consumeClick()) {
				if (!here() || mc.gui.screen() != null || mc.player == null) {
					continue;
				}
				if (allowed(mc)) {
					mc.gui.setScreen(new DevScreen());
				} else {
					mc.player.sendOverlayMessage(Component.translatable("dev.mistinn.not_allowed"));
				}
			}
		});
		HudElementRegistry.addLast(Mistinn.id("dev_inspector"), new DevClient());
	}

	/** Whether this is the developer world: only it sends a catalogue. */
	public static boolean here() {
		return !ROWS.isEmpty();
	}

	/** Whether the server takes the panel's commands from this player: it only tells them of those they may use. */
	public static boolean allowed(final Minecraft mc) {
		return mc.player.connection.getCommands().getRoot().getChild("dev") != null;
	}

	static KeyMapping key() {
		return key;
	}

	static List<DevRow> rows() {
		return ROWS;
	}

	static boolean on(final DevRow row) {
		return ON.contains(row.key());
	}

	static List<DevRow> recent() {
		return USED.reversed().stream().flatMap(used -> ROWS.stream().filter(row -> row.key().equals(used))).toList();
	}

	static String command(final DevRow row, final int count) {
		return "dev " + row.page() + " " + (row.id().getNamespace().equals(Mistinn.MOD_ID) ? row.id().getPath() : row.id().toString()) + (count > 1 ? " " + count : "");
	}

	/** Uses a tool, as the command it is. */
	static void use(final DevRow row, final int count) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.player.connection.sendCommand(command(row, count));
			USED.remove(row.key());
			USED.add(row.key());
			while (USED.size() > RECENT) {
				USED.removeFirst();
			}
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		Screen screen = mc.gui.screen();
		if (reading.isEmpty() || mc.player == null || screen != null && !(screen instanceof DevScreen) || mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		int width = 0;
		for (Component line : reading) {
			width = Math.max(width, mc.font.width(line));
		}
		width = Math.min(width, g.guiWidth() / 2);
		int height = reading.size() * 10 + 6;
		int below = TeamHud.bottom(mc) + 4;
		// under the minimap and the teammates, or beside them when there is no room left below
		boolean fits = below + height <= g.guiHeight() - 4;
		int x = g.guiWidth() - width - 12 - (fits ? 0 : Math.max(MinimapHud.reserved(), TeamHud.reserved()));
		int y = Math.max(fits ? below : 4, (g.guiHeight() - height) / 2);
		g.fill(x, y, x + width + 8, y + height, 0xB0101418);
		g.fill(x, y, x + 1, y + height, DevScreen.EDGE);
		g.enableScissor(x, y, x + width + 6, y + height);
		int ty = y + 4;
		for (Component line : reading) {
			g.text(mc.font, line, x + 5, ty, DevScreen.TEXT, false);
			ty += 10;
		}
		g.disableScissor();
	}
}
