package life.shizune.mistinn.work;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * 家園大工程: what may be built at a builder's stake ({@link WorksPostBlock}), each in three stages. A stage is paid for in
 * salt and in what great beasts leave behind, by as many hunters as like, and the building grows where it stands.
 */
public enum Work implements StringRepresentable {
	/** 獵棧: hunts set out from beside it are cheaper, begin rested, and have one choice more on a run. */
	LODGE(LodgePlan::stages),
	/** 瞭望塔: for those after crowns. It tells how big the beast is, finds more giants and runts, and the end still wanting. */
	TOWER(TowerPlan::stages),
	/** 鑄場: where ragehearts are melted and cast anew, and an awakening moved ({@link FoundryService}). */
	FOUNDRY(FoundryPlan::stages),
	/** 溫泉: where hunters mend, and set out warm ({@link HotSpring}). */
	SPRING(SpringPlan::stages);

	public static final int STAGES = 3;
	/** What each stage takes: salt, and shares of a beast. */
	private static final int[] SALT = {2000, 4000, 8000};
	private static final int[] SHARES = {15, 30, 60};

	public static final Codec<Work> CODEC = StringRepresentable.fromEnum(Work::values);
	public static final StreamCodec<ByteBuf, Work> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], Work::ordinal);

	private final Supplier<List<WorkPlan>> plan;
	private List<WorkPlan> stages;

	Work(final Supplier<List<WorkPlan>> plan) {
		this.plan = plan;
	}

	@Override
	public String getSerializedName() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	public Component title() {
		return Component.translatable("work.mistinn." + this.getSerializedName());
	}

	/** What a stage of it does, from the first. */
	public Component told(final int stage) {
		return Component.translatable("work.mistinn." + this.getSerializedName() + "." + stage);
	}

	/** What this stage puts up, from the first. */
	public WorkPlan plan(final int stage) {
		if (this.stages == null) {
			this.stages = this.plan.get();
		}
		return this.stages.get(stage - 1);
	}

	public static int salt(final int stage) {
		return SALT[stage - 1];
	}

	public static int shares(final int stage) {
		return SHARES[stage - 1];
	}
}
