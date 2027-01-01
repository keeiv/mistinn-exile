package life.shizune.mistinn.hunt;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;

/**
 * Who one of the 祖龍種 is here for. One that a letter has sent somebody after can be brought down, by them and by nobody else.
 * One that has walked in on somebody else's hunt cannot be: worn down so far, it has had enough and goes. One that nobody has
 * said anything about is there for anybody.
 */
public final class Summons {
	/** How much of a blow from another beast is felt by one of these. */
	private static final float BEASTS = 0.25F;

	private final GreatBeast beast;
	/** The share of its health that a visitor does not stay to lose. */
	private final float stays;
	private Set<UUID> signatories = Set.of();
	private boolean visiting;
	private boolean driven;
	private boolean shrugs;

	public Summons(final GreatBeast beast, final float stays, final boolean visiting) {
		this.beast = beast;
		this.stays = stays;
		this.visiting = visiting;
	}

	void commission(final List<ServerPlayer> party) {
		this.signatories = party.stream().map(ServerPlayer::getUUID).collect(Collectors.toUnmodifiableSet());
		this.visiting = false;
	}

	/** It has come without being sent for. */
	public void visits() {
		this.visiting = true;
	}

	public boolean visiting() {
		return this.visiting;
	}

	public boolean driven() {
		return this.driven;
	}

	public boolean signed(final UUID hunter) {
		return this.signatories.contains(hunter);
	}

	/** Whether it takes any notice of this one: of whoever sent for it, or of everybody if nobody has. */
	public boolean minds(final Player hunter) {
		return this.visiting || this.signatories.isEmpty() || this.signed(hunter.getUUID());
	}

	/** Whether a blow comes from somebody who has no business with it. */
	public boolean bars(final DamageSource source) {
		return source.getEntity() instanceof ServerPlayer hunter && !this.minds(hunter);
	}

	/** What there is in a blow once it is clear whose that is: what a beast does to it is little, and never what makes it leave. */
	public float weighs(final DamageSource source, final float amount) {
		this.shrugs = source.getEntity() instanceof GreatBeast;
		return this.shrugs ? amount * BEASTS : amount;
	}

	/** What it has left when it is to have this much left: after armour and effects, and before death, loot or kill triggers. */
	public float leaves(final float health) {
		float least = this.beast.getMaxHealth() * this.stays;
		if (!this.visiting || this.beast.level().isClientSide() || health > least) {
			return health;
		}
		this.driven |= !this.shrugs;
		return this.shrugs ? least + 1.0F : least;
	}

	/** How much of what it has to lose here it still has, 0 to 1. */
	public float share() {
		float whole = this.beast.getHealth() / this.beast.getMaxHealth();
		return this.visiting ? (whole - this.stays) / (1.0F - this.stays) : whole;
	}
}
