package life.shizune.mistinn.living;

import net.minecraft.world.phys.Vec3;

/**
 * Where something that reaches out from a place meets a creature with a body in it.
 * <ul>
 * <li>{@code part}: which of the boxes that can be struck, its edges counted after its parts</li>
 * <li>{@code at}: where in the world</li>
 * <li>{@code far}: how far from whoever reaches, in blocks</li>
 * <li>{@code off}: how far beside the way they look, in degrees; nothing for what they look straight at</li>
 * </ul>
 */
public record Touch(int part, Vec3 at, double far, double off) {
}
