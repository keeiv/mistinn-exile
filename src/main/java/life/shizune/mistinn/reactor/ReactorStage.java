package life.shizune.mistinn.reactor;

import net.minecraft.util.StringRepresentable;

/** The three faces of a reactor core: cold and new, burning through its reaction, and spent. */
public enum ReactorStage implements StringRepresentable {
	/** Not yet lit, or lit and put out before its time. */
	NORMAL("normal"),
	/** A reaction is running. */
	INITIALIZED("initialized"),
	/** A reaction ran to its end; a new reactor built around it may light it again. */
	FINISHED("finished");

	private final String name;

	ReactorStage(final String name) {
		this.name = name;
	}

	@Override
	public String getSerializedName() {
		return this.name;
	}
}
