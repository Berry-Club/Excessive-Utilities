# 1.13.0

**DISCLAIMER**: Most of these changes were from AI-powered PRs, but I've manually reviewed them and made changes as necessary. The mod in general is not vibe-coded, and I did not request these changes be made, but the changes have been looked at by a real human bean and confirmed by meat-brain to be helpful.

### Added

- Trash Cans, Trash Chests, and Fluid Trash Cans now have Filter slots (#106)
- Added Jade support (#80)
- You can now click to see recipes and move ingredients into machines with JEI

### Changed

- The Ender Quarry now shows what it's doing (running, finished, etc) and stops mining if it has nowhere to put items (#79)
- The Quantum Quarry waits for the chunk it's about to mine and the ones around it to finish generating (#108)
	- It's also less laggy now
- The Redstone Clock now runs by default. Give it a redstone signal to stop it
- Rainbow Stone now needs a running Rainbow Generator (#2)
	- This uses a new optional field in the Resonator's recipe JSON
- Spikes can now be enchanted (#32)
- Spikes now have their own damage type instead of using cactus damage (#113)
- Creative Drums are now actually infinite
- Adjusted how often Division Sigils show up in loot chests (#68)
- Made Filing Cabinets more efficient when accessed by automation
- Generators with Speed Upgrades now do more work in one go, which saves some server tick time (#103)
- Added a Crusher recipe for Copper Ore (#114)
- Cleaned up a bunch of wiki pages

### Fixed

- Fixed Spikes sometimes failing to hurt mobs because of their collision shape (#109)
- Fixed Transfer Pipes ignoring disabled connections from the other side (#107)
- Fixed a bunch of Transfer Node issues
	- Item Transfer Nodes keep items in the buffer if the destination won't take them. They also filter what they craft and respect the item's stack size
	- Fluid Transfer Nodes check every tank for fluid that matches the filter and fits in the buffer. They also keep track of how much is left when filling multiple tanks
	- Energy Transfer Nodes use one pull limit across all the blocks they're pulling from and save changes to their stored FE
	- The screens now show where the node is searching. Fluid Transfer Nodes also show what's in their buffer
	- Idle Transfer Nodes no longer send particle packets for no reason (#110)
- Fixed Item and Fluid Filters giving up on the first entry that didn't match (#110)
	- Also fixed Item Filters matching the wrong items when set to ignore components, and crashes with nested Fluid Filters
- Wireless FE Transmitters only spend Grid Power on connections that can actually take FE, and stop sending if the grid is overloaded
	- They also check the target again before sending FE, in case the block was replaced or unloaded
- Fixed Wireless FE Batteries losing their stored FE on reload
- Fixed machines making stacks bigger than the item allows (#105)
- Fixed the EU Furnace using FE incorrectly
	- It now uses FE for every step of the recipe, including the extra steps from Speed Upgrades
	- It stops if it runs out of FE or the output is full, and saves changes to its stored FE
- Fixed Heating Coils skipping their configured FE cost when a regular furnace starts a new burn
- Fixed Culinary Generators accepting food that gives no usable energy or overflowing their output rate with really high food values
- Fixed Potion Generators overflowing their power calculation
	- They stop following the brewing chain if they see the same potion twice or hit 12 steps
- Fixed Disenchantment Generators overflowing with really high enchantment levels and Overclocked Generators overflowing with really long burn times
- Fixed Mechanical Miners losing drops that their fake player picked up
- Mechanical Miners and Mechanical Users that don't use Grid Power can keep working when the grid is overloaded
- Fixed the Peaceful Table's damage calculation and made it save sword wear
- Fixed the Ender Collector's saved range
- Fixed the Ender Porcupine's offset limits and restored its Grid Power cost
- Quantum Quarry Actuators only pass FE along if the quarry is loaded
- Fixed crystals not dropping from regular or deepslate redstone ore
- Fixed lassos losing the captured mob if it couldn't be released
- Fixed Watering Cans getting stuck empty and refusing to use the last bit of water (even when there was enough for one more use)
- Fixed anvil enchantment stacking going past level 255 or letting you do a combine that changes nothing
- Fixed The Last Millennium's chunk distance config rejecting its own default of 1024
- Fixed some block and item tags (glass, pickaxe mining, planks, Grid Power display, etc)
- Fixed the Ender Quarry beam and the range previews for the Ender Collector and Ender Porcupine
- Fixed the lighting on flat Transfer Nodes
- Fixed Angel Ring wings not transitioning properly
- The Sound Muffler now leaves sounds that don't have a position alone
- The ring HUD now shows the first ring that still needs charging
- Fixed some alignment issues on the Fluid Filter and machine screens
- Fixed the Quantum Quarry's block counter losing precision
- Fixed Transfer Pipe and Spikes models
- Put the missing latch back on the Mini Chest

# 1.12.0

### Added

- `/excessive-utilities last-millennium` command (#92)
	- `/excessive-utilities last-millennium query <opional-player>`
		- Prints the ChunkPos of the player's TLM home
	- `/excessive-utilities last-millennium assign <optional-player> <optional-chunkpos>`
		- Sets the player's TLM home to that chunk
		- `<optional-chunkpos>` is two integers of the ChunkPos
			- If left out, it uses the command-runner's current chunk (only if they're in TLM)

### Changed

- Mobius "Unstable/Stable" Ingots can now stack to 64 (#88)
	- Rather, the default is now 64, and unstable ones have the component to stack to 1
- Overhauled the Quantum Quarry to generate chunks with the specified biome, rather than searching a copy of the Overworld for that biome (#97)
	- Without a Biome Marker, it uses a random biome from the dimension the QQ is in
	- It now uses 3 new dimensions that are not saved to disk
		- Overworld, Nether, and End (#95)
		- Server owners are encouraged to delete `<world>/dimensions/excessive_utilities/quantum_quarry` to reclaim disk space
- The Quantum Quarry will not randomly target biomes with the `#excessive_utilities:quantum_quarry_random_blacklist` biome tag
	- Currently only includes the Void biome
	- Biome Markers ignore this tag
- The Quantum Quarry is also now much more stable in general
- The Soul Rending attribute now has a max of 1,000,000
	- Doesn't really matter but looks better
- Added a localization for Soul Rending's description (#101)
- Rings use a bar to show the remaining charge, rather than a number next to the crosshair (#102)

### Fixed

- The Healing Axe now works when in either hand, not only the mainhand (#96)
- Fix the Crusher's completion percentage being multiplied by 100 (#94)
- Fixed The Last Millennium saving unsafely (#92)
- Fixed the Ender Quarry upgrade item tag referencing itself (#90)
- Marked machines etc as Clearable, to prevent an item dupe (98)
- Hopefully fixed Opinium Cores being confused about what tier they are, in AE2 etc (#85)
	- It was using the hashcodes of the itemstack objects, which were different per identical itemstack
- Fixed the Squid and Chicken Rings working while the grid is overloaded (#99)

# 1.11.0

### Changed

- Added an entity type tag `#excessive_utilities:death_generator_doom_blacklist` that stops the Death Generator from applying Doom (#87)
	- Contains `mekanism:robot` by default
- Items with the `#excessive_utilities:infinite_enchant_stacking` item tag now bypass the Anvil's "Too Expensive" mechanic (#86)

### Fixed

- Fixed Ineffable Glass behavior being incorrect (#83)
- Fixed certain capability checks crashing when passed in a null Direction
- Fixed the Ender Quarry losing its stored energy when reloaded (#75)
- Fixed Ender and Quantum Quarries leaking fake players and changing identity when reloaded (#76)
- Fixed the Ender Quarry beam remaining visible after its target was cleared (#77)
- Fixed right-clicking an Ender Quarry resetting its mining progress (#78)

# 1.10.0

### Changed

- Expanded the Ender Quarry blacklist to ignore crops, corals, more plants, snow, suspicious blocks, and budding amethyst (#71)
	- Basically stuff that you can see on the surface or stuff that is worse off when broken
- Made the block placed by the Ender Quarry configurable, defaulting to Dirt
- Added a config option for the World Hole Upgrade to remove blacklisted blocks without collecting their drops
	- Blocks in the new `#excessive_utilities:ender_quarry_world_hole_blacklist` tag are always preserved
- Transfer Nodes now reset their search after they finish inserting into an inventory, which can be disabled in the server config, using old behavior instead (#64)
- Added a client config option for the number of particles displayed by Transfer Nodes
- Screen labels (the text that says "QED" and "Inventory" etc) now use automatically-resizing backgrounds instead of being baked into the screen texture
- Cursed mobs now play sounds at a configurably lower pitch
- Moved a lot of inventory gatekeeping logic (speed upgrade slot can only take speed upgrades etc) to the Container rather than reimplementing it in the Slots and ItemHandlers

### Fixed

- Fixed Kaboomerang not creating explosions on impact (#41)
- Fixed Magical Boomerangs flying forever when they do not hit anything; their flight duration is now configurable and defaults to 3 seconds (#56)
- Fixed Speed Upgrades in generators not consuming Grid Power (#67)
- Fixed upgraded machines continuing to run while their Grid Power network was overloaded
- Fixed generators allowing any item in their Speed Upgrade slot and treating it as an upgrade (#65)
- Fixed an occasional crash due to client input being accessed before it's available (#74)
	- PR by aarmful
- Fixed the Ender Quarry sometimes stopping the marker search early (#73)
	- PR by aarmful
- The Ender Porcupine now uses a single delegating handler for items/fluids/energy each (#70)
	- Previously it would directly use the target's handler, which would get cached by other mods and not change when the Porcupine changes targets
- Fixed the Crusher showing as 0.50% instead of 50% etc
- Generators start generating FE the same tick they start burning fuel (#66)

# 1.9.0

### Added

- Added shared Grid Power groups
	- Grid owners can invite players to combine their GP generation and usage
	- Added commands to invite, accept, decline, leave, remove members, and list members
	- Players continue to own the blocks and items they place, even while sharing a grid

### Changed

- Added caves to the Depths (#45, #57)
- Replaced the enchantment-doubling item tag with `#excessive_utilities:infinite_enchant_stacking` (#60)
	- Tagged items can accept any enchantment from an Anvil, including incompatible enchantments
	- Enchantment levels combine using normal Anvil rules until reaching their maximum, after which enchanted books add their levels without enforcing a maximum
- Updated Kotlin from 2.1.21 to 2.4.10
- Added the Indexer Remote to the NYI tag, hiding it (#54)
- Added wiki documentation for public datapack tags and their default values

### Fixed

- Fixed Reinforced Watering Cans breaking when used by fake players (#52)
- Fixed the Ender Porcupine not being mineable with a pickaxe or dropping itself
- Fixed a Crusher recipe turning 1 Glowstone Dust into 4 Glowstone Dust, instead of 1 Glowstone block (#59)

# 1.8.0

### Added

- Pseudo Round-Robin Upgrade
	- It doesn't stop moving the Ping when it finds somewhere to put stuff
- Depth-First Search Upgrade
	- Every time the path forks, it searches all of one branch then jumps back to the fork, then searches all of the next branch, etc
- Breadth-First Search Upgrade
	- Every time the path forks, it searches all of them at the same time
- Ender Transmitter and Ender Receiver
	- Right click to set frequency
		- Can be private or public
	- Transmitter goes on Transfer Nodes and sends items/fluids/energy to any Retrieval Node with an Ender Receiver set to the same frequency

### Changed

- Improved code for Transfer Nodes

### Fixed

- Fixed Fluid Transfer Nodes using Creative Upgrade behavior by default
	- PR by Aiidoneus
- Fixed the Division Sigil ritual only working on day 1 of the world
	- PR by Aiidoneus
- Fixed the Mini Chest and Slightly Larger Chest not saving their contents (#46)
- Fixed the Golden Bag of Holding not properly saving items (#47)

# 1.7.1

### Fixed

- Compatibility with new Aaron

# 1.7.0

### Added

- The Depths dimension!
	- AKA the Deep Dark, but renamed
	- Uses Deepslate instead of Stone
	- Vanilla ores spawn more densely
	- Added some vanilla Deep Dark stuff to it as well
		- Veins of Sculk permeate the dimension
		- Ancient Cities can spawn rarely
- Kikoku
	- Deals 2 Soul Rending
		- Soul Rending is a new attribute that lowers the max health of anything you attack
		- Currently only used by the Kikoku, but since it's an Attribute, anything can use it
		- The Soul Rent attribute modifier on max health decreases over time
- The Tesseract
	- Replacing the Klein Bottle
	- The Klein Bottle was RWTema flexing his modeling abilities. I can't model, but I _can_ do fancy math
- Advancements!

### Changed

- When a Lasso is destroyed, it will release the held mob, similar to Shulker Boxes
- Added recipes for the Creative Builder's Wand and Creative Destruction Wand
- The Sound Muffler now prevents vibration events in a configurable radius
	- This means they protect you from the Warden and Sculk Sensors!
- Unstable Ingot recipes can now require if the ingot is stable or not
	- The Unstable Ingot Block and the two Creative Wands require it be stable
- Division Sigil recipes can now require if the Sigil is inverted or not
	- Unstable Nuggets require an inverted Sigil
- Which Angel Ring wing you have is now a Data Attachment
	- It was previously a packet that modified a static `Map<UUID, Type>` which is gross
- Items with the `#excessive_utilities:not_yet_implemented` now say it in the tooltip that they're NYI
- The Purging mob effect now causes vomit particles to spew forth
	- Can be disabled in the client config
- Mob Effects with the tag `#excessive_utilities:purging_blacklist` will not be removed by Purging
- Gave Bedrockium Ingots a recipe
- The distance between chunks chosen for new Last Millennium locations is now configurable
	- Defaults to 1024 chunks, was previously 16
- Having the Oily potion will increase incoming fire damage by a configurable amount, defaulting to 20%

### Fixed

- Lassos only try to pick up `Mob`s. Previously it would try to pick up any `LivingEntity`, including players
- Fixed a crash when looking at a Lasso's tooltip if the held mob does NOT have a custom name
- The Ender Quarry's beam renders while the EQ itself is off-screen now
- Spikes and the Ender Flux Crystal now properly change shape depending on direction
- The Manual Mill's item model now actually has the Redstone Gear on it

# 1.6.0

### Changed

- Accepted a Simplified Chinese translation from KronosXup
- Implemented the Inversion Ritual for the Division Sigil
- Code refactors to the Division Sigil activation as well
	- It only activates the Sigil of the person that killed the mob
- Overhauled Cursed Earth
	- Massive improvements to the code
	- Lights with Soul Fire instead of Fire
	- Lights on fire when exposed to sunlight (configurable)
	- Mobs now spawn as Cursed
		- Configurable boosts to damage and speed
		- They also render as near fully dark
		- Also added a command to set an entity to be Cursed or not
- Mobs spawned by the Resturbed Mob Spawner also now spawn Cursed
- Transfer Nodes now cache their shape, since building it was very slow
- Red Orchids now properly generate underground, on Redstone Ore
- Ender Lilies also now properly generate in the outer End islands
- Both now also drop more when mined with fortune
- Hopefully somewhat improved performance of the Quantum Quarry

### Fixed

- Fixed a crash where the Heating Coil would read the config before it's loaded (#30)
- Fixed the Reversing Hoe's conversion datamap not being actually registered
- Lassos now use `#c:capturing_not_supported` instead of a custom tag

# 1.5.0

### Changed

- Crusher recipes now have more options:
	- `ticks` for how many ticks the recipe takes (default 200)
	- `fe_per_tick` for how much FE the recipe consumes per tick (default 20)
- Enchanter recipes now use a SizedIngredient instead of an Ingredient and count
- Enchanter recipes also now have a required amount of Enchanting Power from nearby bookshelves
	- Bookshelves go in the same places they would for a vanilla Enchanting Table
	- All default recipes require an enchanting power of 15
		- Equivalent to 15 Bookshelves

### Fixed

- Fixed menus not having shift-click functionality
	- Please report any that are incorrect!
- Fixed the Crusher not having a menu (#25)
- Drums now properly display the color of their held fluid

# 1.4.0

### Changed

- Accepted a Japanese translation from taromaru6251!
- Accepted a PR from Saereth that significantly improves the functionality of Unstable Ingot explosions (#19)
- Accepted a PR from Saereth that gives Generators a FluidBar that shows how much fluid they have (#20, #21)
- The Golden and Cursed Lassos can no longer pick up mobs that are owned by other players
- The Lassos now tell you why they fail

### Fixed

- Accepted a PR from Saereth that fixes the Enchantment Generator not working (#14, #18)
- Fixed the later tiers of Opinium Core being super broken in JEI (#23)
- Added `doggytalents:dog` to the Lasso blacklist (#24)
- Lassos now say what entity is held in them (#22)
- Fixed Magical Snow Globe recipes requiring that all the biomes be visited instead of just 7 (#15)

# 1.3.1

### Fixed

- Added recipes for Swirling Glass and the Portal to the Last Millennium

# 1.3.0

### Changed

- The Ender Quarry can now mine block entities, picking up their contents (#10)
- Added the following to the block tag `#excessive_utilities:ender_quarry_blacklist` (#10)
	- Water
	- Lava
	- Grass Blocks
	- Tall/Short Grass
	- `#sand`
	- `#logs`
	- `#flowers`
	- `#replaceable_by_trees`
- Added a failsafe for leaving The Last Millennium if you don't have the return data in your persistent data

### Fixed

- Colored block recipes now output 7 instead of 1, to match the amount in the input (#9)
- Fixed the Ender Quarry placing a Dirt block where it starts (#10)
- Fixed the Cursed Lasso and Golden Lasso effectively being swapped in functionality (#12)

# 1.2.1

### Fixed

- Increased the min Aaron requirement

# 1.2.0

### Added

- Energy Transfer/Retrieval Nodes
- The Last Millennium

### Changed

- Demon Ingots etc now have a JEI info page about how to craft them
- Division Sigils can now be found in chests

# 1.1.1

### Changed

- Made Aaron's max version not explicit

# 1.1.0

### Added

- Athena-compatible blocks now have a tooltip if you don't have it installed (which can be disabled in the client config)

### Changed

- The Creative Harvest now displays what it's mimicking (#5)
- Redstone Lantern
	- No longer a variable-strength light source like I thought it was supposed to be, now it emits a variable-strength redstone signal (#7)
	- Updated model so it has the visible numbers (but it needs a new texture that doesn't look like a Lamp)
	- It makes a sound when it cycles
- New textures for the Generators and colored blocks
- Updated many recipes to use data component predicates
- Magical Snow Globe
	- Improved tooltip (#5)
	- Now it only requires visiting 7 of the biomes instead of all
- The Magnum Torch now gives off light (#4)
- Fixed the color of the Nether Star Generator's particles from white to "bistre"
- Generators can no longer accept energy from outside sources
- Generators now push energy into adjacent blocks
- When holding a Chandelier or Magnum Torch, it will render a box showing the area of effect

### Fixed

- Bedrockium Drum localized (#5)
- Ender Collector wasn't saving to NBT, and therefore also wasn't syncing its radius to client
- Fixed Quantum Quarry recipe requiring a Machine Block instead of a Magical Snow Globe

# 1.0.0

Initial release! Expect bugs, please report them at [the issue tracker](https://github.com/Berry-Club/Excessive-Utilities/issues)