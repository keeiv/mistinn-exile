package life.shizune.mistinn.hunt;

import java.util.List;
import life.shizune.mistinn.bestiary.BestiaryService;
import life.shizune.mistinn.boss.Observation;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.thorn.Thorncrown;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One roll per quarry for one of the 祖龍種 to walk in on the hunt ({@link Firstborn}), and no more than one of them does. It can
 * never stand in for the beast named in the contract.
 */
final class Visit {
	/** Those that come uninvited, and out of how many hunts each of them does in one. */
	private static final List<EntityType<? extends GreatBeast>> COME = List.of(HuntEntities.THORNCROWN, HuntEntities.DAWNMANE, HuntEntities.ROUGEVEIL);
	private static final int ONE_IN = 5;
	/** How far from the quarry it is first seen, at the least and at the most, and how many places are looked at. */
	private static final double NEAREST = 34.0;
	private static final double FARTHEST = 50.0;
	private static final int PLACES = 28;
	/** How long it stays away at the least when it has only let on that it was leaving, and at the most, in ticks. */
	private static final int AWAY = 260;
	private static final int AWAY_LONG = 1500;
	/** The share of the quarry's health at which it is worth coming back for, whatever the hunters are doing. */
	private static final float WORTH_IT = 0.24F;

	private int delay;
	/** Which of them is coming, and it itself once it is here. */
	private EntityType<? extends GreatBeast> who = HuntEntities.THORNCROWN;
	private @Nullable Firstborn guest;
	/** How long it has been gone for show, or less than nothing, and what it had left as it went. */
	private int away = -1;
	private float left;
	private boolean robbed;

	void roll(final ServerLevel world, final List<ServerPlayer> hunters, final GreatBeast quarry, final RandomSource random) {
		this.delay = 0;
		this.away = -1;
		this.robbed = false;
		if (quarry instanceof Firstborn || WorldMode.of(world.getServer()) != WorldMode.STORY) {
			return;
		}
		int drawn = random.nextInt(ONE_IN);
		if (drawn < COME.size() && hunters.stream().anyMatch(hunter -> !Letter.open(hunter))) {
			this.who = COME.get(drawn);
			this.delay = Mth.nextInt(random, 200, 480);
		}
	}

	/** Which of them is on its way, if any. */
	@Nullable EntityType<? extends GreatBeast> coming() {
		return this.delay == 0 ? null : this.who;
	}

	/** And it itself, while it is here. */
	@Nullable Firstborn guest() {
		return this.guest;
	}

	/** Whether this quarry was taken from under the hunters' hands. */
	boolean robbed() {
		return this.robbed;
	}

	void tick(final ServerLevel world, final List<ServerPlayer> here, final @Nullable Entity quarry) {
		if (this.guest != null) {
			this.minds(world, here);
			return;
		}
		if (!(quarry instanceof GreatBeast prey) || !prey.isAlive()) {
			return;
		}
		if (this.away >= 0) {
			this.away++;
			boolean chance = prey.getHealth() < prey.getMaxHealth() * WORTH_IT || here.stream().anyMatch(each -> Observation.treating(each) && each.distanceTo(prey) < 48.0F);
			if (this.away > AWAY && chance || this.away > AWAY_LONG) {
				this.arrive(world, prey, here, true);
			}
			return;
		}
		if (this.delay == 0 || prey.getHealth() >= prey.getMaxHealth() || --this.delay > 0 || WorldMode.of(world.getServer()) != WorldMode.STORY) {
			return;
		}
		if (here.stream().anyMatch(hunter -> hunter.distanceTo(prey) <= 48.0 && !Letter.open(hunter)) && this.arrive(world, prey, here, false)) {
			for (ServerPlayer each : here) {
				each.sendSystemMessage(this.says("intrusion").withStyle(ChatFormatting.RED));
				this.guest.met(each);
				BestiaryService.met(each, this.guest.beast());
			}
		}
	}

