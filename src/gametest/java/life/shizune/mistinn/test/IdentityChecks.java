package life.shizune.mistinn.test;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.room.Identity;

/**
 * Who a world knows a player as, once they have signed in to an account and come back under another name
 * ({@link Identity}): the id their things are kept under wins, an id in use is never given out twice, and a name
 * that is not a player's name is no claim at all.
 */
final class IdentityChecks {
	private IdentityChecks() {
	}

	static void run() {
		UUID now = UUID.randomUUID();
		UUID before = Identity.guestId("Old_Hunter");
		check(before.equals(Identity.guestId("Old_Hunter")) && !before.equals(Identity.guestId("New_Hunter")), "a guest's id comes from their name alone");
		check(Identity.resolve(now, null, id -> true, id -> false).equals(now), "nobody before: the account itself");
		check(Identity.resolve(now, before, Set.of(before)::contains, id -> false).equals(before), "things kept under the earlier id: known by it");
		check(Identity.resolve(now, before, Set.of(before, now)::contains, id -> false).equals(before), "things under both: the earlier one, the longer kept");
		check(Identity.resolve(now, before, Set.of(now)::contains, id -> false).equals(now), "already back under the new id, and only that: it stays");
		check(Identity.resolve(now, before, id -> false, id -> false).equals(before), "a world never visited: the earlier id, as every other world has it");
		check(Identity.resolve(now, before, Set.of(before)::contains, before::equals).equals(now), "an id someone here is using is not given out twice");
		check(Identity.resolve(now, now, id -> true, id -> false).equals(now), "the same id is no change");
		check("Old_Hunter".equals(Identity.name("  Old_Hunter ")), "a name is taken without its spaces");
		check(Identity.name("ab") == null && Identity.name("a name with spaces") == null && Identity.name("seventeen_letters") == null
			&& Identity.name(null) == null, "what is not a player's name is no claim");
		// a guest carrying on from "Old_Hunter" is here as "Signed_In": nobody else comes in as either
		List<GameProfile> here = List.of(new GameProfile(before, "Signed_In"), new GameProfile(now, "Host"));
		check(Identity.clashes("signed_in", here) && Identity.clashes("Host", here), "a name someone here has is taken, however it is capitalised");
		check(Identity.clashes("Old_Hunter", here), "and so is the name whose id someone here is known by");
		check(!Identity.clashes("New_Hunter", here), "anybody else may come in");
		String kept = System.getProperty(Identity.ID_PROPERTY);
		try {
			System.setProperty(Identity.ID_PROPERTY, "98eab69680184507934b685ffb0b50aa");
			check(UUID.fromString("98eab696-8018-4507-934b-685ffb0b50aa").equals(Identity.hiddenId()), "the launcher's id reads without its dashes");
			System.setProperty(Identity.ID_PROPERTY, "98eab696-8018-4507-934b-685ffb0b50aa");
			check(UUID.fromString("98eab696-8018-4507-934b-685ffb0b50aa").equals(Identity.hiddenId()), "and with them");
			System.setProperty(Identity.ID_PROPERTY, "not an id");
			check(Identity.hiddenId() == null, "what is not an id is nobody");
		} finally {
			if (kept == null) {
				System.clearProperty(Identity.ID_PROPERTY);
			} else {
				System.setProperty(Identity.ID_PROPERTY, kept);
			}
		}
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
	}
}
