package life.shizune.mistinn.test.mixin;

import java.nio.file.Path;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.SavedDataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Where a kind of saved data is written, to read the file the save left. */
@Mixin(SavedDataStorage.class)
public interface SavedDataStorageInvoker {
	@Invoker("getDataFile")
	Path mistinn$dataFile(Identifier id);
}
