package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.Floored;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;

/**
 * 3412 tending their wounds, and putting a hunter on their back to do it. A hunter put down lies there, can do
 * nothing, and gets up of themselves, and is not put down again at once. With an arm gone and the hunter far off they
 * take pills where they stand; for the kit they cross the gap and bring the hunter down under them, bind the arm
 * with a foot on them, and are out of reach again as the hunter gets up. Struck with their hands full, it is broken
 * off and nothing is mended. Sent for the thing, they carry nothing and tend nothing.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnApostleMedicTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamemode survival @a");
			context.waitTicks(10);
			TestServerContext server = world.getServer();

			// put down, lying, and up again
			context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
			double stood = server.computeOnServer(s -> {
				ServerPlayer player = player(s);
				RustApostle apostle = sparring(s, 12.0, true);
				double pace = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
				check(Floored.floor(player, apostle, 40, false), "a hunter on their feet can be put on their back");
				check(Floored.is(player) && player.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0.0 && pace > 0.0, "and lies where they fell");
				check(!Floored.floor(player, apostle, 40, false), "not twice over");
				Floored.thrown(player, 0.4);
				return apostle.distanceTo(player);
			});
			context.waitTicks(4);
			context.takeScreenshot("mistinn-apostle-felled-going-over");
			context.waitTicks(16);
			context.takeScreenshot("mistinn-apostle-floored");
			double slid = server.computeOnServer(s -> (double) ((RustApostle) s.overworld().getEntitiesOfClass(RustApostle.class,
				player(s).getBoundingBox().inflate(64.0)).getFirst()).distanceTo(player(s))) - stood;
			check(slid > 0.5 && slid < 1.8, "thrown back along the floor by it, a block or so: " + slid);
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				check(Floored.is(player) && player.getPose() == Pose.SWIMMING, "low on the ground while it lasts: " + player.getPose());
				check(Floored.left(player) > 0 && Floored.left(player) <= 25, "with the time left counted down: " + Floored.left(player));
			});
			context.waitTicks(15);
			context.takeScreenshot("mistinn-apostle-felled-getting-up");
			context.waitTicks(9);
			context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				check(!Floored.is(player) && player.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.0, "then they are up, of themselves");
				check(!Floored.can(player), "and for a moment nothing puts them down again");
			});
			context.waitTicks(Floored.GRACE + 2);
			server.runOnServer(s -> check(Floored.can(player(s)), "after which it can"));

			// far off, an arm gone: pills where they stand
			int far = server.computeOnServer(s -> {
				RustApostle apostle = sparring(s, 16.0, false);
				apostle.flesh.set(apostle, BodyPart.RIGHT_ARM, 0.0F);
				check(!apostle.flesh.hurt().bothHands(), "an arm gone is felt");
				check(apostle.flesh.felt(s.overworld().getGameTime()) == 1 << BodyPart.RIGHT_ARM.ordinal() + 6, "and those who watch are told which: "
					+ apostle.flesh.felt(s.overworld().getGameTime()));
				return apostle.getId();
			});
			boolean numbed = false;
			boolean[] inHand = {false};
			boolean pictured = false;
			for (int i = 0; i < 120 && !numbed; i++) {
				context.waitTicks(1);
				if (inHand[0] && !pictured) {
					pictured = true;
					context.takeScreenshot("mistinn-apostle-pills");
				}
				numbed = server.computeOnServer(s -> {
					BodyService.restoreAll(player(s));
					RustApostle apostle = (RustApostle) s.overworld().getEntity(far);
					inHand[0] |= apostle != null && apostle.move() == ApostleMove.PILLS
						&& apostle.getItemBySlot(EquipmentSlot.OFFHAND).is(MistinnItems.PAINKILLERS);
					return apostle != null && apostle.flesh.numb(s.overworld().getGameTime());
				});
			}
			check(numbed, "with the hunter far off they take pills where they stand");
			check(inHand[0], "the bottle itself in their free hand while they do");
			context.waitTicks(8);
			server.runOnServer(s -> check(((RustApostle) s.overworld().getEntity(far)).getItemBySlot(EquipmentSlot.OFFHAND).isEmpty(),
				"and put away again when it is done"));
			server.runOnServer(s -> {
				RustApostle apostle = (RustApostle) s.overworld().getEntity(far);
				check(apostle.done.contains(ApostleMove.PILLS) && apostle.medic.treated == 1, "one treatment, done: " + apostle.medic.treated);
				check(apostle.flesh.hurt().bothHands(), "and numbed, the arm is not felt");
				check(apostle.felt() == 0, "nor carried as if it were: " + apostle.felt());
			});

			server.runOnServer(s -> s.overworld().getEntity(far).discard());

			// a hunter who stays close leaves no time: they are brought down, and it is done standing over them
			int close = server.computeOnServer(s -> {
				RustApostle apostle = sparring(s, 5.0, false);
				apostle.flesh.set(apostle, BodyPart.RIGHT_ARM, 0.0F);
				return apostle.getId();
			});
			boolean floored = false;
			boolean stoodOver = false;
			boolean mended = false;
			boolean shot = false;
			double gapWhenUp = -1.0;
			for (int i = 0; i < 900 && gapWhenUp < 0.0; i++) {
				context.waitTicks(1);
				double[] seen = server.computeOnServer(s -> {
					ServerPlayer player = player(s);
					BodyService.restoreAll(player);
					RustApostle apostle = (RustApostle) s.overworld().getEntity(close);
					if (apostle == null || !apostle.isAlive()) {
						throw new AssertionError("they are gone before it is done");
					}
					Floored.State state = Floored.get(player);
					if (state == null && apostle.medic.treated == 0 && Math.abs(apostle.distanceTo(player) - 5.0) > 1.5 && apostle.move() == null) {
						// the hunter keeps on them, five blocks off and facing them, until they are brought down
						net.minecraft.world.phys.Vec3 ahead = net.minecraft.world.phys.Vec3.directionFromRotation(0.0F, apostle.getYRot()).scale(5.0);
						float yaw = (float) Math.toDegrees(Math.atan2(ahead.x, -ahead.z));
						player.teleportTo(s.overworld(), apostle.getX() + ahead.x, apostle.getY(), apostle.getZ() + ahead.z, Set.of(), yaw, 0.0F, true);
					}
					boolean on = state != null && state.pinned() && apostle.move() != null && apostle.move().treats() && apostle.distanceTo(player) < 0.8;
					return new double[] {state == null ? 0.0 : 1.0, on ? 1.0 : 0.0,
						apostle.flesh.body().get(BodyPart.RIGHT_ARM), apostle.distanceTo(player)};
				});
				if (floored && seen[0] == 0.0 && mended) {
					gapWhenUp = seen[3];
				}
				floored |= seen[0] == 1.0;
				stoodOver |= seen[1] == 1.0;
				mended |= seen[2] > 0.0;
				if (seen[1] == 1.0 && !shot) {
					shot = true;
					// through their own eyes, looking where they were looking when they went over: nothing is turned for the picture
					context.waitTicks(6);
					boolean[] own = context.computeOnClient(mc -> new boolean[] {
						life.shizune.mistinn.client.path.FlooredView.eye(mc, 1.0F) != null, life.shizune.mistinn.client.view.OwnBody.active(),
						mc.player != null && life.shizune.mistinn.client.path.FlooredView.eye(mc, 1.0F) != null
							&& life.shizune.mistinn.client.path.FlooredView.eye(mc, 1.0F).y - mc.player.getY() < 0.8});
					String view = context.computeOnClient(mc -> "floored " + Floored.is(mc.player) + " first " + mc.options.getCameraType().isFirstPerson()
						+ " camera " + (mc.getCameraEntity() == mc.player) + " eye " + life.shizune.mistinn.client.path.FlooredView.eye(mc, 1.0F)
						+ " at " + mc.player.position());
					check(own[0] && own[2], "lying, the hunter's eye is down where their head lies: " + view);
					check(own[1], "and they see their own body under the one who stands on it");
					context.takeScreenshot("mistinn-apostle-stands-over");
					context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
					context.waitTicks(2);
					context.takeScreenshot("mistinn-apostle-stands-over-outside");
					context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
					// and again at the top of their own heave against it, when their shoulders are nearest their eye
					for (int wait = 0; wait < 60; wait++) {
						long lain = context.computeOnClient(mc -> Floored.get(mc.player) == null ? -1L : mc.level.getGameTime() - Floored.get(mc.player).since());
						if (lain < 0L || lain % 40L == 28L) {
							break;
						}
						context.waitTicks(1);
					}
					context.takeScreenshot("mistinn-apostle-stands-over-heaving");
				}
			}
			String did = server.computeOnServer(s -> {
				RustApostle apostle = (RustApostle) s.overworld().getEntity(close);
				return apostle.done + " treated " + apostle.medic.treated + " broken " + apostle.medic.brokenOff + " off " + apostle.distanceTo(player(s))
					+ " body " + apostle.flesh.body().health();
			});
			check(floored, "they put the hunter on their back for it: " + did);
			check(stoodOver, "and stand over them while it is done");
			check(mended, "and the arm is brought back");
			check(gapWhenUp >= 2.5, "and they are out of reach again as the hunter gets up: " + gapWhenUp);
			server.runOnServer(s -> {
				RustApostle apostle = (RustApostle) s.overworld().getEntity(close);
				check(apostle.done.contains(ApostleMove.POUNCE) || apostle.done.contains(ApostleMove.BARGE), "by a blow meant for it: " + apostle.done);
				check(apostle.done.contains(ApostleMove.SURGERY), "with the kit");
				check(Math.abs(apostle.flesh.body().total() - apostle.getHealth() * 1.2F) < 0.6F, "the bar and the body still agree");
				check(apostle.medic.ledger().budget() < BodyPart.MAX * 6.0F * 0.4F, "and what it gave is counted against the fight's whole: " + apostle.medic.ledger().budget());
				apostle.discard();
			});

			met(context, server);

			// beside one they only knocked over, what they do has its own take: the eyes and the point down at that one
			context.waitTicks(Floored.GRACE + 10);
			context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				RustApostle apostle = sparring(s, 2.0, false);
				apostle.rest(400);
				check(Floored.floor(player, apostle, 90, false), "knocked over, and left lying");
				apostle.perform(ApostleMove.STRAP);
			});
			context.waitTicks(9);
			context.takeScreenshot("mistinn-apostle-strap-beside-pull");
			context.waitTicks(8);
			context.takeScreenshot("mistinn-apostle-strap-beside-lock");
			server.runOnServer(s -> {
				RustApostle apostle = s.overworld().getEntitiesOfClass(RustApostle.class, player(s).getBoundingBox().inflate(64.0)).getFirst();
				check(apostle.done.contains(ApostleMove.STRAP) && Floored.is(player(s)), "they bind themself beside the one on the floor");
				apostle.discard();
				Floored.release(player(s));
			});
			context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));

			// a leg gone slows them; it does not root them
			for (boolean lamed : new boolean[] {false, true}) {
				double from = server.computeOnServer(s -> {
					RustApostle apostle = sparring(s, 14.0, false);
					if (lamed) {
						apostle.flesh.set(apostle, BodyPart.LEFT_LEG, 0.0F);
					}
					return (double) apostle.distanceTo(player(s));
				});
				context.waitTicks(100);
				server.runOnServer(s -> {
					BodyService.restoreAll(player(s));
					RustApostle apostle = s.overworld().getEntitiesOfClass(RustApostle.class, player(s).getBoundingBox().inflate(64.0)).getFirst();
					double pace = apostle.flesh.hurt().pace();
					double speed = apostle.getAttributeValue(Attributes.MOVEMENT_SPEED);
					double closed = from - apostle.distanceTo(player(s));
					System.out.println("[mistinn apostle medic] lamed " + lamed + " pace " + pace + " speed " + speed + " closed " + closed + " done " + apostle.done);
					check(speed > 0.0 && closed > 2.0, (lamed ? "a leg gone" : "whole") + ", they come on across the gap: " + closed + " at speed " + speed);
					apostle.discard();
					Floored.release(player(s));
				});
				context.waitTicks(Floored.GRACE + 5);
			}

			// struck with their hands full
			int near = server.computeOnServer(s -> {
				RustApostle apostle = sparring(s, 16.0, false);
				apostle.flesh.set(apostle, BodyPart.LEFT_LEG, 0.0F);
				return apostle.getId();
			});
			boolean struck = false;
			for (int i = 0; i < 160 && !struck; i++) {
				context.waitTicks(1);
				struck = server.computeOnServer(s -> {
					ServerPlayer player = player(s);
					BodyService.restoreAll(player);
					RustApostle apostle = (RustApostle) s.overworld().getEntity(near);
					if (apostle == null || apostle.move() != ApostleMove.PILLS) {
						return false;
					}
					apostle.damageCooldownTime = 0;
					return apostle.hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player), 6.0F);
				});
			}
			check(struck, "they begin on the pills, and are struck at it");
			context.waitTicks(3);
			server.runOnServer(s -> {
				RustApostle apostle = (RustApostle) s.overworld().getEntity(near);
				check(apostle.medic.brokenOff == 1 && apostle.medic.treated == 0, "it is broken off: " + apostle.medic.brokenOff);
				check(!apostle.flesh.numb(s.overworld().getGameTime()), "and nothing is numbed");
				check(apostle.done.contains(ApostleMove.TREAT_BROKEN), "what they held is dropped");
				check(apostle.getItemBySlot(EquipmentSlot.OFFHAND).isEmpty(), "and is not in their hand any more");
				apostle.discard();
			});

			// sent for the thing: nothing carried, nothing tended
			server.runOnServer(s -> {
				ServerLevel level = s.overworld();
				ServerPlayer player = player(s);
				RustApostle sent = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
				check(sent != null, "one of them can be made");
				sent.snapTo(player.getX(), player.getY(), player.getZ() + 6.0, 180.0F, 0.0F);
				level.addFreshEntity(sent);
				check(sent.medic.ledger().needles() == 0 && sent.medic.ledger().budget() == 0.0F, "sent for the thing they carry nothing");
				sent.discard();
				Floored.release(player);
			});
		}
	}

	/**
	 * A blow meant to put them down, from near and from far: as it is drawn, it meets them where they stand, neither
	 * short of them nor through them; and a shoulder sends them back along the floor.
	 */
	private static void met(final ClientGameTestContext context, final TestServerContext server) {
		context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
		for (ApostleMove blow : new ApostleMove[] {ApostleMove.BARGE, ApostleMove.POUNCE}) {
			// a pounce comes in low, behind the hunter's own body from behind them: seen from in front
			context.runOnClient(mc -> mc.options.setCameraType(blow == ApostleMove.POUNCE ? net.minecraft.client.CameraType.THIRD_PERSON_FRONT
				: net.minecraft.client.CameraType.THIRD_PERSON_BACK));
			for (double off : blow == ApostleMove.BARGE ? new double[] {2.0, 3.0} : new double[] {3.5, 5.0, 7.0}) {
				server.runOnServer(s -> Floored.release(player(s)));
				context.waitTicks(Floored.GRACE + 6);
				double[] from = server.computeOnServer(s -> {
					RustApostle apostle = sparring(s, off, false);
					apostle.perform(blow);
					return new double[] {apostle.getId(), player(s).getX(), player(s).getZ()};
				});
				int id = (int) from[0];
				double drawn = -1.0;
				double before = -1.0;
				for (int i = 0; i < 40 && drawn < 0.0; i++) {
					context.waitTicks(1);
					server.runOnServer(s -> BodyService.restoreAll(player(s)));
					// where they are drawn, by the same reckoning the picture is made with; negative until the hunter is seen to go over
					double seenAt = context.computeOnClient(mc -> {
						if (!(mc.level.getEntity(id) instanceof RustApostle one)) {
							return 0.0;
						}
						double gap = life.shizune.mistinn.client.path.RustApostleRenderer.drawn(one, one.move(), mc.level.getGameTime() - one.moveStart(),
							one.getPosition(1.0F), 1.0F).subtract(mc.player.getPosition(1.0F)).horizontalDistance();
						return Floored.is(mc.player) ? gap : -gap;
					});
					if (seenAt > 0.0) {
						drawn = seenAt;
					} else {
						before = -seenAt;
					}
				}
				String what = blow.id + " from " + off;
				context.takeScreenshot("mistinn-apostle-" + blow.id + "-lands-" + (int) (off * 10.0));
				check(drawn >= 0.0, what + " puts them down");
				check(Math.abs(drawn - Floored.REACHED) < 0.45, what + " is drawn against the front of them as it lands, not short and not through: " + drawn);
				check(Math.abs(drawn - before) < 0.3, what + " is drawn without a jump from the tick before it lands: " + before + " to " + drawn);
				context.waitTicks(14);
				double slid = server.computeOnServer(s -> Math.hypot(player(s).getX() - from[1], player(s).getZ() - from[2]));
				if (blow == ApostleMove.BARGE) {
					check(slid > 0.8 && slid < 1.5, what + " sends them back along the floor, a block or so: " + slid);
				} else {
					check(slid < 0.15, what + " takes them down where they stood, not shouldered off it after: " + slid);
				}
				server.runOnServer(s -> s.overworld().getEntity(id).discard());
			}
		}
		server.runOnServer(s -> Floored.release(player(s)));
		context.waitTicks(Floored.GRACE + 6);
		context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/** One of them on a wide flat floor, {@code off} blocks in front of the hunter, in a fight between equals. */
	private static RustApostle sparring(final MinecraftServer server, final double off, final boolean still) {
		ServerLevel level = server.overworld();
		ServerPlayer player = player(server);
		for (RustApostle old : level.getEntitiesOfClass(RustApostle.class, player.getBoundingBox().inflate(64.0))) {
			old.discard();
		}
		BlockPos floor = new BlockPos(player.getBlockX(), 200, player.getBlockZ());
		for (BlockPos stone : BlockPos.betweenClosed(floor.offset(-14, -1, -14), floor.offset(14, -1, 30))) {
			level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
		}
		player.teleportTo(level, floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
		BodyService.restoreAll(player);
		RustApostle apostle = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
		check(apostle != null, "one of them can be made");
		apostle.snapTo(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5 + off, 180.0F, 0.0F);
		level.addFreshEntity(apostle);
		apostle.setNoAi(still);
		apostle.spar(player, 1.0F, 0.5F, Ferocity.MADE, null, false);
		return apostle;
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
		System.out.println("[mistinn apostle medic] ok: " + what.split(":")[0]);
	}
}
