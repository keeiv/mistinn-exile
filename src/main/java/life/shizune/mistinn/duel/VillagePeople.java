package life.shizune.mistinn.duel;

import com.mojang.serialization.Codec;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.station.StaffRole;
import life.shizune.mistinn.station.StationHand;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The people of 神火村: who stands where, and who walks about. They are people, each with a face of their own; they
 * are put in once for a world and stay.
 */
public final class VillagePeople {
	/** Everyone the village puts in carries this. */
	public static final String TAG = "mistinn.godfire";
	/** Raised when somebody is added or moved: a world that has an older village's people gets them again. */
	private static final int VERSION = 3;

	/** Which village's people this world has, kept on the duel ground. */
	public static final AttachmentType<Integer> PEOPLED = AttachmentRegistry.<Integer>builder()
		.persistent(Codec.INT)
		.buildAndRegister(Mistinn.id("godfire_people"));

	/** One of them: who, where from the square's middle, which way they face, and how far they stray. */
	private record Place(StaffRole role, int x, int y, int z, float yaw, int stray) {
	}

	private static final int UP = DuelVillage.TERRACE;
	private static final List<Place> PLACES = List.of(
		// the ones a hunter has business with
		new Place(StaffRole.GODFIRE_HEAD, 6, 1, -3, 180.0F, 0),
		new Place(StaffRole.GODFIRE_QUEST, -7, 1, -4, 0.0F, 0),
		new Place(StaffRole.GODFIRE_HALL, -21, 1, -6, 180.0F, 0),
		new Place(StaffRole.GODFIRE_SMITH, 16, 1, -2, 90.0F, 0),
		new Place(StaffRole.GODFIRE_ARMOURER, 19, 1, 1, 90.0F, 0),
		new Place(StaffRole.GODFIRE_TEA, -7, 1, 21, -90.0F, 0),
		new Place(StaffRole.GODFIRE_MERCHANT, 7, 1, 21, 90.0F, 0),
		new Place(StaffRole.GODFIRE_PORTER, 4, 1, 28, 135.0F, 3),
		new Place(StaffRole.GODFIRE_GUIDE, 2, 1, VillageValley.ARRIVAL - 4, 0.0F, 0),
		// the fire's own
		new Place(StaffRole.GODFIRE_WARDEN, 0, UP + 1, -21, 0.0F, 0),
		new Place(StaffRole.GODFIRE_BELLOWS_MAN, -6, UP + 2, -25, -90.0F, 0),
		new Place(StaffRole.GODFIRE_BELLOWS_WOMAN, 6, UP + 2, -25, 90.0F, 0),
		new Place(StaffRole.GODFIRE_CHARCOAL, -19, UP + 1, -17, 0.0F, 3),
		new Place(StaffRole.GODFIRE_WATCHMAN, 20, UP + 1, -20, 180.0F, 5),
		// and everyone else
		new Place(StaffRole.GODFIRE_APPRENTICE, -16, 1, 1, -90.0F, 4),
		new Place(StaffRole.GODFIRE_ANGLER, 34, UP + 1, -19, -90.0F, 0),
		new Place(StaffRole.GODFIRE_FISHERWOMAN, -11, 1, 31, 0.0F, 2),
		new Place(StaffRole.GODFIRE_WEAVER, 11, 1, 30, 0.0F, 2),
		new Place(StaffRole.GODFIRE_LAMPLIGHTER, 0, 1, 12, 180.0F, 9),
		new Place(StaffRole.GODFIRE_TRAINEE, 22, 1, 13, -90.0F, 3),
		// the crowd: out for the evening, each keeping to their own end of the village
		new Place(StaffRole.GODFIRE_FOLK_1, 1, 1, 46, 180.0F, 5),
		new Place(StaffRole.GODFIRE_FOLK_2, -3, 1, 39, -90.0F, 4),
		new Place(StaffRole.GODFIRE_FOLK_3, -15, 1, 26, 90.0F, 3),
		new Place(StaffRole.GODFIRE_FOLK_4, 3, 1, 43, 90.0F, 3),
		new Place(StaffRole.GODFIRE_FOLK_5, 10, 1, 6, 0.0F, 8),
		new Place(StaffRole.GODFIRE_FOLK_6, 36, 1, 8, 90.0F, 4),
		new Place(StaffRole.GODFIRE_FOLK_7, -1, 1, 27, 0.0F, 7),
		new Place(StaffRole.GODFIRE_FOLK_8, -4, 1, 6, 180.0F, 9),
		// and again, further off: the same few faces are a village's whole evening
		new Place(StaffRole.GODFIRE_FOLK_1, -20, UP + 1, -17, 0.0F, 4),
		new Place(StaffRole.GODFIRE_FOLK_2, 5, 1, 14, 180.0F, 6),
		new Place(StaffRole.GODFIRE_FOLK_3, -4, 1, 20, -90.0F, 2),
		new Place(StaffRole.GODFIRE_FOLK_4, -18, 1, 28, 0.0F, 3),
		new Place(StaffRole.GODFIRE_FOLK_5, 16, 1, 6, 90.0F, 4),
		new Place(StaffRole.GODFIRE_FOLK_6, -34, 1, 3, 90.0F, 3),
		new Place(StaffRole.GODFIRE_FOLK_7, 5, 1, 38, 90.0F, 2),
		new Place(StaffRole.GODFIRE_FOLK_8, 26, 1, 22, 0.0F, 5),
		new Place(StaffRole.GODFIRE_FOLK_1, 24, 1, 12, 90.0F, 3),
		new Place(StaffRole.GODFIRE_FOLK_2, -9, 1, 9, 45.0F, 6),
		new Place(StaffRole.GODFIRE_FOLK_3, 12, UP + 1, -16, 180.0F, 5),
		new Place(StaffRole.GODFIRE_FOLK_4, 4, 1, 22, 90.0F, 2),
		new Place(StaffRole.GODFIRE_FOLK_5, -2, 1, 33, 0.0F, 8),
		new Place(StaffRole.GODFIRE_FOLK_6, 9, 1, -3, -45.0F, 5),
		new Place(StaffRole.GODFIRE_FOLK_7, -24, 1, 20, 0.0F, 4),
		new Place(StaffRole.GODFIRE_FOLK_8, 2, 1, 52, 180.0F, 6));

