package life.shizune.mistinn.hunt;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.terra.HomesteadTravel;
import life.shizune.mistinn.work.Work;
import life.shizune.mistinn.work.WorkService;
import life.shizune.mistinn.work.WorksPostBlockEntity;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One hunt set out on from the hunters' ledger ({@link Departure}), from the tracks to the way home. Open ground is looked for
 * some way off while the hunter waits; then they are taken there, and whoever crouched beside them with them, and the
 * beast is about. Once it is down they are taken back after {@link #LINGER} ticks, but for whoever crouches to stay; and
 * {@code /hunt home} takes them back sooner, if nothing has hurt them lately. A hunt that comes to nothing gives its salt back.
 * One that is the first of a run ({@link HuntChain}) has a rest after it instead, for the next to be chosen in.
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
	/** How long after a win the choice of the next is put before the hunter. */
	private static final int OFFERS = 60;
	private static final int AROUND = 2;
	private static final String HOME = "/hunt home";
	private static final String NEXT = "/hunt next";

	/** Keeps the ground looked at loaded until it is chosen or passed over; never saved. */
	public static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE, Mistinn.id("hunt_trip"),
		new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION));

	private enum Stage {
		LOOKING, SETTLING, OUT, RESTING, DONE
	}

	private static final List<HuntTrip> TRIPS = Fleeting.inWorld();

	private final UUID leader;
	private final @Nullable HuntChain chain;
	private final @Nullable Writ writ;
	private final int lodge;
	private final int tower;
	private final boolean warm;
	private boolean scarred;
	private HuntSpawns.Rule rule;
	private int level;
	private int paid;
	private final Vec3 from;
	private final List<UUID> party = new ArrayList<>();
	private Stage stage = Stage.LOOKING;
	private int age;
	private int tries;
	private @Nullable ChunkPos ground;
	private int since;
	private @Nullable UUID beast;

	private HuntTrip(final ServerPlayer leader, final HuntSpawns.Rule rule, final int level, final int paid, final @Nullable HuntChain chain, final @Nullable Writ writ) {
		this.chain = chain;
		this.writ = writ;
		this.leader = leader.getUUID();
		this.rule = rule;
		this.level = level;
		this.paid = paid;
		this.from = leader.position();
		this.lodge = WorksPostBlockEntity.near(leader.level(), leader.blockPosition(), Work.LODGE, WorkService.REACH);
		this.tower = WorksPostBlockEntity.near(leader.level(), leader.blockPosition(), Work.TOWER, WorkService.REACH);
		this.warm = WorksPostBlockEntity.near(leader.level(), leader.blockPosition(), Work.SPRING, WorkService.REACH) >= Work.STAGES;
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(HuntTrip::tick);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("hunt")
			.then(Commands.literal("home").executes(c -> home(c.getSource().getPlayerOrException()) ? 1 : 0))
			.then(Commands.literal("next").executes(c -> offered(c.getSource().getPlayerOrException()) ? 1 : 0))));
	}

	static void begin(final ServerPlayer leader, final HuntSpawns.Rule rule, final int level, final int paid, final boolean chain) {
		TRIPS.add(new HuntTrip(leader, rule, level, paid, chain ? new HuntChain() : null, null));
	}

	/** After the quarry of a writ, which costs nothing. */
	static void begin(final ServerPlayer leader, final Writ writ, final int level) {
		TRIPS.add(new HuntTrip(leader, writ.quarry(), level, 0, null, writ));
	}

	/** The hunt this hunter is on, or null. */
	private static @Nullable HuntTrip of(final ServerPlayer hunter) {
		return TRIPS.stream().filter(trip -> trip.stage == Stage.LOOKING ? trip.leader.equals(hunter.getUUID()) : trip.party.contains(hunter.getUUID())).findFirst().orElse(null);
	}

	public static boolean on(final ServerPlayer hunter) {
		return of(hunter) != null;
	}

	/** Whether this hunter set out warm from a hot spring, on the hunt they are on. */
	public static boolean warm(final ServerPlayer hunter) {
		HuntTrip trip = of(hunter);
		return trip != null && trip.warm;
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
		if (trip.chain != null && trip.stage == Stage.RESTING) {
			pay(hunter, trip.chain.pot());
			trip.chain.over(hunter, trip.chain.pot());
		} else {
			trip.lost(hunter);
		}
		HomesteadTravel.carry(hunter, hunter.level(), trip.from);
		return true;
	}

	/** Puts what may come next before the hunter who chooses it again; whether there is anything to choose. */
	private static boolean offered(final ServerPlayer hunter) {
		HuntTrip trip = resting(hunter);
		if (trip != null) {
			ServerPlayNetworking.send(hunter, trip.chain.offered(HuntChain.REST - trip.age));
		}
		return trip != null;
	}

	/** The hunt this hunter is on and chooses for, if it is at rest between two beasts, or null. */
	private static @Nullable HuntTrip resting(final ServerPlayer hunter) {
		HuntTrip trip = of(hunter);
		return trip != null && trip.stage == Stage.RESTING && trip.here(hunter.level().getServer(), hunter.level()).stream().findFirst().orElse(null) == hunter ? trip : null;
	}

	/** The next of a run is chosen by its place among those offered, after a rest or straight on, or the way home by any other number. */
	public static void next(final ServerPlayer hunter, final int pick, final boolean rest) {
		HuntTrip trip = resting(hunter);
		if (trip == null) {
			return;
		}
		if (pick < 0 || pick >= trip.chain.nexts().size()) {
			trip.age = HuntChain.REST;
			return;
		}
		HuntChain.Next next = trip.chain.nexts().get(pick);
		HuntSpawns.Rule found = Departure.rule(next.kind());
		if (found != null) {
			trip.rule = found;
			trip.level = next.level();
			trip.beast = null;
			trip.stage = Stage.SETTLING;
			trip.age = 0;
			trip.scarred = next.scarred();
			trip.chain.stake((rest ? 0 : HuntChain.STAKE) + (trip.scarred ? HuntChain.SCARRED : 0));
			for (ServerPlayer each : trip.here(hunter.level().getServer(), hunter.level())) {
				if (rest) {
					HuntChain.rested(each, HuntChain.RESTED);
				}
				each.sendSystemMessage(Component.translatable("message.mistinn.departure.there", found.type().getDescription()).withStyle(ChatFormatting.GOLD));
			}
		}
	}

	private static void pay(final ServerPlayer hunter, final int shards) {
		if (shards > 0) {
			hunter.sendSystemMessage(Component.translatable("message.mistinn.chain.paid").withStyle(ChatFormatting.GOLD));
			HuntRewards.give(hunter, List.of(new ItemStack(HuntItems.CORE_SHARD, shards)));
		}
	}

	/** What is in the pot is lost to a hunter who falls, or goes with a beast about. */
	private void lost(final ServerPlayer hunter) {
		if (this.chain != null && this.chain.pot() > 0) {
			hunter.sendSystemMessage(Component.translatable("message.mistinn.chain.lost", this.chain.pot()).withStyle(ChatFormatting.GRAY));
		}
		if (this.chain != null) {
			this.chain.over(hunter, 0);
		}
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
		this.party.removeIf(id -> {
			ServerPlayer each = server.getPlayerList().getPlayer(id);
			boolean fell = each != null && !each.isAlive();
			if (fell) {
				this.lost(each);
			}
			return fell;
		});
		return switch (this.stage) {
			case LOOKING -> this.looks(server, world);
			case SETTLING -> this.settles(server, world);
			case OUT -> this.out(server, world);
			case RESTING -> this.rests(server, world);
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
			if (this.lodge >= 2) {
				HuntChain.rested(each, 1.0F);
			}
			HomesteadTravel.carry(each, world, Vec3.atBottomCenterOf(camp));
			each.sendSystemMessage(Component.translatable("message.mistinn.departure.there", this.rule.type().getDescription()).withStyle(ChatFormatting.GOLD));
			if (this.warm) {
				each.sendSystemMessage(Component.translatable("message.mistinn.spring.warm").withStyle(ChatFormatting.AQUA));
			}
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
				if (this.scarred) {
					found.setMark(BeastMark.SCARRED);
				}
				if (this.writ != null) {
					this.writ.put(found);
				} else {
					BeastSize.settle(found, here.getFirst(), this.tower);
				}
				this.beast = found.getUUID();
				if (this.chain != null) {
					this.chain.met(world.getGameTime());
				}
				this.stage = Stage.OUT;
				this.release(world);
				return true;
			}
		}
		if (this.age < SETTLES + WAITS) {
			return true;
		}
		// nowhere for it after all: home again, and the salt with them
		if (this.chain != null && this.chain.wins() > 0) {
			here.forEach(each -> each.sendSystemMessage(Component.translatable("message.mistinn.chain.no_room").withStyle(ChatFormatting.GRAY)));
			this.payOut(here);
			here.forEach(each -> this.chain.over(each, 0));
		} else {
			this.nothing(here.getFirst(), "no_room");
		}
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
			if (this.chain != null) {
				this.won(this.here(server, world), world.getGameTime());
			}
		}
		return true;
	}

	/** One of a run is down: the pot is paid out if it is time, and what may come next is put before the hunters. */
	private void won(final List<ServerPlayer> here, final long now) {
		this.chain.won(this.level, now);
		here.forEach(this.chain::remembered);
		if (this.chain.pays()) {
			this.payOut(here);
		}
		if (this.chain.wins() >= HuntChain.MOST) {
			here.forEach(each -> this.chain.over(each, 0));
			return;
		}
		ServerPlayer chooses = here.getFirst();
		List<HuntChain.Next> nexts = new ArrayList<>(HuntChain.after(HuntLog.get(chooses), EntityType.getKey(this.rule.type()).getPath(), this.level, chooses.getRandom()));
		if (this.lodge >= Work.STAGES) {
			nexts.add(HuntChain.scarred(HuntLog.get(chooses), nexts, chooses.getRandom()));
		}
		this.chain.offer(nexts);
		this.stage = Stage.RESTING;
		MutableComponent again = Component.translatable("message.mistinn.chain.choose");
		chooses.sendSystemMessage(again.withStyle(style -> style.withColor(ChatFormatting.GOLD).withUnderlined(true).withClickEvent(new ClickEvent.RunCommand(NEXT))));
	}

	private void payOut(final List<ServerPlayer> here) {
		int pot = this.chain.take();
		here.forEach(each -> pay(each, pot));
	}

	/** Between two: the choice is put before them once the dust has settled, and not made in time it is the way home. */
	private boolean rests(final MinecraftServer server, final ServerLevel world) {
		List<ServerPlayer> here = this.here(server, world);
		if (here.isEmpty()) {
			return false;
		}
		if (this.age == OFFERS) {
			offered(here.getFirst());
		}
		if (this.age < HuntChain.REST) {
			if (this.age % 20 == 0) {
				here.forEach(each -> each.sendSystemMessage(Component.translatable("message.mistinn.chain.rest", (HuntChain.REST - this.age) / 20).withStyle(ChatFormatting.GOLD), true));
			}
			return true;
		}
		this.payOut(here);
		here.forEach(each -> this.chain.over(each, 0));
		here.forEach(each -> HomesteadTravel.carry(each, world, this.from));
		return false;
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
