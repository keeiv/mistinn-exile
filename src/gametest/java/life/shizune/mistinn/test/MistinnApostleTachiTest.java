package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.path.ApostleBody;
import life.shizune.mistinn.path.ApostleArms;
import life.shizune.mistinn.path.ApostleChoice;
import life.shizune.mistinn.path.ApostleChoice.Situation;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * 3412 and the long sword: it is the first of their arms and leaves room for the rest, it wants two arms, the Helm does not carry it, a blade put away is no
 * opening from in front and one from behind, and a hunter who only waits is gone to.
 */
public final class MistinnApostleTachiTest {
	private static final int HALF = 7;
	private static final int DRAWS = 1500;

	@GameTest(maxTicks = 20)
	public void theFirstOfTheirArms(final GameTestHelper helper) {
		RustApostle one = MistinnEntities.RUST_APOSTLE.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		helper.assertTrue(one != null && one.held() == WeaponStyle.DRAW, "they come with the long sword");
		helper.assertTrue(one.getAttachedOrElse(MistinnAttachments.WORN_SCABBARD, -1) == WeaponMaterial.NETHERITE.ordinal(), "and its scabbard");
		one.perform(ApostleMove.SPIN_CLEAVE);
		helper.assertTrue(one.held() == WeaponStyle.CLEAVE && one.hasAttached(MistinnAttachments.WORN_SCABBARD), "another arm in hand, the scabbard stays at the hip");
		one.perform(ApostleMove.RIPOSTE);
		helper.assertTrue(one.held() == WeaponStyle.DRAW, "a blow turned is answered with the long sword");
		one.becomeHelm();
		helper.assertTrue(one.held() == WeaponStyle.SLASH && !one.hasAttached(MistinnAttachments.WORN_SCABBARD), "the Helm is another hunter, with another blade");
		one.perform(ApostleMove.RIPOSTE);
		helper.assertTrue(one.held() == WeaponStyle.SLASH, "and answers with that");
		helper.succeed();
	}

	/** Thrown at a hunter who stands ready at every distance they fight from: the long sword more than any other, though not half of it all, and none of the others forgotten. */
	@GameTest(maxTicks = 20)
	public void theRestAreNotForgotten(final GameTestHelper helper) {
		Map<WeaponStyle, Integer> thrown = new EnumMap<>(WeaponStyle.class);
		int all = 0;
		List<ApostleMove> recent = new ArrayList<>();
		WeaponStyle held = WeaponStyle.DRAW;
		for (int i = 0; i < DRAWS; i++) {
			RandomSource random = RandomSource.create(i * 0x9E3779B97F4A7C15L + 0x632BE59BD9B4E019L);
			double distance = 1.5 + random.nextDouble() * 5.5;
			Situation s = new Situation(distance, 3.3, true, PlayerAction.IDLE, 80.0F, 40, 12, 0.0, 0, false, 0.6);
			WeaponStyle now = held;
			ApostleMove move = ApostleChoice.blow(s, any -> Map.of(Response.STAY, 0.6, Response.ROLL_BACK, 0.4),
				any -> 0.5 * ApostleArms.readier(any, recent) * (any.style == null || any.style == now ? 1.0 : 0.85), recent, true, random);
			if (move != null && move.style != null) {
				thrown.merge(move.style, 1, Integer::sum);
				all++;
				held = move.style;
				recent.add(move);
				if (recent.size() > 3) {
					recent.removeFirst();
				}
			}
		}
		double share = thrown.getOrDefault(WeaponStyle.DRAW, 0) / (double) all;
		helper.assertTrue(share > 0.25 && share < 0.5 && thrown.values().stream().max(Integer::compare).orElse(0).equals(thrown.get(WeaponStyle.DRAW)),
			"the long sword is the first of their arms, not the only one: " + thrown);
		for (WeaponStyle other : new WeaponStyle[] {WeaponStyle.SLASH, WeaponStyle.CLEAVE, WeaponStyle.THRUST, WeaponStyle.FLURRY, WeaponStyle.REAP}) {
			helper.assertTrue(thrown.getOrDefault(other, 0) > all * 0.03, other + " is still used: " + thrown);
		}
		helper.succeed();
	}

	/** An arm gone, the long sword asks for more than they have: what they answer with then is the straight blade. */
	@GameTest(maxTicks = 20)
	public void itWantsTwoArms(final GameTestHelper helper) {
		Fight fight = new Fight(helper, 24, 3.0);
		helper.assertTrue(fight.apostle.held() == WeaponStyle.DRAW, "whole, they fight with the long sword");
		hurt(fight.apostle, Body.FULL.with(BodyPart.LEFT_ARM, 0.0F));
		helper.assertTrue(!fight.apostle.flesh.hurt().allows(ApostleMove.SWALLOW_CUT), "none of its cuts are left to them");
		fight.apostle.perform(ApostleMove.RIPOSTE);
		helper.assertTrue(fight.apostle.held() == WeaponStyle.SLASH, "one arm answers with the straight blade");
		helper.succeed();
	}

