package life.shizune.mistinn.faction;

import com.mojang.serialization.Codec;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.rift.RiftHound;
import life.shizune.mistinn.rift.RiftWalker;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.raid.Raider;
import org.jspecify.annotations.Nullable;

/**
 * 勢力: who walks the land and quarrels over it. 裂地者 come out of the sky rifts, 土匪 live off whoever passes, 村民 guard their fields,
 * 窳民 raid them, and the 鏽錨站 sends its people out to bring the fallen home. The villages and the station stand together;
 * any other two fight where they meet. 3412 belongs to none of them: a hunter playing 3412 is a hunter like any other, and
 * 3412．鏽錨使徒 is gone for by the kind ones as anything hunting a person is ({@link Rivals}).
 */
public enum Faction {
	RIFT("rift", 0xB83A3A),
	BANDIT("bandit", 0x8F4038),
	VILLAGE("village", 0xC9A64A),
	ILLAGER("illager", 0x7D8A8F),
	STATION("station", 0xB5602C);

	public static final Codec<Faction> CODEC = Codec.STRING.xmap(Faction::byId, faction -> faction.id);

	public final String id;
	public final int colour;

	Faction(final String id, final int colour) {
		this.id = id;
		this.colour = colour;
	}

	public MutableComponent title() {
		return Component.translatable("faction.mistinn." + this.id).withColor(this.colour);
	}

	/** Whether these two fight where they meet. */
	public boolean hostile(final Faction other) {
		return this != other && !(this.kind() && other.kind());
	}

	/** Whether these leave hunters be unless struck: the villages and the station, who stand together. */
	public boolean kind() {
		return this == VILLAGE || this == STATION;
	}

	/** Whose side a creature is on, or null for none (the great ones, 3412．鏽錨使徒 and the station's own staff indoors among them). */
	public static @Nullable Faction of(final @Nullable Entity entity) {
		return switch (entity) {
			case FactionFighter fighter -> fighter.faction();
			case RiftWalker walker -> RIFT;
			case RiftHound hound -> RIFT;
			case Raider raider -> ILLAGER;
			case IronGolem golem -> golem.isPlayerCreated() ? null : VILLAGE;
			case AbstractVillager villager -> VILLAGE;
			case null, default -> null;
		};
	}

	/** Whose people this type is of, for the three that are people of the mod's own. */
	static Faction of(final EntityType<?> type) {
		return type == MistinnEntities.BANDIT ? BANDIT : type == MistinnEntities.MILITIA ? VILLAGE : STATION;
	}

	public static Faction byId(final String id) {
		for (Faction faction : values()) {
			if (faction.id.equals(id)) {
				return faction;
			}
		}
		return BANDIT;
	}
}
