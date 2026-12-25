package life.shizune.mistinn.client.still;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.phys.Vec3;

/** Places to lie in, so that those who lie there spell a name to whoever looks down from above. */
final class Letters {
	private static final int WIDE = 5;
	private static final int TALL = 7;
	private static final int ROW = 8;
	private static final String KNOWN = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_";
	/** Seven rows of five for each, a hexadecimal pair to a row. */
	private static final String[] SHAPES = {
		"0E11111F111111", "1E11111E11111E", "0E11101010110E", "1E11111111111E", "1F10101E10101F", "1F10101E101010", "0E11101713110F", "1111111F111111",
		"0E04040404040E", "0702020202120C", "11121418141211", "1010101010101F", "111B1515111111", "11191513111111", "0E11111111110E", "1E11111E101010",
		"0E11111115120D", "1E11111E141211", "0F10100E01011E", "1F040404040404", "1111111111110E", "11111111110A04", "1111111515150A", "11110A040A1111",
		"11110A04040404", "1F01020408101F", "0E11131519110E", "040C040404040E", "0E11010204081F", "1F02040201110E", "02060A121F0202", "1F101E0101110E",
		"0608101E11110E", "1F010204080808", "0E11110E11110E", "0E11110F01020C", "0000000000001F",
	};

	private Letters() {
	}

	/** How wide the longest row is and how many rows there are, in dots. */
	static int[] size(final String name) {
		int rows = (name.length() + ROW - 1) / ROW;
		return new int[] {Math.min(name.length(), ROW) * (WIDE + 1) - 1, rows * (TALL + 2) - 2};
	}

	/** Around {@code middle}, {@code apart} from one dot to the next; the top of the letters is to the south, as one looking down from the north sees it. */
	static List<Vec3> spell(final String name, final Vec3 middle, final double apart) {
		List<Vec3> out = new ArrayList<>();
		int[] size = size(name);
		String upper = name.toUpperCase(Locale.ROOT);
		for (int i = 0; i < upper.length(); i++) {
			int which = KNOWN.indexOf(upper.charAt(i));
			if (which < 0) {
				continue;
			}
			int row = i / ROW;
			int inRow = Math.min(ROW, upper.length() - row * ROW);
			double left = (inRow * (WIDE + 1) - 1) / 2.0 - i % ROW * (WIDE + 1);
			for (int y = 0; y < TALL; y++) {
				int bits = Integer.parseInt(SHAPES[which].substring(y * 2, y * 2 + 2), 16);
				for (int x = 0; x < WIDE; x++) {
					if ((bits & 1 << WIDE - 1 - x) != 0) {
						out.add(middle.add((left - x) * apart, 0.0, (size[1] / 2.0 - row * (TALL + 2) - y) * apart));
					}
				}
			}
		}
		return out;
	}
}
