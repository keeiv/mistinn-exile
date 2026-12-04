package life.shizune.mistinn.duel;

import java.util.function.Supplier;
import life.shizune.mistinn.registry.MistinnEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 正面交鋒: the fights a hunter can ask for, one against each of the road of rust's great ones. Each has a place of
 * its own in the duel ground, a short pretext played as its opening, and the marks the opening ends on: where the
 * hunter and the other stand, blade drawn, when the fight is handed over. The ids are shared by saves, clips,
 * sounds and translations.
 */
public enum Duel {
	/** Lamp oil carried up the lighthouse; the great lamp dies as the hunter reaches it. */
	SNUFFER("snuffer", () -> MistinnEntities.SNUFFER, new BlockPos(0, 100, 0), 190, new Vec3(-0.5, 1.0, 5.2),
		new Vec3(-1.6, 1.0, 5.0), -126.9F, new Vec3(1.6, 1.0, 2.6), 53.1F, 86),
	/** A new bell rope carried up the fog-bell station; the great bell tolls by itself and the hatch falls shut. */
	SUNKEN_BELL("bell", () -> MistinnEntities.SUNKEN_BELL, new BlockPos(200, 78, 0), 200, new Vec3(4.7, 1.0, 2.4),
		new Vec3(-2.4, 1.0, 5.2), -139.8F, new Vec3(0.3, 1.0, 2.0), 40.2F, 84),
	/** A sack of salt carried into the dead salt works; the wheel in the yard is not dead, and the gate comes down. */
	RUST_WHEEL("wheel", () -> MistinnEntities.RUST_WHEEL, new BlockPos(-200, 63, 0), 210, new Vec3(0.0, 1.0, 11.2),
		new Vec3(-0.9, 1.0, 5.8), 102.0F, new Vec3(-4.59, 1.0, 5.018), -78.0F, 86),
	/** A nap beside a golden bell: behind closed eyes, the 3412 no hand has held is there first, blade in hand; the hunter's draw meets their cut. */
	RUST_APOSTLE("apostle", () -> MistinnEntities.RUST_APOSTLE, new BlockPos(0, 180, 240), 200, new Vec3(0.0, 1.0, 6.5),
		new Vec3(0.0, 1.0, 3.1), 180.0F, new Vec3(0.0, 1.0, -2.6), 0.0F, 166);

	public final String id;
	private final Supplier<EntityType<? extends Mob>> foe;
	/** The middle of the place's floor: every mark is measured from the middle of this block's top. */
	public final BlockPos origin;
	/** How long the opening runs, in ticks: the same as its clips, which the game test holds it to. */
	public final int opening;
	/** Where the hunter stands as the opening begins, from the origin: its clip's first place, so that the body is not seen fetched there. */
	private final Vec3 hunterFrom;
	/** Where the hunter and the other stand as the fight begins, from the origin, and which way each faces. */
	private final Vec3 hunterMark;
	public final float hunterYaw;
	private final Vec3 foeMark;
	public final float foeYaw;
	/** The tick of the opening on which the place itself changes (the great lamp dies, the hatch falls shut). */
	public final int turn;

	Duel(final String id, final Supplier<EntityType<? extends Mob>> foe, final BlockPos origin, final int opening, final Vec3 hunterFrom,
		final Vec3 hunterMark, final float hunterYaw, final Vec3 foeMark, final float foeYaw, final int turn) {
		this.id = id;
		this.foe = foe;
		this.origin = origin;
		this.opening = opening;
		this.hunterFrom = hunterFrom;
		this.hunterMark = hunterMark;
		this.hunterYaw = hunterYaw;
		this.foeMark = foeMark;
		this.foeYaw = foeYaw;
		this.turn = turn;
	}

	public EntityType<? extends Mob> foe() {
		return this.foe.get();
	}

	/** The middle of the floor, in the world: the point the opening's clips are measured from. */
	public Vec3 centre() {
		return new Vec3(this.origin.getX() + 0.5, this.origin.getY(), this.origin.getZ() + 0.5);
	}

	/** Where the hunter stands as the opening begins. */
	public Vec3 hunterFrom() {
		return this.centre().add(this.hunterFrom);
	}

	/** Where the hunter stands as the fight begins. */
	public Vec3 hunterMark() {
		return this.centre().add(this.hunterMark);
	}

	/** Where the other stands as the fight begins. */
	public Vec3 foeMark() {
		return this.centre().add(this.foeMark);
	}

	public static @Nullable Duel byId(final String id) {
		for (Duel duel : values()) {
			if (duel.id.equals(id)) {
				return duel;
			}
		}
		return null;
	}

	public static @Nullable Duel byIndex(final int index) {
		return index >= 0 && index < values().length ? values()[index] : null;
	}
}
