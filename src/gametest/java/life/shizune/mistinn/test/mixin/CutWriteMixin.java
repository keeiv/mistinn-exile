package life.shizune.mistinn.test.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Path;
import life.shizune.mistinn.test.CutWrite;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Cuts a compressed write once its file is open, while {@link CutWrite} is armed for that file. */
@Mixin(NbtIo.class)
public abstract class CutWriteMixin {
	@WrapOperation(method = "writeCompressed(Lnet/minecraft/nbt/CompoundTag;Ljava/nio/file/Path;)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/NbtIo;writeCompressed(Lnet/minecraft/nbt/CompoundTag;Ljava/io/OutputStream;)V"))
	private static void mistinn$cut(final CompoundTag tag, final OutputStream out, final Operation<Void> write, @Local(argsOnly = true) final Path file)
		throws IOException {
		if (CutWrite.cuts(file)) {
			throw new IOException("cut off by the test: " + file.getFileName());
		}
		write.call(tag, out);
	}
}
