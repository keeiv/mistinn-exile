package life.shizune.mistinn.dev;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * Every tool of the developer world, page by page. A page is filled by whoever knows its subject ({@link #page}), from the
 * registries and the systems' own lists wherever there is one; the panel, the {@code /dev} command and the galleries all read
 * it from here. A system that wants a tool adds one line to its page, and an expansion can add pages of its own.
 */
public final class DevCatalog {
	public static final String PLACES = "places";
	public static final String CREATURES = "creatures";
	public static final String ITEMS = "items";
	public static final String BUILDS = "builds";
	public static final String EVENTS = "events";
	public static final String STORY = "story";
	public static final String LATE = "late";
	public static final String HUNTER = "hunter";
	public static final String SKILLS = "skills";
	public static final String DEEDS = "deeds";
	public static final String WORLD = "world";

	/** What a tool does; what it returns is said to whoever used it. */
	@FunctionalInterface
	public interface Action {
		@Nullable Component run(ServerPlayer player, int count);
	}

	/** A tool: its line on the panel, what it does, and for a switch, whether it is on for this player. */
	public record Tool(DevRow row, Action action, @Nullable Predicate<ServerPlayer> on) {
	}

	/** Fills a page. */
	@FunctionalInterface
	public interface Filler {
		void fill(MinecraftServer server, Page page);
	}

	/** A page being filled. */
	public static final class Page {
		private final String name;
		private final Map<String, Tool> tools;

		private Page(final String name, final Map<String, Tool> tools) {
			this.name = name;
			this.tools = tools;
		}

		public void add(final Identifier id, final Component title, final Component note, final String icon, final Action action) {
			this.put(new Tool(new DevRow(this.name, id, title, note, icon, false, false), action, null));
		}

		/** A tool named by the panel's own words: {@code dev.mistinn.tool.<id>} and, for its note, {@code dev.mistinn.tool.<id>.note}. */
		public void add(final String id, final Action action) {
			this.add(Mistinn.id(id), words(id), note(id), "", action);
		}

		/** The same, for a tool with a title of its own already. */
		public void add(final String id, final Component title, final Action action) {
			this.add(Mistinn.id(id), title, Component.empty(), "", action);
		}

		/** A switch. */
		public void turn(final String id, final Component title, final Predicate<ServerPlayer> on, final Action action) {
			this.put(new Tool(new DevRow(this.name, Mistinn.id(id), title, note(id), "", true, false), action, on));
		}

		public void turn(final String id, final Predicate<ServerPlayer> on, final Action action) {
			this.turn(id, words(id), on, action);
		}

		private void put(final Tool tool) {
			this.tools.put(tool.row().key(), tool);
		}
	}

	private static final Map<String, List<Filler>> PAGES = new LinkedHashMap<>();
	private static @Nullable Map<String, Tool> built;

	private DevCatalog() {
	}

	/** Adds to a page, which is made if there is none of the name yet. */
	public static void page(final String name, final Filler filler) {
		PAGES.computeIfAbsent(name, n -> new ArrayList<>()).add(filler);
		built = null;
	}

	static {
		DevPlaces.fill();
		DevContent.fill();
		DevEvents.fill();
		DevLate.fill();
		DevHunter.fill();
		DevScene.fill();
	}

	static MutableComponent words(final String id) {
		return Component.translatableWithFallback("dev.mistinn.tool." + id, id);
	}

	static MutableComponent note(final String id) {
		return Component.translatableWithFallback("dev.mistinn.tool." + id + ".note", "");
	}

	/** A line said back to the developer. */
	static MutableComponent said(final String key, final Object... with) {
		return Component.translatable("dev.mistinn.said." + key, with);
	}

	/** What went wrong, in the same voice. */
	static MutableComponent failed(final String key, final Object... with) {
		return said(key, with).withStyle(ChatFormatting.RED);
	}

	/** The name spaces whose content is shown: the mod's own, and that of every mod built on it. */
	public static Set<String> spaces() {
		Set<String> spaces = new HashSet<>();
		spaces.add(Mistinn.MOD_ID);
		for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
			for (ModDependency needs : mod.getMetadata().getDependencies()) {
				if (needs.getKind() == ModDependency.Kind.DEPENDS && needs.getModId().equals(Mistinn.MOD_ID)) {
					spaces.add(mod.getMetadata().getId());
				}
			}
		}
		return spaces;
	}

	private static Map<String, Tool> tools(final MinecraftServer server) {
		Map<String, Tool> tools = built;
		if (tools == null) {
			tools = new LinkedHashMap<>();
			for (Map.Entry<String, List<Filler>> page : PAGES.entrySet()) {
				for (Filler filler : page.getValue()) {
					filler.fill(server, new Page(page.getKey(), tools));
				}
			}
			built = tools;
		}
		return tools;
	}

	public static Collection<Tool> all(final MinecraftServer server) {
		return tools(server).values();
	}

	public static Set<String> pages() {
		return PAGES.keySet();
	}

	/** The tool of this name on this page; the mod's own may be asked for without its name space. */
	public static @Nullable Tool find(final MinecraftServer server, final String page, final Identifier id) {
		Tool tool = tools(server).get(page + "/" + id);
		return tool != null ? tool : tools(server).get(page + "/" + Mistinn.id(id.getPath()));
	}

	/** Uses a tool and says what came of it. One that breaks says so, with its error in the log: that is what this world is for. */
	public static boolean use(final ServerPlayer player, final Tool tool, final int count) {
		Component said;
		boolean worked = true;
		try {
			said = tool.action().run(player, count);
		} catch (RuntimeException error) {
			Mistinn.LOGGER.error("Developer tool {} broke", tool.row().key(), error);
			said = failed("broke", tool.row().title(), String.valueOf(error));
			worked = false;
		}
		if (said != null) {
			player.sendSystemMessage(said);
		}
		if (!player.hasDisconnected()) {
			DevPayloads.sendState(player);
		}
		return worked;
	}

	static void forget() {
		built = null;
	}
}
