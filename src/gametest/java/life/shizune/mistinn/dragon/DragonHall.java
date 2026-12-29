package life.shizune.mistinn.dragon;

import life.shizune.mistinn.keeper.LampStandBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The ground the white dragon is met on, built for a test and looked after as a fight would. */
public final class DragonHall {
	private final ServerLevel level;
	private final BlockPos origin;
	private final WhiteDragon dragon;
	private final DragonGlims glims;

	private DragonHall(final ServerLevel level, final BlockPos origin, final WhiteDragon dragon) {
		this.level = level;
		this.origin = origin;
		this.dragon = dragon;
		this.glims = new DragonGlims(dragon, origin);
	}

	public static DragonHall of(final ServerLevel level, final BlockPos origin, final WhiteDragon dragon) {
		DragonHall hall = new DragonHall(level, origin, dragon);
		dragon.will().on(DragonPlace.field(Vec3.atBottomCenterOf(origin)));
		dragon.will().glims = hall.glims;
		hall.glims.begins();
		return hall;
	}

	public static Vec3 pillar(final BlockPos origin, final int which) {
		return Vec3.atBottomCenterOf(origin.offset(DragonPlace.foot(which)));
	}

	public void tick(final ServerPlayer hunter) {
		this.glims.tick(hunter);
	}

	public void touch(final ServerPlayer hunter, final int pillar) {
		this.glims.touched(hunter, this.origin.offset(DragonPlace.lamp(pillar)));
	}

	public boolean lit(final int pillar) {
		return this.level.getBlockState(this.origin.offset(DragonPlace.lamp(pillar))).getValue(LampStandBlock.LIT);
	}

	public int keeps() {
		return this.glims.keeps();
	}

	/** How many of its lamps it could let go now. */
	public int free() {
		int count = 0;
		for (DragonLamp lamp : DragonLamp.values()) {
			GhostFire fire = this.dragon.fires().at(lamp);
			count += fire != null && fire.free() ? 1 : 0;
		}
		return count;
	}

	public boolean felled(final int pillar) {
		return DragonPlace.felled(this.level, this.origin, pillar);
	}

	/** Whether it has learnt to look where it runs. */
	public boolean wary() {
		return this.dragon.will().mind.wary();
	}

	// ── Going down ─────────────────────────────────────────────────

	public static void begins(final ServerPlayer hunter) {
		DragonFalls.begins(hunter);
	}

	public static boolean falls(final ServerPlayer hunter) {
		return DragonFalls.falls(hunter);
	}

	public static void lies(final ServerPlayer hunter) {
		DragonFalls.tick(hunter);
	}

	public static void helps(final ServerPlayer hunter, final LivingEntity helper) {
		DragonFalls.helps(hunter, helper);
	}

	public static void clear(final ServerPlayer hunter) {
		DragonFalls.clear(hunter);
	}

	/** Whether there is a lamp on its thread at this quarter of it. */
	public static boolean tied(final WhiteDragon dragon, final DragonQuarter quarter) {
		return dragon.fires().tied(quarter);
	}
}
