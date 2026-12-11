package life.shizune.mistinn.faction;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.AbstractVillager;

/**
 * 泰拉休戰: the Terra highlands keep out of the factions' quarrel. Their squares are nobody's to take or fight over, and the only
 * people of a faction who walk there are the station's, who go everywhere to bring the fallen home. Anyone else's found there (a
 * band that strayed, a patrol, a rift's hound, or whoever stood there before the truce) is gone from the highlands at once; the
 * 晶耕族, the great creatures and the beasts belong to no faction and are left as they are, and so are villagers and travelling
 * traders, who cannot fight: only the villages' fighters (their militia and golems) are sent off.
 */
public final class TerraTruce {
	/** Ticks between two sweeps of the highlands round each hunter, and how far round them a sweep reaches. */
	private static final int SWEEP = 20;
	private static final double REACH = 160.0;

	private TerraTruce() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> cleanse(server.overworld()));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % SWEEP == 0 && Territory.runs(server)) {
				sweep(server);
			}
		});
	}

	/** Whether this column lies in the Terra highlands. */
	public static boolean terra(final ServerLevel level, final double x, final double z) {
		Domain domain = DomainService.at(level, x, z);
		return domain != null && domain.kind() == Domain.Kind.TERRA;
	}

	/** Whether this faction is kept off this column: everyone but the station, in the highlands. */
	public static boolean closed(final ServerLevel level, final double x, final double z, final Faction faction) {
		return faction != Faction.STATION && terra(level, x, z);
	}

	/** The same for a whole square, by its middle. */
	public static boolean closed(final ServerLevel level, final Hold hold, final Faction faction) {
		return closed(level, hold.middleX(), hold.middleZ(), faction);
	}

	/** Whether this creature is a fighter of a faction the highlands are closed to, and stands in them. */
	public static boolean outsider(final ServerLevel level, final Mob mob) {
		Faction faction = Faction.of(mob);
		// a villager or a trader carries no weapon and takes no side in a fight
		return faction != null && !(mob instanceof AbstractVillager) && mob.isAlive() && closed(level, mob.getX(), mob.getZ(), faction);
	}

	/** Every highland square anyone but the station held, or called home, is let go: for worlds from before the truce. */
	public static void cleanse(final ServerLevel level) {
		Map<Long, Hold> all = Territory.all(level);
		boolean changed = false;
		for (Hold hold : List.copyOf(all.values())) {
			if (!terra(level, hold.middleX(), hold.middleZ())) {
				continue;
			}
			Optional<Faction> home = hold.home().filter(faction -> faction == Faction.STATION);
			Optional<Faction> owner = hold.owner().filter(faction -> faction == Faction.STATION);
			if (!home.equals(hold.home()) || !owner.equals(hold.owner())) {
				all.put(hold.key(), new Hold(hold.x(), hold.z(), home, owner, owner.isPresent() ? hold.strength() : 0));
				changed = true;
			}
		}
		if (changed) {
			Territory.keep(level, all);
		}
	}

	/** Takes away every outsider standing in the highlands within reach of a hunter. Returns how many there were. */
	public static int sweep(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		int gone = 0;
		for (ServerPlayer player : level.players()) {
			if (!nearTerra(level, player)) {
				continue;
			}
			for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(REACH), mob -> outsider(level, mob))) {
				mob.discard();
				gone++;
			}
		}
		return gone;
	}

	/** Whether a hunter is in the highlands, or close enough to them for the sweep to reach in. */
	private static boolean nearTerra(final ServerLevel level, final ServerPlayer player) {
		for (Domain domain : DomainService.of(level.getServer(), Domain.Kind.TERRA)) {
			if (domain.covers(player.getX(), player.getZ(), REACH)) {
				return true;
			}
		}
		return false;
	}
}
