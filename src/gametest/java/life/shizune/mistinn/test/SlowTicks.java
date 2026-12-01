package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Looks over the server thread's shoulder while a tick runs: its stack is taken every millisecond, and a tick that runs
 * past {@link #SLOW} is written down with where those samples fell, so a rare long tick can be told apart from the rest.
 * Each sample is put under the innermost frame of the mod's own code on the stack, else under the game's frame it was
 * in, a few frames out from the top.
 */
public final class SlowTicks {
	/** A tick longer than this, in nanoseconds, is written down. */
	private static final long SLOW = 40_000_000L;
	private static final String OURS = "life.shizune.";

	private static volatile Thread server;
	private static volatile boolean ticking;
	private static final List<String> SAMPLES = new ArrayList<>();
	private static final List<String> FOUND = new ArrayList<>();
	private static Thread watcher;

	private SlowTicks() {
	}

	/** The server's tick begins (call from its own thread). */
	public static void begin() {
		server = Thread.currentThread();
		synchronized (SAMPLES) {
			SAMPLES.clear();
		}
		ticking = true;
		if (watcher == null) {
			watcher = new Thread(SlowTicks::watch, "mistinn slow tick watcher");
			watcher.setDaemon(true);
			watcher.start();
		}
	}

	/** The server's tick ends, having taken {@code nanos}. */
	public static void end(final long nanos, final String where) {
		ticking = false;
		if (nanos < SLOW) {
			return;
		}
		Map<String, Integer> count = new HashMap<>();
		int total;
		synchronized (SAMPLES) {
			total = SAMPLES.size();
			for (String frame : SAMPLES) {
				count.merge(frame, 1, Integer::sum);
			}
		}
		String top = count.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(6)
			.map(e -> e.getValue() + "x " + e.getKey()).collect(Collectors.joining("; "));
		synchronized (FOUND) {
			FOUND.add(String.format("%s: %.1f ms, %d samples: %s", where, nanos / 1e6, total, top));
		}
	}

	/** What was written down since the last call, and forgets it. */
	public static List<String> found() {
		synchronized (FOUND) {
			List<String> out = new ArrayList<>(FOUND);
			FOUND.clear();
			return out;
		}
	}

	private static void watch() {
		while (true) {
			Thread thread = server;
			if (ticking && thread != null) {
				String frame = place(thread.getStackTrace());
				synchronized (SAMPLES) {
					SAMPLES.add(frame);
				}
			}
			try {
				Thread.sleep(1);
			} catch (InterruptedException e) {
				return;
			}
		}
	}

	private static String place(final StackTraceElement[] stack) {
		for (StackTraceElement frame : stack) {
			if (frame.getClassName().startsWith(OURS) && !frame.getClassName().startsWith(OURS + "mistinn.test.")) {
				return frame.getClassName().substring(frame.getClassName().lastIndexOf('.') + 1) + "." + frame.getMethodName();
			}
		}
		// the game's own: named by the part of the tick it is in (what ServerLevel.tick or tickChildren called), and the
		// innermost frame in net.minecraft
		String inner = null;
		for (StackTraceElement frame : stack) {
			if (frame.getClassName().startsWith("net.minecraft.")) {
				inner = name(frame);
				break;
			}
		}
		String phase = null;
		for (int i = 1; i < stack.length; i++) {
			String method = stack[i].getMethodName();
			if ((stack[i].getClassName().endsWith("ServerLevel") && method.equals("tick")) || method.equals("tickChildren")) {
				phase = name(stack[i - 1]);
				break;
			}
		}
		return "mc:" + (phase == null ? "" : phase + " > ") + (inner == null ? (stack.length == 0 ? "?" : name(stack[0])) : inner);
	}

	private static String name(final StackTraceElement frame) {
		return frame.getClassName().substring(frame.getClassName().lastIndexOf('.') + 1) + "." + frame.getMethodName();
	}
}
