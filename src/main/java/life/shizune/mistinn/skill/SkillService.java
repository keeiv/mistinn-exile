package life.shizune.mistinn.skill;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.stamina.StaminaService;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What a hunter has learned and what it does for them. The skills are saved on the player and
 * kept through death. Strength and speed act through vanilla attributes (put back on every join
 * and respawn); the other effects are asked for by the services they change.
 */
public final class SkillService {
	/** Stamina a hunter holds with no constitution. */
	public static final float BASE_STAMINA = 100.0F;
	/** Stamina a hunter can ever hold. */
	public static final float STAMINA_CEILING = 160.0F;

	/** The first minor node's price in salt; each one bought makes the next dearer by {@link #MINOR_STEP}. */
	public static final int MINOR_PRICE = 200;
	public static final int MINOR_STEP = 50;
	/** The first notable's price in salt, and what each one bought adds to the next. */
	public static final int NOTABLE_PRICE = 1200;
	public static final int NOTABLE_STEP = 300;
	/** A road's capstone, in salt. */
	public static final int CAPSTONE_PRICE = 12000;
	/** Of a node's price, what forgetting it gives back. */
	public static final float REFUND = 0.5F;

	private static final Identifier STRENGTH_ID = Mistinn.id("skill_strength");
	private static final Identifier SPEED_ID = Mistinn.id("skill_speed");
	private static final Identifier SWING_ID = Mistinn.id("skill_swing");

	private SkillService() {
	}

	// ── State ─────────────────────────────────────────────────────

	public static Skills get(final Player player) {
		return player.getAttachedOrElse(MistinnAttachments.SKILLS, Skills.EMPTY);
	}

	/** A stat as it counts: what was bought, and for the Rust Anchor's apostle a little more, past the cap. */
	public static int stat(final Player player, final Stat stat) {
		return get(player).stat(stat) + life.shizune.mistinn.achievement.ApostleService.blessing(player) + life.shizune.mistinn.trial.Boons.points(player);
	}

	/** Stores the skills and brings every effect in line with them. */
	public static void set(final ServerPlayer player, final Skills skills) {
		player.setAttached(MistinnAttachments.SKILLS, skills);
		refresh(player);
		// what a broken leg costs is weighed again too: grit eases it
		BodyService.applyPenalties(player, BodyService.get(player));
	}

	/** Puts the attribute modifiers back and keeps parts and stamina within their ceilings. */
	public static void refresh(final ServerPlayer player) {
		modifier(player, Attributes.ATTACK_DAMAGE, STRENGTH_ID, damageScale(stat(player, Stat.STRENGTH)) - 1.0);
		modifier(player, Attributes.MOVEMENT_SPEED, SPEED_ID, moveScale(stat(player, Stat.SPEED)) - 1.0);
		modifier(player, Attributes.ATTACK_SPEED, SWING_ID, swingScale(stat(player, Stat.SPEED)) - 1.0);
		BodyService.fitCeiling(player);
		StaminaService.fitCeiling(player);
	}

