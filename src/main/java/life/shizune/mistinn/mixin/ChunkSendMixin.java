package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.domain.ChunkGate;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A chunk whose land is still to be turned goes back among those waiting to be sent ({@link ChunkGate}). */
@Mixin(PlayerChunkSender.class)
public abstract class ChunkSendMixin {
	@Shadow
	@Final
	private LongSet pendingChunks;

	@ModifyReturnValue(method = "collectChunksToSend", at = @At("RETURN"))
	private List<LevelChunk> mistinn$turnedOnly(final List<LevelChunk> chunks) {
		List<LevelChunk> ready = new ArrayList<>(chunks.size());
		// farthest first, so the nearest is hurried last and ends up at the head of the queue
		for (int i = chunks.size() - 1; i >= 0; i--) {
			LevelChunk chunk = chunks.get(i);
			if (ChunkGate.holds(chunk)) {
				this.pendingChunks.add(chunk.getPos().pack());
			} else {
				ready.add(chunk);
			}
		}
		return ready.reversed();
	}
}
