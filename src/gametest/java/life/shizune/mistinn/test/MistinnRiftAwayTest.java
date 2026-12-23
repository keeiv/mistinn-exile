package life.shizune.mistinn.test;

import java.util.List;
import java.util.Set;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.rift.RiftService;
import life.shizune.mistinn.world.Present;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;

/**
 * A fight under a rift while its ground is out of the world. Guardians that cannot be found there are not dead: the rift is
 * not sealed over them. Back in the world with nobody of them left it is; and one left over from a fight that ended leaves.
 */
public final class MistinnRiftAwayTest {
	@GameTest(maxTicks = 700)
	public void awayIsNotDead(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos centre = helper.absolutePos(BlockPos.ZERO).offset(4000, 0, 4000).atY(64);
		Domain rift = DomainService.add(level.getServer(), Domain.Kind.RIFT, centre, RiftService.RADIUS, Domain.Phase.BATTLE);
		// a second one that thinks its fight is on too, as a world could be left with
		Domain second = DomainService.add(level.getServer(), Domain.Kind.RIFT, centre.offset(1000, 0, 0), RiftService.RADIUS, Domain.Phase.BATTLE);
		long now = level.getGameTime();
		Mob guardian = MistinnEntities.RIFT_WALKER.create(level, EntitySpawnReason.EVENT);
		level.setAttached(RiftService.BATTLE, new RiftService.Battle(rift.id(), RiftService.WAVES, List.of(guardian.getUUID()), now, now));
		boolean[] kept = {stays(helper, guardian, rift.id()), stays(helper, MistinnEntities.RIFT_WALKER.create(level, EntitySpawnReason.EVENT), rift.id())};
		guardian.discard();
		ServerPlayer hunter = MockHunter.in(helper, GameType.CREATIVE);
		Domain.Phase[] away = new Domain.Phase[2];
		int[] ticks = {0};
		boolean[] early = {false};
		// what the rift went through and when, for the day this fails
		StringBuilder told = new StringBuilder();
		Domain.Phase[] last = new Domain.Phase[1];
		helper.onEachTick(() -> {
			Domain.Phase phase = phase(level, rift);
			if (++ticks[0] == 40) {
				away[0] = phase;
				away[1] = phase(level, second);
				DomainService.enter(level.getServer(), second, Domain.Phase.SCAR);
				hunter.teleportTo(level, centre.getX() + 0.5, 100.0, centre.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
				ground(level, centre, true);
			}
			if (phase != last[0]) {
				last[0] = phase;
				told.append(' ').append(phase).append(" at ").append(ticks[0]).append(Present.around(level, centre, 16) ? " (there)" : " (away)")
					.append(" in ").append(level.getDifficulty()).append(" with ").append(level.getAttached(RiftService.BATTLE)).append(';');
			}
			early[0] |= phase != Domain.Phase.BATTLE && !Present.around(level, centre, 16);
			if (ticks[0] > 40 && (phase == Domain.Phase.SCAR || ticks[0] == 600)) {
				level.getServer().getPlayerList().remove(hunter);
				level.removeAttached(RiftService.BATTLE);
				ground(level, centre, false);
				DomainService.enter(level.getServer(), rift, Domain.Phase.SCAR);
				helper.assertTrue(away[0] == Domain.Phase.BATTLE, "a rift is not sealed while its guardians are out of the world");
				helper.assertTrue(away[1] == Domain.Phase.OPEN, "and a second rift waits for the first one's fight: " + away[1]);
				helper.assertFalse(early[0], "nor before they are back in it:" + told);
				helper.assertTrue(phase == Domain.Phase.SCAR, "with everyone there and no guardian left it is sealed:" + told);
				helper.assertTrue(kept[0] && !kept[1], "a guardian of the fight stays, and one left from another does not");
				helper.succeed();
			}
		});
	}

	/** Keeps the ground under the rift in the world, or lets it go. */
	private static void ground(final ServerLevel level, final BlockPos centre, final boolean in) {
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				level.setChunkForced((centre.getX() >> 4) + x, (centre.getZ() >> 4) + z, in);
			}
		}
	}

	private static Domain.Phase phase(final ServerLevel level, final Domain rift) {
		return DomainService.get(level.getServer(), rift.id()).phase();
	}

	/** Whether a guardian read back into the world is still in it a moment after. */
	private static boolean stays(final GameTestHelper helper, final Mob guardian, final int rift) {
		BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
		guardian.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		guardian.setAttached(RiftService.GUARDS, rift);
		helper.getLevel().addFreshEntity(guardian);
		boolean stays = !guardian.isRemoved();
		if (stays) {
			guardian.discard();
		}
		return stays;
	}
}
