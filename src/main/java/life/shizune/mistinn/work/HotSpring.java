package life.shizune.mistinn.work;

import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.body.Wounds;
import life.shizune.mistinn.fix.Fleeting;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What 溫泉 does: whoever sits in its water mends a little every second, and from its second stage has a wound closed or a
 * bone set every so often. A part that is lost stays lost; that wants surgery. Whole, it also sends hunters out warm
 * ({@link #WARMTH}).
 */
public final class HotSpring {
	/** What the living parts mend by in a second of sitting there, all of them together. */
	public static final float MENDS = 5.0F;
	/** Seconds of sitting there for one wound. */
	public static final int WOUND = 8;
	/** How much sooner breath comes back all through a hunt set out on from beside a whole one. */
	public static final float WARMTH = 1.25F;

	private static final Map<UUID, Integer> SAT = Fleeting.byHunter();

	private HotSpring() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(HotSpring::tick);
	}

	private static void tick(final MinecraftServer server) {
		if (server.getTickCount() % 20 != 0) {
			return;
		}
		for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
			int stage = BodyService.applies(hunter) && hunter.isAlive() ? in(hunter) : 0;
			if (stage > 0) {
				soak(hunter, stage);
			} else {
				SAT.remove(hunter.getUUID());
			}
		}
	}

	/** How far the spring is built that this hunter sits in; none if they are not in one. */
	public static int in(final ServerPlayer hunter) {
		// a hunter bobbing up out of it is still in it
		return Math.max(pool(hunter.level(), hunter.blockPosition()), pool(hunter.level(), hunter.blockPosition().below()));
	}

	/** How far the spring is built whose own water this is. */
	private static int pool(final Level level, final BlockPos at) {
		BlockState there = level.getBlockState(at);
		WorksPostBlockEntity post = there.is(Blocks.WATER) ? WorksPostBlockEntity.of(level, at, there) : null;
		return post != null && post.site().work() == Work.SPRING ? post.standing() : 0;
	}

	/** One second in the water of a spring built this far. */
	public static void soak(final ServerPlayer hunter, final int stage) {
		int sat = SAT.merge(hunter.getUUID(), 1, Integer::sum);
		BodyService.set(hunter, BodyService.mend(BodyService.get(hunter), MENDS, BodyService.max(hunter)));
		if (stage < 2 || sat % WOUND != 0) {
			return;
		}
		Wounds wounds = WoundService.get(hunter);
		for (boolean bone : new boolean[] {false, true}) {
			for (BodyPart part : BodyPart.values()) {
				Wounds.Wound wound = wounds.get(part);
				if (bone ? wound.fractured() : wound.bleeding()) {
					WoundService.set(hunter, wounds.with(part, bone ? wound.fractured(false).splint(0L) : wound.bleeding(false).tourniquet(0L)));
					hunter.sendSystemMessage(Component.translatable("message.mistinn.spring." + (bone ? "bone" : "bleeding"), WoundService.partName(part)).withStyle(ChatFormatting.AQUA), true);
					return;
				}
			}
		}
	}
}
