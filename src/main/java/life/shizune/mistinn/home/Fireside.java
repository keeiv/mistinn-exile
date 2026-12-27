package life.shizune.mistinn.home;

import life.shizune.mistinn.registry.HomeEntities;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 火邊: a hunter with nothing in hand who reaches for a lit campfire sits down by it, where they stood. There the frost goes
 * out of them and what mends by itself mends sooner, sooner still with someone else sitting at the same fire. Any blow has
 * them on their feet, and so does the fire going out.
 */
public final class Fireside extends Entity {
	/** How much sooner a hunter mends by a fire, and with company at it. */
	public static final float MENDS = 2.0F;
	public static final float MENDS_TOGETHER = 3.0F;
	/** Ticks of frost a fire takes out of a hunter each tick, beside what leaves them by itself. */
	private static final int THAWS = 4;
	/** How far off the fire someone may sit, and how near its middle they would be sitting in it. */
	private static final double FAR = 3.6;
	private static final double IN_IT = 0.9;
	private static final int LOOKS = 10;

	private BlockPos fire = BlockPos.ZERO;

	public Fireside(final EntityType<? extends Fireside> type, final Level level) {
		super(type, level);
		this.noPhysics = true;
		this.setNoGravity(true);
	}

	public static void register() {
		UseBlockCallback.EVENT.register(Fireside::sit);
	}

	private static boolean lit(final Level level, final BlockPos at) {
		BlockState there = level.getBlockState(at);
		return there.getBlock() instanceof CampfireBlock && there.getValue(CampfireBlock.LIT);
	}

	private static InteractionResult sit(final Player player, final Level level, final InteractionHand hand, final BlockHitResult hit) {
		BlockPos at = hit.getBlockPos();
		if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty() || player.isSpectator() || player.isSecondaryUseActive() || player.isPassenger()
			|| !player.onGround() || player.isInWater() || !lit(level, at)) {
			return InteractionResult.PASS;
		}
		double off = Vec3.atBottomCenterOf(at).subtract(player.position()).horizontalDistance();
		if (off > FAR || off < IN_IT) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server) {
			Fireside seat = new Fireside(HomeEntities.FIRESIDE, server);
			seat.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
			seat.fire = at.immutable();
			server.addFreshEntity(seat);
			if (!player.startRiding(seat, true, true)) {
				seat.discard();
				return InteractionResult.PASS;
			}
			server.playSound(null, seat.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.5F, 0.7F);
		}
		return InteractionResult.SUCCESS;
	}

	/** How much sooner this hunter mends for where they sit; 1 for one who is not by a fire. */
	public static float mending(final Player hunter) {
		if (!(hunter.getVehicle() instanceof Fireside seat)) {
			return 1.0F;
		}
		boolean company = !hunter.level().getEntitiesOfClass(Fireside.class, seat.getBoundingBox().inflate(FAR * 2.0),
			other -> other != seat && other.fire.equals(seat.fire) && other.isVehicle()).isEmpty();
		return company ? MENDS_TOGETHER : MENDS;
	}

	@Override
	public void tick() {
		super.tick();
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		if (!(this.getFirstPassenger() instanceof ServerPlayer hunter)) {
			this.discard();
			return;
		}
		BlockPos under = BlockPos.containing(this.getX(), this.getY() - 0.05, this.getZ());
		boolean stands = this.tickCount % LOOKS == 0 && (!lit(level, this.fire) || level.getBlockState(under).getCollisionShape(level, under).max(Direction.Axis.Y) <= 0.0);
		if (stands || hunter.hurtTime > 0) {
			hunter.stopRiding();
			this.discard();
			return;
		}
		if (hunter.getTicksFrozen() > 0) {
			hunter.setTicksFrozen(Math.max(0, hunter.getTicksFrozen() - THAWS));
		}
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		this.fire = input.read("Fire", BlockPos.CODEC).orElse(this.blockPosition());
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		output.store("Fire", BlockPos.CODEC, this.fire);
	}
}
