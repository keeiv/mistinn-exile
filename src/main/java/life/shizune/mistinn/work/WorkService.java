package life.shizune.mistinn.work;

import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.net.AtBlock;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/** What hunters do at a builder's stake: choose the work, and put salt and what beasts leave towards its next stage. */
public final class WorkService {
	/** How near the stake one must stand, and how near a ledger a work must be for what sets out from there. */
	public static final double AT = 8.0;
	public static final int REACH = 48;
	/** The most salt put in at once, and what a rarer part counts for. */
	public static final int HANDFUL = 500;
	public static final int RARE = 3;
	private static final DustParticleOptions MARK = new DustParticleOptions(0xE0402A, 1.6F);
	private static final int MARKS = 40;

	/** What a hunter may do there. */
	public enum Act {
		CHOOSE, SALT, HIDES, INNARDS, RAISE;

		static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], Act::ordinal);
	}

	/** What comes of it. */
	public enum Result {
		DONE, AWAY, CHOSEN, FULL, NONE, ROOM
	}

	private WorkService() {
	}

	public static void register() {
		FoundryService.register();
		PlayerBlockBreakEvents.BEFORE.register((level, player, at, state, entity) -> {
			boolean part = !player.isCreative() && WorksPostBlockEntity.of(level, at, state) != null;
			if (part && player instanceof ServerPlayer hunter) {
				hunter.sendSystemMessage(Component.translatable("message.mistinn.work.part").withStyle(ChatFormatting.GRAY), true);
			}
			return !part;
		});
		HotSpring.register();
		PayloadTypeRegistry.clientboundPlay().register(OpenPayload.TYPE, OpenPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ActPayload.TYPE, ActPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ActPayload.TYPE, (payload, context) -> {
			ServerPlayer hunter = context.player();
			boolean near = AtBlock.near(hunter, payload.post(), AT);
			Result result = near && hunter.level().getBlockEntity(payload.post()) instanceof WorksPostBlockEntity post ? act(hunter, post, payload.act(), payload.work()) : Result.AWAY;
			if (result != Result.DONE) {
				hunter.sendSystemMessage(Component.translatable("message.mistinn.work." + result.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
			}
		});
	}

	/** Every part of a beast that counts for one, or for {@link #RARE}, that this hunter has about them. */
	public static int carried(final Player hunter, final TagKey<Item> parts) {
		int all = 0;
		for (Holder<Item> each : BuiltInRegistries.ITEM.getTagOrEmpty(parts)) {
			all += Carried.count(hunter, each.value());
		}
		return all;
	}

	public static Result act(final ServerPlayer hunter, final WorksPostBlockEntity post, final Act act, final Work work) {
		ServerLevel world = hunter.level();
		if (act == Act.CHOOSE) {
			return choose(world, hunter, post, work);
		}
		WorkSite site = post.site();
		if (site == null) {
			return Result.NONE;
		}
		if (act == Act.RAISE) {
			return up(world, hunter, post) ? Result.DONE : Result.ROOM;
		}
		int salt = act == Act.SALT ? Math.min(site.saltWanted(), hunter.isCreative() ? site.saltWanted() : Math.min(HANDFUL, SaltService.get(hunter))) : 0;
		int shares = act == Act.HIDES ? give(hunter, HuntItems.HIDES, site.sharesWanted(), 1) : act == Act.INNARDS ? give(hunter, HuntItems.INNARDS, site.sharesWanted(), RARE) : 0;
		if (salt + shares <= 0) {
			return (act == Act.SALT ? site.saltWanted() : site.sharesWanted()) == 0 ? Result.FULL : Result.NONE;
		}
		if (salt > 0 && !hunter.isCreative()) {
			SaltService.set(hunter, SaltService.get(hunter) - salt);
		}
		WorkSite after = site.with(salt, shares);
		post.set(after);
		world.playSound(null, post.getBlockPos(), SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 1.0F, 0.8F);
		if (after.stage() > site.stage()) {
			return up(world, hunter, post) ? Result.DONE : Result.ROOM;
		}
		return Result.DONE;
	}

	/** Puts up what is paid for, and tells whoever is near once it stands. */
	private static boolean up(final ServerLevel world, final ServerPlayer hunter, final WorksPostBlockEntity post) {
		int was = post.standing();
		if (!raise(world, hunter, post)) {
			return false;
		}
		if (post.standing() > was) {
			for (ServerPlayer each : world.getPlayers(each -> post.getBlockPos().closerToCenterThan(each.position(), REACH))) {
				each.sendSystemMessage(Component.translatable("message.mistinn.work.stage", post.site().work().title(), post.standing()).withStyle(ChatFormatting.GOLD));
				earned(each, post);
			}
		}
		return true;
	}

	/** Pays for the next stage and puts it up, for nothing; whether there was room (for the developer world). */
	public static boolean next(final ServerPlayer hunter, final WorksPostBlockEntity post) {
		WorkSite site = post.site();
		if (site == null || site.whole()) {
			return false;
		}
		post.set(site.with(site.saltWanted(), site.sharesWanted()));
		return raise(hunter.level(), hunter, post);
	}

	/** What this hunter has earned by a stage put up at this stake. */
	private static void earned(final ServerPlayer hunter, final WorksPostBlockEntity post) {
		AchievementService.grant(hunter, Achievement.WORK_BEGUN);
		if (post.site().whole()) {
			AchievementService.grant(hunter, Achievement.WORK_WHOLE);
			if (Arrays.stream(Work.values()).allMatch(each -> WorksPostBlockEntity.near(hunter.level(), post.getBlockPos(), each, REACH) >= Work.STAGES)) {
				AchievementService.grant(hunter, Achievement.WORKS_ALL);
			}
		}
	}

	/** Chooses what goes up here, once, if all of it would fit. */
	private static Result choose(final ServerLevel world, final ServerPlayer hunter, final WorksPostBlockEntity post, final Work work) {
		if (post.site() != null) {
			return Result.CHOSEN;
		}
		List<BlockPos> stuck = post.inTheWay(world, work);
		if (!stuck.isEmpty()) {
			mark(world, hunter, stuck);
			return Result.ROOM;
		}
		post.set(new WorkSite(work));
		return Result.DONE;
	}

	/** Puts up whatever is paid for, or shows what stands in its way. */
	static boolean raise(final ServerLevel world, final ServerPlayer hunter, final WorksPostBlockEntity post) {
		if (post.raise(world)) {
			return true;
		}
		mark(world, hunter, post.inTheWay(world, post.site().work()));
		return false;
	}

	private static void mark(final ServerLevel world, final ServerPlayer hunter, final List<BlockPos> stuck) {
		stuck.stream().limit(MARKS).forEach(at -> world.sendParticles(hunter, MARK, true, true, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.0));
	}

	/** Takes parts of this sort from a hunter, as many as are wanted and always of the kind they have most of, and says what they count for. */
	private static int give(final ServerPlayer hunter, final TagKey<Item> parts, final int wanted, final int each) {
		int left = (wanted + each - 1) / each;
		if (hunter.isCreative()) {
			return wanted;
		}
		Map<Item, Integer> has = new LinkedHashMap<>();
		for (Holder<Item> part : BuiltInRegistries.ITEM.getTagOrEmpty(parts)) {
			has.put(part.value(), Carried.count(hunter, part.value()));
		}
		int given = 0;
		while (given < left) {
			Map.Entry<Item, Integer> most = has.entrySet().stream().max(Map.Entry.comparingByValue()).orElse(null);
			if (most == null || most.getValue() <= 0) {
				break;
			}
			Carried.take(hunter, most.getKey(), 1);
			most.setValue(most.getValue() - 1);
			given++;
		}
		return given * each;
	}

	/** The salt a hunter has, as either side knows it. */
	public static int salt(final Player hunter) {
		return hunter.getAttachedOrElse(MistinnAttachments.SALT, 0);
	}

	/** The stake at this place is open before the hunter. */
	public record OpenPayload(BlockPos post) implements CustomPacketPayload {
		public static final Type<OpenPayload> TYPE = new Type<>(Mistinn.id("works_post"));
		public static final StreamCodec<ByteBuf, OpenPayload> CODEC = BlockPos.STREAM_CODEC.map(OpenPayload::new, OpenPayload::post);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** A hunter does this at the stake at this place; the work matters only when it is being chosen. */
	public record ActPayload(BlockPos post, Act act, Work work) implements CustomPacketPayload {
		public static final Type<ActPayload> TYPE = new Type<>(Mistinn.id("work_act"));
		public static final StreamCodec<ByteBuf, ActPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, ActPayload::post, Act.STREAM_CODEC, ActPayload::act, Work.STREAM_CODEC, ActPayload::work, ActPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
