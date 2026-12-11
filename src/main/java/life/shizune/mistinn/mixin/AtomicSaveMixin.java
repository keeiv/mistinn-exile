package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import life.shizune.mistinn.fix.VanillaFixes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.SavedDataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Saved data (the scoreboard, raids, the weather, map data and the rest) is written whole beside its file and then
 * moved into place (MC-312008). Vanilla opened the file itself for writing, which emptied it first, so a crash or a
 * killed server in the middle of a save left an empty or half-written file and the world came back without it. Now
 * the file is replaced only once the new one is complete, as level.dat and player data already are; a save cut off
 * partway leaves the last good file and nothing beside it. The file and its contents are the same as vanilla's.
 * Switched by {@link VanillaFixes#ATOMIC_SAVE}.
 */
@Mixin(SavedDataStorage.class)
public abstract class AtomicSaveMixin {
	@WrapOperation(method = "tryWrite", at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/NbtIo;writeCompressed(Lnet/minecraft/nbt/CompoundTag;Ljava/nio/file/Path;)V"))
	private void mistinn$writeBesideThenMove(final CompoundTag tag, final Path file, final Operation<Void> write) throws IOException {
		if (!VanillaFixes.on(VanillaFixes.ATOMIC_SAVE)) {
			write.call(tag, file);
			return;
		}
		Path beside = file.resolveSibling(file.getFileName() + ".tmp");
		try {
			write.call(tag, beside);
			try {
				Files.move(beside, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(beside, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} finally {
			// gone already when the move went through
			Files.deleteIfExists(beside);
		}
	}
}