	/** The village's hens, where they scratch about, and its other cats. */
	private static final int[][] HENS = {{-30, 21}, {-32, 22}, {24, 21}, {30, 11}, {-22, 30}};
	private static final int[][] CATS = {{16, 20}, {-12, 8}};

	private VillagePeople() {
	}

	/** Loads the class with the mod. */
	public static void init() {
		java.util.Objects.requireNonNull(PEOPLED);
	}

	/** Puts the village's people in, if this world has not got them: everyone at their place, and the cat on the tea shed's counter. */
	public static void settle(final ServerLevel ground) {
		if (ground.getAttachedOrElse(PEOPLED, 0) >= VERSION) {
			return;
		}
		Vec3 middle = Vec3.atCenterOf(DuelVillage.ORIGIN);
		for (net.minecraft.world.entity.Entity old : ground.getEntities((net.minecraft.world.entity.Entity) null, new AABB(middle, middle).inflate(140.0),
			each -> each.entityTags().contains(TAG))) {
			old.discard();
		}
		for (Place place : PLACES) {
			StationHand hand = MistinnEntities.STATION_HAND.create(ground, EntitySpawnReason.EVENT);
			if (hand == null) {
				continue;
			}
			BlockPos at = DuelVillage.ORIGIN.offset(place.x, place.y, place.z);
			hand.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, place.yaw, 0.0F);
			hand.setYHeadRot(place.yaw);
			hand.setYBodyRot(place.yaw);
			hand.setRole(place.role);
			hand.setHomeTo(at, place.stray);
			hand.addTag(TAG);
			ground.addFreshEntity(hand);
		}
		Cat cat = net.minecraft.world.entity.EntityTypes.CAT.create(ground, EntitySpawnReason.EVENT);
		if (cat != null) {
			BlockPos at = DuelVillage.ORIGIN.offset(-6, 2, 19);
			cat.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90.0F, 0.0F);
			cat.setPersistenceRequired();
			cat.setPermanentlyInvulnerable(true);
			cat.setInSittingPose(true);
			cat.setOrderedToSit(true);
			cat.setCustomName(net.minecraft.network.chat.Component.translatable("village.mistinn.cat"));
			cat.addTag(TAG);
			ground.addFreshEntity(cat);
		}
		for (int[] hen : HENS) {
			beast(ground, net.minecraft.world.entity.EntityTypes.CHICKEN.create(ground, EntitySpawnReason.EVENT), hen[0], hen[1]);
		}
		for (int[] other : CATS) {
			beast(ground, net.minecraft.world.entity.EntityTypes.CAT.create(ground, EntitySpawnReason.EVENT), other[0], other[1]);
		}
		ground.setAttached(PEOPLED, VERSION);
	}

	/** One of the village's animals, put down where it lives: it stays, and nothing harms it. */
	private static void beast(final ServerLevel ground, final net.minecraft.world.entity.Mob beast, final int x, final int z) {
		if (beast == null) {
			return;
		}
		BlockPos at = DuelVillage.ORIGIN.offset(x, 1, z);
		beast.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, x * 37.0F, 0.0F);
		beast.setPersistenceRequired();
		beast.setPermanentlyInvulnerable(true);
		beast.addTag(TAG);
		ground.addFreshEntity(beast);
	}
}
