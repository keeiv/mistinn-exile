package life.shizune.mistinn.hunt;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.terra.HomesteadTravel;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One hunt set out on from the hunters' ledger ({@link Departure}), from the tracks to the way home. Open ground is looked for
 * some way off while the hunter waits; then they are taken there, and whoever crouched beside them with them, and the
 * beast is about. Once it is down they are taken back after {@link #LINGER} ticks, but for whoever crouches to stay; and
 * {@code /hunt home} takes them back sooner, if nothing has hurt them lately. A hunt that comes to nothing gives its salt back.
 */
public final class HuntTrip {
	/** How far off the ground is, in blocks, and how many places are tried, each for how long. */
	public static final int NEAREST = 280;
	public static final int FARTHEST = 480;
	public static final int TRIES = 10;
	public static final int WAITS = 200;
	/** The least time the tracks are looked for, and how long before the beast is about once they are there. */
	public static final int LOOKS = 60;
	public static final int SETTLES = 60;
	public static final int LINGER = 600;
	private static final int AROUND = 2;
	private static final String HOME = "/hunt home";

	/** Keeps the ground looked at loaded until it is chosen or passed over; never saved. */
	public static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE, Mistinn.id("hunt_trip"),
		new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION));

	private enum Stage {
		LOOKING, SETTLING, OUT, DONE
	}

	private static final List<HuntTrip> TRIPS = Fleeting.inWorld();

	private final UUID leader;
	private final HuntSpawns.Rule rule;
	private final int level;
	private final int paid;
	private final Vec3 from;
	private final List<UUID> party = new ArrayList<>();
	private Stage stage = Stage.LOOKING;
	private int age;
	private int tries;
	private @Nullable ChunkPos ground;
	private int since;
	private @Nullable UUID beast;

	private HuntTrip(final ServerPlayer leader, final HuntSpawns.Rule rule, final int level, final int paid) {
		this.leader = leader.getUUID();
		this.rule = rule;
		this.level = level;
		this.paid = paid;
		this.from = leader.position();
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(HuntTrip::tick);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("hunt")
			.then(Commands.literal("home").executes(c -> home(c.getSource().getPlayerOrException()) ? 1 : 0))));
	}

	static void begin(final ServerPlayer leader, final HuntSpawns.Rule rule, final int level, final int paid) {
		TRIPS.add(new HuntTrip(leader, rule, level, paid));
	}

	/** The hunt this hunter is on, or null. */
	private static @Nullable HuntTrip of(final ServerPlayer hunter) {
		return TRIPS.stream().filter(trip -> trip.leader.equals(hunter.getUUID()) || trip.party.contains(hunter.getUUID())).findFirst().orElse(null);
	}

	public static boolean on(final ServerPlayer hunter) {
		return of(hunter) != null;
	}

	/** The beast this hunter is out after, if it is about. */
	public static @Nullable GreatBeast quarry(final ServerPlayer hunter) {
		HuntTrip trip = of(hunter);
		Entity there = trip == null || trip.beast == null ? null : hunter.level().getEntity(trip.beast);
		return there instanceof GreatBeast beast ? beast : null;
	}

	/** A hunter goes home from the hunt they are on, before its end; whether they may. */
	public static boolean home(final ServerPlayer hunter) {
		HuntTrip trip = of(hunter);
		if (trip == null || trip.stage == Stage.LOOKING || !trip.party.contains(hunter.getUUID())) {
			hunter.sendSystemMessage(Component.translatable("message.mistinn.departure.not_out").withStyle(ChatFormatting.GRAY));
			return false;
		}
		if (!hunter.isAlive() || !HomesteadTravel.calm(hunter)) {
			hunter.sendSystemMessage(Component.translatable("message.mistinn.travel.hurt").withStyle(ChatFormatting.GRAY));
			return false;
		}
		trip.party.remove(hunter.getUUID());
		HomesteadTravel.carry(hunter, hunter.level(), trip.from);
		return true;
	}

	private static void tick(final MinecraftServer server) {
		for (HuntTrip trip : List.copyOf(TRIPS)) {
			if (!trip.goesOn(server)) {
				trip.release(server.overworld());
				TRIPS.remove(trip);
			}
		}
	}

	private boolean goesOn(final MinecraftServer server) {
		ServerLevel world = server.overworld();
		this.age++;
		return switch (this.stage) {
			case LOOKING -> this.looks(server, world);
			case SETTLING -> this.settles(server, world);
			case OUT -> this.out(server, world);
			case DONE -> this.lingers(server, world);
		};
	}

	private boolean looks(final MinecraftServer server, final ServerLevel world) {
		ServerPlayer hunter = server.getPlayerList().getPlayer(this.leader);
		if (hunter == null || !hunter.isAlive() || hunter.level() != world || hunter.position().distanceTo(this.from) > Departure.AT) {
			if (hunter != null) {
				this.nothing(hunter, "left");
			}
			return false;
		}
		if (this.ground == null) {
			if (this.tries++ >= TRIES) {
				this.nothing(hunter, "no_room");
				return false;
			}
			double round = world.getRandom().nextDouble() * Mth.TWO_PI;
			int far = Mth.nextInt(world.getRandom(), NEAREST, FARTHEST);
			this.ground = ChunkPos.containing(BlockPos.containing(this.from.x + Math.cos(round) * far, 0.0, this.from.z + Math.sin(round) * far));
			this.since = this.age;
			world.getChunkSource().addTicketWithRadius(TICKET, this.ground, AROUND);
		}
		if (this.age % 20 == 0) {
			hunter.sendSystemMessage(Component.translatable("message.mistinn.departure.looking").withStyle(ChatFormatting.GOLD), true);
		}
		boolean ready = this.loaded(world);
		if (!ready && this.age - this.since < WAITS || ready && this.age < LOOKS) {
			return true;
		}
		BlockPos camp = ready ? camp(world, this.ground) : null;
		if (camp == null) {
			this.release(world);
			return true;
		}
		List<ServerPlayer> company = new ArrayList<>(HomesteadTravel.company(hunter));
		company.removeIf(HuntTrip::on);
		company.addFirst(hunter);
		for (ServerPlayer each : company) {
			this.party.add(each.getUUID());
			HomesteadTravel.carry(each, world, Vec3.atBottomCenterOf(camp));
			each.sendSystemMessage(Component.translatable("message.mistinn.departure.there", this.rule.type().getDescription()).withStyle(ChatFormatting.GOLD));
			MutableComponent back = Component.translatable("message.mistinn.departure.back");
			each.sendSystemMessage(back.withStyle(style -> style.withColor(ChatFormatting.GRAY).withUnderlined(true).withClickEvent(new ClickEvent.RunCommand(HOME))));
		}
		this.stage = Stage.SETTLING;
		this.age = 0;
		return true;
	}

	private boolean loaded(final ServerLevel world) {
		for (int x = -AROUND; x <= AROUND; x++) {
			for (int z = -AROUND; z <= AROUND; z++) {
				if (!world.hasChunk(this.ground.x() + x, this.ground.z() + z)) {
					return false;
				}
			}
		}
		return true;
	}

	/** Dry, level ground to set a camp on in this chunk, with as level a stretch round it, or null. */
	static @Nullable BlockPos camp(final ServerLevel world, final ChunkPos chunk) {
		BlockPos middle = ground(world, chunk.getMiddleBlockX(), chunk.getMiddleBlockZ());
		if (!dry(world, middle)) {
			return null;
		}
		int even = 0;
		for (int i = 0; i < 16; i++) {
			double round = i * Mth.TWO_PI / 16.0;
			int far = i % 2 == 0 ? 12 : 24;
			BlockPos there = ground(world, middle.getX() + (int) (Math.cos(round) * far), middle.getZ() + (int) (Math.sin(round) * far));
			if (dry(world, there) && Math.abs(there.getY() - middle.getY()) <= 6) {
				even++;
			}
		}
		return even >= 12 ? middle : null;
	}

	private static BlockPos ground(final ServerLevel world, final int x, final int z) {
		return world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
	}

	private static boolean dry(final ServerLevel world, final BlockPos at) {
		BlockPos under = at.below();
		return world.getFluidState(under).isEmpty() && world.getFluidState(at).isEmpty() && world.getBlockState(under).isFaceSturdy(world, under, Direction.UP);
	}

	private boolean settles(final MinecraftServer server, final ServerLevel world) {
		List<ServerPlayer> here = this.here(server, world);
		if (here.isEmpty()) {
			return false;
		}
		if (this.age < SETTLES) {
			return true;
		}
		if (this.age % 10 == 0) {
			GreatBeast found = HuntSpawns.called(world, here.getFirst(), this.rule.type(), this.level);
			if (found != null) {
				this.beast = found.getUUID();
				this.stage = Stage.OUT;
				this.release(world);
				return true;
			}
		}
		if (this.age < SETTLES + WAITS) {
			return true;
		}
		// nowhere for it after all: home again, and the salt with them
		this.nothing(here.getFirst(), "no_room");
		here.forEach(each -> HomesteadTravel.carry(each, world, this.from));
		return false;
	}

	private boolean out(final MinecraftServer server, final ServerLevel world) {
		if (this.here(server, world).isEmpty()) {
			return false;
		}
		Entity there = this.beast == null ? null : world.getEntity(this.beast);
		if (there != null && !there.isAlive()) {
			this.stage = Stage.DONE;
			this.age = 0;
		}
		return true;
	}

	private boolean lingers(final MinecraftServer server, final ServerLevel world) {
		List<ServerPlayer> here = this.here(server, world);
		if (this.age < LINGER) {
			if (this.age % 20 == 0) {
				here.forEach(each -> each.sendSystemMessage(Component.translatable("message.mistinn.departure.linger", (LINGER - this.age) / 20).withStyle(ChatFormatting.GOLD), true));
			}
			return !here.isEmpty();
		}
		here.stream().filter(each -> !each.isShiftKeyDown()).forEach(each -> HomesteadTravel.carry(each, world, this.from));
		return false;
	}

	/** Whoever of the party is still out on it: alive, and in the world it goes on in. */
	private List<ServerPlayer> here(final MinecraftServer server, final ServerLevel world) {
		return this.party.stream().map(server.getPlayerList()::getPlayer).filter(each -> each != null && each.isAlive() && each.level() == world).toList();
	}

	private void nothing(final ServerPlayer hunter, final String why) {
		SaltService.share(hunter, this.paid);
		hunter.sendSystemMessage(Component.translatable("message.mistinn.departure." + why).withStyle(ChatFormatting.GRAY));
	}

	private void release(final ServerLevel world) {
		if (this.ground != null) {
			world.getChunkSource().removeTicketWithRadius(TICKET, this.ground, AROUND);
			this.ground = null;
		}
	}
}
