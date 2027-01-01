package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Looks over a thread's shoulder while it does one round of its work (a server tick, a client frame): its stack is
 * taken every millisecond, and a round that runs past its limit is written down with where those samples fell, so a
 * rare long one can be told apart from the rest. Each sample is put under the innermost frame of the mod's own code on
 * the stack, else under the part of the round the game was in and the game's innermost frame.
 */
public final class SlowTicks {
	/** The server's ticks, written down past 40 ms. */
	public static final SlowTicks SERVER = new SlowTicks(40_000_000L, "tick");
	/** The client's frames, written down past 60 ms ({@code -Dmistinn.slowframe} for another limit). */
	public static final SlowTicks FRAMES = new SlowTicks(Long.getLong("mistinn.slowframe", 60L) * 1_000_000L, "frame");
	/** Where a frame only waits: for the next one's turn, or for the test. */
	private static final String IDLE = "";

	private static final String OURS = "life.shizune.";

	private final long slow;
	private final String round;
	private volatile Thread thread;
	private volatile boolean busy;
	private long began;
	private int rounds;
	private final List<String> samples = new ArrayList<>();
	private final List<String> found = new ArrayList<>();
	private Thread watcher;

	private SlowTicks(final long slow, final String round) {
		this.slow = slow;
		this.round = round;
	}

	/** A round begins (call from the thread doing it). */
	public void begin() {
		this.thread = Thread.currentThread();
		synchronized (this.samples) {
			this.samples.clear();
		}
		this.rounds++;
		this.began = System.nanoTime();
		this.busy = true;
		if (this.watcher == null) {
			this.watcher = new Thread(this::watch, "mistinn slow " + this.round + " watcher");
			this.watcher.setDaemon(true);
			this.watcher.start();
		}
	}

	/** The round ends; returns how long it took, in nanoseconds. */
	public long end() {
		long nanos = System.nanoTime() - this.began;
		this.busy = false;
		if (nanos < this.slow) {
			return nanos;
		}
		Map<String, Integer> count = new HashMap<>();
		int total;
		synchronized (this.samples) {
			total = this.samples.size();
			for (String frame : this.samples) {
				count.merge(frame, 1, Integer::sum);
			}
		}
		// what it waited is not its own
		Integer idle = count.remove(IDLE);
		if (idle != null) {
			nanos -= nanos * idle / Math.max(1, total);
			total -= idle;
			if (nanos < this.slow) {
				return nanos;
			}
		}
		String top = count.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(6)
			.map(e -> e.getValue() + "x " + e.getKey()).collect(Collectors.joining("; "));
		synchronized (this.found) {
			this.found.add(String.format("%s %d: %.1f ms, %d samples: %s", this.round, this.rounds, nanos / 1e6, total, top));
		}
		return nanos;
	}

	/** What was written down since the last call, and forgets it. */
	public List<String> found() {
		synchronized (this.found) {
			List<String> out = new ArrayList<>(this.found);
			this.found.clear();
			return out;
		}
	}

	private void watch() {
		while (true) {
			Thread watched = this.thread;
			if (this.busy && watched != null) {
				String frame = place(watched.getStackTrace());
				synchronized (this.samples) {
					this.samples.add(frame);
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
			if (frame.getClassName().endsWith(".FramerateLimiter") || frame.getMethodName().endsWith("$postRunTasksHook") || frame.getMethodName().equals("swapBuffers")) {
				return IDLE;
			}
		}
		for (StackTraceElement frame : stack) {
			if (frame.getClassName().startsWith(OURS) && !frame.getClassName().startsWith(OURS + "mistinn.test.")) {
				return name(frame);
			}
		}
		// the game's own: named by the part of the round it is in (what ServerLevel.tick, tickChildren or the client's
		// runTick called), and the innermost frame in net.minecraft
		String inner = null;
		for (StackTraceElement frame : stack) {
			if (frame.getClassName().startsWith("net.minecraft.") || frame.getClassName().startsWith("com.mojang.")) {
				inner = name(frame);
				break;
			}
		}
		String phase = null;
		for (int i = 1; i < stack.length; i++) {
			String method = stack[i].getMethodName();
			if ((stack[i].getClassName().endsWith("ServerLevel") && method.equals("tick")) || method.equals("tickChildren")
				|| (stack[i].getClassName().endsWith(".Minecraft") && method.equals("runTick"))) {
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
