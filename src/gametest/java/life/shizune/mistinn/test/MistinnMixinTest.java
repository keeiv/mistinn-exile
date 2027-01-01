package life.shizune.mistinn.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

/**
 * Every hook into the game, put in at once. A hook is otherwise only put in when the class it goes into is first used, so
 * one the game has grown away from lies still until somebody opens that screen or meets that creature, and then brings
 * the game down.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnMixinTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		List<String> broken = new ArrayList<>();
		int whole = 0;
		for (String target : targets()) {
			try {
				Class.forName(target, false, getClass().getClassLoader());
				whole++;
			} catch (Throwable error) {
				Throwable why = error;
				while (why.getCause() != null) {
					why = why.getCause();
				}
				broken.add(target + ": " + why.getMessage());
			}
		}
		broken.forEach(each -> System.out.println("[mistinn mixin] broken: " + each));
		if (whole == 0 || !broken.isEmpty()) {
			throw new AssertionError(broken.size() + " hooks do not go in any more, and " + whole + " classes are whole");
		}
		System.out.println("[mistinn mixin] every hook goes in: " + whole + " classes");
	}

	/** Every class the mod hooks into, as its hooks' own files have it. */
	private static Set<String> targets() {
		Set<String> targets = new TreeSet<>();
		for (String list : List.of("mistinn.mixins.json", "mistinn.client.mixins.json")) {
			JsonObject config = JsonParser.parseString(new String(read(list), StandardCharsets.UTF_8)).getAsJsonObject();
			for (String side : List.of("mixins", "client")) {
				if (config.has(side)) {
					config.getAsJsonArray(side).forEach(each -> targets.addAll(named(config.get("package").getAsString() + "." + each.getAsString())));
				}
			}
		}
		return targets;
	}

	private static Set<String> named(final String hook) {
		ClassNode node = new ClassNode();
		new ClassReader(read(hook.replace('.', '/') + ".class")).accept(node, ClassReader.SKIP_CODE);
		Set<String> named = new TreeSet<>();
		for (AnnotationNode note : node.invisibleAnnotations) {
			for (int i = 0; note.desc.endsWith("/Mixin;") && i < note.values.size(); i += 2) {
				if (note.values.get(i + 1) instanceof List<?> classes) {
					classes.forEach(each -> named.add(each instanceof Type type ? type.getClassName() : each.toString().replace('/', '.')));
				}
			}
		}
		return named;
	}

	private static byte[] read(final String file) {
		try (InputStream in = MistinnMixinTest.class.getClassLoader().getResourceAsStream(file)) {
			return in.readAllBytes();
		} catch (IOException error) {
			throw new UncheckedIOException(error);
		}
	}
}
