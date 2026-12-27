package life.shizune.mistinn.wendrake;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Keeps each hunter and their wendrake to one another over any distance: notes where it has got to ({@link Kept}), keeps
 * the little ground about it at work while it is on its way and nobody else is there to, wakes that ground again when the
 * hunter comes back into the world, and finds one the world has lost.
 */
public final class Keeping {
	/**
	 * The ground about a wendrake on its way: loaded and at work, and its world with it, for as long as it is asked for
	 * again. It lets go of itself, so what is behind it goes back to sleep and nothing is left awake if it stops asking.
	 */
	public static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE, Mistinn.id("wendrake"),
		new TicketType(60L, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE));
	/** How far round it, in chunks, the ground is there: it looks for its way no further than this. */
	static final int ROUND = 3;
	/** So far from the hunter as they get up again, it has to come to them. */
	public static final double PARTED = 40.0;
	/** How often the hunter's own note of it is brought up to date, the ground about it asked for, and what it is like looked at again. */
	static final int NOTES = 20;
	private static final int HOLDS = 10;
	static final int LOOKS = 1200;
	/** How many looks at ground that is there and at work, and it not on it, before it is taken as lost. */
	private static final int LOST = 16;
	/** How long after a hunter gets up it is asked how far off it is: only then are they where they wake. */
	private static final int SETTLES = 5;

	private static final Map<UUID, Integer> MISSED = new HashMap<>();
	private static final Map<UUID, Integer> RISEN = new HashMap<>();

	private Keeping() {
	}

	public static void register() {
		Whereabouts.register();
		ServerTickEvents.END_SERVER_TICK.register(Keeping::tick);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer hunter) {
				fell(hunter);
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> {
			if (!alive) {
				RISEN.put(now.getUUID(), SETTLES);
			}
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof ServerPlayer rider) {
				Wendrake.struck(rider, source, taken);
			}
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof Wendrake self) {
				parted(self);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			MISSED.clear();
			RISEN.clear();
		});
	}

	/** Asks for the ground about {@code middle} to be there and at work a little longer. */
	static void hold(final ServerLevel level, final ChunkPos middle) {
		level.getChunkSource().addTicketWithRadius(TICKET, middle, ROUND);
	}

	/** What a hunter keeps of their wendrake, or null for one who has none. */
	public static @Nullable Kept of(final ServerPlayer hunter) {
		return hunter.getAttached(Kept.KEPT);
	}

	/** The wendrake itself, if it is anywhere that is awake. */
	public static @Nullable Wendrake find(final ServerPlayer hunter) {
		Kept kept = of(hunter);
		if (kept == null) {
			return null;
		}
		for (ServerLevel level : hunter.level().getServer().getAllLevels()) {
			if (level.getEntity(kept.id()) instanceof Wendrake own && !own.isRemoved()) {
				return own;
			}
		}
		return null;
	}

	/** It is this hunter's from now on. */
	static void take(final ServerPlayer hunter, final Wendrake self) {
		hunter.setAttached(Kept.KEPT, new Kept(self.getUUID(), self.turn(), GlobalPos.of(self.level().dimension(), self.blockPosition()), false, look(self)));
		show(hunter, self);
	}

	/** Calls it from wherever it is: it sets out, and takes as long as it takes. */
	public static void call(final ServerPlayer hunter) {
		Kept kept = of(hunter);
		if (kept != null && !kept.coming()) {
			hunter.setAttached(Kept.KEPT, kept.now(kept.at(), true));
			Wendrake own = find(hunter);
			if (own != null) {
				own.setOut(null);
			}
		}
	}

	/** Each second, from the creature itself: where it is, and now and then what it is like. */
	static void note(final ServerPlayer hunter, final Wendrake self) {
		Kept kept = of(hunter);
		if (kept == null) {
			return;
		}
		Kept now = kept.now(self.ground(), self.isComing());
		hunter.setAttached(Kept.KEPT, self.tickCount % LOOKS < NOTES ? now.looking(look(self)) : now);
		show(hunter, self);
	}

	/** What the hunter's own map is told of it. */
	private static void show(final ServerPlayer hunter, final Wendrake self) {
		Whereabouts now = new Whereabouts(GlobalPos.of(self.level().dimension(), self.blockPosition()), self.isComing(), self.isDowned());
		if (!now.equals(hunter.getAttached(Whereabouts.WHERE))) {
			hunter.setAttached(Whereabouts.WHERE, now);
		}
	}

	/** It is let go of, or it is dead: the hunter has none. */
	static void forget(final ServerPlayer hunter) {
		hunter.removeAttached(Kept.KEPT);
		hunter.removeAttached(Whereabouts.WHERE);
	}

	/** It has gone out of the world where nothing can follow: it is looked for from the last ground it stood on. */
	static void lost(final ServerPlayer hunter, final Wendrake self) {
		Kept kept = of(hunter);
		if (kept != null) {
			self.setComing(true);
			hunter.setAttached(Kept.KEPT, kept.now(self.ground(), true).looking(look(self)));
		}
	}

	/** As its ground goes to sleep or it goes with its world: what it is like by then. */
	private static void parted(final Wendrake self) {
		ServerPlayer hunter = self.isTamed() ? self.hunter() : null;
		Kept kept = hunter == null ? null : of(hunter);
		if (kept != null && kept.id().equals(self.getUUID()) && kept.turn() == self.turn() && self.getRemovalReason() != null && self.getRemovalReason().shouldSave()) {
			hunter.setAttached(Kept.KEPT, kept.now(self.ground(), self.isComing()).looking(look(self)));
		}
	}

	/** What it is like now, all but the long way it has come. */
	static CompoundTag look(final Wendrake self) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, self.registryAccess());
		self.saveWithoutId(output);
		CompoundTag tag = output.buildResult();
		tag.remove("Trail");
		return tag;
	}

	private static void fell(final ServerPlayer hunter) {
		if (hunter.getVehicle() instanceof Wendrake) {
			// out of the saddle, and down beside it
			hunter.stopRiding();
		}
		Wendrake own = find(hunter);
		if (own != null && own.level() == hunter.level() && own.distanceTo(hunter) < 64.0F) {
			own.mourn(hunter.blockPosition());
		}
	}

	private static void tick(final MinecraftServer server) {
		if (!RISEN.isEmpty()) {
			for (UUID id : List.copyOf(RISEN.keySet())) {
				int left = RISEN.merge(id, -1, Integer::sum);
				if (left <= 0) {
					RISEN.remove(id);
					ServerPlayer hunter = server.getPlayerList().getPlayer(id);
					if (hunter != null && hunter.isAlive()) {
						risen(hunter);
					}
				}
			}
		}
		if (server.getTickCount() % HOLDS == 0) {
			for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
				Kept kept = of(hunter);
				if (kept != null && kept.coming()) {
					watch(server, hunter, kept);
				}
			}
		}
	}

	/** A hunter up again where they wake: it is near them, or it comes. */
	private static void risen(final ServerPlayer hunter) {
		Kept kept = of(hunter);
		if (kept == null || kept.coming()) {
			return;
		}
		Wendrake own = find(hunter);
		GlobalPos at = own == null ? kept.at() : GlobalPos.of(own.level().dimension(), own.blockPosition());
		if (at.dimension().equals(hunter.level().dimension()) && Trail.flat(at.pos(), hunter.blockPosition()) < PARTED) {
			return;
		}
		hunter.setAttached(Kept.KEPT, kept.now(at, true));
		if (own != null) {
			own.setOut(own.mourns());
		}
	}

	/**
	 * One on its way: the ground it is on is asked for again, whether or not it is awake to ask. Where it is not on the ground
	 * it was last seen on, once that is there to be looked at, it is found again.
	 */
	private static void watch(final MinecraftServer server, final ServerPlayer hunter, final Kept kept) {
		Wendrake own = find(hunter);
		if (own != null && own.level() instanceof ServerLevel level) {
			hold(level, own.chunkPosition());
			MISSED.remove(hunter.getUUID());
			return;
		}
		ServerLevel level = server.getLevel(kept.at().dimension());
		if (level == null) {
			return;
		}
		ChunkPos chunk = ChunkPos.containing(kept.at().pos());
		hold(level, chunk);
		if (!level.areEntitiesLoaded(chunk.pack()) || MISSED.merge(hunter.getUUID(), 1, Integer::sum) < LOST) {
			return;
		}
		MISSED.remove(hunter.getUUID());
		restore(level, hunter, kept);
	}

	/** It is nowhere to be found: it is there again as it was last seen, one turn on, so that the lost one is nobody's. */
	static @Nullable Wendrake restore(final ServerLevel level, final ServerPlayer hunter, final Kept kept) {
		Wendrake again = MistinnEntities.WENDRAKE.create(level, EntitySpawnReason.LOAD);
		if (again == null) {
			return null;
		}
		again.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), kept.body()));
		BlockPos at = kept.at().pos();
		again.setUUID(kept.id());
		again.setTurn(kept.turn() + 1);
		again.setComing(kept.coming());
		again.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, again.getYRot(), 0.0F);
		hunter.setAttached(Kept.KEPT, new Kept(kept.id(), kept.turn() + 1, kept.at(), kept.coming(), kept.body()));
		level.addFreshEntity(again);
		return again;
	}
}
