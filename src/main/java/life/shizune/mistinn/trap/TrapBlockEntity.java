package life.shizune.mistinn.trap;

import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.hunt.BeastTraps;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.Trap;
import life.shizune.mistinn.registry.GearBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A trap lying in wait: how long it has left, and which beast is in it. */
public final class TrapBlockEntity extends BlockEntity {
	/** Ticks one lies in wait before the ground has settled again or the wire has run flat. */
	public static final int WAITS = 6000;
	/** How near its middle a beast has to come, in blocks to either side. */
	private static final double REACH = 0.9;

	/** Which trap is whose, and of what kind: each hunter has one of a kind out. */
	private record Whose(UUID hunter, Trap trap) {
	}

	private static final Map<Whose, GlobalPos> SET = Fleeting.inWorldMap();

	private int left = WAITS;
	private @Nullable UUID beast;

	public TrapBlockEntity(final BlockPos pos, final BlockState state) {
		super(GearBlocks.TRAP_ENTITY, pos, state);
	}

	/** This hunter has set one here: the one of its kind they had out before comes up. */
	static void set(final ServerPlayer hunter, final Trap trap, final BlockPos pos) {
		GlobalPos before = SET.put(new Whose(hunter.getUUID(), trap), GlobalPos.of(hunter.level().dimension(), pos.immutable()));
		ServerLevel level = before == null || before.pos().equals(pos) ? null : hunter.level().getServer().getLevel(before.dimension());
		if (level == null || !level.isLoaded(before.pos())) {
			return;
		}
		BlockState there = level.getBlockState(before.pos());
		if (there.getBlock() instanceof TrapBlock block && block.trap == trap && !there.getValue(TrapBlock.SPRUNG)) {
			level.destroyBlock(before.pos(), true);
		}
	}

	/** The nearest one that lies in wait within this far of a place, or null. */
	public static @Nullable BlockPos near(final ServerLevel level, final BlockPos of, final double within) {
		BlockPos best = null;
		double least = within * within;
		for (GlobalPos each : SET.values()) {
			if (each.dimension() != level.dimension() || !level.isLoaded(each.pos()) || each.pos().distSqr(of) > least) {
				continue;
			}
			BlockState there = level.getBlockState(each.pos());
			if (there.getBlock() instanceof TrapBlock && !there.getValue(TrapBlock.SPRUNG)) {
				least = each.pos().distSqr(of);
				best = each.pos();
			}
		}
		return best;
	}

	static void tick(final Level world, final BlockPos pos, final BlockState state, final TrapBlockEntity self) {
		if (!(world instanceof ServerLevel level) || !(state.getBlock() instanceof TrapBlock block)) {
			return;
		}
		if (state.getValue(TrapBlock.SPRUNG)) {
			if (!(self.beast != null && level.getEntity(self.beast) instanceof GreatBeast in && in.isAlive() && in.ailments().traps().in() == block.trap)) {
				level.destroyBlock(pos, false);
			}
			return;
		}
		if (--self.left <= 0) {
			level.destroyBlock(pos, false);
			return;
		}
		Vec3 middle = Vec3.atBottomCenterOf(pos);
		for (GreatBeast beast : level.getEntitiesOfClass(GreatBeast.class, new AABB(pos).inflate(REACH, 0.5, REACH))) {
			BeastTraps.Tread comes = beast.ailments().traps().tread(level, block.trap, middle);
			if (comes == BeastTraps.Tread.PAST) {
				continue;
			}
			if (comes == BeastTraps.Tread.CRUSHED) {
				level.destroyBlock(pos, false);
			} else {
				self.beast = beast.getUUID();
				level.setBlockAndUpdate(pos, state.setValue(TrapBlock.SPRUNG, true));
			}
			return;
		}
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.left = input.getIntOr("left", WAITS);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("left", this.left);
	}
}
