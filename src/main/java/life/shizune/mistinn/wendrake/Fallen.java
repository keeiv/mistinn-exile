package life.shizune.mistinn.wendrake;

import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 倒下: somebody's wendrake that is beaten down lies where it fell and nothing troubles it further. Food from any hand has it
 * up again, sooner for more of it; left alone it gets up by itself in a day, weaker, and goes on with whatever it was about.
 */
final class Fallen {
	static final int LIES = 24000;
	static final int MEALS = 3;

	private final Wendrake self;
	private long since;
	private int meals;

	Fallen(final Wendrake self) {
		this.self = self;
	}

	void down(final ServerLevel level) {
		this.self.setHealth(1.0F);
		this.self.clearFire();
		if (this.self.isDowned()) {
			return;
		}
		this.since = level.getGameTime();
		this.meals = 0;
		this.self.ejectPassengers();
		this.self.setLoose(false);
		this.self.claws(false);
		this.self.setSleeping(false);
		this.self.setResting(false);
		this.self.setDowned(true);
		this.self.homeward().beaten();
		this.self.getNavigation().stop();
		this.self.cry(MistinnSounds.WENDRAKE_HURT, 1.4F);
		ServerPlayer hunter = this.self.hunter();
		if (hunter != null) {
			Keeping.note(hunter, this.self);
			hunter.sendSystemMessage(Component.translatable("message.mistinn.wendrake.down", this.self.getDisplayName()).withStyle(ChatFormatting.RED));
		}
	}

	void fed(final ServerLevel level) {
		if (++this.meals >= MEALS) {
			this.up(0.5F);
		}
	}

	void tick(final ServerLevel level) {
		if (this.self.isDowned() && level.getGameTime() - this.since >= LIES) {
			this.up(0.3F);
		}
	}

	private void up(final float share) {
		this.self.setDowned(false);
		this.self.setHealth(Math.max(1.0F, this.self.getMaxHealth() * share));
		this.self.cry(MistinnSounds.WENDRAKE_CRY, 1.0F);
		ServerPlayer hunter = this.self.hunter();
		if (hunter != null) {
			Keeping.note(hunter, this.self);
		}
	}

	void save(final ValueOutput output) {
		output.putBoolean("Downed", this.self.isDowned());
		output.putLong("DownedSince", this.since);
		output.putInt("Meals", this.meals);
	}

	void load(final ValueInput input) {
		this.self.setDowned(input.getBooleanOr("Downed", false));
		this.since = input.getLongOr("DownedSince", 0L);
		this.meals = input.getIntOr("Meals", 0);
	}
}
