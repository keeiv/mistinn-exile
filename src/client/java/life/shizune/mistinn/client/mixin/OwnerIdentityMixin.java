package life.shizune.mistinn.client.mixin;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import life.shizune.mistinn.room.Identity;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.MinecraftServer;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * A player's own worlds go on knowing them by the id they had before they signed in to an account
 * ({@link Identity}): what they carried, what they have done and what the world remembers of them are all kept
 * under it. The name everyone sees is the account's.
 */
@Mixin(MinecraftServer.class)
public abstract class OwnerIdentityMixin {
	@ModifyVariable(method = "setSingleplayerProfile", at = @At("HEAD"), argsOnly = true)
	private @Nullable GameProfile mistinn$ownerAsBefore(final @Nullable GameProfile owner) {
		MinecraftServer server = (MinecraftServer) (Object) this;
		UUID earlier = Identity.hiddenId();
		if (owner == null || earlier == null || !(server instanceof IntegratedServer)) {
			return owner;
		}
		UUID id = Identity.resolve(owner.id(), earlier, kept -> Identity.kept(server, kept), taken -> false);
		return id.equals(owner.id()) ? owner : new GameProfile(id, owner.name(), owner.properties());
	}
}
