package life.shizune.mistinn.duel;

import java.util.List;
import java.util.function.Supplier;
import life.shizune.mistinn.registry.MistinnEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 正面交鋒: the fights a hunter can ask for, one against each of the road of rust's great ones and one against each
 * great beast of the hunts, met as a 歷戰 one ({@link BeastStage}). Each has a place of its own in the duel
 * ground, a short pretext played as its opening, and the marks the opening ends on: where the hunter and the other
 * stand, blade drawn, when the fight is handed over. The ids are shared by saves, clips, sounds and translations; the
 * kinds on one body share its place, its opening and its words, under the body's name.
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
		new Vec3(0.0, 1.0, 3.1), 180.0F, new Vec3(0.0, 1.0, -2.6), 0.0F, 166),
	// the 歷戰 great beasts, each in the place of its body
	ROCKJAW(BeastStage.HEAVYFOOT, "rockjaw"),
	ROCKJAW_MAGMA(BeastStage.HEAVYFOOT, "rockjaw_magma"),
	ROCKJAW_OBSIDIAN(BeastStage.HEAVYFOOT, "rockjaw_obsidian"),
	SCORCHWING(BeastStage.WINGCLAW, "scorchwing"),
	SCORCHWING_RIME(BeastStage.WINGCLAW, "scorchwing_rime"),
	SCORCHWING_AZURE(BeastStage.WINGCLAW, "scorchwing_azure"),
	FROSTMANE(BeastStage.FURFANG, "frostmane"),
	FROSTMANE_MIASMA(BeastStage.FURFANG, "frostmane_miasma"),
	FROSTMANE_GOLD(BeastStage.FURFANG, "frostmane_gold"),
	STORMHIDE(BeastStage.SWIFTFANG, "stormhide"),
	STORMHIDE_MIST(BeastStage.SWIFTFANG, "stormhide_mist"),
	STORMHIDE_WHITE(BeastStage.SWIFTFANG, "stormhide_white"),
	DUNECOIL(BeastStage.LONGSCALE, "dunecoil"),
	DUNECOIL_TIDE(BeastStage.LONGSCALE, "dunecoil_tide"),
	DUNECOIL_MAGMA(BeastStage.LONGSCALE, "dunecoil_magma"),
	GREATPINCER(BeastStage.SHELLBACK, "greatpincer"),
	GREATPINCER_SALT(BeastStage.SHELLBACK, "greatpincer_salt"),
	GREATPINCER_RUST(BeastStage.SHELLBACK, "greatpincer_rust"),
	SCYTHEWEAVER(BeastStage.JOINTLEG, "scytheweaver"),
	SCYTHEWEAVER_DREAM(BeastStage.JOINTLEG, "scytheweaver_dream"),
	SCYTHEWEAVER_SILVER(BeastStage.JOINTLEG, "scytheweaver_silver"),
	DRUMBELLY(BeastStage.LEAPER, "drumbelly"),
	DRUMBELLY_BLAST(BeastStage.LEAPER, "drumbelly_blast"),
	DRUMBELLY_JADE(BeastStage.LEAPER, "drumbelly_jade"),
	MISTCROWN(BeastStage.ELDER, "mistcrown"),
	BLAZEGALE(BeastStage.ELDER, "blazegale"),
	FROSTABYSS(BeastStage.ELDER, "frostabyss"),
	CINDERBACK(BeastStage.CINDERBACK, "cinderback"),
	GRINDMAW(BeastStage.GRINDMAW, "grindmaw"),
	/** A road of salt between dead lamps, which light themselves behind whoever walks it; and one white hill too many. */
	WHITE_DRAGON("white_dragon", () -> life.shizune.mistinn.registry.DragonEntities.WHITE_DRAGON, new BlockPos(-800, 64, 400), 2400, new Vec3(0.0, 1.0, 33.0),
		new Vec3(0.0, 1.0, 11.0), 180.0F, new Vec3(0.0, 1.0, -13.0), 0.0F, 2401);

	/** Those a hunter is offered: every one but what is not yet to be spoken of. */
	private static final List<Duel> LISTED = java.util.Arrays.stream(values()).filter(Duel::listed).toList();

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
	/** Whose clips, emblem and words it shares: its own id, or its body's for a great beast. */
	public final String clip;
	/** The body a great beast is met in the place of; null for a keeper or 3412. */
	public final @Nullable BeastStage stage;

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
		this.clip = id;
		this.stage = null;
	}

	/** A 歷戰 great beast of the kind {@code kind}, met in the place of its body. */
	Duel(final BeastStage stage, final String kind) {
		this.id = kind;
		this.foe = () -> BeastStage.type(kind);
		this.origin = stage.origin;
		this.opening = stage.opening;
		this.hunterFrom = stage.hunterFrom();
		this.hunterMark = stage.hunterMark();
		this.hunterYaw = 180.0F;
		this.foeMark = stage.foeMark();
		this.foeYaw = 0.0F;
		// its place is changed tick by tick as it comes (BeastSet), and wholly by the opening's end
		this.turn = stage.opening + 1;
		this.clip = stage.id;
		this.stage = stage;
	}

	/** Whether a hunter is offered it. */
	public boolean listed() {
		return this != WHITE_DRAGON;
	}

	/** Every fight a hunter is offered, as the list has them. */
	public static List<Duel> all() {
		return LISTED;
	}

	/** How far its place goes from its middle. */
	public double reach() {
		return this == WHITE_DRAGON ? life.shizune.mistinn.dragon.DragonPlace.REACH : this.stage == null ? 16.0 : this.stage.reach;
	}

	/** Its music: its own, every keeper and every kind of great beast alike. */
	public String music() {
		return this.id;
	}

	/** What it is called on the list and on its name card: a great beast met here is always a 歷戰 one. */
	public net.minecraft.network.chat.Component title() {
		net.minecraft.network.chat.Component name = this.foe().getDescription();
		return this.stage == null ? name : net.minecraft.network.chat.Component.translatable("hunt.mistinn.mark.veteran", name);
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

	/**
	 * From the row at {@code at}, the first row of the next kind of foe down the list, or of this one's (the one before
	 * it, already there) up it: a keeper is a kind of its own, the great beasts on one body are one.
	 */
	public static int kind(final int at, final int way) {
		List<Duel> all = LISTED;
		int row = at;
		if (way > 0) {
			while (row < all.size() - 1 && all.get(row + 1).clip.equals(all.get(at).clip)) {
				row++;
			}
			return Math.min(row + 1, all.size() - 1);
		}
		if (row > 0 && !all.get(row - 1).clip.equals(all.get(row).clip)) {
			row--;
		}
		while (row > 0 && all.get(row - 1).clip.equals(all.get(row).clip)) {
			row--;
		}
		return row;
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
