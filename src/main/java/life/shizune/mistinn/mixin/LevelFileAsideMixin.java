package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import life.shizune.mistinn.fix.SaveAside;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An autosave's level.dat is written aside; any other save of it, and the closing of the world, waits for it first ({@link SaveAside}). */
@Mixin(LevelStorageSource.LevelStorageAccess.class)
public abstract class LevelFileAsideMixin {
	private static final String WRITES = "saveLevelData(Lnet/minecraft/nbt/CompoundTag;)V";

	@Inject(method = {WRITES, "close"}, at = @At("HEAD"))
	private void mistinn$settleFirst(final CallbackInfo ci) {
		if (!SaveAside.going()) {
			SaveAside.settle();
		}
	}

	@WrapOperation(method = WRITES, at = @At(value = "INVOKE",
		target = "Ljava/nio/file/Files;createTempFile(Ljava/nio/file/Path;Ljava/lang/String;Ljava/lang/String;[Ljava/nio/file/attribute/FileAttribute;)Ljava/nio/file/Path;"))
	private Path mistinn$noFileYet(final Path dir, final String prefix, final String suffix, final FileAttribute<?>[] attributes, final Operation<Path> create) {
		// only a name while it is put aside: the file itself is made when its turn comes
		return SaveAside.going() ? dir.resolve(prefix + suffix) : create.call(dir, prefix, suffix, attributes);
	}

	@WrapOperation(method = WRITES, at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/NbtIo;writeCompressed(Lnet/minecraft/nbt/CompoundTag;Ljava/nio/file/Path;)V"))
	private void mistinn$keep(final CompoundTag data, final Path fresh, final Operation<Void> write, @Share("kept") final LocalRef<CompoundTag> kept) {
		if (SaveAside.going()) {
			kept.set(data);
		} else {
			write.call(data, fresh);
		}
	}

	@WrapOperation(method = WRITES, at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Util;safeReplaceFile(Ljava/nio/file/Path;Ljava/nio/file/Path;Ljava/nio/file/Path;)V"))
	private void mistinn$aside(final Path file, final Path fresh, final Path old, final Operation<Void> replace, @Share("kept") final LocalRef<CompoundTag> kept) {
		if (kept.get() != null) {
			SaveAside.replace(file, kept.get(), old);
		} else {
			replace.call(file, fresh, old);
		}
	}
}
