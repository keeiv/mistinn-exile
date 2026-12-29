package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.wild.SoftGround;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 獸跡: a great beast is heavy enough to leave its prints in turf and earth, and they stay for {@link #LASTS} ticks, less in the
 * rain. They are kept here and not where they are drawn, so that a hunter who never saw it walk finds them all the same. One
 * that comes to a hunter ({@link HuntSpawns}) has been past already: its trail crosses the ground before them and leads to it.
 */
public final class BeastTracks {
	/** How long one lasts in the dry, in ticks; and up to when it is fresh, and from when it is hard to make out. */
	public static final int LASTS = 6000;
	public static final int FRESH = 1200;
	public static final int OLD = 3600;
	/** How far off they are seen. */
	public static final double SEEN = 64.0;
	private static final int IN_THE_WET = 4;
	private static final int MOST = 160;
	private static final int EVERY = 20;
	/** Every so often a hunter is told of all of them again, however little has changed. */
	private static final int AGAIN = 200;
	private static final double NEAR = 5.0;
	private static final float WIDE = 2.6F;
	/** How long ago one that has just come went by where its trail begins, and where it stands. */
	private static final int WENT_BY = 2800;
	private static final int JUST_NOW = 100;

	/** What it goes on, in the order of the pictures, with how far apart and how far aside the prints are for one a block across. */
	public enum Foot {
		PAW(1.7, 0.55), TALON(1.7, 0.5), DRAG(0.96, 0.0), HAND(1.6, 0.6), SCUTTLE(1.0, 0.5);

		private final double stride;
		private final double aside;

		Foot(final double stride, final double aside) {
			this.stride = stride;
			this.aside = aside;
		}

		static Foot of(final GreatBeast beast) {
			return switch (beast instanceof HuntBeast hunted ? hunted.beastKind().skeleton : "") {
				case "furfang", "leaper" -> HAND;
				case "wingclaw" -> TALON;
				case "longscale" -> DRAG;
				case "shellback", "jointleg" -> SCUTTLE;
				default -> PAW;
			};
		}
	}

	/** One print: where it is, which way it points, and how worn it is. */
	public static final class Print {
		private static final StreamCodec<ByteBuf, Print> CODEC = StreamCodec.of((buf, print) -> {
			buf.writeFloat((float) print.at.x).writeFloat((float) print.at.y).writeFloat((float) print.at.z);
			buf.writeFloat(print.yaw).writeFloat(print.size).writeByte(print.foot.ordinal()).writeShort(print.worn);
		}, buf -> {
			Vec3 at = new Vec3(buf.readFloat(), buf.readFloat(), buf.readFloat());
			Print print = new Print(at, buf.readFloat(), buf.readFloat(), Foot.values()[Mth.clamp(buf.readByte(), 0, Foot.values().length - 1)]);
			print.worn = buf.readShort();
			return print;
		});

		public final Vec3 at;
		public final float yaw;
		public final float size;
		public final Foot foot;
		private int worn;

		private Print(final Vec3 at, final float yaw, final float size, final Foot foot) {
			this.at = at;
			this.yaw = yaw;
			this.size = size;
			this.foot = foot;
		}

		/** How many ticks of the dry it has behind it. */
		public int worn() {
			return this.worn;
		}
	}

	/** The prints one beast has left, the first of them first. */
	public record Trail(EntityType<?> kind, boolean limps, List<Print> prints) {
		private static final StreamCodec<RegistryFriendlyByteBuf, Trail> CODEC = StreamCodec.composite(ByteBufCodecs.registry(Registries.ENTITY_TYPE), Trail::kind,
			ByteBufCodecs.BOOL, Trail::limps, Print.CODEC.apply(ByteBufCodecs.list()), Trail::prints, Trail::new);
	}

	/** Every trail there is near a hunter. */
	public record Payload(List<Trail> trails) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(Mistinn.id("beast_tracks"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.composite(Trail.CODEC.apply(ByteBufCodecs.list()), Payload::trails, Payload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private static final class Kept {
		private final ResourceKey<Level> where;
		private final EntityType<?> kind;
		private final List<Print> prints = new ArrayList<>();
		private boolean limps;

		private Kept(final GreatBeast beast) {
			this.where = beast.level().dimension();
			this.kind = beast.getType();
		}

		private void add(final Print print) {
			if (this.prints.size() >= MOST) {
				this.prints.removeFirst();
			}
			this.prints.add(print);
		}
	}

	/** Whether a hunter has been told what to do with one. */
	private static final AttachmentType<Boolean> TOLD = AttachmentRegistry.create(Mistinn.id("tracks_told"), builder -> builder.persistent(Codec.BOOL).copyOnDeath());
	private static final Map<UUID, Kept> KEPT = Fleeting.inWorldMap();
	private static final Map<UUID, List<Print>> SENT = Fleeting.byHunter();

	private final GreatBeast beast;
	private @Nullable Vec3 last;
	private double come;
	private boolean right;

	BeastTracks(final GreatBeast beast) {
		this.beast = beast;
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % EVERY == 0) {
				wear(server);
				server.getPlayerList().getPlayers().forEach(hunter -> show(hunter, server.getTickCount() % AGAIN == 0));
			}
		});
	}

	/** Each tick it is up and about: a print wherever it has come a stride. */
	public void walks(final ServerLevel level) {
		Vec3 now = this.beast.position();
		Vec3 step = this.last == null ? Vec3.ZERO : now.subtract(this.last).multiply(1.0, 0.0, 1.0);
		this.last = now;
		double far = step.length();
		if (far < 1.0E-3 || far > 6.0 || !this.beast.onGround() || this.beast.isInWater() || DuelService.practice(level)) {
			return;
		}
		Foot foot = Foot.of(this.beast);
		float size = size(this.beast);
		this.come += far;
		if (this.come < foot.stride * size) {
			return;
		}
		this.come = 0.0;
		this.right = !this.right;
		Print print = print(level, now, step.scale(1.0 / far), foot, size, this.right);
		if (print != null) {
			Kept kept = KEPT.computeIfAbsent(this.beast.getUUID(), id -> new Kept(this.beast));
			kept.limps = this.beast.limping();
			kept.add(print);
		}
	}

	private static float size(final GreatBeast beast) {
		return Mth.clamp(beast.getBbWidth() / WIDE, 0.6F, 2.2F);
	}

	private static @Nullable Print print(final ServerLevel level, final Vec3 now, final Vec3 ahead, final Foot foot, final float size, final boolean right) {
		Vec3 at = now.add(new Vec3(-ahead.z, 0.0, ahead.x).scale(foot.aside * size * (right ? 1.0 : -1.0)));
		double top = SoftGround.level(level, at, ahead, 0.42 * size, SoftGround.HEAVY);
		return Double.isNaN(top) ? null : new Print(new Vec3(at.x, top, at.z), (float) (Mth.atan2(ahead.z, ahead.x) * Mth.RAD_TO_DEG) - 90.0F, size, foot);
	}

	/** One that is about now has been past this hunter: from off to one side, across the ground before them, to where it stands. */
	static void cameBy(final ServerLevel level, final ServerPlayer hunter, final GreatBeast beast) {
		Vec3 here = hunter.position();
		Vec3 out = beast.position().subtract(here).multiply(1.0, 0.0, 1.0).normalize();
		Vec3 across = new Vec3(-out.z, 0.0, out.x).scale(level.getRandom().nextBoolean() ? 1.0 : -1.0);
		Vec3 from = here.add(out.scale(-6.0)).add(across.scale(30.0));
		Vec3 bend = here.add(out.scale(4.0)).add(across.scale(-2.0));
		Kept kept = new Kept(beast);
		Foot foot = Foot.of(beast);
		float size = size(beast);
		Vec3 last = from;
		double come = 0.0;
		boolean right = false;
		for (int i = 1; i <= 400; i++) {
			double t = i / 400.0;
			Vec3 now = from.scale((1.0 - t) * (1.0 - t)).add(bend.scale(2.0 * t * (1.0 - t))).add(beast.position().scale(t * t));
			Vec3 step = now.subtract(last).multiply(1.0, 0.0, 1.0);
			last = now;
			come += step.length();
			if (come < foot.stride * size || !level.isLoaded(BlockPos.containing(now))) {
				continue;
			}
			come = 0.0;
			right = !right;
			Vec3 ground = new Vec3(now.x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(now.x), Mth.floor(now.z)), now.z);
			Print print = print(level, ground, step.normalize(), foot, size, right);
			if (print != null) {
				print.worn = (int) Mth.lerp(t, WENT_BY, JUST_NOW);
				kept.add(print);
			}
		}
		KEPT.put(beast.getUUID(), kept);
	}

	private static void wear(final MinecraftServer server) {
		KEPT.values().removeIf(kept -> {
			ServerLevel level = server.getLevel(kept.where);
			if (level == null) {
				return true;
			}
			kept.prints.removeIf(print -> {
				boolean loaded = level.isLoaded(BlockPos.containing(print.at));
				print.worn += EVERY * (loaded && SoftGround.wet(level, print.at) ? IN_THE_WET : 1);
				return print.worn >= LASTS || loaded && !SoftGround.lies(level, print.at, SoftGround.HEAVY);
			});
			return kept.prints.isEmpty();
		});
	}

	/** The prints this beast has left, the first of them first. */
	public static List<Print> of(final GreatBeast beast) {
		Kept kept = KEPT.get(beast.getUUID());
		return kept == null ? List.of() : List.copyOf(kept.prints);
	}

	private static void show(final ServerPlayer hunter, final boolean again) {
		List<Trail> trails = new ArrayList<>();
		List<Print> all = new ArrayList<>();
		for (Kept kept : KEPT.values()) {
			if (kept.where == hunter.level().dimension()) {
				List<Print> near = kept.prints.stream().filter(print -> print.at.closerThan(hunter.position(), SEEN)).toList();
				if (!near.isEmpty()) {
					trails.add(new Trail(kept.kind, kept.limps, near));
					all.addAll(near);
				}
			}
		}
		// a print is only ever itself, so this is whether any has come or gone
		List<Print> before = SENT.getOrDefault(hunter.getUUID(), List.of());
		if ((!all.equals(before) || again && !all.isEmpty()) && ServerPlayNetworking.canSend(hunter, Payload.TYPE)) {
			SENT.put(hunter.getUUID(), all);
			ServerPlayNetworking.send(hunter, new Payload(trails));
		}
		if (!hunter.hasAttached(TOLD) && !hunter.isSpectator() && all.stream().anyMatch(print -> print.at.closerThan(hunter.position(), NEAR))) {
			hunter.setAttached(TOLD, true);
			hunter.sendSystemMessage(Component.translatable("message.mistinn.tracks.told", Component.keybind("key.sneak")).withStyle(ChatFormatting.GRAY));
		}
	}
}