	private static void modifier(final ServerPlayer player, final Holder<Attribute> attribute, final Identifier id, final double amount) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		if (Math.abs(amount) < 1.0E-9) {
			instance.removeModifier(id);
		} else {
			instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	public static void register() {
		// the modifiers are transient: every join and every respawn puts them back
		ServerPlayerEvents.JOIN.register(SkillService::refresh);
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			// the saved copy of the skills reaches the new body only after this event: take them from the old one now
			newPlayer.setAttached(MistinnAttachments.SKILLS, get(oldPlayer));
			refresh(newPlayer);
		});
		PayloadTypeRegistry.serverboundPlay().register(UnlockPayload.TYPE, UnlockPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(UnlockResultPayload.TYPE, UnlockResultPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ForgetPayload.TYPE, ForgetPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(UnlockPayload.TYPE, (payload, context) -> answer(context.player(), payload.id(), unlock(context.player(), payload.id())));
		ServerPlayNetworking.registerGlobalReceiver(ForgetPayload.TYPE, (payload, context) -> answer(context.player(), payload.id(), forget(context.player(), payload.id())));
	}

	private static void answer(final ServerPlayer player, final String id, final Result result) {
		if (ServerPlayNetworking.canSend(player, UnlockResultPayload.TYPE)) {
			ServerPlayNetworking.send(player, new UnlockResultPayload(id, result.ordinal()));
		}
	}

	// ── Unlocking ─────────────────────────────────────────────────

	/** What became of a request to unlock a node. */
	public enum Result {
		UNLOCKED,
		/** Already learned: nothing is charged. */
		ALREADY,
		/** The node before it is not learned yet. */
		LOCKED_PARENT,
		/** A major node, and no rust god salt anywhere on the hunter. */
		NO_RUST_SALT,
		/** A minor node, and not enough salt. */
		NO_SALT,
		/** A capstone, and some node of its road is not learned yet. */
		ROAD_UNFINISHED,
		/** Forgotten, and half its price given back. */
		FORGOTTEN,
		/** Not forgotten: another learned node is reached only through it. */
		HOLDS_OTHERS,
		/** Not forgotten: the slide, the majors and anything not learned cannot be. */
		CANNOT_FORGET,
		/** No such node. */
		UNKNOWN;

		public static Result byId(final int id) {
			Result[] values = values();
			return id >= 0 && id < values.length ? values[id] : UNKNOWN;
		}
	}

	/**
	 * Salt the node costs this hunter now: minor nodes and notables grow dearer the more of their kind are bought, a
	 * capstone costs the same always; the slide and the old majors take a rust god salt instead, and no salt.
	 */
	public static int price(final Player player, final String id) {
		return price(get(player), id);
	}

	public static int price(final Skills skills, final String id) {
		SkillTree.Node node = SkillTree.node(id);
		return node == null ? 0 : price(node, skills.minorCount(), skills.notableCount());
	}

	private static int price(final SkillTree.Node node, final int minors, final int notables) {
		return switch (node.kind()) {
			case ROOT -> 0;
			case MINOR -> MINOR_PRICE + MINOR_STEP * minors;
			case NOTABLE -> NOTABLE_PRICE + NOTABLE_STEP * notables;
			case MAJOR -> node.rustSalt() ? 0 : CAPSTONE_PRICE;
		};
	}

	/** Salt forgetting a learned node gives back: half of what the last of its kind costs now. */
	public static int refund(final Skills skills, final String id) {
		SkillTree.Node node = SkillTree.node(id);
		if (node == null || !skills.has(id)) {
			return 0;
		}
		int minors = skills.minorCount() - (node.kind() == SkillTree.Kind.MINOR ? 1 : 0);
		int notables = skills.notableCount() - (node.kind() == SkillTree.Kind.NOTABLE ? 1 : 0);
		return Math.round(price(node, minors, notables) * REFUND);
	}

	/**
	 * Unlocks a node if the hunter may: the node before it learned, and the price paid (one rust
	 * god salt for a major node, from the hands, the hotbar or the grid; salt for a minor node).
	 * Requests are handled one after another on the server, so a double click is charged once.
	 */
	public static Result unlock(final ServerPlayer player, final String id) {
		SkillTree.Node node = SkillTree.node(id);
		// at the salt board the skills are the piece's, and what is learned there would be put away with it
		if (node == null || life.shizune.mistinn.board.Seat.taken(player)) {
			return Result.UNKNOWN;
		}
		Skills skills = get(player);
		if (skills.has(id)) {
			return Result.ALREADY;
		}
		if (!SkillTree.open(skills, node)) {
			return Result.LOCKED_PARENT;
		}
		if (node.capstone() && node.road() != null && !SkillTree.road(node.road()).stream().allMatch(n -> skills.has(n.id()))) {
			return Result.ROAD_UNFINISHED;
		}
		if (node.rustSalt()) {
			if (!takeRustSalt(player)) {
				return Result.NO_RUST_SALT;
			}
		} else {
			int price = price(skills, id);
			if (SaltService.get(player) < price) {
				return Result.NO_SALT;
			}
			SaltService.add(player, -price);
		}
		set(player, skills.with(id));
		life.shizune.mistinn.achievement.AchievementService.learned(player);
		if (node.rustSalt()) {
			// a rust god salt's skill is the whole team's: everyone here learns it, and those who come later
			life.shizune.mistinn.team.TeamSkills.share(player, id);
		}
		return Result.UNLOCKED;
	}

	/**
	 * Forgets a minor node, a notable or a capstone and gives back half its price, unless something else learned is reached only
	 * through it. What was reachable from the slide before is compared with what is after: a node learned some other way
	 * (taught by the team, lent at the drill yard, from an old save) never stops a hunter forgetting what lies elsewhere.
	 * A node on a road whose capstone is learned stays, since the capstone took the whole road: the capstone goes first.
	 */
	public static Result forget(final ServerPlayer player, final String id) {
		SkillTree.Node node = SkillTree.node(id);
		// at the salt board the skills are the piece's, and what is learned there would be put away with it
		if (node == null || life.shizune.mistinn.board.Seat.taken(player)) {
			return Result.UNKNOWN;
		}
		Skills skills = get(player);
		if (!skills.has(id) || !node.forgettable()) {
			return Result.CANNOT_FORGET;
		}
		if (!node.capstone() && node.road() != null && skills.has(node.road().capstone())) {
			return Result.HOLDS_OTHERS;
		}
		Skills after = skills.without(id);
		java.util.Set<String> before = reachable(skills);
		java.util.Set<String> still = reachable(after);
		for (String reached : before) {
			if (!reached.equals(id) && !still.contains(reached)) {
				return Result.HOLDS_OTHERS;
			}
		}
		int refund = refund(skills, id);
		set(player, after);
		SaltService.add(player, refund);
		return Result.FORGOTTEN;
	}

	/** The learned nodes reachable from the slide through learned nodes. */
	static java.util.Set<String> reachable(final Skills skills) {
		java.util.Set<String> seen = new java.util.LinkedHashSet<>();
		if (!skills.has(SkillTree.ROOT)) {
			return seen;
		}
		java.util.ArrayDeque<String> queue = new java.util.ArrayDeque<>();
		seen.add(SkillTree.ROOT);
		queue.add(SkillTree.ROOT);
		while (!queue.isEmpty()) {
			for (SkillTree.Node child : SkillTree.children(queue.poll())) {
				if (skills.has(child.id()) && seen.add(child.id())) {
					queue.add(child.id());
				}
			}
		}
		return seen;
	}

	/** Takes one rust god salt: from the main hand, the off hand, the hotbar, then the grid. */
	private static boolean takeRustSalt(final ServerPlayer player) {
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack held = player.getItemInHand(hand);
			if (held.is(MistinnItems.RUST_GOD_SALT)) {
				held.shrink(1);
				return true;
			}
		}
		for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (stack.is(MistinnItems.RUST_GOD_SALT)) {
				stack.shrink(1);
				player.getInventory().setChanged();
				return true;
			}
		}
		GridInventory grid = GridService.get(player);
		for (Area area : new Area[] {Area.POCKETS, Area.RIG, Area.BACKPACK, Area.SAFE}) {
			List<Placed> items = grid.items(area);
			for (int i = 0; i < items.size(); i++) {
				Placed placed = items.get(i);
				if (!placed.stack().is(MistinnItems.RUST_GOD_SALT)) {
					continue;
				}
				List<Placed> next = new ArrayList<>(items);
				ItemStack left = placed.stack().copyWithCount(placed.stack().getCount() - 1);
				if (left.isEmpty()) {
					next.remove(i);
				} else {
					next.set(i, new Placed(placed.section(), placed.x(), placed.y(), placed.rotated(), left));
				}
				GridService.set(player, grid.with(area, next));
				return true;
			}
		}
		return false;
	}

	// ── Payloads ──────────────────────────────────────────────────

	/** The hunter asks to unlock a node (from the guide's skill page). */
	public record UnlockPayload(String id) implements CustomPacketPayload {
		public static final Type<UnlockPayload> TYPE = new Type<>(Mistinn.id("unlock_skill"));
		public static final StreamCodec<ByteBuf, UnlockPayload> CODEC = ByteBufCodecs.stringUtf8(64).map(UnlockPayload::new, UnlockPayload::id);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** The hunter asks to forget a node (from the chart). */
	public record ForgetPayload(String id) implements CustomPacketPayload {
		public static final Type<ForgetPayload> TYPE = new Type<>(Mistinn.id("forget_skill"));
		public static final StreamCodec<ByteBuf, ForgetPayload> CODEC = ByteBufCodecs.stringUtf8(64).map(ForgetPayload::new, ForgetPayload::id);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** The answer to an {@link UnlockPayload} or a {@link ForgetPayload}: a {@link Result} by ordinal. */
	public record UnlockResultPayload(String id, int result) implements CustomPacketPayload {
		public static final Type<UnlockResultPayload> TYPE = new Type<>(Mistinn.id("unlock_skill_result"));
		public static final StreamCodec<ByteBuf, UnlockResultPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(64), UnlockResultPayload::id,
			ByteBufCodecs.VAR_INT, UnlockResultPayload::result,
			UnlockResultPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	// ── Each stat, per point ──────────────────────────────────────

	/** Points that count in full; past them each counts half, so twenty points do not make another body. */
	public static final int FULL_POINTS = 5;

	/** What {@code points} come to at {@code each} for the first {@link #FULL_POINTS} and half that after. */
	public static double curve(final int points, final double each) {
		return each * Math.min(points, FULL_POINTS) + each * 0.5 * Math.max(0, points - FULL_POINTS);
	}

	/** Strength: melee damage, 3% per point, then 1.5%. */
	public static double damageScale(final int strength) {
		return 1.0 + curve(strength, 0.03);
	}

	/** Speed: walking and running, 1% per point, then 0.5%. */
	public static double moveScale(final int speed) {
		return 1.0 + curve(speed, 0.01);
	}

	/** Speed: swings, 1.5% per point, then 0.75%. */
	public static double swingScale(final int speed) {
		return 1.0 + curve(speed, 0.015);
	}

	/** Speed: the speed a roll starts with, 1.5% per point, then 0.75%. */
	public static float rollScale(final int speed) {
		return (float) (1.0 + curve(speed, 0.015));
	}

	/** Speed: a tick more dodge at five points and at ten, and one more at twenty. */
	public static int dodgeBonus(final int speed) {
		return Math.min(2, speed / 5) + (speed >= Stat.CAP ? 1 : 0);
	}

	/** Constitution: each part holds 2 more per point, up to {@link BodyPart#CEILING}. */
	public static float partCeiling(final int constitution) {
		return Math.min(BodyPart.CEILING, BodyPart.MAX + 2.0F * constitution);
	}

	/** Constitution: stamina holds 3 more per point, up to {@link #STAMINA_CEILING}. */
	public static float staminaCeiling(final int constitution) {
		return Math.min(STAMINA_CEILING, BASE_STAMINA + 3.0F * constitution);
	}

	/** Constitution: what is left of the chance that a hit opens a wound or breaks a bone, 3% less per point, then 1.5%. */
	public static float woundScale(final int constitution) {
		return (float) Math.max(0.0, 1.0 - curve(constitution, 0.03));
	}

	/** Intellect: treatment and repair take 2.5% less time per point, then 1.25%, never less than half. */
	public static float treatmentScale(final int intellect) {
		return (float) Math.max(0.5, 1.0 - curve(intellect, 0.025));
	}

	/** Intellect: treatment heals 3% more per point, then 1.5%. */
	public static float healScale(final int intellect) {
		return (float) (1.0 + curve(intellect, 0.03));
	}

	// ── On a hunter ───────────────────────────────────────────────

	public static float partCeiling(final Player player) {
		return partCeiling(stat(player, Stat.CONSTITUTION));
	}

	public static float staminaCeiling(final Player player) {
		return staminaCeiling(stat(player, Stat.CONSTITUTION));
	}

	public static float woundChance(final Player player, final float chance) {
		return chance * woundScale(stat(player, Stat.CONSTITUTION));
	}

	public static int treatmentTicks(final Player player, final int ticks) {
		// 熟手 comes after intellect's floor, and what the rig does after both
		return life.shizune.mistinn.gear.WishRig.ticks(player,
			MindPerks.treatmentTicks(player, Math.max(1, Math.round(ticks * treatmentScale(stat(player, Stat.INTELLECT))))));
	}

	public static float treatmentAmount(final Player player, final float amount) {
		return amount * healScale(stat(player, Stat.INTELLECT));
	}

	public static float rollSpeedScale(final Player player) {
		return rollScale(stat(player, Stat.SPEED));
	}

	public static int rollDodgeBonus(final Player player) {
		return dodgeBonus(stat(player, Stat.SPEED));
	}
}
