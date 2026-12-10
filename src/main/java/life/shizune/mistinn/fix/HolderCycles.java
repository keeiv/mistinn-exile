package life.shizune.mistinn.fix;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import org.slf4j.Logger;

/**
 * Guards a compile that follows registry references into itself (MC-313752). A material rule or condition that names
 * itself, directly or through others, made vanilla recurse until the stack ran out and took chunk generation down with
 * it; here the reference that closes the loop compiles to the given stand-in instead, and the pack is named in the log
 * once per entry. The guard is a stack of the references being compiled on this thread, not a set of those already
 * seen: a rule may name the same other rule twice in one sequence, and that is no loop.
 */
public final class HolderCycles {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final ThreadLocal<List<Holder<?>>> COMPILING = ThreadLocal.withInitial(ArrayList::new);
	private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

	private HolderCycles() {
	}

	/** Compiles through the reference unless it is already being compiled further up, in which case the stand-in; kind names it in the log. */
	public static <T> T compile(final String kind, final Holder<?> holder, final Supplier<T> compile, final Supplier<T> standIn) {
		List<Holder<?>> compiling = COMPILING.get();
		for (Holder<?> open : compiling) {
			if (open == holder) {
				report(kind, holder, compiling);
				return standIn.get();
			}
		}
		compiling.add(holder);
		try {
			return compile.get();
		} finally {
			compiling.removeLast();
		}
	}

	/** Whether this thread is part-way through any guarded compile; for tests. */
	public static boolean idle() {
		return COMPILING.get().isEmpty();
	}

	private static void report(final String kind, final Holder<?> holder, final List<Holder<?>> compiling) {
		String name = holder.getRegisteredName();
		if (!REPORTED.add(kind + " " + name)) {
			return;
		}
		StringBuilder loop = new StringBuilder();
		boolean in = false;
		for (Holder<?> open : compiling) {
			in |= open == holder;
			if (in) {
				loop.append(open.getRegisteredName()).append(" -> ");
			}
		}
		LOGGER.error("Material {} {} refers back to itself ({}{}); the loop is cut there", kind, name, loop, name);
	}
}
