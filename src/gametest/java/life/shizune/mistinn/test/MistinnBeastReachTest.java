package life.shizune.mistinn.test;

import java.util.List;
import java.util.Objects;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.weapon.HeavyNumbers;
import life.shizune.mistinn.weapon.HeavyReach;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** A heavy blow reaches whatever part of a great beast the hunter stands before, as a light one does. */
public final class MistinnBeastReachTest {
	@GameTest(maxTicks = 20)
	public void aHeavyBlowReachesTheHeadAndTheTail(final GameTestHelper helper) {
		GreatBeast beast = (GreatBeast) helper.spawn(Objects.requireNonNull(HuntKinds.byId("stormhide")).type(), new BlockPos(3, 2, 4));
		beast.setNoAi(true);
		Vec3 plot = beast.position();
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		for (WeaponStyle style : List.of(WeaponStyle.SLASH, WeaponStyle.THRUST, WeaponStyle.CLEAVE)) {
			for (String id : List.of("head", "tail")) {
				helper.assertTrue(reaches(hunter, beast, style, id, true, plot), style + " reaches the " + id);
				helper.assertFalse(reaches(hunter, beast, style, id, false, plot), style + " does not reach the " + id + " behind the hunter");
			}
		}
		helper.succeed();
	}

	private static boolean reaches(final ServerPlayer hunter, final GreatBeast beast, final WeaponStyle style, final String id, final boolean facing, final Vec3 plot) {
		BeastPart part = beast.boxes().stream().filter(each -> each.id().equals(id)).findFirst().orElseThrow();
		Vec3 at = part.centre(beast, beast.size());
		double side = Math.signum(at.z - beast.getZ());
		// the hunter stays inside the plot: the beast is moved to one end of it or the other
		beast.snapTo(plot.x, plot.y, plot.z - side * (side > 0.0 ? 4.0 : 3.0), 0.0F, 0.0F);
		at = part.centre(beast, beast.size());
		hunter.snapTo(at.x, beast.getY(), at.z + side * 2.4, 0.0F, 0.0F);
		hunter.lookAt(EntityAnchorArgument.Anchor.EYES, at);
		hunter.snapTo(hunter.position(), hunter.getYRot() + (facing ? 0.0F : 180.0F), hunter.getXRot());
		return HeavyReach.targets(hunter, HeavyNumbers.shape(style, null)).contains(beast);
	}
}
