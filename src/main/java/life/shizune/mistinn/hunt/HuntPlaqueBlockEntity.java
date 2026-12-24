package life.shizune.mistinn.hunt;

import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.MistinnComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** What is cut into a plaque on a wall; it goes with the plaque when that is taken down. */
public final class HuntPlaqueBlockEntity extends BlockEntity {
	private @Nullable HuntPlaque plaque;

	public HuntPlaqueBlockEntity(final BlockPos pos, final BlockState state) {
		super(HuntBlocks.HUNT_PLAQUE_ENTITY, pos, state);
	}

	public @Nullable HuntPlaque plaque() {
		return this.plaque;
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.plaque = input.read("plaque", HuntPlaque.CODEC).orElse(null);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		if (this.plaque != null) {
			output.store("plaque", HuntPlaque.CODEC, this.plaque);
		}
	}

	@Override
	protected void applyImplicitComponents(final DataComponentGetter components) {
		super.applyImplicitComponents(components);
		this.plaque = components.get(MistinnComponents.HUNT_PLAQUE);
	}

	@Override
	protected void collectImplicitComponents(final DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		components.set(MistinnComponents.HUNT_PLAQUE, this.plaque);
	}

	@Override
	public CompoundTag getUpdateTag(final HolderLookup.Provider registries) {
		return this.saveWithoutMetadata(registries);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