	/** Struck at from in front while the blade is away: nothing taken, and the answer is already on its way. */
	@GameTest(maxTicks = 60)
	public void aBladePutAwayIsNoOpening(final GameTestHelper helper) {
		Fight fight = new Fight(helper, 28, 2.6);
		fight.apostle.perform(ApostleMove.STILL);
		helper.runAfterDelay(12, () -> {
			helper.assertTrue(fight.apostle.move() == ApostleMove.STILL, "down over it: " + fight.apostle.move());
			float before = fight.apostle.getHealth();
			fight.apostle.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(fight.hunter), 10.0F);
			helper.assertTrue(fight.apostle.getHealth() == before && fight.apostle.move() == ApostleMove.IAI_CUT, "the blow is met and answered: " + fight.apostle.move());
		});
		float whole = fight.hunter.getHealth();
		helper.succeedWhen(() -> helper.assertTrue(helper.getTick() > 14 && fight.hunter.getHealth() < whole, "and the answer lands"));
	}

	@GameTest(maxTicks = 40)
	public void butFromBehindItIsOne(final GameTestHelper helper) {
		Fight fight = new Fight(helper, 32, 2.6);
		fight.apostle.perform(ApostleMove.STILL);
		helper.runAfterDelay(12, () -> {
			Vec3 behind = fight.apostle.position().add(Vec3.directionFromRotation(0.0F, fight.apostle.getYRot()).scale(-2.0));
			fight.hunter.teleportTo(helper.getLevel(), behind.x, behind.y, behind.z, Set.of(), 180.0F, 0.0F, true);
			float before = fight.apostle.getHealth();
			fight.apostle.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(fight.hunter), 10.0F);
			helper.assertTrue(fight.apostle.getHealth() < before, "whoever gets behind it has an opening");
			helper.succeed();
		});
	}

	/** Nobody strikes and nobody comes near: they do not wait for ever, and the cut gets to where the other stands. */
	@GameTest(maxTicks = 90)
	public void whoeverWaitsIsGoneTo(final GameTestHelper helper) {
		Fight fight = new Fight(helper, 36, 6.2);
		fight.apostle.perform(ApostleMove.STILL);
		float whole = fight.hunter.getHealth();
		helper.succeedWhen(() -> helper.assertTrue(fight.hunter.getHealth() < whole && helper.getTick() > ApostleMove.STILL.length - 4, "gone to across six blocks: " + fight.apostle.move()
			+ " at " + fight.apostle.position().subtract(fight.hunter.position()).horizontalDistance()));
	}

	private static void hurt(final RustApostle apostle, final Body body) {
		try {
			java.lang.reflect.Field field = ApostleBody.class.getDeclaredField("body");
			field.setAccessible(true);
			field.set(apostle.flesh, body);
			java.lang.reflect.Method feel = ApostleBody.class.getDeclaredMethod("feel", net.minecraft.world.entity.LivingEntity.class);
			feel.setAccessible(true);
			feel.invoke(apostle.flesh, apostle);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** One of them and a hunter this far apart on a floor of their own in the air, looking at each other. */
	private static final class Fight {
		final RustApostle apostle;
		final ServerPlayer hunter;

		Fight(final GameTestHelper helper, final int high, final double off) {
			ServerLevel level = helper.getLevel();
			BlockPos middle = helper.absolutePos(new BlockPos(1, high, 1));
			MockHunter.hold(level, middle, HALF);
			for (BlockPos stone : BlockPos.betweenClosed(middle.offset(-HALF, -1, -HALF), middle.offset(HALF, -1, HALF))) {
				level.setBlockAndUpdate(stone, Blocks.SMOOTH_STONE.defaultBlockState());
			}
			Vec3 at = Vec3.atBottomCenterOf(middle);
			this.hunter = MockHunter.in(helper, GameType.SURVIVAL);
			this.hunter.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
			this.hunter.teleportTo(level, at.x, at.y, at.z - off / 2.0, Set.of(), 0.0F, 0.0F, true);
			this.apostle = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
			helper.assertTrue(this.apostle != null, "one of them can be made");
			this.apostle.snapTo(at.x, at.y, at.z + off / 2.0, 180.0F, 0.0F);
			level.addFreshEntity(this.apostle);
			this.apostle.spar(this.hunter, 1.0F, 0.5F, Ferocity.MADE, null, false);
			this.apostle.rest(200);
		}
	}
}
