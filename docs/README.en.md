<div align="center">

**EN** | [繁中](../README.md)

<h1>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="../assets/logo/mistinn-wordmark-en-light.png">
    <img src="../assets/logo/mistinn-wordmark-en.png" alt="Mistinn: Exile" width="330">
  </picture>
</h1>

**A hunter sent by Rust Anchor Station walks into the forbidden zone at the edge of the world.**

A souls-like Minecraft Java mod: salt for currency, a grave where you fall, golden bells to rest at,<br>
damage by body part, gear in seven tiers, a grid inventory inspired by extraction shooters, and a keeper atop a lighthouse.

<sub>Content note: this mod contains body horror, psychological horror and heavy themes including suicide and self-harm, and a few sudden jump scares; the content level (Full, Standard, Gentle) can be chosen in Mistinn Settings on the title screen.</sub>

[![CI](https://github.com/keeiv/mistinn-exile/actions/workflows/ci.yml/badge.svg)](https://github.com/keeiv/mistinn-exile/actions/workflows/ci.yml)
![Minecraft](https://img.shields.io/badge/minecraft-26.3-62B47A)
![Fabric](https://img.shields.io/badge/fabric_loader-0.20.1-DBD0B4)
![Java](https://img.shields.io/badge/java-25-E76F00)
![License](https://img.shields.io/badge/license-AGPL--3.0--only-F99549)

![The title screen of Mistinn: Exile: a coast in the mist, an anchor slanting out of the sea, a dead lighthouse on the cliff, and the menu resting on World Map](images/title.jpg)

[MoriTeahouse](https://moriteahouse.shizune.life) ·
[Features](#features) ·
[Playing](#playing) ·
[Phase 2 design](phase2-design.md) (Chinese) ·
[Phase 3 design](phase3-design.md) (Chinese) ·
[Phase 4 design](phase4-design.md) (Chinese) ·
[Phase 5 design](phase5-design.md) (Chinese) ·
[Contributing](CONTRIBUTING.en.md)

</div>

> [!IMPORTANT]
> **The content level is the player's choice**
>
> - Nothing may go around the player's content level in any form, including hidden endings, special events, achievements and fourth-wall moments.
> - The content warning screen and the content level settings must never contain any horror, deceptive interaction or unusual change.

![A hunter in the Rust God's Skull, Face and Scales, Bellkeeper greaves and iron boots, the Rust God's Harness on the chest and Reliquary on the back, with a netherite hammer, standing on a drop station platform at dusk](images/hunter.jpg)

> [!NOTE]
> This is a translation of the [Chinese README](../README.md), which remains the primary version. Pages marked (Chinese) are only available in Chinese for now.

![The misty coast on the world map: the lighthouse, the drop station, the salt mounds, the fog-bell station, the drop pod, the salt works and the Mist Inn, numbered by chapter with dots between them](images/world-map.jpg)

## Contents

- [Features](#features)
- [Playing](#playing)
- [Difficulty and Rust Anchor](#difficulty-and-rust-anchor)
- [Story mode](#story-mode)
- [An Epic Written](#an-epic-written)
- [World and structures](#world-and-structures)
- [Body parts](#body-parts)
- [Vanilla monsters and executions](#vanilla-monsters-and-executions)
- [Death and the end of the mission](#death-and-the-end-of-the-mission)
- [Wendrakes](#wendrakes)
- [Swings, stamina and rolls](#swings-stamina-and-rolls)
- [The Mist Shore lighthouse and the Gloamkeeper](#the-mist-shore-lighthouse-and-the-gloamkeeper)
- [The fog-bell station and the Drowned Toller](#the-fog-bell-station-and-the-drowned-toller)
- [The salt works and the Wheelbound](#the-salt-works-and-the-wheelbound)
- [The Ghost-Fire Dragon](#the-ghost-fire-dragon)
- [The late game](#the-late-game)
- [Stats and skills](#stats-and-skills)
- [Achievements](#achievements)
- [Controls](#controls)
- [Tiers and gear](#tiers-and-gear)
- [Grid inventory](#grid-inventory)
- [Building from source](#building-from-source)
- [Contributing](#contributing)
- [License](#license)

## Features

| Area | What it does |
| --- | --- |
| Salt | The currency. Defeating a hostile creature gives salt equal to its maximum health; others give a fifth (at least 1), and an elite that again for each of its affixes. Brought down together, everyone still near who hurt it in the last minute has a share: the pot grows by half for each hunter past the first and is split evenly. Salt found in structures is worth 10 each when used. |
| Death and graves | When you fall, all the salt you carry and everything else on you (gear, hotbar, pockets, chest rig and backpack; not the safe box) goes into a gravestone instead of onto the ground; right-click it to take it all back. Fall again first and most of the old salt fades: half of its salt follows you to the new stone on Easy, a quarter on Normal and none in a Rust Anchor world; the things stay in the old stone, which the minimap and the big map mark in grey; right-click it and they fall at your feet. |
| Death scene | Killed by a creature, every other creature vanishes; the hunter drops to one knee, topples onto one side and turns to smoke. Other deaths are a plain fall. Then the mission ends: the cause, a line from Rust Anchor, and the choice to return or to rest. |
| Story mode | Three roads. The Road of Rust is a prologue and seven chapters with objectives, radio calls, tags left by the hunters before you, pixel-art story cards and in-world scenes, with a mission journal on `K`. Chapter 5's ending is yours to choose: send the Rust God's salt up to Rust Anchor, or throw it into the Mist Inn's fire; sent up, the story goes on down into the Nether and the End. The other two are the Path of Longing and An Epic Written. |
| Difficulty | Story and training worlds choose Easy, Normal or Rust Anchor. Rust Anchor feeds you only the station's own food, makes weapons from outside hit soft and break fast, can cost you a limb, wears your gear down and takes four tenths of your salt when you fall, and sets creatures and keepers on you without mercy (shorter tells, blows twice as often, feints); the safe box is 3x3. See [Difficulty and Rust Anchor](#difficulty-and-rust-anchor). |
| Hunter Training | An optional course for a new singleplayer world. Right-click Dram, the quartermaster at Rust Anchor Station, to report in. Follow the instructor’s radio and the deck arrows to practise gearing up, heavy blows, sprinting, rolling, sliding and sneaking. Beyond the listening pen, clip on the case and practise Skytow and Shear the Rain beside the giant anchor. Craft a bell in the workshop and string a snare outside its north door. Learn treatment, stats, respawning and getting your things back, repair the radio and fight the keeper. Board the pod to choose Story or Free exploration. The borrowed slide, practice stat points and training achievements are cleared on departure. |
| Head-On | An optional choice for a new singleplayer world, made for practice and nothing else. You come to **Godfire Village** in the hills, free to walk about and talk. Clare, by the hunt board in the square, has eleven **veteran** beasts to send you after; Maren, in the hall, keeps the story's own opponents: the Gloamkeeper, the Drowned Toller, the Wheelbound and 3412. Last on the list is a slip with no name on it: see [The Ghost-Fire Dragon](#the-ghost-fire-dragon). Take a fight from either, choose how hard it is (Trial, Spar, Nightmare, Veteran; 3412 gives no trials, and meets you as a Veteran only after five fights), then the four weapons, the four pouches and the gear you carry; whatever you leave is laid out by the village; tourniquets, splints, the surgery kit and the armour repair kit are packed in the rig, a hold of `R` away. The skytow case is on your belt for every fight, both bugs home. 3412 has one too, and a chestplate of liberated gold: they come in along the line, swing round behind you, drop on you from above, haul you in, or get clear as you swing. The lights at their hip tell how many bugs they have left. Strike them while the line is taut and it snaps, and they go down on one knee. When you are the one being hauled, a swing or a line of your own breaks it. Six strokes of the drum see you out, and after the opening (Esc skips it) the fight is on. Each opponent remembers every fight it has had with you. **A loss is not a death**: press Enter while the result shows and you face the same opponent again at once, without the road or the opening; leave it and you are back in the village, whole. No salt, bestiary entries or ordinary achievements are earned here, only a few of the hardest challenges; a win is paid in **tallies**, spent at the store by the gate on goods the porter carries to another world of yours. Each of the story's opponents has a score of its own. |
| The Salt Board | The game the people of the inn play by the hearth, with pieces pressed from salt. One salt and one stick make a salt piece (the recipe unlocks when you first hold salt); turn it over in your hand to set the board: pick a piece (blade, shield, bow, gun, mender, scout) and how the game is played. **Alone**, you and five pieces the board plays face six across. With others in the world you can also sit **on one side together** against the board, or **across** from each other, with the board filling the empty places. Everything you carry is kept for you when you sit down and handed back as it was when you get up; falling on the board is not dying, only crumbling, and you are pressed again in your own court a moment later. The board is a map of its own, Lamp to the south and Bell to the north, with five roads to the other side's seat; each road has an outer and an inner post, and a court post stands at each way into a court. Every so often a handful of salt pawns sets out along each road from both ends. Once a road's outer and inner posts have both fallen, the court posts and the seat can all be struck; the side that puts the other's seat out first wins. **The board is looked at from above and played with the pointer**: the right button on the ground walks there, the right button on something of the other side walks into reach and keeps striking; Q, W and E are the piece's three skills, done towards the pointer (from grades 1, 2 and 3); B stands four seconds and goes home, S stops; Y lets the view go or holds it to your piece, the pointer at the screen's edge pushes it, Space brings it back and the wheel brings it nearer; P opens your box and holding Tab shows all twelve pieces; on the small board in the corner the left button looks and the right button walks. Pawns and pieces that crumble to you pay salt and learning for this game only: learning raises the piece's grade (to 12), and salt buys edge, coat, body and stride at the box in your own court, five times each. The red ring is how far a post of the other side reaches, and with none of your pawns inside it the post strikes you. Hold a salt well east or west alone for a few seconds and your whole side earns more salt every second. Posts go softer the longer they stand, so a game runs a little over twenty minutes. The first game teaches one step at a time; after that there are only short hints. The board has four achievements of its own; nothing else on it counts towards achievements, the bestiary or the salt you carry outside. |
| Path of Longing | The second road of Story mode, single-player only and very hard. You are a crystal tiller of a Terra highland: the elders say the lattice's end is the world's end, but you have heard there is a sea past the fog. Set out from the settlement of the highland nearest spawn with only a stone spear, a whetstone and bread: gather crystal dust, wake the hub, open an ancestors' ruin, hold a crystal tide, bring down the Crown Elder, and at last walk out of the highland to the sea. Always Rust Anchor difficulty (a tiller's food does not go damp). The fallen do not respawn: the next of the settlement walks on from the homestead, and a memorial lantern with the fallen one's name is set outside it, the row running from the hub out toward the highland's edge. The settlement has twelve; when all twelve have fallen, the way is cut. The top left always shows the chapter, the objective and how many have fallen, and `K` opens the way's record, with the chapters walked and the name of everyone who fell; everyone wears a crystal tiller's clothes, and the look changes when the way passes to the next. The prologue, the broken tower and the sea each have a pixel-art story card; reaching the sea, or the way being cut, has an end screen and music of its own, with the names of everyone who fell on the way. |
| An Epic Written | The third road of Story mode. As No. 3412, the Rust Anchor's apostle, walk through the fog wall into the bounded land of Udasru: you wake in the best gear with enchanted weapons, and there are eight bell towers, the Bell Capital, towns, four beasts and four great bells, and twelve unsent letters, on the one difficulty made for the joy of the hunt, *Hunter*. Once it is written you can seal your gear in a pack and carry it to another world; see [An Epic Written](#an-epic-written). |
| A tiller's gifts | On the Path of Longing each of the settlement's people has one strength and one flaw, the same for the same person every time in a world, shown at the top left and in the way's record. Strengths: **strong** (+15% attack), **swift** (+8% speed), **tough** (+3 armour), **handy** (+30% digging), **night-eyed** (sees in the dark). Flaws: **frail** (−12% attack), **clumsy** (−7% speed), **fumbling** (−25% digging), **fearful** (slows in the dark); a flaw never just undoes its own strength. Sneak and use the name sign under a fallen tiller's memorial lantern to take up their strength: one in a life, and it is gone when the way passes to the next. Guide page 53. |
| Golden bells | Ring one to set your respawn point; the ring also restores you: every part whole (a lost limb stays lost), bleeding stopped and bones set, tourniquets and splints off, fed, the fire out, and every harmful status effect gone. Each bell cools for an hour of real time for each hunter apart, so teammates need not wait for you; a bell still cooling can be made your respawn point again, but restores nothing. The border world has no such metal, so they cannot be crafted. |
| Body parts | Hearts are replaced by six parts (head, torso, both arms, both legs), 80 health each (up to 120 with constitution); three destroyed parts kill. Each part is protected only by the gear that covers it, and a destroyed one has lasting effects. |
| Bleeding and broken bones | Blows can open a bleeding wound that slowly kills the part until a tourniquet stops it; falls, explosions and crushing blows can break a limb, which then works as if destroyed (one broken leg rolls short, two only dive) until surgery sets it; a splint holds it for a while, and a night's sleep with one on knits the bone. |
| Medicine and repair | Potent injector, surgery kit, painkillers, tourniquet, splint, and tier III–VI armour and helmet repair kits; each takes a few seconds with its own motion and sounds, and a heavy hit breaks it off, as does your own roll, blow, guard or helping a teammate up (one pair of hands does one thing at a time; a meal goes by the same rule), though using the same thing again within fifteen seconds goes on from half of what was done (a quarter in a Rust Anchor world); right-click a teammate within 3.5 blocks who needs it and the tourniquet, splint, injector, painkillers, surgery kit or iron limb goes to them, as long as you two stay close (crouch to use it on yourself all the same; one who is down is helped up first); those in the pockets or the rig can be used from the wheel (hold `R`). On Easy and Normal every hunter gets some medicine once per world (two tourniquets, a splint, painkillers and a potent injector); Rust Anchor gives none. |
| Crafting | Every medical item, repair kit, piece of gear and weapon can be crafted or smithed, and the Hunter's Guide's Crafting bookmark shows every recipe with its grid and a description (in chapters: weapons, gear, medicine, repair kits, food and other; the contents page turns to each). Permanent golden bells are found in the world. Keepers drop the Rust God's salt block, an ingredient in tier VI gear. Redstone soil breeds redstone by itself: ripe every few minutes, it gives two or three to an empty hand, so mending the radio no longer means hunting for redstone. Small patches of grassy redstone soil lie here and there on the surface (red grains show between the blades from above), and dirt redstone soil in the dirt layers, both ripe when found; four dirt, a bone meal and an iron nugget also make two dirt redstone soil, and grassy soil dug without silk touch becomes the dirt kind. It is found only in chunks generated from now on, not in places an old world has already been. Weapons and helmets, body armour, leggings and boots take enchantments at the table or the anvil: weapons take Sharpness, Smite, Bane of Arthropods, Fire Aspect, Knockback and Looting, armour takes the protections and its own slot's enchantments, and all of them Unbreaking and Mending; heavy blows count Sharpness and Fire Aspect too. |
| Bells and beds | Both remember you, and you come back to whichever you rested at last. With a golden bell and a bed (or a respawn anchor), the death screen lists both with how far off each is, and you take your pick. A bell restores everything, but once an hour; a bed is there every night: sleep one through and every part that can still mend by itself regains a third of its full health (wounds and broken bones still need treating), and every golden bell rings for you ten minutes sooner. An anchor spends its charge only when it is what brings you back. Nobody sleeps through a fog tide. |
| One-time bells | Fragile bells cast from gold ore (ore or raw gold) and an iron chain. Ringing one restores you too. Every hunter can have it remember them once; it calls each one it remembers back once, and breaks after the last of them. Someone who has rested at another bell since can ring it again to be bound to it once more, but is not restored twice. Once a one-time bell has mended you, any other only remembers you for the next twenty minutes (ten fewer for a night slept). When it is spent, the bell or bed you had before takes over again. A bell that has rung drops nothing when broken. |
| Minimap | Built in, north up (put it away in Mistinn Settings if you would rather hunt without it; `N` brings it back); shows your heading, your bell (and your bed, while you wake there first) and where you fell, pinned to the edge when off the map. |
| Weapons | Seven branches (blade, greatsword, spear, dagger, hammer, scythe, longsword) in five materials (wood, stone, iron, diamond, netherite), so there is something to fight with from day one; four named weapons: Anchor Blade, Sunken Bell Greatsword, Mistwalker Spear and Salt Fang; and five special weapons that only answer a hunter who has earned them: the Gloamkeeper's Hook, the Mist-Lantern Staff, the Tide-Bell Maul, the Bell Clapper and the Rust Rim. For anything better kept at a distance there is the [greatbow](#the-greatbow). Each has vanilla-style art and a held model, its own swing and hit sounds, and its own first- and third-person swing. |
| Swings | Every blow has a wind-up, a strike, an overshoot and a recovery, and leaves a cut of vanilla-style pixel light where it lands, turned to the blow: the blade's diagonal, the greatsword's chop, the spear's line, the dagger's two crossing cuts, the hammer's sweep, the scythe's rising reap. Hold use to charge a **heavy blow** that hits everything in its reach. Third person twists and steps into it. In first person the view swings with the blow and jolts on a hit. |
| Vanilla monsters | Their voices are built from CC0 recordings, lower and more savage; their movement and poses are remade for each rig. They stalk low once they have a hunter, and every melee blow has a windup you can see and hear, and roll away from. A hunter whose legs are both destroyed is executed: see [Vanilla monsters and executions](#vanilla-monsters-and-executions). |
| Elites | Creatures that spawn of themselves are now and then elites: a golden name, gold dust about them, half again the life, and one to three affixes (Swift, Ironclad, Hulking, Bloodthirsty, Mistwalker, Volatile, Warchief, Bonebreaker, Saltcrusted, Hushed, Fatebound, Cloven, Gloomfed). Commoner by night and far out; they pay more salt and may drop medical supplies. See [Elites](#elites). |
| Your nemesis | A creature that kills you remembers you: it gains an affix and a red name, waits where you fell, and is marked on your maps with a red skull. It grows worse each time it kills you; settling it pays 160 to 400 salt more |
| Fog tide | From a world's third night on, each night has about a 15% chance (10% on Easy, 25% at Rust Anchor): a bell tolls far off and the fog rolls in on every side and stays all night, the world ending twenty or thirty blocks off. Nobody can sleep while it is up, and the bell wakes anyone already in bed. Every 20 seconds one to three of the place's own creatures walk out of the dark 20 to 36 blocks from each hunter (none while 16 hostile creatures are already within 48 blocks), elites come twice as often and pirate landings twice as readily. At dawn it ebbs; a hunter who was there when it rose and never fell gets 200 salt every time, and every golden bell rings for them ten minutes sooner, as after a night in bed; the first time earns the achievement too. The sleepless night brings no phantoms, and no two nights running are tides. With mob spawning turned off by game rule, nothing walks out. |
| Mist herons | Up to two wary grey herons on the shallows in the fog round the lighthouse, by the water where they can. One sees you at nine blocks, fourteen if you run, and only three and a half if you sneak; when it cries, the herons near it take flight and the monsters that hunt by ear come to look. They fly from what walks in the fog too: a heron flying up where no one walked means something is coming. Bring one down in a single blow before it cries and there is no sound at all, kept as the achievement Not a Sound. A hungry one stalks the salt crabs near it, and has less of an eye out for you while it does. |
| Reading the wild | Beasts know before you do that something is coming. By day **mist finches** sing in the treetops in threes and fives; they fall silent when a monster is about, and go up together when it walks under their tree, when you run past or at a loud noise, but not for a crouched step. Cattle, sheep, hens and rabbits bolt from a heavy blow or a monster's cry, then stop and look back; at night cattle, sheep, pigs and hens lie down and sleep, so a herd on its feet means something is near. On clear nights insects sing in the grass and fall silent on the side something walks. Snow, sand, mud and salt keep footprints, even of what cannot be seen. With a light in your hand, the eyes of beasts looking your way shine in the dark. Page 84 of the guide. |
| Salt crabs and local fish | **Salt crabs** run sideways over beaches and the sand of the misted shore and dig in when someone comes near: crouch to catch one bare-handed, use a shovel on one that has dug in, and steam it. The lantern fen has **lantern loach** (grilled, they let you see in the dark for a while), the misted shore **saltback** (dries on a rack without salt) and the Terra highlands **jade perch**. |
| Wendrakes | Tall feathered runners of plains, badlands and snow, and a mount. They gather speed on a straight run, glide on their wings and go up a cliff by their claws; and when you die, yours **runs all the way back to you**. See [Wendrakes](#wendrakes). Pages 88 and 89 of the guide. |
| Pottery sherds | Something is buried in the ground by anchor wrecks, watchposts and salt cairns: a brush brings up anchor, bell and heron pottery sherds, which make decorated pots as the game's own do. |
| Campfires | Use a lit campfire with a bare hand to sit down by it: frost leaves you quickly and your body mends twice as fast, three times with company at the same fire. A blow, the fire going out or the sneak key has you up. |
| Building and home | Vein stone, chalk stone, scorched stone, salt cinder, rust tide stone and salt crust all make bricks, stairs, slabs and walls; mist pine has its saplings, wood and shelves, anchor iron makes plates, grates and bars, and there are three new lamps. A **weapon rack** holds three weapons, a **drying rack** turns meat into salted meat strips, a **practice post** takes your blows, and a hide rug on the floor makes your steps much quieter. |
| Field works | Three things to take along when you camp: a **barricade** for whatever charges, a **bell line** that rings when something walks through, and **sandbags** that no creeper opens and a gun can rest on. See [Field works](#field-works). Page 87 of the guide. |
| Great beasts on your heels | Low walls, banks and ditches do not hold a great beast: where it can push no further it rears up and hauls itself over, and what is far higher than it is it goes round, by the nearest gap along it. Only with a roof over you, of a house or a cave, will it not climb after you; nor does it climb trees. Stand with your back to a wall when it charges, step aside late, and it stuns itself. Page 90 of the guide. |
| Stamina and rolls | Swings, sprints and rolls cost stamina. The legs determine how far a roll goes and the arms shape its motion. Badly injured legs can force a dive, whose landing strains the upper body. |
| Skytow Case | Pick a firefly bush to unlock the recipe. Centre it on the crafting grid with a glass pane on each side, string above and an iron ingot below. Use the case in hand or drag it into the belt slot to free up pack space. Press C (the default Skytow key) to pull yourself forward. For Shear the Rain, hold Use to fully charge the Anchor Blade, then press C while still holding Use. With both bugs ready, crouch, aim at the ground and press C to string a snare. |
| Guard and parry | With a weapon in hand, press `Z` to bring it across your body for 0.6 seconds, for 10 stamina, at most once a second. A melee blow from in front within the first 0.25 seconds is **parried**: nothing taken, the attacker staggers for a second and a half and is pushed back, 18 stamina comes back and the view jolts; later in the guard only half is stopped. Blows from behind and blasts get through; an arrow is knocked aside only by a parry, at no cost, and the frost or shock on its head with it (a blast arrow still goes off). A boss's blows, such as a keeper's, the Crown Elder's or the rift herald's, and a great beast's, are never stopped whole (three tenths still land through a parry), but a parry counts against a keeper as a full heavy blow, so three in a row throw it off balance as well; three in a row make a great beast stumble. In a friend's room, parries and rolls are given back what a slow connection takes, up to three ticks (0.15 seconds). Guide page 54. |
| Sharpness and whetstones | A melee weapon has **sharpness** besides its durability: hits wear it down, below half the weapon does less and less damage, and with none left it does 40%, though it never breaks from it. On an item, the yellow bar is sharpness and the green one durability. Using a whetstone opens your pack with everything in shadow but the worn weapons; click one, and you sit down cross-legged and have it sharp again in two seconds. See [Sharpness](#sharpness). Guide page 82. |
| Title screen | An original misty shore with a dead lighthouse: drifting fog, glinting water and a last ember in the lamp room. |
| World map | The title menu's *World Map* is one cut through the world, scrolled top to bottom: the End, Rust Anchor Station on its sea and the water under it, the misty coast, the Nether. It opens on the station and sinks with the drop pod through the water to the coast while the way the story walks draws itself, stop by stop; a stop opens its chapter's story card and what the chapter asks. Far inland of the misty coast lies the Terra highland, which opens the Path of Longing's story cards once they have been seen. Chapters this computer has not reached yet stay in the fog, unless you choose to see everything. |
| Pirates of the fog sea | Sail a boat far out, out of sight of land, for a while, and a horn sounds in the fog: the view drops to the water as a black-sailed pirate ship comes out of the fog, its name and its captain's come up, and the fight's music begins (space or Esc skips it); it heaves to nearby, broadside on, with a warning shot: boarders, marksmen, gunners and a captain on its deck. While a gunner lives the guns fire broadside after broadside (shot on an arc, a column of spray where it falls, boats smashed); a marksman's lock clicks before the shot, so move when you hear it. Ride out the guns, or row through them to the hull and climb its ladders. When the captain falls the ship is taken: the crew go over the side, the ship stays, the captain's chest is in the cabin at the stern (now and then with a treasure map) and the hold's barrels keep stores. The ◆ on the bar are the crew still standing. Every ship taken makes the next crews more and harder. If everyone in the fight leaves or falls, the ship and its crew wait where they are. |
| Pirate landings | By night on the shore, pirates may row in and land: two or three boarders and a marksman, their boat left at the water's edge. At most once every two days for each hunter, and more of them as the fog sea grows wary; never before the world's third night (unless a ship of theirs has been taken), nor on a hunter who is down or badly hurt. Beat them and the shore is held, and every hunter near is 150 salt the richer; at dawn, or if it drags on, the rest go back to the sea. |
| Terra | Every world holds six Terra highlands 1200 to 3200 blocks from spawn (at least 1300 apart, never centred on sea or river; old worlds get them too), each 260 blocks across in radius (an old world's 180-block highlands grow out to 260, stopping short of any other domain), taking shape as their chunks load: the outer Crystal Vein Waste of grey-violet vein soil and vein stone, crystal outcrops and lattice outcrops, sparse growth; Cloudstair Valley within, of jade turf, jade grass and ferns, mist reeds by the water, wild crystal sprouts and mist pine woods; and at the heart the Lattice Crown, tall spires of lattice crystal and crystal clusters. On the side away from its settlement each highland holds the Mistmirror Lake: a lake some hundred blocks across, its water a block below the lowest of its shore, deepening toward the middle (11 blocks at most) over a bed of clay and gravel, sand near the shore; higher ground beside it is cut back to a bank sloping up from the water; tropical fish and squid live in it. On some seven in ten of these lakes a research ship of the crystal tillers lies at anchor in the middle (it comes once the lake's middle is dug and all of it is open water, old worlds' lakes too): a teal hull under a white deck and cabin, a laboratory aft with a bench, a brewing stand, a cartography table and crystal samples, a mast amidships, a sampling crane over the side, and a hold below reached by a ladder through a hatch; ladders up both sides at the gangways lead out of the water onto the deck. A lake whose middle loads only later is looked at again for its ship. Its crew of two researchers and two spear-carrying ship's wardens are neutral: come within 16 blocks and they wave you off, and they leave you be so long as you stay off the ship; set foot aboard and the whole crew set down their work and close in on you (the researchers barehanded, the wardens with spears) for five minutes. Fighting back once they have turned on you does not count as harming the tillers. The ship is richly stocked: the laboratory's chest always holds a detector, with crystal cores, lattice chips, resonance forks, potent injectors, painkillers, whetstones and plenty of crystal grit; the hold's chests and barrel carry blast, frost and shock arrows, medical supplies, crystal cores, iron, gold, diamonds and food, and one chest a piece of tier IV or V gear besides. Each ring and the lake have their own sky, fog and water, and the name shows as you walk in. The trees there become mist pines; only natural terrain changes, and nothing within 6 blocks of a block entity. The Mistmirror Lake is dug into old worlds' already loaded Terra chunks too, and more strictly still: a chunk a hunter has spent half an hour near is left whole; nothing within 6 blocks of a block entity is touched (a dungeon deep under the lake does not count); and any column holding a single block the land did not grow (anything but earth, stone, ore, sand, the highland's own ground, plants, trees and water; stripped wood, a bare log with no crown on it and leaves set down by hand all count as someone's) is left exactly as it is with the ground 4 blocks round it, so a dug-out or an earthen hut with a torch, a bench, a bed or a door in it is never touched. Wherever the water would stand against open air (a cave, a low gap in the shore, ground left as it was), that column is filled with sand instead, so it never spills later. The crowns of trees whose trunks went with the ground fall in time, as leaves do. Twenty new blocks: four vein stone make four vein stone bricks and four bricks four polished vein stone (or the stonecutter cuts it to either), and vein stone serves as cobblestone and cobbled deepslate do for stone tools, the furnace and the brewing stand, mist pine logs make planks, and the planks everything wood makes (stairs, slabs, fences and gates, doors, trapdoors, buttons, pressure plates, signs, hanging signs, boats and chest boats; an axe strips the bark), jade grass sometimes drops crystal sprouts, and sprouts planted on farmland or jade turf bear crystal grit. Crystal drakes keep the skies over the valley and the crown: wyverns of living crystal, few of them (no more than one comes of itself within 80 blocks of another), that circle high and stoop to bite (as one stoops, a shriek of crystal sounds by its quarry and its shadow spreads and darkens round their feet; a bite does not throw you into the air), then hang low a moment beating their wings before they climb away, when a blade can reach them; with no flesh they shrug off poison and falls, shots, arrows and spears do 0.7 times their damage and greatswords and hammers 1.3 times; left alone they come down to rest and rise when someone comes; shattered they leave crystal grit, and a hunter's kill a crystal core one time in four. The valley's slopes are stepped into terraces every 3 blocks (built up, never cut down, their faces walled in vein stone bricks, some steps flooded as paddies, and here and there a spring welling out of a face and falling to the step below, more often the taller the face). At each Terra's very heart is a Crown Elder's nest (a dais two steps high with eight spokes of lattice, ringed a way off by nine tall lattice spires leaning out, the ground between left open), and there it lives: it takes the air when a hunter comes within 96 blocks, 2.2 times a drake's size with 320 health and a boss bar; it rings the ground round its quarry with five circles of light before the lattice erupts there, and calls two drakes when half spent, then fights in its nest and in the air by turns (20 seconds down, 15 up): on the ground it coils and sweeps its tail through 6.5 blocks round it, or lowers its head, paws the ground and charges in a straight line; a charge that ends against a spire, the dais or a cliff stuns it for 4 seconds, and it takes half again as much harm meanwhile; it leaves 8 to 14 crystal grit, 3 to 5 crystal cores and a piece of tier V gear, and the crown grows another three days later. Crystal lizards keep to the ground of the vein waste (fewer in the valley): in threes, day or night (one pack to 48 blocks, no more than two within 128), lying flat and still on the stone like an outcrop until someone comes within 7 blocks or one is struck, when the whole pack springs; each bite wears 4 more durability off every piece of armour the bitten one has on; lifeless and cracked by heavy blows as the drakes are, they leave 1 or 2 crystal grit, and the tillers' wardens fight them too. Jade-horn antelopes graze the valley's jade turf (fewer in the vein waste): antelopes with two horns of jade crystal, in herds of two to four, and when one is struck the whole herd bolts; they follow a hunter holding jade grass, and two fed it have a fawn; brought down they leave 1 to 3 leather and 1 or 2 raw mutton, and one time in four a crystal grit. The valley also keeps crystal sheep, whose fleece grows clusters of crystal: shorn they give 1 to 3 crystal grit (now and then a lattice chip) and grow it back grazing on jade turf; struck, one lowers its head and rams you a while; jade grass leads them and two fed it have a lamb. Land sharks swim through the soil of the valley and the vein waste, only a crystal fin showing as they cut a furrow; they leave you alone until struck, then hunt whoever struck them (the others near with them), bursting out of the ground to bite and diving back; under the ground a blow does only four tenths, so strike as they leap; they leave 2 to 4 leather and raw cod. These animals come to old worlds too: once a highland's chunk has its ground turned it is stocked once for its ring (only on the highland's own turf or soil, never right beside a hunter or near a block entity), and once more whenever animals are added. At night slow curtains of the lattice's light hang over the highlands, jade at their foot fading to a pale violet, gone with the dawn. The highlands have their own music (strings and crystal chimes) and air (highland wind, a crystal hum, now and then crystal touching crystal), which take over from the usual music as you walk in; fighting a Crown Elder (within 40 blocks of it, or 72 once it is wounded) brings in its own fight music (driving cellos, brass and crystal chimes). |
| The lantern fen and the ochre spires | Every world holds three lantern fens and three ochre spires 900 to 3000 blocks from spawn (a radius of 150 blocks, at least 300 apart from each other and the other places of change; old saves get them too), shaped as their chunks load and marked on the world map and the `M` map. The fen is dark peat and pools under a cold-glowing lantern moss, with lantern reeds by the water whose seed heads glow like paper lanterns; after dark small teal motes drift up from the reeds and the moss. The spires are cracked ochre grit with banded chalk pillars 12 to 35 blocks tall and dry tussock between them. Lantern toads live in the fen: squat toads with a stalk bent over the head hanging a glowing sac of moss. They hop and stop, flee when struck, follow lantern moss, have a toadlet when two are fed it, and drop lantern moss and sometimes a slimeball. Chalk tortoises live among the spires: slow tortoises whose shell has grown a stub of banded chalk. Struck, one draws in and sits still for five seconds taking only about a third of each blow, then slowly comes out. They follow dry tussock, have a hatchling when two are fed it, and drop bone meal and sometimes chalk or a turtle scute. Lantern lurkers lie in the fen's pools: giant salamanders two blocks long with only their backs awash, a lamp almost like a toad's hanging from the head. Keep well back and one leaves you alone; come within four and a half blocks of the lamp and it surges out of the water, bites, slows you a moment and drags you toward the pool. On land it is slow, and soon crawls back to wait. Its lamp never sways or hops, and bubbles rise where it lies. It drops cod, lantern moss and sometimes a slimeball. All three have pages in the hunter's guide's bestiary. Each place has its own sky, fog, air sounds (wet air, water and now and then a toad in the fen; dry wind between the pillars and a trickle of chalk in the spires) and music (low strings and dim lantern chimes; a plodding cello and the horn), and shows its name as you walk in. 7 new blocks: fen peat, lantern moss, lantern reed, ochre grit, chalk stone, banded chalk and dry tussock. |
| The Salt Embers and the Rust Reef | The Nether and the End have ecosystems of their own, in every world, story or not; old worlds' chunks are reshaped as they load (a chunk someone has spent half an hour in takes only the place's air and keeps its ground, and nothing within 6 blocks of a block entity changes). **The Salt Embers**: four stretches of the Nether 160 to 520 blocks from its middle, some 80 blocks in radius, where the Rust God's salt has risen through the rock: every open face of netherrack is crusted a block or two deep with salt cinder (netherrack still inside), soul sand and soul soil become white salt crust, magma becomes rust vents, and the crimson and warped forests stand dead (their stems turned to bone); salt stalks rise from the floor and salt drips hang from the roof (both faintly lit), crust covers the floor near the middle, where rusted chains hang from the roof; the air is an ash-grey haze of drifting ash, with the soul sand valley's sounds and music, and salt corpses walk there. **The Rust Reef**: one beside the End's landing, where the anchor stands (some 44 blocks in radius), and four out among the far islands (1100 to 2200 blocks from the middle, some 110 blocks in radius): the anchor chain's rust has run into the islands like a tide, end stone turned to rust tide stone, its tops under verdigris tide moss where chain kelp grows link by link (faintly lit), and on the far reefs now and then a pillar of anchor iron with a length of chain on top; round the anchor small islands hang in the void, each with a broken chain beneath. Ten new blocks: salt cinder (four make salt cinder bricks, or the stonecutter cuts them), rust vents (they burn what stands on them, as magma does), salt stalks, salt drips, rust tide stone (four make rust tide bricks), tide moss (silk touch keeps it; otherwise it leaves rust tide stone), chain kelp and anchor iron. Chapters 6 and 7 of the story go into both: the salt vein lies under the middle of the nearest Salt Embers, and the anchor stands in the Rust Reef. |
| The salt mimic and the rust jelly | Both deep places have creatures of their own (only inside the Salt Embers and the Rust Reef, at most three of each round a hunter, taking nothing from the Nether's or the End's own). **The salt mimic**: a long lizard grown over with salt that lies flat and still on the Salt Embers' floor, looking like one more cluster of salt stalks, two ember eyes glowing faintly. Walk within 4.5 blocks and it rises in a spray of salt and bites; creeping crouched, only within 1.8. Its bite crusts the wound with salt: Slowness II and Mining Fatigue for 4 seconds. It does not stand and fight: after a bite it scurries 6 to 11 blocks off and lies down again, salt among salt. Struck before it stirs, it takes double, and that is the achievement Seen Through. It drops salt and salt stalks. **The rust jelly**: a bell of rust and verdigris with a dim lamp burning inside, drifting slowly among the Rust Reef's islands; it never comes looking for anyone. Under the bell hang tendrils like anchor chain: drift or climb into them and they wind round you, Slowness III, Slow Falling and Levitation taken away, and drag you down. Struck, it lets go and rises away. Bring it down while its tendrils still hold you for the achievement Chain Cut. It drops chain kelp and iron nuggets. |
| Crystal tillers and homesteads | Every Terra valley holds a settlement of crystal tillers, built whole once the ground round it has loaded and turned (and never where someone's block entities stand): a round deck plaza; the hub core on a stepped plinth braced on four sides, under a finned hub spire; three relay pylons, each a four-legged base, a lattice mast and a head hung with ceramic insulators, with crystal cables laid along the deck to the hub; a workshop (with a workbench inside for mending gear; ribbed wall panels with vents, chamfered corner posts, windows with sills and shades, a canopy and sign over the door, a fan unit on its roof, hazard plates before its door), a crystal refinery, a crystal field with its water channel, cargo crates. When the hub wakes, the spire, the pylons, the cables, the refinery, the turrets, the roof fan and the workshop's windows, corner strips and canopy light with it. The eighteen facility blocks are like bedrock: they cannot be broken, blown up or pushed, and have no recipe and no drop. Its people are the keeper of trade (homeward chips, food, leather, medicine and tier IV gear for crystal grit and cores; buys rift shards), a warden with a spear (who fights monsters and drakes that come near) and two tillers. Harm any of them and the whole settlement holds it against you for five minutes: the warden attacks and the keeper will not trade. Use three crystal cores on the hub core and it wakes: the settlement becomes every hunter's homestead. They keep the day: by day the tillers tend the crystal field from its sides, working along its rows, the warden walks the deck's edge and the keeper stays by the hub; at dusk they gather round the hub; at night the tillers and the keeper rest in the workshop while the warden watches by the hub; a crystal squall sends all of them in, and in a crystal tide only the warden stays out to fight. Talk to them at dusk or at night and they speak of the day's end. |
| Homestead works | Once its hub wakes, the homestead works. **Refinery**: use it with crystal grit in hand (or empty-handed to load all you carry), up to 32; every 8 grit becomes a crystal core in about two minutes, and the cores (up to 8) are taken by using it empty-handed; its stack smokes while it works. **Workshop bench**: hold worn gear and use the bench to mend it whole for crystal grit, more the more worn it is (6 at the most up to tier III; 8, 12 and 16 for tiers IV, V and VI). Guide page 51. |
| Homestead defence | In a crystal tide a woken homestead helps hold: its three relay pylons discharge every two seconds at the nearest of the tide's creatures within 10 blocks, slowing it for three seconds; at the homestead's second step two crystal turrets rise on the deck and fire every second and a half at the nearest within 14, harder. They thin a tide but never stop it: holding it is still the hunters' work. Guide page 52. |
| The tillers' tools | The tillers' trading elder sells two tools besides. The crystal whetstone (2 for 4 crystal grit): used for 1.6 seconds, it leaves an edge of grit on your blade, and for 3 minutes your melee blows on crystal drakes, lizards and the Crown Elder are not turned by their facets (spears and fists no longer ×0.7) and deal ×1.15 on top (greatswords' and hammers' ×1.3 included); shots and arrows are not helped. The resonance fork (1 crystal core, 64 uses): struck, it makes every crystal drake and lizard within 40 blocks glow for 10 seconds, even lizards lying still on the stone; each strike wears 1, and it rests 10 seconds between. |
| Lizard companions | A crouching hunter does not wake a lizard lying still until within 1.5 blocks (7 standing). Use crystal grit on one lying still: one is spent, and one time in three it is tamed; otherwise the pack springs, and the next offering is a third likelier, so the third is always taken. A hunter may keep 3. A tamed lizard never takes a player for its quarry and its own hunter's blows pass it by; more than 10 blocks from its hunter it follows, more than 28 it slips to their side; it bites whatever its hunter fights or is hurt by, and hostile creatures within 12 blocks of them; while its hunter stands about it lies in wait, and springs at a hostile creature within 7 blocks. Crouch and use an empty hand on it to have it stay (lying still where it is), again to have it follow; grit used on it mends 8. Marking an enemy with G sends its hunter's companions within 32 blocks at it (even one told to stay), and those keeping with the hunter within 16 blocks come along when they take the way home. Brought down, it does not go to pieces at once: it cracks and lies dull where it fell, nothing goes for it, and for three minutes (which only run while its hunter is about in the same world) its hunter or one of their team may use 2 crystal grit on it to have it rise with half its health; left too long, it shatters. Its hunter is told where it lies. The tillers' wardens, slide kicks, salt bombs and bell lures do not take a companion for an enemy, and it does not count toward a fog tide's crowd. |
| Crystal squalls | While a hunter is in a Terra highland, a crystal squall now and then gathers over it (one second in 1500, and not for at least 15 minutes after the last): 10 seconds of turning wind and ringing crystal, then 90 to 120 seconds of squall. Meanwhile any hunter with open sky over their head is cut by its grit every 2 seconds (1.05 on easy, 1.5 on normal, 2.4 on Rust Anchor; armour counts, no knockback, no blocking it), and their helmet wears 1 more point; under a roof, a facility deck, leaves or a ledge they are safe. Every 3 seconds, two times in three, 1 or 2 crystal grit come down in the open 4 to 10 blocks from each hunter, one time in 12 a lattice chip instead. The highland's drakes are stirred up by it and stoop twice as often. A pale cyan haze comes over the view, grit streams down wherever the sky is open, and the crystal rings and the wind gusts all round. It never comes of itself on an automated test world. |
| Finding the places of change | For any player: `/terra` says which way and how far the nearest Terra highland lies and where its heart is, whether its Crown Elder is in its nest (or how long until another grows), and whether its homestead is woken, its step and where its hub is; `/terra list` lists every highland by distance; `/rift` gives the nearest sky rift hanging open and the nearest rift scar (a sealed one); `/eco` gives all of them at once, with the nearest lantern fen and ochre spires. Overworld only. A player allowed to cheat can go straight to the heart of the nearest one with `/eco tp fen`, `/eco tp spires` or `/eco tp terra`. |
| Vein ruins | A chunk of a Terra's outer vein waste has one chance in 40 of holding the stump of an old lattice tower (all of it inside that one chunk): a broken 5×5 floor of vein stone, four pillar stumps 1 to 4 blocks high, a lattice core 4 to 7 high still standing (a crystal cluster on top), a fallen lattice beam, and a chest in the middle. The chest always holds 3 to 8 crystal grit, and one more of a crystal core, 1 or 2 lattice chips, 2 crystal whetstones, a potent injector or a resonance fork, and one time in four a piece of tier III or IV light or heavy body armour or a backpack. Three crystal lizards lie among the rubble, still as stone. |
| Crystal tides | Some nights a lit homestead is besieged by the crystal tide: as night falls, each homestead with a hunter within 48 blocks of its hub rolls once (15% on easy, 25% on normal, 40% on Rust Anchor; not in its first half day, and never of itself on a training or automated test world). 15 seconds of warning (the crystal fields ring), then three waves come up out of the ground 24 to 36 blocks from the hub: 4, 5 and 6 crystal lizards (one more each for every hunter past the first), and 1 and 2 crystal drakes with the second and third; they go straight for the nearest hunter, and the tillers' wardens fight them too. Each wave comes when the last is down (or after a minute regardless). A bar at the top tells the wave and how many are left; 15 seconds into a wave, its last two shine through the ground. Hold all three and every hunter within 64 blocks of the hub has 300 salt and a crystal core; at dawn whatever is left crumbles back into the ground, as it does if everyone stays more than 96 blocks off for 30 seconds. |
| A homestead grows | Give a woken hub more crystal cores and its homestead grows three steps (3, 5 and 8 cores in turn). Step 1: every morning its fields send 3 crystal grit to the hub (it holds up to 32), taken with an empty hand on the hub; step 2: a second tiller warden, and 5 grit a day; step 3: the way home to this homestead closes for half as long after, and the thanks for holding it against a crystal tide (salt and cores) are doubled. An empty hand on the hub tells its step and what the next takes. |
| Expeditions (search, fight, get out) | Once one of Terra's commissions is done, a keeper's board always offers an expedition to Terra Dam (story and free worlds). Take it, stand by the hub and set out: whoever is still by the hub ten seconds later goes too, into the dam the forebears left, a map of its own: a dry riverbed, three maintenance corridors inside the dam, the sluice control room, the crest and the intake tower in the reservoir. Each hunter has twenty minutes; hold a way out (at the spillway or on the tower's roof) for thirty seconds to come home to the hub, while crystal lizards come at you in growing waves (knocked off it, the count runs back bit by bit, and goes on when you step in again); whoever is still inside when the time is up falls, and their things wait in a gravestone until the map is next reset. If your connection drops on a server, the time you were gone is given back when you return, up to three minutes an expedition. What lives there is stronger than outside, the control room has elite guards, and no block breaks. In the control room and the intake tower a gate sentry the forebears left kneels at its post, woken by a noise, someone too near (creeping, you may come closer) or a blow; it is slow to walk and slow to turn, raises both fists and slams them down when you are close (they stick fast after, and then its front turns nothing), and kept off it hisses steam and charges straight (into a wall, it is stuck); its copper front takes 0.35 of a blow, the crystal on its back 2.5 times; holding the spillway, one walks in with the fourth wave. Containers are searched one thing at a time: like a grid pack, at first you see only how much room each thing takes, and the bigger and finer, the longer it takes; things come out, nothing goes back in. The forebears' salvage found there (tiers N to VI, eighteen pieces, 1×1 to 4×2) sells at the board for salt, but will not go in the safe box. The control room's safe always holds a relic, the gate cassette: bring it home and show it to the elder at the board, who takes it for three crystal cores and, the first time, tells you what it was. The corridors inside the dam have steam vents in their walls: with the sluices rusted shut the pressure has nowhere to go, and now and then a vent hisses and breathes out wisps for two seconds, then blasts steam across the corridor, scalding whoever stands in it, hunter or creature, and throwing them along it. Getting out alive does the commission. Once four commissions are done, the board also offers an expedition to the Transit Station: a mountaintop above the clouds, from where the forebears meant to go up into the sky. You come in at the rail's terminus and walk the raised rail north to the control building, with three launch pads, a broken lift shaft and the antenna spire about it; the ways out are the first pad (crystal lizards come up out of the ground, and a gate sentry walks in with the second and fourth waves) or the lift shaft's roof (far and high, where drakes come). It is harder than the dam: more lizards, two elites on the second pad, three gate sentries and three drakes circling the spire, and fuller containers; the control room's safe always holds a second relic, the launch key, which the elder takes for three crystal cores as well. Now and then one of the power lines run in the ground from the control building to the pads surges: it sparks and crackles for two seconds, then whoever stands on it is struck in the legs and slowed, a creature as much as a hunter, so a lizard can be led onto one. The air above the clouds is thin: stamina comes back at three quarters the rate there. Once eight commissions are done, the last expedition opens: the Edge of Stade's Rift. When the craft went up from the station the sky tore, and Stade's observatory was dragged up after it and dropped back, broken into islands floating over the void, the tear right overhead. You come in at the south end of the lowest island, the foundation; two ways climb north: west over two islands, the last bridge broken a block wide (jump it), or east without a jump; both meet on the hub island under the observatory, and a long stair climbs from there to the observatory itself, the highest piece. Every edge you can walk to has a parapet chest high; only the broken bridge's gap is open to the void. Rift walkers stand about the islands, packs of rift hounds keep the east way's high island and the hub, and an elite rift herald keeps the observatory. The ways out are the ring walk on the foundation's east side (walkers climb up over the edge, and hounds from the third wave) or the observatory's deck (hounds come up the long stair, and on the fourth wave a herald comes down out of the tear). The safe by the sky lens always holds the third relic, Stade's notebook; show the elder all three and you have What the Forebears Left. The first hunter to set foot on the observatory brings the Child of the Rift down out of the tear: it hangs over the observatory's deck by a tether of crystal, and blows struck close only half get through. It marks red rings underfoot and a moment later shards of the tear fall into them (step out); it spreads its arms, its core brightening, then drags everyone near towards itself (the parapet holds, and crouching you are dragged a third as far; while it lives, holding the deck's way out you may be dragged out of it and start the count again, so bring it down first, or crouch when its arms spread); spent after the pull, it sinks to the deck with its ribs open on its core for a few seconds, and then blows struck close land twice as hard; come too close and it cuts with its blades. Wounded past half, its tether cracks: it calls two rift hounds down out of the tear (once), and works faster after, with more rings. Brought down, it leaves rift shards, crystal cores and the forebears' salvage. |
| Terra's commissions | The elder of a woken homestead has work for hunters (story and free worlds). Right-click the elder for its board: three commissions, filled again each morning: a hunt (crystal lizards, crystal drakes, rift hounds, and with enough trust a Crown Elder), a delivery (crystal grit, rift shards, crystal cores, handed in from your hand to the one who asked, in parts if you like) or a guard (the night after you take it a crystal tide comes for certain; hold it and it is done). One at a time, within three days, counted only while you are in the world; letting one go costs nothing, whatever you had handed over comes back, and death does not lose it; once taken it shows under the objective in the top-left corner. Done, it pays salt (a guard, or a hunt for drakes or a Crown Elder, crystal cores too) and the tillers of the whole world trust the hunters one more; from trust 2 the elder also sells crystal cores, tier V gear and flares. If the elder falls, a warden or another tiller keeps the board; settlements not yet woken, the Path of Longing and the training ground give none. |
| The map and the way home | M opens your map: the land you have seen, remembered on your computer for each world (kept in the config folder), with you, your homesteads, the tillers' settlements you have seen, the parts of Terra you have walked, open sky rifts and their scars, a standing bounty and a supply barrel marked, and your bell and bed, the story's next stop, marker beacons and teammates (these are held at the edge when they lie off the map, and say their name and distance under the pointer); the wheel zooms about the pointer and a drag moves it. Click a homestead to go: from one homestead to another you arrive at once and free; from the wild you stand still for 8 seconds and spend a homeward chip, and moving or being hurt breaks it; teammates crouching within 3 blocks as you leave go along on the same chip. Not while down, helping someone up or dragging them, or within 10 seconds of being hurt; two minutes before the next journey. |
| Sky rifts | From a world's fourth day, once a day at a random moment (Easy 20%, Normal 30%, Rust Anchor 45%), the sky tears open over land at least 96 and at most 192 blocks from the hunters: a rift some 150 blocks long hangs high above, and within 40 blocks under it the sky turns vermilion, the water blood red, and the ground sears outward from the middle into crimson scab and scorched stone, sprouting rift crystal and blood thorn (only natural terrain changes, and nothing within 6 blocks of a chest or any other block entity). When a hunter comes within 48 blocks, three waves of rift walkers fall out, the last led by the rift herald (a boss bar; it drags hunters in and marks three lightning strikes round them; at half health it roars and throws back everyone within 6 blocks, and from then on the rift strikes in a line of seven running out from its feet to its quarry, one after another, and every ten seconds or so it tears a rift behind its quarry and steps out of it 0.7 seconds later); a bar at the top tells the wave and how many are left, and its last two shine through the ground after a while; when all are down the rift seals, paying 600 salt to every hunter there and 400 more for the herald (hunters who bring it down together split a larger pot), with a piece of tier III to V gear. From the second wave on a pack of rift hounds comes down too: scorched hounds lit from inside through their cracks, that ring their quarry 5 blocks off, and only the one round at its side or back (beyond 55 degrees of where it looks) crouches and lunges, one at a time; the one faced does not lunge, though it will if kept waiting too long, and standing against one gets you bitten. The last wave's hounds (and about one pack in five of those that come of themselves on a scar) run behind a rift alpha: 45% bigger, 70 health, a harder bite and a red name; every 7 to 11 seconds it stops and howls, the hounds after the same quarry within 24 blocks quicken for 5 seconds, and the two farthest apart round the ring leap at once, whichever way the quarry faces; bring the alpha down and the pack turns and runs for 10 seconds, and it leaves 2 or 3 rift shards and, one time in four, a piece of tier III or IV gear. At night, with nothing to hunt, the hounds of a scar now and then howl, heard far off. The ground stays a rift scar for good, where rift walkers and packs of hounds spawn at night. A rift left alone widens 8 blocks every dawn (to 64) and lets walkers or hounds out; a world holds 12 scars, after which new rifts tear old ones open again. Under an open rift a driving fight score plays; a sealed rift's scar has a slow lament of its own. |
| Rift beacon | Made of 5 rift shards, a crystal core and an iron ingot (the shards round the core, the iron beneath). Held up for 3 seconds, it tears a sky rift open somewhere off by the same rules as one coming of itself (on land 96 to 192 blocks from every hunter), and from there all goes as usual: three waves, the herald, the reward for sealing it. Overworld only; it does not answer while another rift hangs open, on Peaceful or in a training world, and is not spent when there is nowhere to tear. |
| Lost camps | On ground a sky rift has seared, a chunk has one chance in 25 of holding a camp of hunters who went before (all of it inside that one chunk): two charred posts and a fallen ridge pole, a cold campfire, and a barrel left behind, crimson moss over it. The barrel always holds 20 to 60 salt, and two more of a tourniquet, a splint, painkillers, 1 or 2 salt bombs, a flare, 1 to 3 rift shards or a potent injector, and three times in ten a piece of tier III or IV light or heavy body armour or a backpack. |
| Supply drops | The guide's Supply tab orders from the anchor station for salt: tourniquets, a splint, an iron limb, painkillers, a potent injector, a surgery kit, a whetstone, paper cartridges, salt bombs, flares, a bell lure, a ring smoke, flashbangs, tier III armour and helmet repair kits, the mouth armour plate and the night-vision goggles, 50 to 600 salt each. A barrel holds up to three things, and more can be added until it starts to fall; half a minute to a minute later it comes down trailing smoke and fire on open ground 8 to 16 blocks from the hunter, and the minimap marks it until it is emptied or for ten minutes; where there is no room to stand it, what it held lands loose instead, and nothing is ever built over. The landing is heard 32 blocks off, and whatever is near comes to look. |
| Bounties | From a world's second day, about a third of mornings bring a bounty: an elite of three affixes and twice the life, unafraid of the sun, 150 to 300 blocks from a hunter; the chat gives the way and the distance and the minimap marks it with a red cross. It shows when a hunter comes within 48 blocks. A hunter alone is paid 800 salt; those who bring it down together (who struck it, or stood within 32 blocks) split a larger pot evenly, 600 each for two and 533 for three, and it counts for all of them. It leaves a piece of tier III or IV gear; unclaimed, it is withdrawn after three days. |
| Throwables | A salt bomb bursts where it lands: creatures within 4 blocks are staggered and their windups broken off, but it is loud and draws others; a flare burns half a minute, lighting the ground and showing creatures within 16 blocks through the fog; a bell lure rings ten seconds, drawing idle creatures within 20 blocks, and any that chase a hunter they cannot see (further than 5 blocks off), so one thrown from round a corner gets you away; a ring smoke raises a wall of smoke round where it lands, 3 to 4.5 blocks out, taller than a man and clear in the middle, for about twenty seconds: neither side sees through it, a creature that loses you in it lets you go sooner or later (the more it has learnt, the later) and goes to where it last saw you, and a flash through it loses six tenths of its strength. Throwing is held: first the pin comes out (a click those near can hear; a flare is struck instead), then the arm draws back, the further the longer you hold, full in about 1.2 seconds; let go to throw, crouched to lob it short underhand; let go before the pin is out and it goes back in, nothing spent. While one is held ready you walk, not run. Crafted at the table, one a second. |
| Creatures learn | Creatures learn as the world's days go by: from day 10 they slowly grow cleverer, and by day 100 they are at their tactical height. With a hunter who joins an old world later they start over, only four times as fast: their own time in it counts fourfold, until it catches up with the world's days. From day 15 they carry weapons; from day 20 the walking dead roll and charge their blows; from day 25 their other hand holds a shield, a fishing rod or blocks (placed, never broken, and your own blocks are never taken). Every move shows itself before it comes, and a pack uses one trick at a time. They understand throwables too: seeing you pull a pin and aim, one with a shield raises it; a grenade landing beside one of the walking dead after day 20 may see it roll clear; a flash finds the clever ones with an arm across their eyes (you see it go up), and a raised shield takes most of it; and when they throw a flashbang themselves they lead your movement. |
| Special arrows | Three arrows, for bow or crossbow: the blast arrow (gunpowder, paper and four arrows make four) bursts where it strikes, hurting and throwing what is near, breaking no block; the frost arrow (two snowballs and four arrows) leaves its mark badly slowed and shivering for 4 seconds; the shock arrow (a copper ingot, redstone and four arrows) does 2 more and jolts the hand: its weapon flies out and must be picked up (great foes like the keepers keep their grip). About one skeleton in seven carries one kind: its arrowhead wisps its colour as it draws (red-brown, ice blue, yellow), it looses slower and wider, and is rocked back a moment after; brought down, it may leave a few. |
| Detector | A headset of the natives' survey gear, worn over the upper face (no armour). Right-click with an empty hand at nothing that answers and you reach up and touch it: for 4 minutes the iron, gold, lapis, redstone, emerald, diamond, crystal vein ore and ancient debris within 24 blocks are outlined along their edges, each kind in its own colour, through stone, until dug. Rests 5 minutes between touches; 5 uses to a charge, and once spent it goes dark until a homestead's workshop bench charges it with grit. Found in the laboratory of the research ships on the Mistmirror Lakes. |
| Night-vision goggles | Cheap twin-tube goggles worn over the upper face, upper face armour +2, and the only cheaply made piece of tier VI (2 string, an iron ingot, 2 blue stained glass panes and a redstone; the recipe unlocks with your first redstone). Right-click with an empty hand at nothing that answers and you reach up and flick the switch (a tube whining up as they come on, winding down as they go off): while they are on the world goes dim but stays readable (the sky and the fog darken with it, and the edge of the view a little), and every creature you can see within 96 blocks shows white, its armour and what it holds not drawn, and so do torches, lanterns, fires, campfires, lit furnaces and the like; one behind a wall stays hidden. No time limit, and a held button flicks them only once; others see your lenses lit. Only blows to the upper face wear them (160 of them), and taken off they switch off. Hold right-click for about a second (a ring of ticks round the crosshair fills as you hold) and they push into the stalking mode for 15 seconds: the rim of the view darkens, scan lines drift down, ice-blue brackets mark the corners and the time left runs down along the top; your steps make no sound, you move three tenths quicker, creatures do not hear your swings, rolls or sprints, and none notices you even close by (one already after you loses you, one you strike fights back; the great ones, the keepers and the Crown Elder, still see you); meanwhile your blows on creatures and theirs on you are doubled. You are not hidden: others see you and your lit lenses. Each use costs 10 durability and the tube needs a minute to cool after. The station sells them too, for 150 salt. **Burst and flash-blind**: goggles worn through by a blow on the face burst there (sparks, smoke, an electric pop and breaking glass) and the flash burns into the eyes: two minutes flash-blind. A white flash, then a black view in which only the edges of the still world near you float up in white lines (a wall's corner, the seams of the ground, a block's ridges, fainter further off, none behind a wall; turn and the lines catch up a beat late, like an afterimage), and a ringing in the ears. The bleached eyes answer only to a straight, still edge, and a living thing has none and is never quite still even standing, so no creature or player can be seen; nor the minimap, the other hunters' panel, markers, pings or a boss's bar. Open your pack and nothing in it shows: each kind of thing is felt for in turn while it is open (as long as a search in a cache takes), and once felt you know that kind; some cannot be told by feel and show as a black question mark on the plainest tier's colour. What has not been told cannot be taken, moved or thrown, and shows as a question mark on the quick-use wheel too. Over the last 20 seconds sight comes back. It looks the same with or without a shader pack. |
| Mouth armour plate | A tier III plate of hardened steel buckled over the chin, worn over the lower face: lower face armour +3, 240 durability (2 string, 3 iron ingots and a leather; the recipe unlocks with your first iron ingot). A raised breathing ridge down its middle, guards round both sides of the jaw, a thin strap round the back of the head that a helmet hides. Worn with the night-vision goggles, the detector or the dockhand goggle mask. |
| Counters | Things answer one another, so think before you use them: goggles that are on, looking at a burning flare, go white and wear their tube (worn through, they burst on your face as under a blow); firing a gun with them on, the muzzle flash whitens your own view a moment; a flare's light shows up a stalking hunter, and so does a flashbang a creature throws; a flash scorches a detector's plate, so the ores it showed go and it shows nothing for a minute; a salt bomb smothers a flare burning within 4 blocks. A target frozen stiff shatters under a blast arrow, hurt the more and thawed, and takes half again from a shock arrow; heavy body armour carries the transit station's surges half again as hard; behind a mouth armour plate stamina comes back a tenth slower. |
| Flintlock and pistol | Taken from pirates (a captain always carries a pistol, a marksman now and then leaves a musket, the captain's chest may hold one). Hold use to raise and aim, let go to fire one paper cartridge; the musket reaches further and hits harder, the pistol comes up quicker. Held until the lock clicks (1.4 seconds for the musket, 0.6 for the pistol) the shot is **steady**: four tenths more damage, and it breaks off a blow being wound up and staggers the creature for a second (keepers and great beasts only take the damage). Paper cartridges: paper, gunpowder and an iron nugget make three; they are taken from the hotbar, the offhand, or the pockets, rig and backpack. |
| Hunter's Guide | Placed in your hotbar the first time you join. A guide screen of its own: eighty-nine pages on the world, the mission, the rules and what you hunt, the stats, the skill tree, the recipes, supply, the bestiary and the achievements. The mouse wheel, the left and right keys or Page Up and Page Down turn its pages. |
| Nether reactor | The block the early pocket edition removed is back. Craft the core from three diamonds and six iron ingots, frame it in the old 3×3×3 pattern of four gold blocks and fourteen cobblestone (its tooltip and the guide say how), stand beside it and tap twice: the first tap warns, the second lights it. It raises a netherrack tower forty-nine blocks high around itself and empties a hall twenty-five blocks across, lit with glowstone; then come three stages, heating, overload and the core awake: waves of zombified piglins, blazes, wither skeletons and magma cubes, and at last a magma rockjaw (now and then an obsidian one) drawn by the heat. Creatures crowding the core drain its steadiness, and at nothing it melts down; bring the beast down to win glowstone, quartz, blaze rods, nether wart, ghast tears and ancient debris. Afterwards the frame cools to obsidian, the tower crumbles in places and night falls. It will not light in the Nether, in creative or near towns, every player must be close, and a reaction carries on after a reload. |
| Bestiary | The guide's Bestiary bookmark keeps seventy creatures: the shore's, the three keepers, the pirates and bandits, the rift's, Terra's, the lantern fen's and the ochre spires', the deep places', the great beasts of the wilds, and the zombies, skeletons, spiders, creepers and others found everywhere. Once one strikes you, you strike it or it winds up at you, its name, a picture that turns after the pointer, and what it is are written down; one brought down tells its **weakness**, five its **tell** (a boss such as a keeper, the Crown Elder or the rift herald tells everything at once). A whetstone beside the picture marks what dulls a weapon twice as fast. One you have not met yet says where it is found: in the desert, in the swamps at night, deep under the ground. Hunters within 24 blocks share the count. Old worlds fill in the bosses already brought down from the achievements earned. |
| Achievements | A hundred and four of them (five hidden), from the first hunt, a monster down with each of six branches and three hit by one heavy blow, to bringing down the Gloamkeeper, the Drowned Toller and the Wheelbound, taking a pirate ship, holding the shore, bringing down an elite of three affixes, the story's two endings, the salt vein in the Nether and the anchor chain in the End, the end of the Path of Longing, and every step of An Epic Written. The game's toast shows at the top right and some salt is paid; they are kept on six tabs of the advancements screen: the hunt, the mist shore, survival, afar, the Path of Longing and An Epic Written. See [Achievements](#achievements). |
| World and structures | You always start at a broken or counterfeit drop station; drop stations, salt cairns, anchor wrecks and mist watchposts with supplies are scattered across the world. |
| Tiers | N and I–VI; names show as "◆ name" in the tier colour, and inventory cells sit on the tier colour. |
| Gear | A helmet, mask, body armour, chest rig and backpack per tier, plus leggings and boots from N to V, and two more lines beside them, light (helmet, armour, pack) and heavy (helmet, armour, rig, pack): see [Light and heavy lines](#light-and-heavy-lines); each with its own durability, protection, capacity, layout and a two-line story. |
| Grid inventory | Four pockets, the chest rig's and backpack's grids, and a safe box kept through death. Every item takes a footprint by kind and can be rotated. Packs, rigs and some medical supplies have sprites drawn for their footprints. Packs and rigs also show on the body; each of the seven rigs is built after its own icon: a bandolier with its row of cartridges, the dockworker's canvas belt, the tide patrol's upright pouches and signal-lamp pouch, the anchor guard's brass-snapped square pouches, the mist walker's long pouches and document pouch, the bell keepers' full vest with a small bell on every pouch flap, and the rust god's ribs, all worn over a chestplate; looking down through your own eyes, the straps over the shoulders stay out of the way. Survival and adventure use the mod's own inventory screen and seal off the 27 vanilla slots. |
| Mist Shore lighthouses | Dead lighthouses on the coast; the lamp room at the top is held by the first keeper, **the Gloamkeeper**, whose every move strikes a set part of the body. The fight has its own music, which turns more frantic in its dark half. |
| Fog-bell stations | Bell towers on reefs in the shallows off the misty shore, held by the second keeper, **the Drowned Toller**. Each toll of its bell rolls a ring out along the floor and thickens the mist by a layer; a fully charged heavy blow rings its own bell and thins the mist again. See [The fog-bell station and the Drowned Toller](#the-fog-bell-station-and-the-drowned-toller). |
| Salt works | Dead salt works inland, held by the third keeper, **the Wheelbound**. It rolls and rams, faster with every run; its front is iron, its back is its weak spot, and a pillar in its way leaves it stuck. See [The salt works and the Wheelbound](#the-salt-works-and-the-wheelbound). |
| Stats and skills | Bring back a keeper's rust god salt to learn the **slide**, the first major skill, on the guide's skills page; after that, salt buys strength, speed, constitution and intellect a point at a time. See [Stats and skills](#stats-and-skills). |
| Languages | Taiwanese Traditional Chinese, British English and Japanese, each written and polished line by line; American English, Simplified Chinese and Hong Kong Traditional Chinese are derived from them and checked over. |

| | |
| --- | --- |
| ![A gravestone where a hunter fell, the spot marked on the minimap at the top right](images/gravestone.jpg) | ![Resting by a golden bell at night](images/golden-bell.jpg) |
| ![A Terra highland at noon: a crystal tillers' settlement in Cloudstair Valley, its deck plaza, hub spire, three relay pylons and workshop, a crystal drake circling far off](images/terra-settlement.jpg) | ![The homestead woken, at night: the hub, the pylons and the workshop alight with crystal, the crystal field and a turret at the deck's edge](images/terra-homestead-night.jpg) |
| ![The Edge of Stade's Rift: the observatory's broken islands floating over a sea of cloud, the west way's bridge climbing from the foundation, rift light glowing under the islands beyond](images/rift-edge-west.jpg) | ![The long stair from the hub up to the observatory, Stade's sky lens at the top and the tear in the sky overhead](images/rift-edge-stair.jpg) |

### Weapons

Each of the seven branches has its own swing, footprint and feel; the material sets damage, durability and tier.

| Branch | Swing | Attacks per second | Reach | Footprint | Recipe (`X` material, `#` stick, `.` empty) |
| --- | --- | --- | --- | --- | --- |
| Blade | Diagonal slash, upper right to lower left | 1.6 | 3 | 1×3 | `..X` / `.X.` / `#..` |
| Greatsword | Raised over the shoulder, then brought down | 0.7 | 3.5 | 1×4 | `.XX` / `.XX` / `#..` |
| Spear | Draw back, then thrust | 1.1 | 4 | 1×4 | `..X` / `.#X` / `#..` |
| Dagger | Two crossing cuts in one swing | 2.6 | 2.6 | 1×2 | `X` / `#` |
| Hammer | Wound up at the side, then swept across; extra knockback | 0.8 | 3 | 2×3 | `XXX` / `X#X` / `.#.` |
| Scythe | Two-handed, reaped up from lower left to upper right | 1.0 | 3.8 | 2×4 | `XXX` / `..#` / `.#.` |
| Longsword | Three cuts on left-click; spirit moves on right-click, see [Longswords](#longswords) | 1.4 | 3.5 | 1×4 | `..X` / `.XP` / `#P.` (`P` any planks, for the hilt); it comes bare, [make a scabbard for it](#longswords) |

| Material | Tier | Durability | Blade | Greatsword | Spear | Dagger | Hammer | Scythe | Longsword |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Wood | N | 59 | 4 | 7 | 4.5 | 2.5 | 6 | 5.5 | 4 |
| Stone | N | 131 | 5 | 8 | 5.5 | 3.5 | 7 | 6.5 | 5 |
| Iron | I | 250 | 6 | 9 | 6.5 | 4.5 | 8 | 7.5 | 6 |
| Diamond | IV | 1561 | 7 | 11 | 8 | 5.25 | 9.5 | 9 | 7 |
| Netherite | V | 2031 | 8 | 13 | 9.5 | 6 | 11 | 10.5 | 8 |

Materials match vanilla tools (any planks, cobblestone-like stones, iron ingots, diamonds); netherite weapons are upgraded from diamond ones at a smithing table. Named weapons:

| Weapon | Swing | Damage | Attacks per second | Reach |
| --- | --- | --- | --- | --- |
| Anchor Blade | Diagonal slash, upper right to lower left | 7 | 1.6 | 3 |
| Sunken Bell Greatsword | Raised over the shoulder, then brought down; tolls on hit | 12 | 0.7 | 3.5 |
| Mistwalker Spear | Draw back, then thrust | 8 | 1.1 | 4.5 |
| Salt Fang | Two crossing cuts in one swing | 5 | 2.6 | 2.6 |

Damage is the tooltip value (including the 1 point of a bare hand). Past iron, slow branches gain more with each blow and the dagger less, so a better metal is worth having in every one.

### Sharpness

Every melee weapon that wears has sharpness, under one set of rules for the mod's own, the named ones, and the game's swords, axes, spears, trident and mace. It has nothing to do with durability:

- **The most it can have** goes by durability, but far less steeply: wood 45, stone 70, iron 95, diamond 235, netherite 270.
- **Only a hit takes any**: 1 for a light hit; 2 for a heavy blow, however many it reaches; 1 for each stab of a dagger's flurry; a longsword's moves take as much as they do of its durability. Iron golems, shulkers, crystal drakes and lizards, the Crown Elder and gate sentries take twice that, as do Ironclad elites and Saltcrusted ones until the crust is off, unless the blade is dressed with a crystal whetstone. Misses and mining take none.
- **Damage** is untouched down to half, then falls away to 40% with none left, for light and heavy blows alike. You are told once as it drops below half, and once when it is gone, in words and by a sound.
- Skills that save durability, and Rust Anchor's wear, count for sharpness too; Unbreaking and Mending don't.
- **The whetstone** (two cobblestone or the like + flint, 12 uses): use it from the hand or the quick-use wheel, and your pack opens with the worn weapons lit and all else in shadow. Click one, and you sit down cross-legged, lay it over your lap and draw the stone along it three times; 2 seconds later it is fully sharp. It takes solid ground and two hands; a heavy hit, a shove, a roll or a blow of your own breaks it off.
- A blunt weapon used on a grindstone is sharp at once, and mending one at an anvil or a homestead bench sharpens it as well.

### Special weapons

Five special weapons only answer a hunter who meets their requirements. Short of them, the weapon hits at half strength, swings slowly and gives no heavy blow; its tooltip lists the requirements, green when met and red when not. Once they are met it grows with its hunter: each point past the first stat it asks for adds 3% to its damage, up to 30%.

| Weapon | Branch | Requires | Special heavy blow | Found |
| --- | --- | --- | --- | --- |
| Gloamkeeper's Hook | Scythe (8 damage) | The Gloamkeeper brought down, strength 3 | After the reap, the farthest foe it caught is hooked to your feet and its attack broken off | Dropped by the Gloamkeeper |
| Mist-Lantern Staff | Spear (6 damage) | Intellect 4 | The lantern bursts ahead: everything within 3.5 blocks is hurt and set alight, for (6 + intellect) × (1 + the charge) | `..L` / `.#.` / `#..` (L soul lantern) |
| Tide-Bell Maul | Hammer (13 damage) | Strength 5, constitution 3 | The bell tolls: everything within 4.5 blocks all around is thrown up | `IBI` / `.#.` / `.#.` (I iron block, B bell) |
| Bell Clapper | Hammer (11 damage) | The Drowned Toller brought down, strength 4 | Rung back: a full blow rings out all round and breaks off every windup within 6 blocks, struck or not | Dropped by the Drowned Toller |
| Rust Rim | Greatsword (12 damage) | The Wheelbound brought down, constitution 4 | Rolling on: a full blow rolls you on some six blocks, running over everything in the path (six tenths of the blow each) and throwing it aside; a wall stops you, dazed for two seconds | Dropped by the Wheelbound |

### The greatbow

A long bow made for great beasts. It draws in three stages, each with a sound of its own, and what an arrow does is settled by the stage you let go at, never by luck:

| Material | First stage (0.4 s) | Second (0.9 s) | Third (1.6 s) |
| --- | --- | --- | --- |
| Wood | 2.3 | 5.2 | 8.8 |
| Stone | 2.8 | 6.2 | 10.5 |
| Iron | 3.2 | 7.2 | 12.2 |
| Diamond | 3.7 | 8.2 | 13.9 |
| Netherite | 4.1 | 9.2 | 15.6 |

- The further it is drawn, the faster and straighter the arrow, and the more stamina it takes (4, 7 or 11). You walk slowly with the string back.
- You can hold a full draw for 0.6 seconds. After that your arms shake: stamina drains every tick and the arrow strays, and when none is left the string goes by itself. Netherite holds three times as long, and draws a little slower.
- How quickly you draw goes by your **speed** and by **the worse of your two arms**; a hurt arm draws slowly.
- Two pieces of the material, three of string and one plank make one, and it takes 2×3 in the grid; netherite and better are upgraded at a smithing table. It takes any arrow.

## Playing

![A diamond greatsword held in the first person before a drop pod, with the minimap and the salt you carry at the top right](images/first-person.jpg)

The easiest way is the [Mistinn Launcher](https://github.com/keeiv/mistinn-launcher/releases): it downloads the game, Java, Fabric, Mistinn: Exile and a full set of performance mods, tunes the settings to your computer, and swaps in a newer release of the mod before each launch. Sign in with a Microsoft account, or play with an offline account (a computer needs one Microsoft sign-in before it can add a new offline account).

To install it yourself: you need Minecraft Java Edition 26.3, [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer, [Fabric API](https://modrinth.com/mod/fabric-api) and Java 25. Put `mistinn-<version>.jar` and Fabric API in your `mods` folder and enter a survival world.

### Gilded and Frostsilver

> [!CAUTION]
> **Frostsilver (NeoForge) is no longer supported as of 22 December 2026**; 1.2.9 is its last version and can no longer be downloaded. It had too many faults: parts of the interface overlap, the movement system hardly works on NeoForge, and we no longer have the capacity to go on supporting it. Updates go on here, in Gilded on Fabric. A Frostsilver world can be turned into a Gilded one with the [world converter](https://hydrogen.shizune.life/convert).

Mistinn came as a pair of editions, each with a few things only its own hunters could get. Only Gilded is left now; some of what was Frostsilver's has joined it, and some is gone:

- **Weapons**: the Sunken Bell Greatsword, the Anchor Blade, the Bell Lure and the Shock Arrow that were Gilded's, and the Tide-Bell Maul, the Mistwalker Spear, the Salt Fang and the Frost Arrow that were Frostsilver's, are anyone's to make.
- **High-carbon gear**: high-carbon gold and high-carbon silver trade one for one at a crafting table, and either mends gear of the other. Either template serves both: with the gold it forges the gold line, with the silver the silver one, and both go on up to liberated.
- **What is gone**: silver ore, frostsilver bells and Rime Hermits no longer appear. Silver, Rime Bell Shards and Chime Arrows you carry or keep in a chest are yours and still work, though all their description says is that they are lost in the long river of history. Silver ore, silver blocks and frostsilver bells standing in a world turn to gold the next time that land is loaded, and a bell keeps all it remembers. The bestiary is whole without the hermit, and its two achievements are left to those who have them.
- **Gilt Moths**: they come out of the shore's fog drawn to carried light, and their touch leaves you dusted gold and shining in the mist. They leave **Gilt Dust** (scatter it and the fog's creatures near you shine), which with four arrows makes **Gilt Arrows** (what they strike shines through the mist for thirty seconds and cannot be lost); a supply drop from the anchor station now and then holds a phial another hunter left there in trade.
- **A world that came from Frostsilver**: once turned over it is a Gilded world, and the land you explore from then on is Gilded's.
- **Playing together**: the connection is the mod's own Mistinn Network Protocol, and who may come in and how the state is kept in step is the mod's decision; when the two sides' protocol, mod version or content do not match, the join screen says exactly what differs. So a Gilded newer than 1.2.9 no longer plays with Frostsilver.

> [!NOTE]
> Only Minecraft 26.3 is supported. Creative mode keeps the vanilla inventory; the grid inventory is active in survival and adventure.

Existing Bell Salve stacks turn into the same amount of raw gold when the save is loaded.

### Shaders

With Iris installed, the mod's blocks, boats and handheld lights are matched to the nearest vanilla ones in whatever shader pack you use: mist pine leaves, jade grass, jade ferns and mist reeds sway in the wind, the crystal glints, mist pine and vein stone take on the feel of wood and stone, the facilities of metal, no water shows inside a mist pine boat, and a facility lamp or crystal held in the hand casts light of a near colour. In Ultra mode, on a graphics card with 6 GB or more, the Mistinn Launcher installs Iris with Complementary Reimagined. The Complementary packs (Reimagined and Unbound) get more: lattice crystal, crystal clusters and lit facilities (the hub, relay pylons, refinery, the workshop's light strips and so on) give off a soft glow, the crystal vein ore glows as ores do, and facilities gone dark stay plain metal. [Meridian](https://github.com/keeiv/meridian-shaders), if you add it yourself, names most of the mod's blocks itself (leaves and grasses, crystals, lamps and lit facilities, salt and rust); what it does not name is matched as above. All of this happens in memory as the pack loads; no file of the shader pack is changed, and anything the pack names itself keeps the pack's own settings.

### Playing with friends

The host enters a Story or Free exploration world, presses Esc, and chooses **World & Multiplayer → Open Room**. An invite code starting with `MIST-` appears; **Copy Invite** puts it on the clipboard to send to friends. Friends paste it into **Join a Friend** in the Mistinn Launcher and go straight into the room, or use **Multiplayer → Join with Invite** in game. The host can close the room from the same screen, and the world stays on their computer.

- **No router setup**: the room is opened to the internet through the public relay of [e4mc](https://modrinth.com/mod/e4mc) (MIT licence), which the Mistinn Launcher installs. The relay is run by e4mc's author, and the game's connection passes through it.
- **Offline accounts can join**: only people with the invite get in. Each time the room opens it gets a new invite, and old ones stop working once it closes. A guest whose name is already in the room is turned away.
- **Same version**: everyone needs the same Mistinn version; the join screen says so when they differ.
- **Skins**: the launcher account's skin is shown to everyone in the room, and a signed-in Microsoft account's cape with it.
- **Six at most**: a world takes six hunters at most; a seventh is turned away at the door with a message saying so.
- **The more hunters, the heavier the foe**: each hunter past the first gives a keeper 70% more health, the Crown Elder 75%, great beasts, the Rift Herald and the Child of the Rift 65%, and other hostile creatures 20%; their blows are no harder. The great ones count the hunters fighting them: more coming up adds to it, and someone leaving does not lighten it.
- **Growing together**: major skills (the ones a rust god salt unlocks, such as the slide) belong to the whole team: when one hunter learns one, everyone has it, those who join later included. Minor skills and salt are still each hunter's own. Major skills already learned in an old world are handed to the others the next time they arrive.
- **No friendly fire**: the first time a world is loaded, friendly fire is turned off (old worlds too); the host can turn it back on with `/gamerule pvp true`.
- **Knowing who is who**: every hunter's name has a colour of its own (name tag, chat, player list), and the minimap marks the others in the same colour, pinned to its edge when they are far.
- **Marker beacons**: a torch, an iron ingot and a stick in a column make two. Plant one to mark a place: everyone's minimap draws it, and looking its way shows its name and distance over it (within a thousand blocks). Name it at an anvil; it takes its planter's colour, and a dye right-clicked onto it changes the colour. A world keeps 64; past that the oldest goes.
- **Marks for the team**: press `G` to mark what is under the crosshair, up to 160 blocks off. On a creature the mark rides on it and gives its name; on a thing on the ground, what it is and how many. A teammate too far off to make it out sees only Enemy or Item. The whole team sees it in your colour with how far it is and who made it, blinking on the minimap too, for twelve seconds; when it is out of view a small pointer round the crosshair shows which way. Three each at most. **Press it twice** for a red danger mark, to warn the others off.
- **One story for the team**: in story mode the objective is the team's. When any hunter completes one (the salt, a place reached, the radio mended, the delivery, a keeper down, the bell rung…), everyone moves on together and gets the same lines and cards: those near see the whole scene, those far off get the lines, and the full-screen card waits until they are out of a fight. A hunter who joins late or was away catches up the moment they arrive. Everyone keeps their own copy of the tags under the cairns.
- **The team panel**: under the minimap, every other hunter: a square in their colour before their name, a health bar under it (blinking below a third) with small signs beside it for what is wrong with them (a drop for a wound still bleeding, a snapped bone for one with no splint, a cross for a part that is gone), and to the right an arrow toward them, turned with your view, and how far. A teammate who is down shows in blinking red with the seconds they have before they bleed out; one in another world (the Nether, say) says so.
- **Where a blow came from**: hit by a creature, an arrow or a blast, a red arc lights round the crosshair on the side it came from and fades within a second and a half; a fall, fire or hunger, which come from nowhere in particular, show nothing. Alone too.
- **Downed and rescued**: while a teammate is still standing, a killing blow puts you down instead (doubled over the wound you drop to your knees, then go over onto your back, a hand pressed to it, breathing hard, looking about for help and now and then raising an arm): you cannot move, fight or use anything, and creatures and keepers leave you be. Without help you bleed out in a minute, and every hit you take on the ground costs ten seconds of it (at most once a second; poison, burning, hunger and cold cost nothing, and crystal squalls, fen gas, falling chalk and mire leeches leave you be). A teammate beside you **holds F** to bring you back where you lie (down on both knees at your side, both hands pressing on the wound, while you turn your head to them), or **presses H** to drag you along (H again lets go; the one dragging bends into the pull with the left hand reached back, the one dragged lies head toward them holding on, heels trailing); either takes ten seconds, and every part comes back to at least a quarter of its ceiling; for three seconds creatures do not turn back on you, unless you strike first. A blow, a guard, a roll or a treatment lets go of you. Let go partway and what was done fades at the pace it was gained, not all at once, and another teammate goes on from what is left. Alone, with everyone down, at a finisher's last blow, in the void or with `/kill` you still die outright. Log out while down and you are still down when you come back. The keys can be changed under Mistinn in the controls.
- **Update notes**: when an update changes how an old world plays, those who played it before read a line per change in the chat the next time they arrive, once; the last line says to press T and scroll up to read them all.
- **When the relay cannot be reached**: the screen switches to a direct connection. Enter an address your friends can reach (a public IP, hostname or virtual LAN address). For a public IPv4 connection, forward the TCP port (default `25565`) to the host computer and allow it through the firewall. [Minecraft Java multiplayer help](https://help.minecraft.net/hc/en-us/articles/32899741198989)

Story worlds remember whether the keeper has fallen and the salt block has been turned in. Friends who join later can continue their own objectives when they reach those steps.

## Difficulty and Rust Anchor

The Road of Rust and Hunter Training ask how hard the world will be when you create it; Normal is the default. Free exploration created on its own does not ask and is always Normal; the Path of Longing offers Rust Anchor alone; An Epic Written offers *Hunter* alone, made for the joy of the hunt; boarding the drop pod after Hunter Training, for Story or Free exploration, keeps the difficulty chosen for the course (it is kept with the world).

Chose wrong? Press Esc → **World & Multiplayer**: the world's hardship is in the top right corner, and pressing it changes it, with nothing you carry lost. Easy and Normal can be swapped at any time, in Free exploration too; Rust Anchor is chosen at the start only, and can be left, but not gone back to. The Path of Longing and An Epic Written keep their own.

| | Easy | Normal | Rust Anchor | Hunter (An Epic Written) |
| --- | --- | --- | --- | --- |
| Damage taken | x0.7 | x1 | x1.25 | x0.5 |
| Chance of bleeding and broken bones | x0.5 | x1 | x1.5 | x0.3 |
| Bleeding speed | x0.75 | x1 | x1.5 | x0.5 |
| Natural healing | twice as fast | as before | half as fast | two and a half times as fast |
| Hunger | x0.8 | x1 | x1.25 | x0.6 |
| Salt that follows you from an old grave when you fall again | a half | a quarter | none | no salt is lost |

**Rust Anchor** also lives by the station's rules:

- **Station food only**:
  - Vanilla food turns into red-named Damp Food the moment it is in your hands; each one eaten takes a drumstick off the hunger bar, down to four, and the lost ones are drawn mouldy; a whole night in a bed brings one back. Cake cannot be eaten.
  - What can be planted, brewed or fed to animals (carrots, potatoes, berries, spider eyes, golden apples, chorus fruit and the like) does not go damp: plant it and use it as ever, only it cannot be eaten.
  - Animals and catches drop pig, beef and mutton fat, sinew, chicken scraps and fish offal instead; cook them, or make hardtack, kelp cake, drippings porridge, bone broth, offal soup and mushroom mash.
  - Crates hold ration biscuits and rusted cans.
  - Salt crabs, lantern loach, saltback, jade perch and salted strips off the drying rack are safe too. All of these exist on every difficulty.
- **Weapons from outside**: vanilla weapons (netherite aside) hit for half and wear 2.5 times as fast; the station's own hit 5% harder and wear 1.15 times as fast.
- **Lost limbs**:
  - A destroyed arm or leg struck hard again, a blow that goes clean through, or a limb left to rot under a tourniquet may be lost for good, until death.
  - A lost leg takes the sprint, the jump, the roll and the slide; with both gone you crawl.
  - Without your working arm you cannot dig or strike; a lost hand holds nothing, and two-handed things cannot be used.
  - An **iron limb** (4 iron ingots, 2 leather and 1 string, or 500 salt from the station) takes 6 seconds to strap on, a leg before an arm, and goes on whichever hand you have left. With it you run, jump, roll, hold and strike again, 10% slower for a leg and 10% weaker for an arm. The part never has health again, and the iron goes when you die.
- **When you fall**: the gear you carried loses six tenths of its durability (never below one point), four tenths of your salt is lost, and you wake with half your health and 10 hunger.
- **Safe box**: grows to 3x3.
- **Creatures without mercy**:
  - Windups are about half as long (a zombie's 7 ticks become 4).
  - About three in ten are feints: the creature stops halfway, then strikes from a very short second windup. About one in four is held a few ticks longer, to catch a hunter who rolled on the beat.
  - Melee blows come twice as often, every half second; skeletons shoot nearly twice as fast.
  - Three of a pack go in at once instead of two, your noises carry half as far again, and hostile creatures run 15% faster and follow you further.
- **Keepers without mercy**:
  - Their tells run half as fast again, their recoveries nearly twice as fast, and their blows faster too.
  - They see what you do almost at once and think again on the move twice as often.
  - They feint and hold their blows more, with a longer hold besides.
  - It takes four heavy blows in a row to rock one, and they come after you faster.
- On the training ground, lost limbs and the heavier death do not apply.

## Story mode

![A story card: the drop pod falls from Rust Anchor Station into the mist](images/story-card.jpg)

When creating a new world from the world list, choose **Story**, **Free exploration**, **Hunter Training** or **Head-On**. Free exploration has no mission and otherwise plays the same; Head-On is one keeper fight after another and nothing else. (For developing or trying things out, Free exploration also has the "Mistinn Developer World" world type; see the [contributing guide](CONTRIBUTING.en.md#the-developer-world).) Story mode holds three roads: **the Road of Rust**, **the Path of Longing** and **An Epic Written** (see [An Epic Written](#an-epic-written)). The Road of Rust has the prologue, *The Drop*, chapter 1, *Lights Out*, chapter 2, *The Salt Road*, chapter 3, *The Drowned Toller*, chapter 4, *The Salt Works*, chapter 5, *The Anchor*, whose ending is yours to choose, chapter 6, *The Salt Vein*, and chapter 7, *The Anchor Chain*.

Hunter Training creates a save with standard survival settings and sends you to Rust Anchor Station, a base built over the sea round a giant anchor standing slanted in the water. You wake in the barracks. The docks, the market and mess, the forge, the drill yard, the infirmary, the workshop, the archive, the bell tower and memorial wall, the radio room and the lamp hall spread over three decks, quieter the higher you go, with the drop crane alone at the top by the fog. Fifteen staff keep their posts: right-click them to talk and ask questions (the number keys pick one too, and what you have asked before is dimmed), and they call out as you pass; dock hands carry cargo up and down the quay, and Helm speaks over the station speakers now and then; near the forge you hear the hammer, and on the quay barrels, chains and water against the boats. Fall into the sea and you are fished out onto the nearest deck. At the end of the course the whole station gathers on the drop platform to see your bunkmate, number 3411, go down first. Then walk into the drop pod and press the console button to take your seat, and choose where to deploy in the same save: the station bell rings three times, with every ring there are fewer people on the deck, and the screen goes dark. Practice salt and gear stay at the range.

![Rust Anchor Station at dusk: the giant anchor slanted in the sea, the three decks round it and the drop crane at the edge of the fog](images/rust-anchor-station.jpg)

- **Guaranteed places**: a new story world builds an intact drop station about 150 to 240 blocks from spawn, looking for flat land first. It searches from the station for a beach to build the lighthouse on, or uses open ground farther out if it finds no beach.
- **Objectives**: shown in the top-left corner with a hint and the distance, lit up when they change. The amber diamond on the minimap is where to go.
- **The radio**: the drop station's radio has burned out. Mend it by using it with 4 redstone, and Helm, Rust Anchor's operator, starts calling; the lines appear as typed subtitles.
- **Story cards**: chapters open and close on full-screen pixel art; click to continue, `Esc` to skip.
- **Scenes**: when the Gloamkeeper or the Drowned Toller falls, or the Wheelbound stops, black bars close in and the view leaves you to circle it while it says its last words; `Esc` skips.
- **The salt road**: after chapter 1, the first night you are out under the sky a bell sounds three times through the fog. The story builds a fog-bell station out the other way from the lighthouse, with three salt cairns on the way; under each lies an earlier hunter's tag with the last words they left.
- **The answer**: after you ring the fog-bell station's bell, Rust Anchor lowers a supply pod onto the way inland, and its radio sends you on to a salt works. The pod and the salt works are built the first time the story gets there, so a hunter whose old save waits for word from Rust Anchor picks up chapter 4 on entering the world.
- **Two endings**: once the Wheelbound stops, go back to a drop station's radio. Helm asks for the Rust God's salt; number 3401 cuts in and asks you to keep it and bring it to an inn in the mist, the Mist Inn. Right-click the radio with the salt to send it up in the pod: the ending *The Anchor*. Throw it into the Mist Inn's fire: the ending *Mist Inn*. Whichever comes first is how the world ends, the same for everyone in it; the world goes on afterwards. The Mist Inn is built the first time the story reaches chapter 5.
- **The vein and the chain**: after the ending *The Anchor*, rest at any golden bell and a shaft opens beside the salt works, an unlit obsidian gate at its foot. In the Nether the minimap points to the salt vein, where the Rust God's salt grows and six salt corpses keep its heart. With the salt in hand the chains point to a stronghold, and on into the End: the anchor stands beside the landing, the dragon still coiled about its chain (it does not come back if already killed). Give the salt to the anchor and the story ends a second time. The minimap's marker shows only in the world it belongs to.
- **Mission journal** (`K`): the objectives so far and every call you have heard.

| Chapter | Objectives |
| --- | --- |
| Prologue: The Drop | Gather 10 salt → find an intact drop station → repair its radio |
| Chapter 1: Lights Out | Reach the Mist Shore lighthouse → rest at the bell by its door → climb to the lamp room → bring down the Gloamkeeper → hand the Rust God's salt block in at a drop station |
| Chapter 2: The Salt Road | Listen for the bell at night → find the three salt cairns → go to the fog-bell station |
| Chapter 3: The Drowned Toller | Rest at the fog-bell station's golden bell → climb to the belfry → bring down the Drowned Toller → ring the station's bell |
| Chapter 4: The Salt Works | Find the pod that came down → go to the salt works → rest at the bell by its gate → walk into the wheel's yard → stop the Wheelbound |
| Chapter 5: The Anchor | Hear from Rust Anchor → send the salt, or keep it (the ending *The Anchor* or *Mist Inn*) |
| Chapter 6: The Salt Vein | Rest at a golden bell → go down the shaft beside the salt works → light the gate at its foot → cross the Nether to the Salt Embers → find the vein under them → bring down six salt corpses → touch the vein's heart |
| Chapter 7: The Anchor Chain | Find the stronghold → enter the End → cross the Rust Reef to the anchor → bring down the dragon → give the salt to the anchor |

## An Epic Written

The third road of Story mode. You are hunter No. 3412, the Rust Anchor's apostle, the one behind the thirteen falls; this time the hands are yours. There is one difficulty, *Hunter*. Confirm it and the screen goes dark, a heartbeat sounds, and the name of Udasru rises out of it. In this save, the menus' buttons click with a sound of their own.

- **Udasru**: a whole bounded land, 4000×4000 blocks, made by a world type of its own, its ground drawn from a hand-made map. The sea and the Mist Shore lie to the south; north of the fog wall, the anchor hills, the bell plains and the Bell Capital at the centre; to the west the white salt flats a dried-up bay left behind, the salt marsh and Sunken Bell Bay; to the northwest the old mist woods, where the mountains hold the fog in; to the north the frost ridge, the world's spine; to the northeast the iron-rich rust wastes; to the east the crystal highland where the tillers live. Rivers run from the ridge's snowmelt into the Mirror Lake and on to the sea. Fifteen biomes of its own, each with its own sky, fog and water. Out of the fog, the first time you come into each part of the land its name rises across the middle of the screen with a line beneath, and a far bell sounds.
- **And the forbidden zone**: Rust Anchor calls all of Udasru the forbidden zone and tells its hunters there is nothing in it. In truth the fog covers only the southern coast; north of the fog wall the land is alive. Where the fog came from, and why the bells must keep ringing, the keeper of the first bell tower will tell you. In this save the guide is the Great Library's copy: the page that elsewhere reads "The Zone: north of the fog wall there is nothing", its lower half torn away, here tells of Udasru and the whole land.
- **You wake in the best of everything**: at the Mist Inn, in the best mod gear for every slot (helmet, armour, leggings, boots, mask, rig, backpack), a netherite weapon of each of the seven kinds, a bow and three kinds of element arrows, all enchanted, and every skill learned. The land is wide: by the inn's door an old horse waits, tame to you and saddled.
- **Hunter**: see the table under [Difficulty and Rust Anchor](#difficulty-and-rust-anchor). No limb is ever lost; a fall leaves no gravestone and takes nothing, and you wake at the last bell tower you rang (the Mist Inn before any). Marked monsters come more often, and the beasts guarding the bells have twice the health; the Gloamkeeper, the Wheelbound and the Crown Elder also stand 1.6 times as tall (the Drowned Toller, under the great bell's lip, keeps its size).
- **Where to go**: the top left says what the tale asks now, with a yellow line under it for which way and how far; the places it names are yellow dots on the minimap and the map (`M`), pinned to the edge when far off. While the four great bells are sought, the dots mark the beasts still standing, then each one's great bell once it falls.
- **Eight bell towers**: climb one and ring its bell, and its name rises across the screen and the land around it is drawn on the map (`M`); from then on, click that tower on the map and its bell carries you there.
- **The Bell Capital**: a royal city walled in white stone, with four gates, a market, a tea house and a field of stelae, the tallest bell tower in the land at its heart, the great library to the east and the palace to the north. Out in the land are towns such as the bell port and the rust forge town. People in the streets greet you, and you can talk to them with right-click; every building is new to this land, none taken from the Mist Shore.
- **Four beasts, four great bells**: the Drowned Toller in the salt lake's temple, the Gloamkeeper in the lighthouse in the woods, the Wheelbound in the great forge yard, the Crown Elder on the crown peak. Bring one down, then ring the great bell it guarded, in any order. Once two have rung, the sky east of the capital tears open, and the capital needs you back.
- **Big game**: once the first tower has rung, out in the wild country of the bell plains, the anchor hills, the salt flats and marsh, the old woods, the frost ridge or the rust wastes, the land now and then sends a great quarry after you: one of that country's creatures grown huge and hard to bring down, an elite of two titles with a name and a bar of its own. A far bell rings as it comes, and you are told which way it is and how far. One at a time; not brought down within ten minutes, it wanders off. Bringing it down pays 400 salt (hunters who fight it together split a larger pot), and the land rests a while before the next. None comes near the capital, the towns, the Mist Inn, the Mist Shore or the beasts' grounds, nor while the capital is held, the crown is open or the Helm stands.
- **The Anchor's Crown**: when all five bells have rung, the southern sea draws back and the giant anchor chain lies from the Mist Shore out into the sea. Follow it to its end and you meet the voice that called your number over every radio. The last page's title is yours to write.
- **Twelve unsent letters**: hidden at the tops of the bell towers, in the great library and in three towns, letters No. 3412 wrote and never sent. Right-click to read; find them all for a few more words.
- **Music**: the open land, the capital, the hunt, the Anchor's Crown and the ending each have an orchestral piece of their own; near a beast, once it rouses, the music turns to the hunt. The pieces come round to their start without a seam, and one fades out before the next begins, never two at once.
- **Hunters who come late**: one who joins once the tale is past the fog wall does not wake at the far inn: they come in before the rung tower nearest the others, an old horse tied beside them, and wake there after a fall.
- **The Epic's Pack**: once the tale is written, the guide gains a *The Epic's Pack* button and you are given a Pack Seal: seal what you wear and the weapons and bow in your hotbar. In another single-player world of your own (the Road of Rust or Free exploration), open the guide to take them out a piece at a time; each kind of piece comes out once in any one world, sealed again or not. Only the mod's gear and weapons and a bow can travel; the pack is kept in this computer's game folder, one at a time, and sealing again replaces it.
- **The epic's achievements**: the advancements screen gains an *An Epic Written* tab, eleven achievements from waking (*The First Line*) to writing the title (*An Epic Written*). Sealing the pack seals these in with it; in a world where the pack can be opened, they are recorded as you come in. See [Achievements](#achievements).

## World and structures

Rust Anchor drops its hunters into the zone from beyond the edge. Where you wake is not a real drop station but one of two: a long-abandoned **broken drop station**, or a **counterfeit drop station** someone built in Rust Anchor's image. You always start on its platform, never inside a wall, with a *Hunter's Guide* in your hotbar.

| Structure | Where | What it holds |
| --- | --- | --- |
| Drop station | On land, uncommon | A one-time bell; a supply barrel with stone and iron weapons, rations and tier I–II gear |
| Salt cairn | Beaches and badlands | A chest on top: salt, quartz, low-tier backpacks, sometimes a Salt Fang |
| Anchor wreck | Beaches | A huge anchor half sunk in the sand, a chest buried beside it: iron weapons, tier I–III armour, sometimes an Anchor Blade |
| Mist watchpost | On land, rare | The lookout's chest at the top: iron and diamond weapons, tier II–IV gear, sometimes a Mistwalker Spear or a one-time bell |

| | |
| --- | --- |
| ![An intact drop station on the plains at dusk](images/drop-station.jpg) | ![A mist watchpost at the forest's edge](images/watchpost.jpg) |
| ![An anchor wreck half sunk in a beach at dawn](images/anchor-wreck.jpg) | ![A salt cairn in the badlands](images/salt-cairn.jpg) |

**Footsteps and landings**: on stone, wood, grass, gravel, sand, snow, wool and metal (35 kinds of block in all), steps and landings from a height are Kenney's CC0 recordings reworked, so you can hear what you walk on; hunters and monsters alike.

**Acoustics**: sound is heard as the place makes it. A stone cave rings long, a timber room briefly, a woollen one hardly at all, the open barely; a far cliff answers on its own. A sound behind a wall comes dull and low, duller the thicker the wall, but finds its way round doorways and corners. After a blast close by your ears ring and the whole world sounds muffled for a while before it comes back; a blast behind a wall is only a thud. Monsters hear you by the same rules: crouched behind a stone wall you are all but silent, a closed door takes some of it, and sound leaks out through a doorway. Switch it off with Acoustics in Mistinn Settings (monsters' hearing stays as it is); on a sound device that cannot do it, nothing changes.

**Wind**: the wind follows how open the place is: strong on a hilltop, over a lake and up high, stronger in rain and storm; weaker under trees, only a dull moan through the walls indoors, and gone deep in a cave. Where the place has its own wind (the Terra highlands, the shore mist) it keeps back, so the two never pile up. It follows the Ambient volume slider.

**Carried light**: without a shader pack, a lantern, torch or flare in the hand lights the ground round you and moves with you, and walls stop its light; so does one in a creature's hand. Switch it off with Carried Light in Mistinn Settings; with a shader pack the pack does it.

**Light gives you away; the dark hides you if you keep low**: where the place is dark of itself in a world with a sky (the open at night, a cave; what you carry does not count), crouched with no light in hand, creatures notice you from only four tenths of their usual reach (walking upright you are seen as ever; the Nether and the End give no such cover); with a lantern, torch or flare in hand you are seen as ever, and creatures further off that can see you (about 24 blocks for a lantern) come to look at the light. Seeing your way or staying hidden: the choice is yours. The night-vision goggles' stalking mode hides the light too.

**Pressure**: when creatures have you as their mark, you start to hear your own heart: the more of them and the nearer, the louder and quicker it beats, and the edges of the view darken a little with each beat. Badly hurt, you hear it with nothing after you. Hunted hardest, the world's sounds dull as though heard down a tunnel (with the acoustics on). The calm music (the game's own, the Terra highlands', the Mist Inn's morning and the like) gives way to your heart too, down to a quarter; the music of a fight (a keeper, a naval battle, an expedition's extraction) plays on. Once they lose you or fall, it ebbs slowly away and the music comes back. Switch it off with Pressure in Mistinn Settings.

**Breath in the cold**: where it is cold enough to snow, and anywhere cool at night, whatever breathes is seen to: every few seconds a small puff of pale mist at the mouth, drifting off ahead. It comes quicker on the run, and your own quicker still while you are hunted. The dead that walk do not breathe, so a figure in the snow with no breath about it is one to be wary of. The Particles setting thins it as it does every other.

## Body parts

![The Gloamkeeper rushes in with a thrust: which part it hits depends on how high it comes and from where](images/snuffer-rush.jpg)

![The lamp room at night: the Gloamkeeper's lantern burns cold blue, the lamp stands lit again](images/snuffer-dark.jpg)

| Part | Health | Protected by |
| --- | --- | --- |
| Head (with the face) | 80 | Crown: helmet; upper face (eyes and brow) and lower face (mouth and jaw): what each wears |
| Torso | 80 | Body armour |
| Left and right arm | 80 each | Nothing |
| Left and right leg | 80 each | Leggings and boots |

- **Death**: any three parts destroyed. Damage to a destroyed part spreads, weakened, over the others, so you cannot become unkillable.
- **Where hits land**: by height and direction. High from the front is the face, from behind the crown; the middle is the torso or the arm on that side; low is the leg on that side. Falls land on both legs, starving on the torso, drowning and being buried on the torso, then the head, then the limbs, fire and explosions over the whole body.
- **Recovery**: living parts that are no longer losing blood mend slowly while your food is at 6 or more. Potions and golden apples mend the most hurt living parts first. A surgery kit brings back one destroyed part at a time.
- **Destroyed parts**: legs slow you and cut your jump; arms weaken blows, attack speed and mining; the torso makes you hungry faster; the head darkens the edges of your view.
- **HUD**: a hunter seen from behind where the hearts were, so left is left. Each part goes from bone white through ochre to rust as its health falls, and tears, bleeding, broken bones, tourniquets, splints, lost limbs and iron ones all show. The inventory has a larger one, with small pictures for each part's wounds; point at a part for what they are and the time left on them.

### Bleeding and broken bones

| Wound | From | What it does | What to do |
| --- | --- | --- | --- |
| Bleeding | Creatures' blows, arrows | The part loses 0.5 a second until it is destroyed, and does not mend by itself | A **tourniquet** stops it. The wound clots in 90 seconds; then crouch and right-click a block with both hands empty to let it off. After 3 minutes under it, the part starts to die |
| Broken bone (arms and legs) | Falls, explosions, very heavy blows | The limb works as if destroyed before it is: one broken leg slows you and shortens the roll, and two can only dive; a broken arm weakens blows and mining, and with both broken there is no heavy blow and no guard | A **splint** holds it for 4 minutes, then it is broken again; sleep a whole night with it on and the bone knits; a **surgery kit** sets it at once |

- A **surgery kit** treats one part at a time, in order of priority: a part about to be lost (25 health or less and still falling), destroyed parts, broken bones, tourniquets, then bleeding. A destroyed part comes back with 24 health.
- **Painkillers** keep you from feeling destroyed parts and broken bones for 90 seconds: no slowing, no weakness, no darkened view, stamina recovers as usual, and broken legs roll as if unhurt. The body still pays: while you carry such a wound, every roll, dive or slide spreads 18 damage over the whole of it. A leg that has come off does not grow back, and an iron limb weighs what it weighs.

## Vanilla monsters and executions

| | |
| --- | --- |
| ![At sunset on the grass by a drop station, a husk twists the hunter's arm up behind their back and bends to bite the shoulder](images/execution-grapple.jpg) | ![A warden has slammed the hunter into the ground and bends over them, fists swinging](images/execution-fist-slam.jpg) |
| ![A ravager has thrown the hunter down on the grass and bites into their belly, shaking them](images/execution-charge.jpg) | ![An enderman holds the hunter's head in both hands and lifts them off the ground, about to break the neck](images/execution-neck-twist.jpg) |
| ![A skeleton stands with its bow drawn and looses an arrow at the hunter kneeling across from it](images/execution-headshot.jpg) | ![The mission-end screen after an execution: the word executed in crimson, and below it the heart bitten open with a knife in it](images/mission-end-execution.jpg) |

- **Hearing and smell**: what a hunter does makes noise. A hostile monster nearby with nothing to chase freezes, turns its head toward the sound, then walks over to look, and gives up if it finds nothing. Heard is not seen: it only locks on once it sees you.

  | Action | Carries (blocks) |
  | --- | --- |
  | Falling three blocks or more | 8, further the higher, up to 20 |
  | Opening or shutting a door | 8, thrown open at a run 14; a chest 5 |
  | Swing, roll, dive | 10 |
  | Sprinting, slide | 12 |
  | Starting a treatment | 16 |
  | Heavy blow | 18 |
  | Resting at a golden bell | 24 |

  Crouching halves swings, heavy blows, rolls, slides, sprinting, landings and doors; treatment and the bell are as loud crouched.

  - **The ground**: on moss, snow, wool, mud and hides, steps and rolls carry six tenths as far; on gravel, iron, grating, glass, crystal and in shallow water, a third further.
  - **Rain and thunder**: in rain noises carry 65% as far, in a storm half; for the two or three seconds a thunderclap lasts, nothing you do is heard. Deep underground neither is heard, so neither covers you.
  - **What you shoot and throw**: stray arrows, eggs and bottles are heard where they land, and turn monsters that have not noticed you that way.

  A bleeding hunter gives off a scent every two seconds that monsters within 20 blocks smell without seeing them, 4 blocks further for each destroyed part. Standing out in the rain halves it; mud smeared on with bare hands leaves a quarter of it for four minutes. Blood in water stains it, and monsters in the water smell it from nearly twice as far, while those ashore smell less of it. Creatures that only fight when provoked (endermen, zombified piglins, wolves, polar bears) are left alone, and piglins, hoglins, wardens, breezes and the creaking hunt the vanilla way.
- **Hunting as a pack**: when three or more melee monsters hunt the same hunter, two at most go in to strike and the rest spread round you about 4.5 blocks off, circling and watching. A striker that has struck, or taken too long, gives its turn to whichever has worked furthest round behind you, so the blows keep coming, often from where you are not looking. One or two monsters each hunt as they please; once both your legs are gone they stop taking turns, and whoever can reach you goes in.
- **Crying out and breaking off**: a monster that first sets on a hunter cries out, and hostile monsters within 16 blocks (24 in a Rust Anchor world) with nothing to chase hear it and come to look; they still have to see you before they strike, and walls and a crouched step count as they always do. One cries at most once in 30 seconds, and those that came to a cry do not cry in turn. Spiders, cave spiders, vindicators and rift walkers keep their wits: badly hurt (down to 35% health) they back off about ten blocks crying for help, wait up to five seconds for others to come up, then go back in together; once in their life, and never when cornered, swimming, winding up a blow or caught in a finisher. The dead, archers, rift hounds, crystal lizards and pirates never break off.
- **Still while watched**: the walking dead (zombies, husks, drowned and zombie villagers) hunting you from 12 to 32 blocks away stop dead and stare back while you look straight at them; the moment you turn away they come on, faster than they walk. A stare holds one for three seconds at most, after which it comes on whether you look or not. Within 12 blocks they hunt as before. No other monster does this.
- **Stalking and windups**: a monster that has a hunter closes in low. Before each melee blow it winds up (zombies and spiders quickly, wardens and ravagers slowly) with a cry, then lunges. A roll or a step back during the windup avoids it; backing off too far is chased a short way.
- **Voices**: 35 creatures (zombies, piglins, the warden, endermen, spiders, wolves with a set for each of their seven variants, polar bears and more) speak with CC0 recordings from OpenGameArt, layered and reshaped. Skeletons and the creaking have no throat; their windups are bone and wood.
- **Executions**: when both legs are destroyed, a monster in reach pins the hunter and kills them. Each family has its own paired move:

| Move | Who | How |
| --- | --- | --- |
| Grapple and bite | Zombies, zombie villagers, husks, drowned, zombified piglins | Twists the wrist behind the back until it breaks, forces the hunter down, bites the shoulder and tears |
| Neck pounce | Spiders, cave spiders, wolves, silverfish, endermites, phantoms, and every young monster | Knocks the hunter flat and rides them, biting the throat |
| Leap and slam | Slimes, magma cubes, sulfur cubes | Leaps high and flattens the hunter, bounces, slams again |
| Fist slam | The warden, the creaking | The warden lifts the hunter overhead and slams them down; the creaking knocks them down; both arms are broken, then the ribs |
| Charge and maul | Ravagers, hoglins, zoglins, polar bears | Throws the hunter down, bites into the belly, shakes and drags them |
| Stomp and stab | Vindicators, piglins, piglin brutes, vexes | Kicks the hunter down, stands on the chest and drives the weapon in |
| Slash | Wither skeletons, and skeletons without a bow | Cuts down both arms, holds the forehead and cuts the throat |
| Neck twist | Endermen | Wrenches both wrists, lifts the hunter by the head and breaks the neck |
| Headshot | Skeletons, strays, bogged and parched with a bow | Stands still, aims, and puts an arrow through the head |

- Another hunter's blow on the monster saves the victim.
- **Breaking free**: in the first 0.8 seconds of the hold (0.55 in a Rust Anchor world) the guard key `Z` throws the monster off, for 25 stamina, with a weapon in hand and at least one arm that still works. It reels for two seconds and nothing can execute you for eight. There is one chance each time your legs are lost, and another only once a leg has been saved; an archer's headshot cannot be thrown off.
- Where the monster has no room to stand (a corridor, a cave) there is no execution and the blow is an ordinary one.
- Bodies do not pass through each other: every move is measured against every monster, tick by tick, and no model box goes more than 0.1 blocks into another.

### Openings

Strike one of these at the right moment, however lightly, and it loses what it was doing and staggers:

| Creature | When | What happens |
| --- | --- | --- |
| Phantom | While it dives at you | It drops out of the sky and lies there for two and a half seconds |
| Witch | While she drinks a potion | The bottle breaks, she gets nothing of it, and is stunned for two seconds |
| Evoker | While its arms are up in a spell | The spell is lost: no fangs, no vexes, and it is stunned for two seconds |
| Blaze | Any time, with a snowball or a splash of water | Its fire goes out: it drops, stunned for three seconds, and the fireballs it was readying are gone |
| Ghast | While its mouth is open for a fireball | The fireball never comes, and it falls and cannot rise for four seconds |
| Guardian | While its beam is on you | The beam breaks and it cannot move for two and a half seconds. An elder guardian does not mind |
| Pillager | While it winds its crossbow | The string slips and must be wound again, and it is stunned for two seconds |
| Spider, cave spider | While it is in the air on a leap | It lands on its back and needs three seconds to turn over |
| Skeleton, stray, bogged, parched | While its bow is fully drawn, before the arrow goes | The string snaps and the bow with it: from now on it has only its bare hands |
| Enderman | In the first moment after it has stepped somewhere else, less than a second | It is off its balance, and for two and a half seconds cannot step away again |
| Breeze | Parry its wind and send it back | Its own wind blows it out: it drops and lies there for four seconds |

- One that has been caught is on its guard for ten seconds. Blades, arrows, shot and anything thrown all count.

### Letting them go wrong

What happens after you dodge, parry or throw something is worth using too:

- **An axe in the wood**: dodge in front of a tree, a wooden wall or a fence, and whoever swings an axe at you buries it there and cannot get it out for three seconds.
- **Into the wall**: dodge the charge of a ravager, a hoglin or a zoglin by a wall and it runs its head into it, dazed for three and a half seconds.
- **Thrown at a wall**: whatever a full heavy blow throws against a wall is hurt again by it, the more the faster it flies.
- **Disarmed**: a perfect parry has a 35% chance to knock the weapon out of the hand that struck. Its owner leaves you to fetch it; you may get there first.
- **Helmets**: a full blow with a war hammer knocks the helmet off a head.
- **Fear of fire**: wolves, spiders, polar bears, crystal lizards, chalk scorpions and other wild beasts circle a hunter with a torch in hand and find their courage only after eight to fourteen seconds. Struck with the torch, one catches fire and shies again.
- **Limping and blood**: a creature with less than half its life limps, the worse the less it has, and drips blood along its way that lasts about a minute and a half. Follow it.
- **What you hit**: flesh, bone, shell, wood and salt each sound different, and different chips fly.
- **Arrows back**: arrows you put into a creature can be picked up once it falls: 65% of those that went into flesh are whole, 30% of those that met bone, shell or armour. Arrows with special heads are spent.

### Field works

| Work | How to use it |
| --- | --- |
| Barricade | Everything on foot goes round it if it can; what pushes through is pricked, the more the faster it goes. A great beast that charges it is hurt worst and dazed, and the barricade breaks. Throwing something onto it with a heavy blow counts too. |
| Bell line | Set side by side it makes one line, pegged at both ends. A creature or an arrow through it rings the whole line for a second, up to 16 blocks either way, and gives a redstone signal. Crouch to step over it quietly. If you ring it, or shoot it, monsters nearby come to look, so it makes a lure; when one of them rings it, the others take no notice. |
| Sandbags | Laid half a block at a time. Neither creepers nor TNT open them, and less is heard through them than through stone. With sandbags at chest height before you (one block, or one and a half), a raised flintlock rests on them: steady a third sooner, with four tenths of its spread. |

- All three are made at a crafting table: the barricade from logs, sticks and string; the bell line from string, iron nuggets and sticks; the sandbags from wool and sand or gravel.

### Elites

Zombies of every kind, skeletons of every kind, spiders, endermen and wither skeletons that spawn of themselves are now and then **elites**, creatures that stayed too long in the fog: their names show gold when you look at them (say, "Swift Ironclad Zombie"), gold dust drifts about them, they have half again the life, and they carry one to three affixes. About 3% anywhere by day, 5% by night, and 1% more for every 500 blocks out from the world's spawn (4% more at most); halved on Easy, half again at Rust Anchor. A second affix comes a quarter of the time, and beyond 1500 blocks from spawn a third may. Never in a training world, on Peaceful, nor the young or a rider.

| Affix | What it does |
| --- | --- |
| Swift | A third faster |
| Ironclad | +8 armour, and hardly knocked back |
| Hulking | A third larger, four fifths more life again, hits a third harder, a tenth slower; finishers are measured for the usual size, so it kills without one |
| Bloodthirsty | Every blow opens a bleeding wound where it lands, and the damage heals it |
| Mistwalker | Struck by a hunter, 35% of the time it goes into the fog and steps out beside or behind you (once in three seconds; never mid-windup, staggered or in a finisher) |
| Volatile | A breath and a half after it dies it bursts: white salt gathers and hisses first, so back off |
| Warchief | Once it is after a hunter, its kind within 12 blocks go faster and hit harder, and those with no quarry join in |
| Bonebreaker | A blow on an arm or a leg breaks the bone half the time (less on Easy, more at Rust Anchor); bring splints |
| Saltcrusted | Grown over with salt: a blow does four tenths of its damage. Whatever staggers it (a full heavy blow, a perfect parry, a salt bomb) cracks the crust, and for eight seconds every blow does its whole |
| Hushed | It makes no sound walking or hurt, and gives no cry before it strikes: watch how it moves. Nor does it call others to it |
| Fatebound | A red thread runs from its chest to an ordinary monster within 10 blocks, which takes 65% of what your blows do. When that one dies the thread snaps: the elite loses a fifth of its life, staggers for two and a half seconds, and needs ten more to tie another |
| Cloven | Killed by an ordinary blow, the body comes apart into two small quick ones with little life. Finish it with a full heavy blow, or let it die burning, and it does not |
| Gloomfed | In the dark its wounds close by themselves (4% of its life a second), and any light carried within 7 blocks burns down to a glimmer. A light that is set down it can do nothing about: in the light, by day or on fire it does not heal, and takes 40% more |

- While an elite is fighting you (or you it), hunters within 24 blocks see its golden bar at the top of the screen.
- An elite pays (its affixes + 1) times its kind's salt, counting the extra life; brought down by a hunter, each affix has a 60% chance to leave something: salt, a tourniquet, a splint, painkillers, now and then a surgery kit or a potent injector.

### Your nemesis

A creature of a kind that may be an elite becomes your **nemesis** once it has killed you, with a red "[Nemesis]" before its name.

- An ordinary one becomes an elite, and an elite gains an affix; each further time it kills you it gains another, up to three, and is healed whole.
- It never despawns and does not burn in the sun. With nobody to fight, it walks back to where you fell and loiters there.
- A red skull marks it on the minimap and the large map, or where it was last seen while it is far off. Only you see yours.
- It knows you: it sees you from half again as far as its kind does, and leaves whoever it was after for you. Behind a wall, down, or stalking with your night-vision goggles, you are as hidden from it as from any other.
- Its bar is red, and counts how many times it has killed you; so does the screen when it does.
- Settling it pays 160 to 400 salt on top of an elite's (more the more often it has killed you, up to five), shared with those fighting beside you within 32 blocks. Be there yourself for the achievement Old Scores.
- Put on the ground by it in a multiplayer game, and bled out with nobody to help, you were killed by it all the same.
- You have one at a time. None comes of a training world, head-on fights, the salt board, an expedition or Peaceful; nor of a bounty, the land's big game, or a creature with a name of its own.

## Death and the end of the mission

| | |
| --- | --- |
| ![Struck down on a drop station platform at dusk, a hunter on one knee, a hand on the floor, the pod behind](images/death.jpg) | ![The end of the mission: red words, the cause, a line from Rust Anchor, two choices and a heart run through by a short knife](images/mission-end.jpg) |

- **Killed by a creature** (keepers too): every other creature vanishes and the view swings out in front of and above the hunter, who drops to one knee, holds themselves up on a shaking hand, then topples onto one side and turns to smoke, leaving a grave.
- **Any other death** (hunger, a fall, drowning, fire): a stagger, then a fall face down, and the same smoke.
- **The end of the mission**: the view darkens to red words saying the mission is terminated, the cause of death and a line from Rust Anchor that fits it. *Return to the mission* takes you back to the golden bell or bed you last rested at, and lists each with its distance when you have both; *Rest* saves and goes back to the title screen. Below them, a heart run through by a short knife slowly stops; after an execution the heart is bitten open, and the word *executed* in the cause is crimson.
- The gravestone rises as the body turns to smoke. If something was put down on that spot in the meantime, it rises nearby instead and the minimap mark follows.

## Wendrakes

A wendrake is a tall feathered runner with two very long plumes at the end of its tail. By day they walk in ones and twos over plains, savannas, badlands and snow, and their coats go with the country: mist grey, ochre or salt white.

### Having one take to you

1. **Read the wind**: the tail plumes stream the way it blows. Upwind of one you are smelt from thirty blocks and more; its head goes up, it cries twice and is gone. Go round to the downwind side and come up slowly, crouched.
2. **Feed it**: hold fruit, berries, carrots, beetroot, raw fish or a salt crab, and it minds you less. Fed three times, it crouches low for you.
3. **Run with it**: climb on with an empty hand and it bolts for twelve seconds. Keep looking the way it runs: look away for too long and you are thrown, and have to feed it once more. Last it out and it is yours.

A hunter keeps only one. A name tag gives it a name.

### Riding

| | |
| --- | --- |
| Saddle | The game's own. Without one you can sit on it but not steer. Crouch and right-click it for its bags, which have nine slots |
| Way | The longer it runs straight, the faster it goes, up to 45% faster after six and a half seconds; a sharp turn or a stop loses it. At full speed it leaves a draught behind it that carries along anyone running after |
| Leaping | At the press of the key, and further the faster it goes |
| Gliding | Hold jump in the air and it spreads its wings. It goes far with the wind behind it; against the wind it goes slowly and sinks slowly |
| Climbing | Hold forward and jump at a cliff and it goes up by its claws, twelve blocks at most at a time |
| Snow | Its toes spread wide: it does not sink in powder snow, and does not freeze |
| Loose reins | Mark a place (`G`) from the saddle and it takes you there by itself, leaving your hands free to dress a wound, reload or sharpen a blade; any movement key takes the reins again |

The saddle is not a safe place: monsters hear it run from further than they hear you, and a hard blow knocks you off. It does not fight for you.

### The way back

You die, and wake at your bell or your bed; your wendrake is still where you fell. It stays there a while, and then it sets out, **on its own two feet the whole way**:

- It is not moved to you. It goes back along the ways the two of you came, up hills by its claws, over water swimming and down cliffs on its wings, and anyone it passes can see it.
- By day it runs and rests; at dusk it finds a place to curl up and sleep. It covers about two thousand blocks a day, so five thousand take it two or three, and longer over mountains. Sleep a night through and it has another day to run in.
- Both maps show how far it has come.
- It comes from other dimensions too, by the portal you went through together.
- Leave the game and it stops where it is; come back and it goes on.
- One that has come eight hundred blocks or more brings you something it picked up on the road.

Beaten down, it does not die but lies where it fell. Anyone can get it up again by feeding it three times; left alone, it stands up by itself in a day and goes on.

### The quill whistle

As it takes to you it shakes out a quill, which makes a **quill whistle**. If you lose it, a wendrake plume, string and an iron nugget make another.

- Blown within 96 blocks, it brings your wendrake straight to you.
- Blown further off, it still sets out, and the answer tells you which way it is and about how many days it needs.
- Monsters nearby hear the whistle too.
- Used twice on your own wendrake while crouched, it lets it go free.

### What it does for you

- **Keeping watch**: at night, when something hostile comes near your camp, it is the first to raise its head and crest and call.
- **Dragging you clear**: in a multiplayer world, when you are down, a wendrake within 24 blocks runs in, takes you by the collar and drags you away from the monsters.

## Swings, stamina and rolls

| | |
| --- | --- |
| ![A hunter swings a netherite hammer, the body dragged round by its weight](images/swing.jpg) | ![A hunter halfway through a sideways roll on a drop station platform](images/roll.jpg) |

- **Swings**: every blow has four beats: the wind-up strains harder towards its end and the arms shake, the strike breaks loose and accelerates, the weapon's weight carries the body past the line, and the recovery hauls it back. Heavy weapons wind up and recover longer.
- **Sword qi**: every blow leaves a cut of vanilla-style pixel light where it lands, turned to the blow and mirrored for the left hand.
- **Heavy blows**: with a weapon in hand, **hold use** to charge (a gauge appears under the crosshair) and **let go** to strike. A heavy blow hits everything in its reach, not only what the crosshair is on, for the weapon's damage × (1 + the charge), and 4% more per point of strength; at a full charge a bell chimes, and the blow breaks off the attack a creature it hits was winding up. Let go under 30% and nothing happens. You walk slowly and cannot sprint while charging, and stamina does not come back; letting go costs the swing's stamina × (1 + the charge) and 2 durability. Speed makes the charge quicker.
- **Each to their own pace**: a creature that has just been hit cannot be hurt again for half a second, but only by the hunter who hit it: teammates striking or shooting together all count, and a dagger, quicker than that, lands every cut.

| Branch | Full charge | Heavy blow |
| --- | --- | --- |
| Dagger | 0.6 s | Two crossing cuts across 90° in front, 0.6× each |
| Blade | 0.8 s | A diagonal cut across 110° in front |
| Spear | 0.9 s | Straight through a whole line, 2 blocks farther than usual |
| Scythe | 1 s | A reap across 200° in front that drags what it catches toward you |
| Hammer | 1.2 s | A sweep across 180° in front, with heavier knockback |
| Greatsword | 1.3 s | A chop across 50° in front, 1 block farther, and the ground shakes where it lands (half damage) |

A longsword has no heavy blow, guards nothing and takes no shield beside it. It lives on one move leading to the next.

### Longswords

The scabbard hangs at the left hip (the right, if you are left-handed) and turns with it. Cuts that land build **spirit**, and right-click spends it. The gauge under the crosshair shows only while there is spirit or a move under way.

| Keys | When | Move |
| --- | --- | --- |
| Left-click | Any time, up to three | Cuts; each that lands builds spirit |
| Right-click | Any time, up to four | Spirit cuts one, two and three, then the **spirit whirl**; land the whirl and the edge brightens a step |
| `Shift` + left-click (back, left or right) | Among other cuts | A cut on the way out |
| `Z` | Among other cuts | **Foresight**: lean out of a blow and cut back. Slip one at the right moment and the spirit comes back; land the answer and right-click goes straight to the whirl |
| `Z` | Standing | A step back that ends with the blade sheathed |
| `Shift` + right-click | Among other cuts | Sheathe the blade, hand still on it |
| Left-click | Sheathed | A drawing cut |
| Right-click | Sheathed | A **drawing spirit cut**: loosed the instant a blow comes, it slips the blow and answers hard |
| `Shift` + forward + left-click | Among other cuts, with a bright edge | A thrust; land it and you leap off the foe and **fall on it** from above, at the cost of one step |
| `C` | Sheathed, with a bright edge and both skytows home | The same fall, hung from their silk |

- **The edge**: white, yellow, red. Each step makes every cut deeper, 12% at red. Left unused it fades a step at a time, and another longsword starts from nothing.
- **Scabbards**: a scabbard has its own slot, to the right of the safe box, and right-clicking with one in hand hangs it at your hip too. Without one a longsword can only swing, falter and cut on the way out, and builds no spirit. Longswords you make come bare. Those you find come with a scabbard of their own material. All nine materials have one: `..X` / `.PS` / `P..` (`P` planks, `S` string, `X` the material), netherite and up at the smithing table.
- **Blade and scabbard**: any scabbard takes any longsword, and how far apart their materials are changes damage and wear. Left-click cuts, faltering cuts and the cut on the way out go by the blade alone. A scabbard harder than the blade makes drawing cuts deeper but wears the edge. A softer one makes them weaker and wears itself down until it is gone.

  | Scabbard and blade | Drawing cuts | Other spirit moves | Scabbard wear per draw |
  | --- | --- | --- | --- |
  | Same material | +4% | +2% | 1 |
  | Scabbard one step harder / two or more | +6% / +12% | +3% / +6% | 1, and 1 more on the blade |
  | Scabbard one / two / three steps softer | −8% / −16% / −24% | −4% / −8% / −12% | 2 / 3 / 4 |
  | Wooden blade, diamond scabbard | +12% | +6% | 1, and 1 more on the blade |
  | Diamond blade, wooden scabbard | −24% | −12% | 4 |

  The scabbard also holds the spirit. Left-click cuts build it at ×0.8 in wood, 0.9 in stone, 1 in iron, 1.05 in diamond, 1.1 in netherite and 1.15 in high-carbon or better. A wooden scabbard keeps the edge no brighter than white, a stone one yellow, iron and up red.
- **Out of spirit**: right-click still swings, but it is a light cut that leads nowhere.
- **The off hand**: with a torch or the like in it, right-click at a block uses that first, and cuts only if there is nothing for it to do.

| | |
| --- | --- |
| ![Heavy blows seen from behind: the scythe and the hammer drawn far back to the right, the other hand off the haft, then swept round to the left with a low cut of light](images/heavy-blows.png) | ![Heavy blows' sword qi in first person: the blade's diagonal, the greatsword's chop and its ground wave, the dagger's crossing cuts, the scythe's low sweep](images/sword-qi.png) |

- **View**: in first person the view turns, dips and tilts with the swing and jolts on a hit (harder for a heavy blow). Press `J` to turn this off; the setting is kept in `config/mistinn-client.properties`. The game's own accessibility options count too: hiding lightning flashes dims every white flash, screen effects set how hard the ground shakes, and damage tilt how far a heavy blow throws the view back.
- **Stamina**: 100 at most (3 more per point of constitution). Swings (misses too), sprinting and rolls cost it, and it starts coming back a second after you stop spending. At zero you cannot sprint or swing.
- **On the road**: with no blow given or taken for eight seconds and nothing within 32 blocks after you, running costs a third of the stamina and always leaves you two fifths for a fight that starts without warning. Your feet are as loud as ever.

| Weapon | Stamina per swing |
| --- | --- |
| Dagger | 10 |
| Blade | 11 |
| Spear | 12 |
| Greatsword | 19 |
| Hammer | 20 |
| Scythe | 14 |
| Longsword (left-click cuts) | 12 |
| Anything else | 4 |

- **Roll** (Left Alt): 22 stamina, in the direction you are moving, or a step back if you are not. You cannot be hit for 10 ticks on whole legs, fewer as they are hurt, and the roll gets shorter too.
- **Guard** (`Z`): 10 stamina, held 0.6 seconds; the first 0.25 seconds parry (18 stamina back), later only half is stopped.
- **The arms shape the roll**: a whole arm tucks in and pushes off; a destroyed arm hangs and is flung about, and the roll leans to that side; with both arms destroyed you roll over a shoulder.
- **Dive**: without painkillers, two legs destroyed or broken with no splint force a dive, and so does a single leg that has come off with no iron one in its place. It costs 28 stamina and gives no protection from blows. The usual landing spreads 12 points of damage over the living parts of the upper body.
- A destroyed torso slows stamina recovery; destroyed legs make sprinting cost more.

### Through your own eyes

In first person you have a body: look down and there is your chest, your legs walking, your hands hanging at your sides with whatever they hold. They come up in front of you only to swing, charge, draw a bow, eat or dig, and sink back afterwards.

- **The hand that holds it**: the work is done by the body's own arms, raised from its shoulders, fist closed on the grip of what it holds; a swing, a heavy blow, a drawn bow, a pick at work or food brought up is those hands moving the thing. No second pair of hands floats in front of the eye, and the body never loses its arms. While the hands work the body steps up under the eye and turns square to where you look, so they reach far enough. Each of the six weapon branches has its own swing, the hand stays in sight all the way through it, and a left-handed hunter sees it mirrored.
- **Drawn from the body**: weapons and tools on the hotbar hang on you, on the back, at the hip or in the small of the back, and a longsword rests in its scabbard. Choose one and the hand goes there for it; it can be swung once it is out and held true, and a click made too early is kept until then. Choosing something else hangs it up first. Daggers are quick, heavy arms slow; a hurt or broken arm takes longer.
- **The view moves with the body**: it rocks from foot to foot at a walk and harder at a sprint; a landing dips it, harder from higher. Below 35% stamina it heaves with your breath.
- **Running looks like running**: at a sprint the body leans in and the arms pump, in the same stride the view rocks to. A hand with a weapon in it pumps less.
- **Treatment with your own hands**: to inject, tie a tourniquet, splint or operate, the body's own hands come up in front of the eye: one holds the tool and the other forearm is held out for it to work on, so the hand with the needle never works on its own arm. The injector is drawn back and driven into the forearm near the wrist, the tourniquet slipped over the hand, pulled up the forearm and wrenched tight, the splint laid along the forearm, the stitches put in one after another; pills are tipped to the mouth with one hand and the head thrown back. Whatever the other hand held is put away meanwhile and taken up again after; left-handed, the sides swap. Armour and helmet repair are still done looking down at the body, pressed beat by beat.
- **Your own voice**: the first time you enter a world you are asked for a man's voice, a girl's, or none (you can listen first), and it stays with that hunter; `V` changes it at any time. You hear yourself struck, badly wounded, straining behind a heavy blow or a roll, out of breath, landing hard and falling; others nearby hear your cries too.

## The Mist Shore lighthouse and the Gloamkeeper

Rust Anchor says the coasts at the world's edge are lined with dead lighthouses, each held by a keeper. Now and then a beach has a **Mist Shore lighthouse**. A golden bell waits in a stone shrine by the door. The spiral stair climbs past the supplies to the lamp room, where the Gloamkeeper waits.

| | |
| --- | --- |
| ![The Mist Shore lighthouse and the keeper's cottage](images/lighthouse.jpg) | ![Sunset in the lamp room, an eye burning in the Gloamkeeper's split lantern](images/snuffer.jpg) |

The Gloamkeeper is taller than a man and stooped. Its lantern head hangs forward from a bent neck, split open down the front and one side round a single burning eye. Its long thin arms end in three hooked claws, and a chain runs slantwise from shoulder to waist.

### It thinks

The Gloamkeeper follows no set order. It watches you all the while: how far off you stand, which way you run, what you are doing (swinging, rolling, healing, sprinting), how much stamina you have left and whether you still have your legs. What it sees is always 0.2 seconds old, since it needs time to react as anyone does.

- **Six steps ahead**: whenever it is free to strike it thinks up to six moves on, weighing what you may do (roll left, right or back, step away, hit back, take it) and picking the line that scores best. It takes only the first step, and thinks again a moment later.
- **It learns you**: within a fight it remembers what you did at each tell, when you roll, how far off you like to stand and how soon you hit back. Roll early every time and it feints, or hangs in the air until you have finished; always roll the same way and the blow covers that side. With no living hunter in the lamp room for 30 seconds, it forgets.
- **Feints**: a false sweep, hook or thrust sounds and looks just like the real one, and turns into another move at the last moment. Some blows are held at the very end of the windup until your roll is spent.
- **It chooses whom to strike**: with several hunters it favours whoever hit it last, is healing, is out of stamina or has lost their legs.
- **No safe corner**: back into a corner of the lamp room and it still reaches you.

### Every move has its tell

There are 37 moves, and each begins with a sound and a motion of its own; a feint borrows those of the move it copies. A heavy move winds up for at least 0.7 seconds, a light one 0.4, a grab 0.8.

| | |
| --- | --- |
| ![The Gloamkeeper turns its spear once in its hand](images/snuffer-twirl.jpg) | ![The Gloamkeeper drops low and slides in feet first](images/snuffer-slide.jpg) |
| The twirl: a signal, and a thrust always follows | The slide: it takes both legs along the floor; jump it |

| Kind | Moves | Where they land |
| --- | --- | --- |
| Footwork | Sidestep left and right, back step, circling, back leap, slide, rush | The slide takes both legs; the rush covers eight blocks in 0.4 seconds and ends in a thrust at the torso |
| Close | Sweep, double sweep, spinning sweep, thrust, triple thrust, overhead chop, rising backhand, leg sweep, shaft strike, lantern slam, grab and throw | The chop takes the head, the lantern the face, the backhand an arm, the leg sweep both legs, and most others the torso; the spinning sweep reaches behind it too |
| Further off | Leaping slam, slam with a shockwave, delayed slam, chain hook, hook and hurl, hook and thrust, thrown hook | The slams and the thrown hook take the legs, and the shockwave only those on the ground; the chain hook drags you in and strikes the face |
| Feints | False sweep, false hook, false thrust | They hit nobody, and turn into the next move |
| In the dark | Lights out, ambush from the mist, soulfire sweep | The ambush takes the torso from behind; soulfire sets you alight |

Moves run on from one another: a sweep into a thrust, a sidestep into a chop, a thrust into a leg sweep and then a chop, a back step into the hook. It picks these chains as it goes; none is fixed.

### Reading its signals

Between moves it does not stand still. It tilts its head, shifts its feet, catches its breath, and none of that means anything. These four do. They are **signals**, and they are honest: the next blow within three seconds is always of that kind, and no feint copies them.

| Signal | What follows |
| --- | --- |
| The twirl: the spear turns once in its hand | A thrust: thrust, triple thrust, rush |
| The lantern swings in a circle and flares | The lantern: lantern slam, soulfire sweep |
| The chain is pulled taut and rings | The hook: chain hook, hook and hurl, hook and thrust, thrown hook |
| It sinks low, as if to spring | A charge: slide, leaping slam, slam with a shockwave |

### In the dark

![The lamp room by moonlight, the eye in the split lantern burning cold blue](images/snuffer-dark.jpg)

- 300 health, 8 armour, and a boss health bar.
- Below half health every lamp in the room goes out and you are in darkness; its eye turns to cold blue soulfire, and the ambush and the soulfire sweep begin. A whisper and a far-off bell always come before the ambush. Right-click the four lamp stands to light them; with all four lit it staggers for five seconds and takes half again as much damage, then snuffs them out one by one. In the dark, the ◆ marks on its health bar are the lamps lit.
- **It mends while you are away**: all three keepers do. With no living hunter near for a minute, their wounds begin to close, 1% a second. Once the second half has begun they close only as far as where it began, so the first half stays won. On Easy they do not close.
- It drops **the Rust God's salt block**, its hook, 3000 salt (hunters who fight it together split a larger pot, 2250 each for two and 2000 for three, and each gets a hook), and a 30% chance of one piece of tier III–IV gear.
- In the lamp room, or within 32 blocks once it is wounded, the keeper's fight music plays. Below half health, a low bell marks the blackout and leads into the dark track. The music stops when the fight is over.

## The fog-bell station and the Drowned Toller

Now and then, in the shallows off the misty shore, a **fog-bell station** stands on a reef: in the old days a bell was rung here in the mist to guide the boats in. A golden bell waits in a stone shrine where the boats tied up. The square tower has three floors, the lowest half under water, a stair climbing its walls and stores that get better the higher they are; on top, in an open belfry, a great bell hangs, and the second keeper, **the Drowned Toller**, waits beneath it.

The Drowned Toller is a drowned bell-ringer, his head and shoulders sealed in a cracked bronze bell grown over with verdigris and barnacles, the bell's chained tongue in his fists. He is shorter than the Gloamkeeper but far broader, and thinks with the same brain that looks ahead and learns you.

- 360 health and 10 armour; he cannot be pushed, and has a boss bar.
- **Toll**: he strikes his own bell with the clapper and a ring rolls out along the floor. Standing on the floor where it passes takes a blow to the head; jump it or roll through it. The bell hums before a toll.
- **Mist layers**: each toll thickens the mist of his room by a layer, and how far you see shrinks from 16 blocks down to 4.5, the map with it; a layer thins after fifteen quiet seconds. At the fourth layer he gives the **deep toll**: three tolls, each ring further than the last. The ◆ marks on his health bar are the layers of mist.
- **Ringing it back**: a fully charged heavy blow rings his own bell at him and thins the mist a layer; three in a row throw him off balance for five seconds, taking half again as much damage, and thin the mist by two more.
- Below half health the bell cracks: his tolls come double and the mist is slower to thin, and he leaps to bring the bell down over you: shut in under it you can neither see nor move, and he tolls with you inside. Roll out before he lands.
- Once you are up in the belfry, the mist closes the stair behind you until he falls.
- Left alone at night, he now and then tolls his bell by himself: it carries a long way, but no ring rolls out and no mist comes of it. Lost in the mist, you can follow the sound.
- He drops the **Rust God's salt block**, his clapper, 3500 salt (split from a larger pot among hunters who fight together, a clapper each), and a 30% chance of a piece of tier III–IV gear.

## The salt works and the Wheelbound

| | |
| --- | --- |
| ![A salt works by a lake on inland plains at dusk: the Wheelbound in the middle of its walled yard, the boiling house, salt pans and the golden bell's shrine outside](images/salt-works.jpg) | ![The low sun across the yard: the Wheelbound at an angle in the middle, a man bent over the yoke behind its axle](images/rust-wheel.jpg) |

Inland on level ground, rarer than the lighthouses, stand dead **salt works**: a round yard walled in stone, four stone pillars in it and a dry channel round its edge; outside the gate a golden bell, the boiling house with what stores are left, and the salt pans gone to crust. In the middle of the yard waits the third keeper, **the Wheelbound**.

The Wheelbound is the great brine wheel itself, still turning: an iron-shod rim with rivets and plates, rotten buckets between the spokes, and a yoke back from the axle with a man chained across it, bent over, his feet dragging. It fights with the same brain as the other keepers, one that plans ahead and learns your habits.

- 420 health, 12 armour, unshakeable, with a boss bar.
- **Front and back**: a blow on its front lands on the iron rim for only 35% of its weight and throws sparks; a blow on its back lands on the axle and the man for half again, and a full heavy blow there counts twice toward its balance. It turns slowly; getting round to its back is the opening.
- **Ram**: it rocks back and spins in place, grinding sparks off the floor, then rolls straight at you and runs over your legs. Every run that hits nothing builds a layer of momentum (three at most), faster and harder each time; the ◆ marks on its health bar show how much it has. It also fakes the spin-up and does something else.
- **Stuck**: running into a wall or a pillar leaves it stuck for about two and a half seconds, its momentum gone and its back bare; one full heavy blow while it is stuck throws it off balance at once. Lure it into the pillars.
- **Close in**: a rim sweep, a hop and slam (the shock runs along the floor; jump or roll), and a back-roll when a run overshoots. Stay at its back too long and the man lashes out with his chain; after a lash the chain rests three seconds, and the wheel comes round.
- Below half health the man tears a chain loose and plates fall from the rim: its front takes 55% now; its runs turn toward you once halfway, its slams and crashes spill brine that slows you, and it runs a lap round the edge of the yard before cutting in.
- Once you are in the yard, the mist closes the gate behind you until it falls.
- It drops the **Rust God's salt block**, the special weapon **Rust Rim**, 4000 salt (split from a larger pot among hunters who fight together, a rim each), and a 30% chance of a piece of tier IV–V gear.

## The Ghost-Fire Dragon

The last name on the Head-On list: Halmyris, a white dragon taller than a town gate. Nobody can say what it is. It is met here and nowhere else, neither in the story nor in an ordinary world.

![On the salt at night the white dragon lowers its head to look at a hunter with a lamp; its horns make a ring, and blue ghost fires are tied to it by threads](images/white-dragon.jpg)

The first time you set out you see the whole opening, about two minutes of it; after that there is a short one of twelve seconds, and Esc skips either. A win and a loss each have an ending of their own.

- **The ghost fires are really there**: blue flames drift about it, each tied to it by a thread, and swing as it moves. One that swells is about to fly at you, and bursts on whoever it touches. Time your swing and you knock it back, and it burns the dragon instead; a roll gets you clear as well.
- **The threads can be cut**: a fire that has lost its thread drops to the ground, still alight. One more blow puts it out. Leave it, and the dragon lowers its head and picks it up again.
- **It thinks**: like 3412, it never rolls dice for its next move. It watches which way you dodge, when you stop to heal and whether you stay for one cut too many, works a few steps ahead, and remembers for next time. Every move shows itself before it comes, and once begun it does not change direction.
- **Every part of it can be broken**: wounds to the horns, wings, chest, forelegs and tail stay on it, and change how it fights from then on. It flies, and two of its own fires knocked back at it in the air bring it down.
- **The ground**: a salt flat 76 blocks across. The stone pillars stop fire, and the yellow lamp on each lights when you strike it and draws ghost fires to it.
- **Going down**: in this fight you get up again by yourself. The fifth time is a loss, alone or in company. Your whetstone works as it always does (hold `R`), and in a long fight you will want a quiet moment for it.

### Taking somebody with you

The fourth page, after your gear, is **Company**: 3412, Clare and Maren. Take all three, or nobody.

| Who | What they carry | Songs that are theirs alone |
| --- | --- | --- |
| 3412 | Blade, greatsword, spear, daggers, scythe, longsword or Godfell Horn γ: one to three of them | More attack, parts broken sooner, quicker stamina, less harm to limbs, steadier feet |
| Clare | A greatbow with bursting arrows, or the Godfell Horn γ: one or the other | Skytow bugs home sooner; the Rust God's Grace, which softens a blow every so often |
| Maren | A blade and shield, or the Godfell Horn γ: one or the other | The Godfell Barrier γ, which takes a blow for you; health back a little at a time |

- They live by your rules: health, stamina, limbs, an edge that dulls and only so much medicine. They get hurt, they tire, they go down, and they get up by themselves. Their health stands at the side of the screen, as a friend's would. Their **moves** are their own, and nothing you could copy.
- They use only what you chose before setting out. The **Godfell Horn γ** is a great hammer that can be played: a slam, a sweep and a lift each leave a note, and enough notes make a song. Clare and Maren both know the ones for attack and defence together, and for sparing stamina.
- When you go down, whoever is near and free comes to help you up. With all three there and at least one horn among them, they wait for an opening and play together, and leave the last note to you: strike when the ring about your crosshair lights.
- It still has its eyes on you more than on them, and they match their pace to yours. They will not kill it for you, and a fight in company does not count as one alone.
- Clare taking a bow up the mountain is something Uncle Torrin has not been told.

## The late game

<details>
<summary>A story hunt (spoilers for the unlock)</summary>

### 愛しの君とこの世のはたて

Complete every one of the **hardest challenges** in story mode. Three unsigned letters appear in the Hunter's Ledger. Open the one sealed in red and turn the page to take an unknown client's commission to slay the Stalking Thorncrown, Pallbearer of Beasts. Every hunter coming along needs the same record; in multiplayer the single-player duels are exempt as before.

Before then, the Thorncrown may intrude on a ledger hunt. It is in no hurry: it lies far off and watches you fight, and only comes down once the quarry is on its last legs, to take the kill and hang your pay on the thorns of its back. While it waits it is much like any big dog: it goes once round before it will lie down, takes a cut from you for a flea, and puts its chin on its paws when you are slow. When you hear its tail beat the ground, it is about to help itself. It treads on traps, plants thorns in your way, and lets on that it is leaving when it is not. Drive it off and it drops what it took; let it go and it keeps that until it is driven off or slain. An intruder can only be driven off. Only the commissioned hunt can award Twinned Thorns.

The Thorncrown is one of **the Firstborn**, a line older than any other beast in the mist. They were already here while the old world still stood. The guide's bestiary has no page for any of them until you have seen it with your own eyes, and next to nothing on the page once it has.

### 愛しの君に蒼き夜の花束を

The one sealed in blue is the answer. It comes with the others and on the same terms, and asks for the Radiant Dawnmane, Fury of the Deepest Azure.

Before you have the letters, the Dawnmane breaks in on ledger hunts as well, as often as the Thorncrown does, though only ever one of them at a time. It wants neither your quarry nor your pay. It runs a ring around everybody, and where it treads the ground stays lit. Whoever is hemmed in, strays from the others or has nowhere to go behind them is the one it picks. Before it goes in it stops, fixes its eyes on you and barks once, and all of its prints light up together. The first time it tries a single blow. After that it is out again with the first that misses and stays only as long as they land, and the ring is a little smaller each time. A print goes out with a blow or two, and with the ring broken it has to begin again. Cut it three times in a row and it is in earnest, and then it calls a whole pack out of the light. An intruder can only be driven off. Only the commissioned hunt can award the Azure Nightbloom.

The Dawnmane is another of the Firstborn.

### 愛しの君へ花の届いた朝に

The one sealed in vermilion was written last. It comes with the other two and on the same terms, and asks for the Dreambound Rougeveil, Raiment of Unfallen Flowers. If there is a lake about, that is where it will be, out on the water, with a ring of flowers opening at every step.

Before you have the letters, the Rougeveil wanders into ledger hunts as well, as often as the other two. It leaves your quarry alone and is in no hurry to lay a claw on anybody. It walks up and down where you can see it, sings one song, and goes to petals. When they have settled there are three of it, and only one is there: petals keep falling from the other two, and they cast no shadow. Strike the real one and it is beside itself for a good while. Found three times, it has had its fun and leaves of its own accord. Strike a false one and the real one comes for you from wherever it was standing. If nobody plays along, it goes for whoever is watching the wrong one. Cut it three times in a row while it walks and it is in earnest. An intruder can only be driven off. Only the commissioned hunt can award the Unfallen Lily.

The Rougeveil is another of the Firstborn.

</details>

Once you have killed a great beast, harder versions of it are waiting. All of this is extra: the main story never asks for it, and it changes nothing in a head-on duel.

- **Riven beasts**: any kind you have killed can come back riven, from level 1 to 10; beating one level opens the next. Each level adds 4% health and 3% damage, and levels 3, 5, 7, 9 and 10 each bring a new trick.
- **The Hunter's Ledger**: choose a kind and a level, pay 200 salt plus 20 a level, and set out. It takes you to the hunting ground and brings you back after; friends standing by it come along.
- **Runs**: up to five beasts in one outing, with a pot of shards you can take home between any two. Leave the game partway and you come back where you set out. The ledger keeps your best run.
- **Ragehearts and unbinding**: riven beasts leave Ragehearts and shards. At an Unbinding Stand, salt and Ragehearts unbind a Liberated weapon in five steps, each a choice of three, and 500 salt changes a choice later. Five shards help make whichever Rageheart you are missing.
- **Marks**: each great beast has four (its largest and smallest gold crowns, a kill alone within four minutes, and one without a scratch). After ten kills of a kind with no new crown, your next hunt from the ledger finds one you lack. Earn all four and you can have a Hunt Plaque cut for your wall.
- **Writs**: every week, one riven beast with a name of its own and something odd about it. Setting out is free, and finishing it pays 1000 salt and 10 shards; last week's is still open too.
- **Great works**: set a Builder's Stake on open ground, choose a hunting lodge, watchtower, heart foundry or hot spring, and build it in three stages with salt and great beasts' parts. Friends can give too. A finished building belongs to its stake: take the stake up, set it down elsewhere, and the building stands there as it was. Every stage has its own use, such as setting out for half the salt, knowing beforehand whether a beast is of crown size, casting one Rageheart into another, or a soak that sets broken bones.

## Stats and skills

| | |
| --- | --- |
| ![The skills page of the Hunter's Guide: the slide on the left, four rows of minor nodes for strength, speed, constitution and intellect, and the major nodes not yet open on the right](images/guide-skills.png) | ![The stats page of the Hunter's Guide: the four stats with what they do now, and the salt and rust god salt carried](images/guide-stats.png) |

A hunter starts growing once a keeper falls and its rust god salt comes home. Open the **Hunter's Guide** on its Skills page: at its heart is the **slide**, unlocked with a rust god salt, and eight roads run out from it, two for each stat, walked with salt a node at a time. Every node needs a neighbour learned first; click once to choose a node and again to learn it.

| Stat | Per point (0 to 20; from the sixth on, those marked \* count half) |
| --- | --- |
| Strength | Melee damage +3%\* |
| Speed | Moving +1%\*, swings +1.5%\*, roll speed +1.5%\*; one more tick of roll dodge at 5, 10 and 20 points |
| Constitution | Each body part holds 2 more (up to 120), stamina 3 more (up to 160), bleeding and fractures 3% less likely\* |
| Intellect | Treatment and repair take 2.5% less time\* (never less than half), surgery kits and injectors heal 3% more\* |

- **Stat points**: ten on each road, 200 salt for the first and 50 more for each one after. The fourth and the eighth join the roads on either side, so you can cross from one to the next.
- **Knacks**: four beside each road, 1,200 salt for the first and 300 more for each one after.
- **Capstones**: one at the end of each road, for 12,000 salt, once the whole road is learned.
- **The team's major skills**: the slide, and four that hang beside a road's fifth point (Thousand Weight, As I Began, Battle-Hardened, Gear Master). Each takes one rust god salt, from the hands, the hotbar or the grid; once one hunter knows it, the whole team does.
- **Forgetting**: right-click a learned node twice to let it go for half its salt. One that others hang from stays, and on a road whose capstone is learned the capstone goes first. The slide and the team's major skills cannot be forgotten.

| Road | Knacks | Capstone |
| --- | --- | --- |
| Heavy Blow (Strength) | **Wind-up** A heavy blow charges 15% sooner<br>**Rebound** A heavy blow that lands gives six stamina back<br>**Landslide** A fully charged blow leaves its foe staggering half as long again<br>**Armour Breaker** Heavy blows go past a quarter of the foe's armour | **Mountain Splitter** A fully charged blow that lands shakes the ground: every foe within three blocks of the one struck staggers too |
| Blade (Strength) | **Quick Blade** Light hits cost a quarter less stamina<br>**Iron Cutter** You cut along the grain of the steel: weapons wear about 30% slower in your hands<br>**Opening** A foe rocked back on its heels takes a fifth more from your blows<br>**Sheathe** Each foe you cut down by your own hand gives you eight stamina back | **Chain of Cuts** Light hits on the same foe, one after another, each go 8% deeper, up to 40%. Two seconds without a hit and the chain is gone |
| Footwork (Speed) | **Light Step** Rolls and dives cost a fifth less stamina<br>**Reading the Blow** A roll lets blows pass through for one tick longer<br>**Long Slide** A slide carries you 30% further<br>**Answer** When a roll slips a blow, your next cut within a second and a half goes 30% deeper | **Flowing Shadow** A roll that slips a blow gives back all the stamina it cost, once each roll |
| Stride (Speed) | **Long Run** Running tires you a quarter less<br>**Second Wind** Stamina starts coming back a quarter sooner, and a fifth faster<br>**Soft Feet** The sound of your running, rolling and sliding carries 30% less far<br>**One of the Mist** Creatures see you from a fifth less far, in the dark or not | **Soundless** Crouched, the noises you make yourself carry nowhere; only a kit torn open is still heard |
| Blood (Constitution) | **Staunch** Open wounds bleed 30% slower<br>**Lean Belly** Hunger comes on a fifth slower<br>**Catching Breath** Ten seconds after the last hit, your body mends twice as fast<br>**Hot Blood** When your whole body is down below three tenths, your blows go 15% deeper | **Unyielding** Once in ten minutes, a blow that would kill you leaves you standing on the last of your strength, with three seconds of resistance |
| Bone (Constitution) | **Hard Bones** Your bones break a quarter less often<br>**Grit** A broken leg makes you limp half as much<br>**Thick Hide** Falls and blasts hurt you 15% less<br>**Guarded Heart** Blows to your head and chest hurt a tenth less | **Iron Frame** No blow can break your bones any more; only a fall or a blast still can |
| Medicine (Intellect) | **Practised Hands** Treatments and repairs take 15% less time<br>**Pharmacology** Painkillers and the injector last 30% longer<br>**Steady Hands** The first heavy hit while you treat yourself does not break the treatment off<br>**First Aid** You get a downed teammate back on their feet a quarter sooner | **Field Medic** No hit, roll or slide breaks off your treatment, and each one you finish leaves three seconds of regeneration |
| Craft (Intellect) | **Deft Hands** Repair kits mend 30% more<br>**Long Throw** Your throws leave the hand a fifth faster and carry further<br>**Thrift** One throw in five costs you nothing<br>**Scavenger** You search caches a quarter sooner | **Hundred Trades** A repair never wears a piece down, whatever kit you use |

- **Slide** (crouch while running): feet first for about five blocks, slowing as it goes. The body leans back only about 40 degrees with the head up and looking ahead, the lead leg straight and the other folded under it, the hand on the low side taking the weight on the floor and the other out in front for balance, then it pushes off and stands; 18 stamina, a 1.2 second cooldown, and it breaks off a treatment in hand. Every hostile creature in the way is swept off its feet for 3 damage, once each. The slide gives no dodge, and two dead legs cannot slide.
- **Thousand Weight** (Heavy Blow): heavy blows cost a quarter less stamina, and one charged all the way does a quarter more.
- **As I Began** (Footwork): No. 3412's training comes back. A perfect guard comes two ticks later; for 1.5 seconds after a blow turned aside, the next cut is a riposte, stepping in for 1.75 times the damage.
- **Battle-Hardened** (Bone): every hit that reaches you does 15% less.
- **Gear Master** (Craft): helmets and chest armour wear half as fast, legs and boots a quarter slower.
- Skills are saved with the hunter and kept through death. The guide's Stats page shows what each stat does for you now, and the salt and rust god salt you carry.

## Achievements

| | |
| --- | --- |
| ![The hunt's tab on the game's advancements screen: lines for hunting, elites, footwork and growth spread out from the anchor blade, earned ones lit; the mist shore, survival and afar tabs above](images/advancements-tab.png) | ![The game's toast at the top right, left of the minimap: the icon and the achievement's name](images/advancement-toast.png) |

Achievements are the game's own **advancements**: press `L` and the mod's achievements are on six tabs, with one more for the hardest challenges. The six are **the Hunt**, **the Mist Shore**, **Survival**, **Afar**, **the Path of Longing**, which shows only in a world of the way or for a hunter who has walked it, and **An Epic Written**, which shows only in a world of the epic or for a hunter whose pack carries its achievements. The guide's deeds bookmark opens the hunt's tab. When you do something worth remembering, the game's toast shows at the top right (left of the minimap, so neither hides the other), a bell chimes and some salt is paid (the first time only); the chat tells everyone who earned what, as it does for the game's own advancements (hover the name for what it asks; `/gamerule show_advancement_messages false` turns it off). The Armory shows how many of the six weapon branches are done. Three hidden ones are two-sided: once earned, their words read by what you chose across your worlds, and a hunter who let others live reads the kind side. Achievements are saved and kept through death; achievements in an older save are moved into the advancements when you enter the world, without paying their salt again; bringing down the Gloamkeeper is also what the Gloamkeeper's Hook asks for.

**The Hunt** (weapons, footwork, stats and elites)

| Achievement | How | Salt |
| --- | --- | --- |
| First Hunt | Bring down a monster yourself | 50 |
| Armory | Bring one down with each of six branches (any six of the seven) | 600 |
| Three in One | Hit three or more monsters with one heavy blow | 200 |
| Not So Fast | Break off a monster's attack with a full heavy blow | 200 |
| Meant for You | Land a special weapon's own heavy blow | 400 |
| Close Shave | Dodge an attack by rolling through it | 150 |
| Swept Away | Knock a monster over with a slide | 150 |
| Read It | Parry a blow at the very moment it lands (a perfect parry) | 200 |
| First Skill | Learn Slide in the Hunter's Guide | 100 |
| One Thing Well | Raise any stat to 5 | 300 |
| A Bit of Everything | Raise all four stats to at least 1 | 200 |
| Elite Hunter | Kill an elite | 300 |
| Triple Threat | Kill an elite with three affixes | 900 |
| Bounty Hunter | Bring down an elite the anchor station put a bounty on | 500 |
| Old Scores | Settle the score with a creature that once killed you | 500 |
| Pinch of Salt | Stagger three or more monsters with one salt bomb | 200 |
| Naturalist | Complete the bestiary | 800 |
| Round the Bell | Get behind a rime hermit and hit it where there's no bell | 200 |
| Over There! | Lead three or more creatures away with one chime arrow | 300 |
| Riven and Fallen | Kill a riven great beast | 300 |
| As Bad as It Gets | Kill a great beast riven to level 10 | 1500 |
| Measured Twice | Earn a gold crown by killing a great beast large or small enough | 300 |
| Nothing Left to Learn | Earn all four marks against one kind of great beast | 1000 |
| Awake in the Hand | Unbind the first step of a weapon at the stand | 300 |
| Holding Nothing Back | Unbind all five steps of one weapon | 1500 |
| Without Sitting Down | Bring down three great beasts in one run | 400 |
| Until Sunrise | Bring down five great beasts in one run | 1500 |
| Known by Name | See a writ done | 300 |
| Good as Their Word | See ten writs done | 1500 |
| First Timbers | Raise the first stage of a building at a Builder's Stake | 300 |
| Topped Out | Finish all three stages of a building | 800 |
| A Village of Hunters | Finish all four kinds of building, close to one another | 3000 |

**The Mist Shore** (the lighthouses, the three keepers and the story's endings)

| Achievement | How | Salt |
| --- | --- | --- |
| Leave the Lights On | Be there when the Gloamkeeper is beaten | 1000 |
| Peace and Quiet | Be there when the Drowned Toller is beaten | 1200 |
| You Can Stop Now | Be there when the Wheelbound is beaten | 1500 |
| The Anchor | Send the Rust God's salt up to the station | 2000 |
| Mist Inn | Throw the Rust God's salt into the fire at the Mist Inn | 2000 |
| The Salt Vein | Take salt from the heart of the vein, deep in the Nether | 1500 |
| The Anchor Chain | Give the salt back to the Rust Anchor in the End | 3000 |
| You Again | Hidden and two-sided; how it is earned is not told | – |
| Apostle of the Rust Anchor | Hidden; how it is earned is not told. Once earned, 8% less from every blow and 2 more in each of the four stats (past the cap) | 5000 |

**Survival** (wounds, golden bells, graves and the fog tide)

| Achievement | How | Salt |
| --- | --- | --- |
| The Bell | Rest at a golden bell | 50 |
| Lost and Found | Take your residue back from your gravestone | 100 |
| Steady Hands | Save a destroyed part with a surgery kit | 150 |
| Salt Merchant | Have 5000 salt on you at once | – |
| Until Morning | Be there when a fog tide rises and hold out till dawn without falling once | 500 |
| A Hand Up | Help a teammate who's down | 300 |
| Special Delivery | Collect a supply drop you ordered | 150 |
| Fully Kitted | Wear a full light or heavy set of the same tier | 300 |
| Run With It | Stay on a wild wendrake through its first run, and have it take to you | 300 |
| It Knows the Way | Have your wendrake find its own way back to you | 300 |
| Five Thousand Blocks | Have your wendrake come 5,000 blocks or more to be with you again | 1000 |

**Afar** (the fog sea, the sky rifts and the Terra highland)

| Achievement | How | Salt |
| --- | --- | --- |
| Prize of the Fog Sea | Beat the captain and take a pirate ship | 1200 |
| Fleet Breaker | Take three pirate ships in one world | 2000 |
| Sharpshooter | Kill a pirate with a flintlock or a pistol | 300 |
| Shore Held | Fight off a night landing by pirates | 400 |
| Good as New | Close a sky rift | 600 |
| Quiet, You | Kill a rift alpha | 400 |
| Asking for Trouble | Open a sky rift with a rift beacon | 300 |
| What They Left | Open the barrel at an abandoned camp | 200 |
| Leave It to Me | Finish a commission in Terra | 200 |
| Made It Out | Make it out of an expedition for the first time | 200 |
| The Sky Lens | Make it out of an expedition with Stade's sky lens | 500 |
| Relic | Show an elder a relic from an expedition | 300 |
| What the Forebears Left | Show an elder the relics from every expedition | 800 |
| Under the Tear | Beat the Child of the Rift at Stade's observatory | 1000 |
| Shatter | Kill a crystal drake | 400 |
| The Crown | Kill a Crown Elder | 1000 |
| Homestead | Start the hub of a tillers' settlement | 500 |
| Familiar | Hidden and two-sided; how it is earned is not told | – |
| Mind the Spire | Be within 24 blocks when a Crown Elder's charge ends against stone and stuns it | 300 |
| Fields Held | Defend a homestead from a crystal tide | 600 |
| Full Fields | Grow a homestead to its third step (the one who gave the cores, and every hunter within 32 blocks of the hub) | 800 |
| The Way Home | Use the map to travel from one homestead to another | 200 |
| A Lizard's Friend | Tame a crystal lizard with grit | 200 |
| What Was Left | Open the chest in a vein ruin | 300 |

**The shore**

| Achievement | How | Salt |
| --- | --- | --- |
| Gilt-Dusted | Get covered in gold dust by a gilt moth | 100 |
| All That Glitters | Scatter a phial of gilt dust | 150 |
| Lit Quarry | Make a creature glow with a gilt arrow, and kill it before the glow fades | 200 |
| Not a Sound | Kill a mist heron before it calls out | 200 |
| Nice Try | Hit a salt mimic before it moves | 200 |
| Hands Off | Kill a rust jelly while it's holding you | 300 |
| One More Game | Finish a game on the salt board | – |
| Not a Scratch | Win a game on the salt board without crumbling once | – |
| On the Same Side | Win a game on the salt board with another hunter on your side | – |
| Across the Board | Beat a hunter sitting across from you | – |

**Path of Longing** (only in a world of the Path of Longing, or for a hunter who has walked it)

| Achievement | How | Salt |
| --- | --- | --- |
| The Sea | Leave the Terra highland on the Path of Longing and reach the sea | 2000 |
| Xirang | Reach the sea on the Path of Longing with all twelve alive | 3000 |
| The Land | Reach the sea on the Path of Longing over some of the fallen (its words weigh how many) | 1500 |
| Twelve Slain | Let all twelve tillers die on the Path of Longing. Was it fun? | 12 |
| Thirteen Slain | Hidden; how it is earned is not told | – |
| In Your Place | Learn what a fallen tiller was good at | 300 |
| Back to the Fields | Hidden and two-sided; how it is earned is not told | – |

**An Epic Written** (only in a world of the epic, or for a hunter whose pack carries these)

| Achievement | What it asks | Salt |
| --- | --- | --- |
| The First Line | Wake in Udasru | 300 |
| The First Bell | Ring the first tower's bell | 300 |
| Bells of the Eight Winds | Ring all eight towers' bells | 1500 |
| Every Mountain, Every River | Walk into every named region of Udasru | 1000 |
| The Land's Gift | Bring down a quarry the land sent | 400 |
| Four Beasts Brought Low | Bring down all four beasts that keep the great bells | 2000 |
| Four Bells as One | Ring all four great bells | 1500 |
| The Capital Stands | Hold the rift torn open east of the Bell Capital | 1000 |
| The Day the Tide Went Out | Ring the Bell Capital's great bell, and the southern sea draws back | 1000 |
| Letters Never Sent | Read all twelve unsent letters | 1200 |
| An Epic Written | Write the last page's title | 5000 |

The epic's achievements are sealed into the pack with its gear: in a world where the pack can be opened (your own single-player Road of Rust or Free exploration), they are recorded as you come in, and their tab appears; achievements carried in this way pay no salt.

**The hardest challenges** (a tab of their own, with frames and pictures of their own; not counted among the hundred and four)

Thirty-one of them, and they are meant to be hard. All are shown from the start; hover one for what it asks, what it gives and how far you are. One that counts up tells you at each quarter of the way, and a long enough row that breaks leaves a line in chat saying how far it had come.

- They run along three roads: **fighting**, such as bringing down a veteran great beast without a scratch; **footwork**, such as twenty perfect parries in a row; and **the long road**, such as ten thousand hostile creatures. The further right, the harder, and the last asks for all the others.
- Each pays 4,000 to 20,000 salt (the last pays more) and teaches **a skill that is not on the skill tree**: a second jump in mid-air, a shadow that strikes back when you parry perfectly, or getting up whole, once a day, from what would have killed you.
- What you have learnt is behind the icon at the top right of the skill tree. Click a skill to lay it aside, and again to take it up.
- Only worlds on Normal or Rust Anchor count. A few are met in Head-On: those are written down first: you have the skill in every singleplayer world of your own, and the salt once, in one on Normal or Rust Anchor.

## Controls

| Input | Action |
| --- | --- |
| Use a golden bell | Ring it to set your respawn point and be restored |
| Right-click a gravestone | Take back your salt and things |
| `M` | Open the map (the land seen, homesteads, Terra, rifts, bounties and supply drops; click a homestead to travel) |
| `N` | Minimap zoom (1, 2 or 4 blocks per pixel) |
| `E` | Inventory (gear, chest rig, backpack and body) |
| Right-click the helmet slot | Turn it to the upper face slot, then the lower face slot, then back to the helmet |
| Right-click a lamp stand | Light it |
| Use a drop station radio | Mend it with 4 redstone; in the story, hand in the Rust God's salt block |
| `K` | Mission journal |
| Left Alt | Roll or dive, depending on leg injuries and painkillers |
| `Z` | Guard with a weapon in hand; a blow just as it comes up is parried |
| Crouch while running | Slide (once learned) |
| Hold use with a weapon | Charge; let go for a heavy blow |
| Use the Hunter's Guide, or `B` | Open the guide: pages, stats, skills and recipes |
| `H` | Open the Hunter's Chart: every skill on one map (beside a downed teammate it drags them instead) |
| Hold `R` | Quick-use wheel: food, medicine and repair kits in the pockets and rig, used where they lie; move the mouse to pick, let go to use, or bring it back to the middle and let go to put it away; keep walking |
| Hold `F` (by a downed teammate) | Bring them back where they lie, ten seconds |
| `H` (by a downed teammate) | Drag them along while bringing them back, ten seconds; `H` again lets go |
| `G` | Mark what is under the crosshair (a place, a creature or a thing) for the whole team; twice, a danger mark. From the saddle of a wendrake, it takes you to the place you mark |
| `J` | Toggle the first-person swing view |
| `F7` | In a fight with No. 3412, see what they are thinking: off, code, plain words |
| `V` | Change your voice (a man's, a girl's, none) |
| Click a cell | Pick up or put down |
| Drag | Move between cells, or between the grid and the hotbar or a chest |
| `R` while carrying | Rotate |
| Right-click | Take half; while carrying, put one down |
| Click a different item while carrying | Swap the two |
| Double-click | Gather the same item from the grid and the hotbar into one stack (not the safe box) |
| The Sort button (by the backpack's and rig's titles) | Stacks of a kind merged, the largest laid first; if it all would not fit again, nothing moves |
| The Put away button (below the backpack, with a chest or shulker box open) | Everything in the backpack that the chest already holds some of goes in with it; rig, pockets and hotbar stay as they are |
| `Q` over an item | Throw one; `Ctrl`+`Q` the whole stack |
| Number keys, `F` over a cell | Swap with that hotbar slot or the offhand |
| Shift-click | Grid item: into the open chest, armour onto the body, else to the hotbar; chest item: the hotbar first, then the grid; hotbar item: into the grid, a backpack or rig put on |

## Tiers and gear

| Tier | Colour | Helmet | Mask | Body armour | Leggings | Boots | Chest rig | Backpack |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| N | Rust brown | Rustleather Hood | Rustleather Face Wrap | Rustleather Vest | Rustleather Leg Wraps | Rustleather Boots | Rustleather Bandolier | Rust-Buckle Sack |
| I | Grey | Dockhand Helm | Dockhand Goggle Mask | Dockhand Plate | Dockhand Leg Guards | Dockhand Work Boots | Dockhand Belt Rig | Dock Canvas Bag |
| II | Green | Tidewatch Helm | Tidewatch Mask | Tidewatch Cuirass | Tidewatch Greaves | Tidewatch Waders | Tidewatch Chest Rig | Tidewatch Pack |
| III | Blue | Anchorguard Helm | Anchorguard Jaw Guard | Anchorguard Plate | Anchorguard Greaves | Anchorguard War Boots | Anchorguard Chest Rig | Anchorguard Rucksack |
| IV | Purple | Mistwalker Visor | Mistwalker Filter Mask | Mistwalker Harness | Mistwalker Greaves | Mistwalker Climbing Boots | Mistwalker Chest Rig | Mistwalker Pack |
| V | Gold | Bellkeeper Crown | Bellkeeper Faceplate | Bellkeeper Mail | Bellkeeper Greaves | Bellkeeper Iron Boots | Bellkeeper Tactical Vest | Bellkeeper Frame |
| VI | Red | Rust God's Skull | Rust God's Face | Rust God's Scales | — | — | Rust God's Harness | Rust God's Reliquary |

Helmets last 70–640, masks 50–480, body armour 110–940, leggings 90–610, boots 60–430; higher tiers protect more and armour and leggings get heavier. A helmet only covers the crown, and the face only what is worn on it; body armour covers the torso, leggings and boots the legs, and nothing covers the arms. Vanilla items follow their material (iron I, gold II, emerald III, diamond IV, netherite V) or vanilla rarity. Salt repairs gear at an anvil. The mod's own weapons and armour are not lost when they wear through: the piece comes away from you with a single point of durability left, into the backpack or, if that is full, to the ground, and serves again once mended. Until something else is put on, what it guarded is bare. The base game's gear breaks as ever, and night-vision goggles burst on the face.

The face is armoured in two halves, each with its own slot: the upper face (the eyes and the brow) and the lower face (the mouth and the jaw). A blow on the face that lands low lands on the lower face (about one face hit in four), and only what is worn over that half guards it and wears. The rust-hide face wrap (N, lower face 2) and the anchor-guard jaw piece (III, lower face 3) are worn over the lower face; the dockhand goggle mask (I, upper face 2), the detector and the night-vision goggles over the upper face; the tidewatch mask, the mistwalker filter mask, the bellkeeper face plate and the rust god's bone face cover the whole face and guard both halves, but nothing more goes over the mouth while one is worn. A face wrap or jaw piece an old save has in the mask slot moves down to the lower face as you come into the world.

### Light and heavy lines

Beside each tier's standard issue there are two lines. Light gear stops less and holds less, but never slows you, is quieter and lets stamina come back faster; heavy gear stops more and holds more, but is slower, louder and hard on the breath. The tooltip lists what each piece costs.

| Tier | Light (helmet, armour, pack) | Heavy (helmet, armour, rig, pack) |
| --- | --- | --- |
| N | Scavenger: Scavenger's Cloth Cap, Scavenger's Padded Coat, Scavenger's Hip Pouch (4 cells) | Scrap: Scrap Bucket Helm, Scrap Plate, Scrap Tool Harness (6 cells), Scrap Frame (11 cells, 1% slower) |
| I | Fisher: Fisher's Oilskin Hat, Fisher's Oilskin Coat, Fisher's Sling Bag (8 cells) | Stevedore: Stevedore's Iron Helm, Stevedore's Heavy Leathers, Stevedore's Tool Vest (12 cells), Stevedore's Great Sack (17 cells, 2% slower) |
| II | Tide Scout: Tide Scout Light Helm, Tide Scout Leathers, Tide Scout Daypack (11 cells) | Breakwater: Breakwater Heavy Helm, Breakwater Heavy Armour, Breakwater Ammo Vest (16 cells), Breakwater Supply Pack (26 cells, 2% slower) |
| III | Anchor Scout: Anchor Scout Helm, Anchor Scout Jack, Anchor Assault Pack (16 cells) | Anchor Breacher: Anchor Breacher Helm, Anchor Breacher Plate, Anchor Assault Vest (20 cells), Anchor Siege Pack (36 cells, 3% slower) |
| IV | Mistveil: Mistveil Hood, Mistveil Quilted Armour, Mistveil Light Pack (19 cells) | Mistwall: Mistwall Full Helm, Mistwall Plate, Mistwall Ammo Vest (24 cells), Mistwall Expedition Pack (42 cells, 3% slower) |
| V | Bell Herald: Bell Herald Helm, Bell Herald Coat, Bell Herald's Satchel (24 cells) | Belltower: Belltower Great Helm, Belltower Heavy Mail, Belltower Heavy Vest (32 cells), Belltower Carrying Frame (53 cells, 4% slower) |
| VI | Rustfeather: Rustfeather Crown, Rustfeather Mantle, Rustfeather Pouch (26 cells) | Rust Coffin: Rust Coffin Skull, Rust Coffin Armour, Rust Coffin Harness (34 cells), The Rust Coffin (56 cells, 5% slower) |

- Light helmets: seven tenths the durability, 1 less armour; noise -5%, stamina recovery +4%. Heavy helmets: 1.4 times the durability, 1 more armour and toughness, a visor from II up (+1 face armour on both halves, on top of what is worn on the face); movement -1%, swing -3%, noise +5%, stamina recovery -4%.
- Light body armour: three quarters the durability, 2 less armour, no slowing; noise -10%, stamina recovery +8%. Heavy: 1.4 times the durability, 2 more armour, 1.5 more toughness, 0.1 more knockback resistance and 3% slower again; swing -6%, noise +15%, stamina recovery -12%.
- Light packs: about three fifths the room, a small footprint, no slowing; noise -5%, stamina recovery +3%. Heavy packs: about half as much room again, wide rather than tall, 1% to 5% slower; noise +8%, stamina recovery -8%. Heavy rigs: about 1.4 times the room, 0.5% to 2% slower; noise +5%, stamina recovery -3%.
- Noise multiplies how far every action carries (never below half); stamina recovery multiplies how fast it comes back (never below two fifths); the helmet, armour, rig and pack add up.
- Whole sets: the light helmet, armour and pack of one tier make you 15% quieter again with stamina recovering 10% faster again; the heavy helmet, armour, rig and pack of one tier make wounds and broken bones a quarter rarer.
- All are crafted from their tier's material (the light line with string and wool, the heavy with iron or a chest) and turn up in structure chests as often as the standard issue; what a keeper leaves may be of any line, and an elite brought down leaves a piece of tier I to III (by its affixes) a quarter of the time.

### Hide linings

The scales, pelts and shells that great beasts leave can be sewn into helmets, body armour, leggings and boots at a smithing table (armour on the left, hide on the right, no template; vanilla armour works too). A lining eases the harm that beast deals in: 15% a piece from common kinds and subspecies, 18% from rare species, 20% from elder dragons, and every piece you wear adds up. Where a beast carries two elements, the second counts for half. A new hide replaces the old one, which is lost; wear, enchantments and trims stay.

## Grid inventory

![The inventory: gear, pockets, the safe box and crafting on the left, a mistwalker rig above and a bellkeeper frame below in the middle, and each body part's health on the right](images/grid-inventory.png)

| Backpack | Layout (top pockets + main) | Cells | Speed |
| --- | --- | --- | --- |
| N | 3×2 | 6 | — |
| I | 4×3 | 12 | — |
| II | 1×2, 1×2 + 3×4 | 16 | −1% |
| III | 1×2, 2×2, 1×2 + 4×4 | 24 | −1% |
| IV | 1×2, 2×2, 1×2 + 4×5 | 28 | −1% |
| V | 1×2, 3×2, 1×2 + 5×5 | 35 | −2% |
| VI | 1×2, 3×2, 1×2 + 5×6 | 40 | −2% |

| Chest rig | Layout | Cells |
| --- | --- | --- |
| N | 1×2 ×2 | 4 |
| I | 1×2 ×4 | 8 |
| II | 2×2 + 1×2 ×4 | 12 |
| III | 2×2 ×2 + 1×2 ×4 | 16 |
| IV | 2×2 ×2 + 1×3 ×4 | 20 |
| V | 2×2 ×3 + 1×3 ×4 | 24 |
| VI | 2×3 ×2, 2×2 + 1×3 ×4 | 28 |

Pockets are four 1×1 cells and the safe box is 2×2. An item takes cells by what it is and how big: diamonds and ingots 1×1, sticks and shears 1×2, tools and swords 1×3; a block by its shape, a whole block, stairs or a chest 2×2, a slab, a campfire or a trapdoor 2×1, a fence, a wall, a pane, a ladder or a gate 1×2, a lantern, a candle, a carpet, a skull or a torch 1×1, a door or a banner 1×2 and a bed 2×2; a boat 2×3, a minecart or horse armour 2×2, an armour stand 1×3, a saddle 2×1; helmets and boots 2×2, chest pieces and leggings 2×3; a whole-face mask 2×2, and a half-face mask, the night-vision goggles and the mouth plate 2×1. What an old save keeps where it no longer fits moves to another free place as you come into the world (the grid, the hotbar, last of all your feet). Pickups top up matching stacks first, then go to the hotbar, the pockets, the backpack and the chest rig, in that order. On death the pockets, chest rig, backpack and what is worn on the face go into the gravestone with everything else you carry; the safe box stays. Footprints: gems and ingots 1×1, sticks 1×2, tools and swords 1×3, ore and other blocks 2×2, armour 2×2 or 2×3; the injector, painkillers and tourniquet 1×1, the surgery kit and splint 1×2, and repair kits grow with their tier (armour: III 1×2, IV 1×3, V/VI 2×2; helmet: III/IV 1×2, V 1×3, VI 2×2). A backpack's contents live in the backpack item, so they travel with it. Backpacks and rigs never go into the pockets, a backpack, a rig or the safe box (no bags in bags): wear them, keep them on the hotbar or leave them in a chest; any an old save keeps inside are taken out when you arrive or put a bag on, onto the hotbar or at your feet. The backpack and chest rig you wear show on your body.

**Sounds**: setting a thing down in the pack or lifting it out sounds like what it is made of: blades and tools knock as metal, armour from tier II clanks, cloth rustles, salt and sand settle in grains, bottles clink, books and papers turn, wood taps. Putting on a backpack, chest rig, mask, helmet or armour has a sound of its own as well: slung on, straps pulled, hook-and-loop torn, buckles shut, a breath through the filter.

## Building from source

JDK 25 is required. From a OneDrive folder or a path with non-ASCII characters use `build.ps1`; otherwise `./gradlew build` works.

```powershell
.\build.ps1 build               # mistinn-<version>.jar
.\build.ps1 runClient           # development client
.\build.ps1 runClientGameTest   # a real client plays the core loop and saves screenshots
```

Textures and models are original work by MoriTeahouse. Sound effects combine edited CC0 recordings with noise synthesis made for the mod. The repository holds the finished PNG, OGG and JSON files. See [NOTICE](../NOTICE) for third-party material.

## Contributing

Bug fixes, features, tests, art and documentation are welcome; read the [contributing guide](CONTRIBUTING.en.md) first.

> [!IMPORTANT]
> AI-assisted contributions are treated like hand-written ones. Pull requests must pass security review, and all textures and models must be original to the project.

## Special thanks

Special thanks to *Monster Hunter World: Iceborne* for inspiring this hunt. Its title, “愛しの君とこの世のはたて”, pays tribute to the original. The Thorncrown is an original Mistinn creature with a model, textures, animation and score created for this project.

## License

Copyright (c) 2026 Keeiv.

Licensed under the **GNU Affero General Public License v3.0 only (AGPL-3.0-only)**; see [LICENSE](../LICENSE) and [NOTICE](../NOTICE). The original textures and models share the code's license.

The sound effects are edited recordings, some layered with the project's own noise synthesis. Most of the score is arranged from CC0 instrument and metal percussion samples. The third-party recordings and typefaces are listed in [NOTICE](../NOTICE).

> [!NOTE]
> The wordmark is drawn with [Fusion Pixel Font](https://github.com/TakWolf/fusion-pixel-font) (SIL Open Font License 1.1). Minecraft is a trademark of Mojang Studios; this mod is not affiliated with Mojang or Microsoft.
