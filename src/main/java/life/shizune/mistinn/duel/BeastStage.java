package life.shizune.mistinn.duel;

import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.registry.HuntEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Where a 歷戰 great beast is met head on: one place for each body, shared by the kinds that body is built on (a rockjaw,
 * a magma rockjaw and an obsidian rockjaw all come out of the same canyon), and one opening, baked once for the body and
 * played for each of its kinds. Every place is an island of its own ground on the duel ground's sea, ringed by a wall
 * no beast breaks and roofed high enough for the ones that fly. The ids are shared by clips, emblems and translations.
 */
public enum BeastStage {
	/** 重足類: a canyon floor of broken stone; it shoulders out between two rock pillars. */
	HEAVYFOOT("heavyfoot", 0, 30, 230, 9.0, -6.5, 0x9C8468),
	/** 翼爪類: a ridge of black rock and slag; it comes down out of the sky. */
	WINGCLAW("wingclaw", 1, 30, 234, 9.0, -5.5, 0xD8573A),
	/** 毛牙類: a snowfield among spruce stumps; it drops from a crag. */
	FURFANG("furfang", 2, 28, 210, 8.0, -3.5, 0xA9C8E8),
	/** 迅牙類: a grass steppe under a storm; it runs a ring round the hunter before it stops. */
	SWIFTFANG("swiftfang", 3, 30, 222, 8.5, -5.0, 0xE8D25A),
	/** 長鱗類: open sand between sandstone teeth; it comes up out of the ground. */
	LONGSCALE("longscale", 4, 34, 222, 9.0, -8.0, 0xD9A75E),
	/** 甲殼類: a shore of sand and pools; it walks sideways out of the surf. */
	SHELLBACK("shellback", 5, 28, 216, 8.0, -3.5, 0x4FA08A),
	/** 節足類: a forest clearing; it springs in from the trees. */
	JOINTLEG("jointleg", 6, 28, 216, 8.0, -3.5, 0xA586D8),
	/** 蛙躍類: a marsh of mud and reeds; it comes down out of a great leap. */
	LEAPER("leaper", 7, 30, 208, 9.0, -4.0, 0x6CC98A),
	/** 古龍類: a ring of old stones on a peak in the mist; it comes down slowly out of it. */
	ELDER("elder", 8, 38, 246, 11.0, -9.0, 0xE6D7A6),
	/** 燼脊獸: badlands with embers in the cracks; it walks out of its own smoke. */
	CINDERBACK("cinderback", 9, 28, 216, 7.5, -3.5, 0xE0683A),
	/** 磨晶獸: a cave floor of deepslate and crystal; it bursts up out of the stone. */
	GRINDMAW("grindmaw", 10, 28, 194, 7.5, -3.0, 0x6FD6E0);

	/** How far apart the places stand on the sea, and where the row of them is. */
	private static final int APART = 160;
	private static final int ROW_X = -800;
	private static final int ROW_Z = -480;
	private static final int FLOOR_Y = 64;

	public final String id;
	public final BlockPos origin;
	/** How far the floor reaches from the middle; the wall stands just past it. */
	public final int reach;
	/** How long the opening runs, in ticks. */
	public final int opening;
	/** How far south of the middle the hunter stands as the fight begins, and the beast (its middle; north is negative). */
	public final double hunterZ;
	public final double foeZ;
	/** Its emblem's one metal, lit: the colour of its light and its embers on the list. */
	public final int metal;

	BeastStage(final String id, final int place, final int reach, final int opening, final double hunterZ, final double foeZ, final int metal) {
		this.id = id;
		this.origin = new BlockPos(ROW_X + place * APART, FLOOR_Y, ROW_Z);
		this.reach = reach;
		this.opening = opening;
		this.hunterZ = hunterZ;
		this.foeZ = foeZ;
		this.metal = metal;
	}

	/** Where the hunter stands as the opening begins, from the middle: coming in from the south. */
	public Vec3 hunterFrom() {
		return new Vec3(0.0, 1.0, this.hunterZ + 6.0);
	}

	public Vec3 hunterMark() {
		return new Vec3(0.0, 1.0, this.hunterZ);
	}

	public Vec3 foeMark() {
		return new Vec3(0.0, 1.0, this.foeZ);
	}

	/** The great beast of this kind: the two with bodies of their own are not in the hunts' table. */
	public static EntityType<? extends Mob> type(final String kind) {
		return switch (kind) {
			case "cinderback" -> HuntEntities.CINDERBACK;
			case "grindmaw" -> HuntEntities.GRINDMAW;
			default -> java.util.Objects.requireNonNull(HuntKinds.byId(kind), kind).type();
		};
	}
}
