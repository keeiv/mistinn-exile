package life.shizune.mistinn.client.mixin;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import life.shizune.mistinn.client.multiplayer.RoomHosting;
import life.shizune.mistinn.room.Identity;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A room's guest logs in with the name they chose, Microsoft account or not: the room key checked
 * by the room's gate keeps strangers out instead. A guest never gets the host's profile, and the
 * gate turns away a name already in the world. A guest who played here under another name before signing in to
 * an account says so ({@link Identity}), and keeps the id, and so the things, they had under it.
 */
@Mixin(ServerLoginPacketListenerImpl.class)
public abstract class RoomLoginMixin implements RoomHosting.Login {
	@Shadow
	@Final
	private MinecraftServer server;

	@Shadow
	@Final
	private Connection connection;

	@Shadow
	private String requestedUsername;

	@Shadow
	private @Nullable GameProfile authenticatedProfile;

	@Unique
	private volatile @Nullable String mistinn$earlier;

	@Override
	public boolean mistinn$isGuest() {
		return this.server instanceof IntegratedServer && !this.connection.isMemoryConnection();
	}

	@Override
	public String mistinn$requestedName() {
		return this.requestedUsername == null ? "" : this.requestedUsername;
	}

	@Override
	public boolean mistinn$nameTaken() {
		// by name, and by the id the name stands for: a guest carrying on from that name holds its id under another
		List<GameProfile> here = new ArrayList<>();
		GameProfile host = this.server.getSingleplayerProfile();
		if (host != null) {
			here.add(host);
		}
		this.server.getPlayerList().getPlayers().forEach(p -> here.add(p.getGameProfile()));
		return Identity.clashes(mistinn$requestedName(), here);
	}

	@Override
	public void mistinn$claim(final String earlierName) {
		this.mistinn$earlier = earlierName;
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void mistinn$knownAsBefore(final CallbackInfo ci) {
		// the login's questions are all answered before the profile is checked and the player made, and this runs before both
		String earlier = this.mistinn$earlier;
		GameProfile profile = this.authenticatedProfile;
		if (earlier == null || profile == null || !mistinn$isGuest()) {
			return;
		}
		this.mistinn$earlier = null;
		GameProfile host = this.server.getSingleplayerProfile();
		UUID id = Identity.resolve(profile.id(), Identity.guestId(earlier), kept -> Identity.kept(this.server, kept),
			taken -> host != null && host.id().equals(taken) || this.server.getPlayerList().getPlayer(taken) != null);
		if (!id.equals(profile.id())) {
			this.authenticatedProfile = new GameProfile(id, profile.name(), profile.properties());
		}
	}

	@Redirect(method = "handleHello", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/MinecraftServer;getSingleplayerProfile()Lcom/mojang/authlib/GameProfile;"))
	private @Nullable GameProfile mistinn$localOwnerProfile(final MinecraftServer owner) {
		// only the host's own client, inside this process, may take the owner's profile by name
		return mistinn$isGuest() ? null : owner.getSingleplayerProfile();
	}

	@Redirect(method = "handleHello", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;usesAuthentication()Z"))
	private boolean mistinn$noAccountChallenge(final MinecraftServer owner) {
		// guests from the offline launcher have no Microsoft session to prove: the room key does that job
		return !mistinn$isGuest() && owner.usesAuthentication();
	}
}
