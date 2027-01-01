package life.shizune.mistinn.mixin;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.stream.JsonWriter;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import java.io.BufferedWriter;
import java.nio.charset.Charset;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import life.shizune.mistinn.fix.SaveAside;
import life.shizune.mistinn.fix.VanillaFixes;
import life.shizune.mistinn.fix.WholeFile;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.stats.ServerStatsCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A hunter's advancements and statistics are written whole beside their files and then moved into place, as
 * {@link AtomicSaveMixin} does for saved data. Vanilla empties each file and fills it again at every save, so a crash or a
 * power cut in the middle left a broken one, and everything the hunter had ever earned was gone when the world was
 * opened again. Switched with the rest by {@link VanillaFixes#ATOMIC_SAVE}. An autosave's are written aside ({@link SaveAside}).
 */
@Mixin({PlayerAdvancements.class, ServerStatsCounter.class})
public abstract class AtomicProgressMixin {
	@Inject(method = "save", at = @At("HEAD"))
	private void mistinn$settleFirst(final CallbackInfo ci) {
		if (!SaveAside.going()) {
			SaveAside.settle();
		}
	}

	@WrapOperation(method = "save", at = @At(value = "INVOKE",
		target = "Ljava/nio/file/Files;newBufferedWriter(Ljava/nio/file/Path;Ljava/nio/charset/Charset;[Ljava/nio/file/OpenOption;)Ljava/io/BufferedWriter;"))
	private BufferedWriter mistinn$openBeside(final Path file, final Charset charset, final OpenOption[] options, final Operation<BufferedWriter> open,
		@Share("whole") final LocalRef<WholeFile> whole) {
		if (!VanillaFixes.on(VanillaFixes.ATOMIC_SAVE)) {
			return open.call(file, charset, options);
		}
		WholeFile beside = SaveAside.going() ? WholeFile.aside(file) : new WholeFile(file, open.call(WholeFile.beside(file), charset, options));
		whole.set(beside);
		return beside;
	}

	@WrapOperation(method = "save", at = @At(value = "INVOKE",
		target = "Lcom/google/gson/Gson;toJson(Lcom/google/gson/JsonElement;Lcom/google/gson/stream/JsonWriter;)V"))
	private void mistinn$wholeOnceWritten(final Gson gson, final JsonElement json, final JsonWriter writer, final Operation<Void> write,
		@Share("whole") final LocalRef<WholeFile> whole) {
		write.call(gson, json, writer);
		if (whole.get() != null) {
			whole.get().done();
		}
	}
}
