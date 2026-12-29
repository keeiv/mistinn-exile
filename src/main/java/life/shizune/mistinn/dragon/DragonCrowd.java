package life.shizune.mistinn.dragon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import life.shizune.mistinn.comrade.ComradeSongs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * Those who have come with the hunter, and whose turn it is to be minded. It keeps count of whom its moves have been meant
 * for: the greater part is always the hunter's, and somebody else has its eyes only when they have given it a reason to.
 * With nobody but hunters about, nothing here says anything.
 */
final class DragonCrowd {
	/** The most of what it does that may be meant for others than a hunter, and how fast what is long past is forgotten. */
	private static final double MOST = 0.34;
	private static final double KEEPS = 0.955;
	/** So many moves are taken to have been the hunter's before it all begins. */
	private static final double AT_FIRST = 1.0;
	/** What a hunter is worth to it beside somebody else who stands as near, and the most that being struck by them adds. */
	private static final double LESS = 5.0;
	private static final double GALLED = 14.0;
	/** How fast it gets over that. */
	private static final double COOLS = 0.988;
	/** What a hard blow of theirs counts for, by the share of its health it took. */
	private static final double GALLS = 1800.0;
	private static final float LAST = 0.01F;
	private final List<LivingEntity> with = new ArrayList<>();
	private final Map<UUID, Double> galled = new HashMap<>();
	private double hunters = AT_FIRST;
	private double others;

	void joins(final LivingEntity ally) {
		this.with.add(ally);
	}

	/** Those of them who are on their feet. */
	List<LivingEntity> standing() {
		this.with.removeIf(LivingEntity::isRemoved);
		return this.with.stream().filter(DragonBlows::harms).toList();
	}

	boolean alone() {
		return this.with.isEmpty();
	}

	/** One of them has struck it, for this share of its health. */
	void struck(final LivingEntity by, final float share) {
		if (by instanceof DragonAlly) {
			this.galled.merge(by.getUUID(), share * GALLS, (before, more) -> Math.min(GALLED, before + more));
		}
	}

	/** They hear of what one of the hunters has done to it. */
	void heard(final LivingEntity by, final DragonAlly.Deed what) {
		for (LivingEntity each : List.copyOf(this.with)) {
			if (each instanceof DragonAlly ally) {
				ally.along(by, what);
			}
		}
	}

	/** It has settled on something, meant for this one. */
	void begins(final DragonMove move, final LivingEntity meant) {
		if (this.with.isEmpty() || DragonPeril.last(move) <= 0.0F) {
			return;
		}
		this.hunters *= KEEPS;
		this.others *= KEEPS;
		if (meant instanceof Player) {
			this.hunters++;
		} else {
			this.others++;
		}
	}

	/** Whether it may mean one more thing for somebody who is no hunter. */
	boolean lets() {
		return (this.others + 1.0) / (this.hunters + this.others + 1.0) <= MOST;
	}

	/** What it is to it that this is one of them and no hunter; {@code hunted} is whether there is a hunter on their feet. */
	double wants(final LivingEntity one, final boolean hunted) {
		if (one instanceof Player || !hunted) {
			return 0.0;
		}
		return this.lets() ? this.galled.getOrDefault(one.getUUID(), 0.0) - LESS : -1000.0;
	}

	/** How much more of a blow stays in this quarter of it, for what they have done there or blown. */
	float gathers(final DragonQuarter quarter) {
		float most = 1.0F;
		for (LivingEntity each : this.with) {
			most = each instanceof DragonAlly ally ? Math.max(most, ally.gathers(quarter)) : most;
		}
		return most;
	}

	/** What a blow of this one's comes to with all that holds for them; but the last of its health is a hunter's to take, and anybody else's leaves that. */
	static float leaves(final LivingEntity dragon, final @Nullable Entity by, final float amount) {
		// where it is sorest a blow tells twice as much and a little more
		return by instanceof DragonAlly ? Math.clamp((dragon.getHealth() - dragon.getMaxHealth() * LAST) / 2.1F, 0.0F, amount * ComradeSongs.power(by)) : amount * ComradeSongs.power(by);
	}

	/** Whether this may be meant for that one: its great moves are the hunter's. */
	static boolean may(final DragonMove move, final LivingEntity one) {
		return one instanceof Player || !DragonPeril.great(move) && move != DragonMove.GATE;
	}

	void tick() {
		if (!this.galled.isEmpty()) {
			this.galled.replaceAll((who, much) -> much * COOLS);
		}
	}
}
