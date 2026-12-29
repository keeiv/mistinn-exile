package life.shizune.mistinn.client.comrade;

import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.client.path.ApostleRenderState;
import life.shizune.mistinn.comrade.ComradeArm;
import life.shizune.mistinn.comrade.ComradeMove;
import life.shizune.mistinn.comrade.ComradeWho;
import org.jspecify.annotations.Nullable;

/** One of those who come along, as drawn: 3412's way of being posed, with what they do and how they stand told by their own takes. */
public final class ComradeRenderState extends ApostleRenderState {
	public ComradeWho who = ComradeWho.APOSTLE;
	public ComradeArm arm = ComradeArm.LONGSWORD;
	public @Nullable ComradeMove act;

	@Override
	protected @Nullable Clip stance() {
		Clip own = Clip.find("comrade/ready_" + this.arm.id);
		return own != null || this.arm.style == null ? own : Clip.find("apostle/ready_" + this.arm.style.id);
	}

	@Override
	protected @Nullable Enum<?> doing() {
		return this.act;
	}

	@Override
	protected @Nullable Clip doingIt() {
		if (this.act == null) {
			return null;
		}
		Clip own = Clip.find(this.act.clip + "_" + this.arm.id);
		return own != null ? own : Clip.find(this.act.clip);
	}

	@Override
	protected float lasts() {
		return this.act == null ? 1.0F : this.act.length;
	}

	@Override
	protected boolean told() {
		return false;
	}

	@Override
	protected float shows() {
		return this.act == null ? 1.0F : this.act.kind == ComradeMove.Kind.DOWN || this.act.kind == ComradeMove.Kind.TEND ? 0.0F : 0.3F;
	}
}
