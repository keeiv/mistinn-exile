package life.shizune.mistinn.trap;

import java.util.UUID;
import life.shizune.mistinn.hunt.BeastAilment;
import life.shizune.mistinn.hunt.BeastAilments;
import life.shizune.mistinn.hunt.BeastMeal;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.registry.GearBlocks;
import life.shizune.mistinn.weapon.ElementArrowItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Meat left out for a great beast: what has been stuck into it, and by whom. Its smell goes out once a second. */
public final class HaunchBlockEntity extends BlockEntity {
	private static final int REACHES = 20;

	private @Nullable BeastAilment laced;
	private @Nullable UUID by;

	public HaunchBlockEntity(final BlockPos pos, final BlockState state) {
		super(GearBlocks.HAUNCH_ENTITY, pos, state);
	}

	static void tick(final Level world, final BlockPos pos, final BlockState state, final HaunchBlockEntity self) {
		if (!(world instanceof ServerLevel level)) {
			return;
		}
		long now = level.getGameTime() + pos.hashCode();
		if (self.laced != null && now % 12 == 0) {
			self.laced.element().trail(level, Vec3.atBottomCenterOf(pos).add(0.0, 0.5, 0.0), 1, 0.25);
		}
		if (now % REACHES == 0) {
			for (GreatBeast beast : level.getEntitiesOfClass(GreatBeast.class, new AABB(pos).inflate(BeastMeal.SMELLS), GreatBeast::isAlive)) {
				beast.ailments().meal().smells(pos);
			}
		}
	}

	/** Arrows steeped in this are stuck into it; false if there is something in it already. */
	boolean lace(final BeastAilment steeped, final Player hunter) {
		if (this.laced != null) {
			return false;
		}
		this.laced = steeped;
		this.by = hunter.getUUID();
		this.setChanged();
		return true;
	}

	/** The arrows in it. */
	ItemStack arrows() {
		return this.laced == null ? ItemStack.EMPTY : new ItemStack(ElementArrowItem.steepedIn(this.laced), HaunchBlock.ARROWS);
	}

	/** A great beast has had another bite of it. */
	public void bitten(final ServerLevel level) {
		int eaten = this.getBlockState().getValue(HaunchBlock.EATEN);
		if (eaten < BeastMeal.BITES - 1) {
			level.setBlockAndUpdate(this.getBlockPos(), this.getBlockState().setValue(HaunchBlock.EATEN, eaten + 1));
		}
	}

	/** Whatever was in it is in the beast that is at it now. */
	public void takes(final ServerLevel level, final GreatBeast beast) {
		if (this.laced != null) {
			beast.ailments().build(level, this.laced, BeastAilments.NEEDS, this.by != null && level.getPlayerByUUID(this.by) instanceof ServerPlayer hunter ? hunter : null);
			this.laced = null;
			this.setChanged();
		}
	}

	/** Nothing is left of it but the bone. */
	public void gone(final ServerLevel level) {
		level.removeBlock(this.getBlockPos(), false);
		Block.popResource(level, this.getBlockPos(), new ItemStack(Items.BONE));
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		int at = input.getIntOr("laced", -1);
		this.laced = at < 0 || at >= BeastAilment.values().length ? null : BeastAilment.values()[at];
		this.by = input.read("by", UUIDUtil.CODEC).orElse(null);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		if (this.laced != null) {
			output.putInt("laced", this.laced.ordinal());
		}
		if (this.by != null) {
			output.store("by", UUIDUtil.CODEC, this.by);
		}
	}
}