	/** Sees whether it is still about, and what became of it if it is not. */
	private void minds(final ServerLevel world, final List<ServerPlayer> here) {
		this.robbed |= this.guest.robbed();
		if (!this.guest.beast().isRemoved()) {
			this.left = this.guest.beast().getHealth();
			return;
		}
		if (this.guest.shams()) {
			this.guest = null;
			this.away = 0;
			return;
		}
		this.end(world, here);
	}

	/** The quarry is down: whether there is still something to be settled with whoever took it. */
	boolean holds(final ServerLevel world, final List<ServerPlayer> here) {
		if (this.guest != null) {
			this.minds(world, here);
		}
		return this.guest != null && this.robbed;
	}

	/** Has it somewhere round the quarry: as high up as there is, and not where the hunters happen to be looking. */
	boolean arrive(final ServerLevel world, final GreatBeast quarry, final List<ServerPlayer> here, final boolean again) {
		BlockPos best = null;
		double most = -Double.MAX_VALUE;
		float turn = world.getRandom().nextFloat() * Mth.TWO_PI;
		for (int i = 0; i < PLACES; i++) {
			float angle = turn + i * Mth.TWO_PI / PLACES;
			double far = Mth.lerp(i % 4 / 3.0, NEAREST, FARTHEST);
			BlockPos column = BlockPos.containing(quarry.getX() + Mth.cos(angle) * far, 0, quarry.getZ() + Mth.sin(angle) * far);
			if (!world.isLoaded(column)) {
				continue;
			}
			BlockPos at = world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
			double up = at.getY() - quarry.getY();
			if (up < -10.0 || up > 24.0 || !world.getFluidState(at.below()).isEmpty() || !world.noCollision(this.who.getSpawnAABB(at.getX() + 0.5, at.getY(), at.getZ() + 0.5))) {
				continue;
			}
			double seen = 0.0;
			for (ServerPlayer each : here) {
				seen = Math.max(seen, each.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().dot(Vec3.atBottomCenterOf(at).subtract(each.position()).multiply(1.0, 0.0, 1.0).normalize()));
				seen = each.distanceToSqr(Vec3.atBottomCenterOf(at)) < 24.0 * 24.0 ? 9.0 : seen;
			}
			double worth = up - seen * 12.0;
			if (worth > most) {
				most = worth;
				best = at;
			}
		}
		GreatBeast beast = best == null ? null : this.who.create(world, EntitySpawnReason.EVENT);
		if (!(beast instanceof Firstborn comes)) {
			return false;
		}
		float faces = (float) (Mth.atan2(best.getX() - quarry.getX(), quarry.getZ() - best.getZ()) * Mth.RAD_TO_DEG);
		beast.snapTo(best.getX() + 0.5, best.getY(), best.getZ() + 0.5, faces, 0.0F);
		comes.visits(quarry, again);
		if (again) {
			beast.setHealth(this.left);
		}
		if (!world.addFreshEntity(beast)) {
			return false;
		}
		this.guest = comes;
		this.away = -1;
		return true;
	}

	private MutableComponent says(final String what) {
		return Component.translatable("message.mistinn." + this.guest.beast().kind() + "." + what);
	}

	void end(final ServerLevel world, final List<ServerPlayer> here) {
		this.delay = 0;
		this.away = -1;
		if (this.guest != null) {
			boolean driven = this.guest.repulsed();
			if (!this.guest.beast().isRemoved()) {
				// it has its own way of leaving
				this.guest.leave();
			}
			here.forEach(each -> each.sendSystemMessage(this.says(this.guest.parting()).withStyle(ChatFormatting.GOLD)));
			if (driven && this.guest instanceof Thorncrown) {
				// it lets go of what it is carrying, whichever hunt that was from
				this.robbed = false;
				here.forEach(each -> ThornSpoils.gives(world, each.getUUID()));
			}
			this.guest = null;
		}
	}
}
