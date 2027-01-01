package life.shizune.mistinn.test.mixin;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonIOException;
import com.google.gson.stream.JsonWriter;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import java.io.BufferedWriter;
import java.nio.charset.Charset;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import life.shizune.mistinn.test.CutWrite;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.stats.ServerStatsCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Cuts the writing of a hunter's advancements and statistics once the file is open, while {@link CutWrite} is armed for it. */
@Mixin({PlayerAdvancements.class, ServerStatsCounter.class})
public abstract class CutProgressMixin {
	@WrapOperation(method = "save", at = @At(value = "INVOKE",
		target = "Ljava/nio/file/Files;newBufferedWriter(Ljava/nio/file/Path;Ljava/nio/charset/Charset;[Ljava/nio/file/OpenOption;)Ljava/io/BufferedWriter;"))
	private BufferedWriter mistinn$opened(final Path file, final Charset charset, final OpenOption[] options, final Operation<BufferedWriter> open,
		@Share("opened") final LocalRef<Path> opened) {
		opened.set(file);
		return open.call(file, charset, options);
	}

	@WrapOperation(method = "save", at = @At(value = "INVOKE",
		target = "Lcom/google/gson/Gson;toJson(Lcom/google/gson/JsonElement;Lcom/google/gson/stream/JsonWriter;)V"))
	private void mistinn$cut(final Gson gson, final JsonElement json, final JsonWriter writer, final Operation<Void> write,
		@Share("opened") final LocalRef<Path> opened) {
		if (CutWrite.cuts(opened.get())) {
			throw new JsonIOException("cut off by the test: " + opened.get().getFileName());
		}
		write.call(gson, json, writer);
	}
}
