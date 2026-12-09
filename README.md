# Excessive Utilities (1.21.1 NeoForge) — Comprehensive Fixes & Polish

This document explains **every fix and improvement** included in this branch (`fix/comprehensive-fixes-and-polish`, [PR #111](https://github.com/Berry-Club/Excessive-Utilities/pull/111)) compared to Excessive Utilities `1.12.0` (`c2231ea`), organized by **what it was like before**, **what we did**, and **what it does now**.

In total, this branch resolves **12 open GitHub issues** (`#106`, `#105`, `#104`, `#103`, `#91`, `#80`, `#79`, `#68`, `#39`, `#32`, `#11`, `#2`) and **30+ additional bugs** found during a full audit against original Extra Utilities 2, while preserving full save/world compatibility.

---

## Quick Issue Index

| GitHub Issue | Summary | Section |
| :--- | :--- | :--- |
| **#106** | Trash Cans, Trash Chests & Fluid Trash Cans had no filter GUI (and Fluid Trash Can ignored filters) | [Logistics & Trash Cans](#2-logistics-trash-cans-wireless-fe--ender-porcupine) |
| **#105** | Server save crash from machine output stacks overflowing past 99 | [Machines, Generators & Storage](#1-machines-generators--storage) |
| **#104** | Quantum Quarry blocks-mined counter lost precision above 16.7M | [Client, GUIs, JEI, Jade & Models](#4-client-rendering-sound-hud-guis-jei-jade--models) |
| **#103** | Severe server TPS lag from speed-upgraded generators | [Machines, Generators & Storage](#1-machines-generators--storage) |
| **#91** | Long machine/generator GUI titles overlapped top-right slots | [Client, GUIs, JEI, Jade & Models](#4-client-rendering-sound-hud-guis-jei-jade--models) |
| **#80** | Missing Jade tooltips for quarries, generators, GP blocks, cabinets, and drums | [Client, GUIs, JEI, Jade & Models](#4-client-rendering-sound-hud-guis-jei-jade--models) |
| **#79** | Ender Quarry gave no visual or chat indication when stalled on full output | [Gameplay, World, Loot & Quarries](#3-gameplay-world-loot-quarries-spikes-items--configtags) |
| **#68** | Division Sigil loot chances inverted (Mineshaft 4.5x Dungeon) + Stronghold modifiers swapped | [Gameplay, World, Loot & Quarries](#3-gameplay-world-loot-quarries-spikes-items--configtags) |
| **#39** | Fluid Filter GUI was too short; inventory label collided with toggle buttons | [Client, GUIs, JEI, Jade & Models](#4-client-rendering-sound-hud-guis-jei-jade--models) |
| **#32** | Spikes could not be enchanted or apply sword enchantments | [Gameplay, World, Loot & Quarries](#3-gameplay-world-loot-quarries-spikes-items--configtags) |
| **#11** | The Last Millennium villager took a job from the cauldron and did nothing useful | [Gameplay, World, Loot & Quarries](#3-gameplay-world-loot-quarries-spikes-items--configtags) |
| **#2** | Rainbow Stone could be crafted without an active Rainbow Generator | [Gameplay, World, Loot & Quarries](#3-gameplay-world-loot-quarries-spikes-items--configtags) |

---

## 1. Machines, Generators & Storage

### Machine Output Stack Overflow / World Save Crash (#105)
- **Before:** `CrusherBlockEntity`, `EnchanterBlockEntity`, `ResonatorBlockEntity`, and `SimpleMachineBlockEntity` (EU Furnace) returned cached recipes without re-checking whether the output slot still matched or had room, and ran multiple crafts inside a speed-upgrade loop without verifying input availability or `maxStackSize`. Output stacks could grow past `64` and `99` (e.g. `1213`), crashing Minecraft's chunk NBT serializer on save.
- **What we did:** Re-validated output item compatibility and `count + output.count <= maxStackSize` on every cache lookup and before every craft iteration across all four block entities, stopping and clamping progress cleanly if inputs run out or outputs are full.
- **Now:** Speed-upgraded Crushers, Enchanters, Resonators, and EU Furnaces cleanly pause when outputs hit their stack limit and can never create illegal oversized stacks or crash world saves.

### EU Furnace (`SimpleMachineBlockEntity`) Energy Consumption & Persistence
- **Before:** FE extraction ran inside the `while (progress >= recipeDuration)` completion loop instead of once per active tick, so smelting consumed ~100x less energy than intended. External FE changes also did not mark the block entity dirty.
- **What we did:** Moved FE consumption to per active processing tick, added `setChanged()` on energy receive/extract, and prevented 0-GP-cost machines from stopping during GP overload.
- **Now:** The EU Furnace consumes its configured FE/t accurately, persists stored energy properly across chunk reloads, and runs without GP upgrades even if your GP grid is overloaded.

### Generator TPS Lag (#103)
- **Before:** `GeneratorBlockEntity.serverTick()` ran a `for (i in 0 until speed)` loop (up to 65 iterations per tick) that called `setChanged()` twice per iteration (up to 130 chunk dirty + comparator updates per tick per generator), polled all 6 adjacent sides in `pushOutEnergy()` even when empty, failed to mark dirty on external FE extraction, waited up to 20 ticks to register on the Rainbow network, and halted even with 0 GP usage when the grid was overloaded.
- **What we did:** Replaced the per-tick inner loop with a single batched calculation across `speed` ticks, called `setChanged()` at most once per tick when state actually changes, skipped `pushOutEnergy()` when stored FE is `0`, added `setChanged()` on external extraction, registered on `onLoad()`, and guarded overload checks with `getGpUsage() > 0.0`.
- **Now:** Speed-upgraded generator arrays (including full 16-generator Rainbow Generator setups) use a tiny fraction of the tick time, persist energy reliably, and no longer stall when running without GP upgrades.

### Culinary, Potion, Disenchantment & Overclocked Generator Edge Cases
- **Before:**
  - `CulinaryGeneratorBlockEntity` accepted 0-nutrition or 0-saturation food items, producing 0 burn ticks and permanently clogging the fuel slot.
  - `PotionGeneratorBlockEntity` computed `4.0.pow(steps)` with no cap, overflowing `Int` into negative energy/duration on cyclic modded brewing chains.
  - `DisenchantmentGeneratorBlockEntity` could divide by zero if a modded enchantment had `maxLevel == 0` or `weight == 0`, or overflow `Int` on very high-level enchantments.
  - `FurnaceFuelGeneratorBlockEntity` (Overclocked mode) multiplied `fePerTick * burnTime` in 32-bit `Int`, overflowing on huge modded fuel values.
- **What we did:** Rejected 0-value foods in `isValidInput`, clamped brewing step depth & tracked visited potions, guarded zero denominators and promoted arithmetic to `Long` with safe clamping to `Int.MAX_VALUE`.
- **Now:** All four specialized generators handle vanilla and extreme modded items safely without slot clogs, crashes, or negative FE overflows.

### Mechanical Miner & Mechanical Interactor
- **Before:** Mechanical Interactors stopped during GP overload even with 0 speed upgrades (0 GP usage), and `MechanicalMinerBlockEntity` left items sitting in its fake player's hand/inventory.
- **What we did:** Added the `getGpUsage() > 0.0` guard on overload checks and ensured `MechanicalMinerBlockEntity` clears its fake player's held tool slot and drains any picked-up items from the fake player's inventory.
- **Now:** Un-upgraded Mechanical Users/Miners keep running during GP overload, and Mechanical Miners no longer leak items into fake-player inventories.

### Peaceful Table Freeze, Armor Typo & Unsaved Sword Damage
- **Before:** If calculated `effectiveDamage <= 0`, `PeacefulTableBlockEntity` looped up to billions of times (freezing the server). Its armor reduction cap had a typo (`8.0` instead of `80.0`), and damaging a sword inside an adjacent chest mutated the `ItemStack` without marking the chest dirty.
- **What we did:** Guarded `effectiveDamage <= 0`, corrected the armor cap to `80.0`, and marked the adjacent container dirty (`setChanged()`) whenever sword durability changes.
- **Now:** Peaceful Tables cannot freeze the server on high-armor mobs, calculate armor mitigation properly, and save sword durability reliably across restarts.

### Filing Cabinet $O(N^2)$ Pipe/Hopper Scan Lag
- **Before:** `FilingCabinetBlockEntity`'s `IItemHandler.getSlots()` always reported `4096` (or max capacity), and `getStackInSlot(slot)` scanned `storedEntries.entries.elementAtOrNull(slot)` in $O(N)$, creating $O(N^2)$ lag spikes every time hoppers, pipes, or AE2/RS buses inspected the cabinet.
- **What we did:** Changed `getSlots()` to `minOf(storedEntries.size + 1, getMaxAmount())` (all occupied unique entries plus one empty slot for insertion).
- **Now:** Hoppers, pipes, and storage networks scan Filing Cabinets in near-constant time with zero stutter while still allowing new item insertions.

### Creative Drum Infinite Supply & Drum Item Tint
- **Before:** The Creative Drum drained empty like a giant finite tank instead of providing an infinite fluid supply (EU2 parity), and `DrumBlockEntity.getItemStackColor()` tinted all model layers instead of checking `tintIndex == 1`.
- **What we did:** Made Creative Drum `fill()` lock in a fluid (and accept matching fluid infinitely) and `drain()` return requested copies without depleting; added `if (tintIndex != 1) return 0xFFFFFFFF.toInt()` to `getItemStackColor()`.
- **Now:** Once seeded with a fluid, the Creative Drum acts as a true infinite fluid source/sink, and Drum item icons only tint their fluid indicator layer.

---

## 2. Logistics, Trash Cans, Wireless FE & Ender Porcupine

### Trash Can, Trash Chest & Fluid Trash Can Filter GUIs (#106)
- **Before:** Right-clicking a Trash Can or Trash Chest opened a vanilla `ChestMenu` with no filter slot (`//TODO`). Right-clicking a Fluid Trash Can did nothing (`createMenu` returned `null`), its `fill()` method unconditionally voided every fluid without calling `passesFilter()`, and breaking any Trash Can did not drop its inserted filter.
- **What we did:** Added dedicated `TrashCanMenu`, `TrashCanScreen`, `FluidTrashCanMenu`, `FluidTrashCanScreen`, `ModMenuTypes` registrations, and custom `trash_can.png` / `trash_chest.png` GUI textures; enforced `passesFilter(resource)` inside `FluidTrashCanBlockEntity.fill()`; dropped `filterContainer` contents on block break in `TrashCanBlock`.
- **Now:** Right-clicking a Trash Can, Trash Chest, or Fluid Trash Can opens a dedicated GUI with an Item/Fluid Filter slot; Fluid Trash Cans only void fluids matching their filter; breaking a Trash Can safely drops the filter item.

### Item, Fluid & Energy Transfer Nodes
- **Before:**
  - **Item Duplication:** `ItemTransferNodeBlockEntity.pushIntoPingPos()` / `pushIntoParent()` passed the stale un-shrunk `stackInBuffer` to subsequent adjacent inventories after partial insertion into the first one, duplicating items. `tryCraftRecipe()` also forced `copyWithCount(64)` (illegal stacks for unstackables) and skipped `passesFilter()`.
  - **Energy Voiding:** `EnergyTransferNodeBlockEntity.pullFromPingPos()` did not decrement `amountToExtract` across multiple adjacent generators (voiding energy), and `pushIntoParent()` set `didWorkThisTick = true` even when `0` FE moved.
  - **Fluid Filter Leak & Missing Sync:** `FluidTransferNodeBlockEntity` had a dead `ItemFilterItem` check, ran a double filter check on execute, doubled buffered fluid in `tryCraftRecipe()`, skipped filter checks in `pullFromParent()`, and never synced its fluid tank to clients (`//TODO`).
  - **Missing GUI Data & Packet Spam:** `ItemTransferNodeMenu` and `FluidTransferNodeMenu` forgot `addDataSlots(...)` (so Ping XYZ never updated), none of the 3 node screens showed Ping XYZ, `FluidTransferNodeScreen` had no `FluidBar`, and speed-upgraded nodes sent up to 4 particle packets per tick per node.
- **What we did:** Fixed stack shrinking/tracking on item pushes, respected `maxStackSize` and filters in autocrafting, tracked remaining energy/fluid properly, synced the Fluid Transfer Node buffer tank and added `FluidBar` at `(81, 26)`, added missing `addDataSlots`, rendered Ping XYZ on all 3 node screens, and capped particle packets to at most 1 per tick.
- **Now:** Transfer Nodes move items, fluids, and FE accurately without dupes, leaks, voiding, or network packet storms, and their GUIs show live Ping coordinates and fluid tank levels.

### Wireless FE Transmitters & Batteries
- **Before:** `WirelessFeTransmitterBlockEntity` scanned a 9x9x9 cube every second calling `getBlockState` + `getCapability` 7 times on every air block (5,103 lookups/sec per transmitter), never checked `isOverloaded()`, cached stale `IEnergyStorage` references across block removals/unloads, and `WirelessFeBatteryBlockEntity` never called `setChanged()` on FE changes.
- **What we did:** Skipped air and non-block-entity positions during the scan, enforced `isOverloaded()`, guarded self-position and unloaded/removed targets in `WirelessFeNetwork`, and called `setChanged()` when battery energy changes.
- **Now:** Wireless FE transmitters use minimal TPS, respect GP overload, never leak references to unloaded chunks, and batteries save their stored FE reliably.

### Ender Porcupine (OOM Crash, GP Drain & GUI)
- **Before:** `EnderPorcupineBlock` did not extend `GpDrainBlock`, never stored `ownerUuid`, had no server ticker, and never checked GP overload. `EnderPorcupineMenu` had no offset bounds check, allowing players to click indefinitely until `BlockPos.betweenClosed` crashed the server with OutOfMemoryError. `(gameTime / step).toInt() % volume` crashed with negative modulo after `Int.MAX_VALUE` ticks, self-position wasn't guarded, and 2-digit negative numbers overlapped horizontally in the GUI.
- **What we did:** Extended `GpDrainBlock`, enforced `isOverloaded()`, clamped offsets to `[-16, 16]`, switched modulo to `Math.floorMod`, guarded `targetPos == blockPos`, and widened the GUI numeric columns.
- **Now:** The Ender Porcupine properly consumes GP, pauses when overloaded, cannot cause remote OOM or index crashes, and displays negative coordinates cleanly in its GUI.

### Ender Collector & Quantum Quarry Actuator
- **Before:** `EnderCollectorBlockEntity.loadAdditional()` reset radius to `0.0` if NBT lacked the key and triggered `setChanged()` during chunk load. `QuantumQuarryActuatorBlockEntity` lacked guards against pointing at itself or non-`QuantumQuarryBlockEntity` targets.
- **What we did:** Guarded missing NBT radius with clamping and no load-time `setChanged()`, and added `quarryPos != blockPos` + target type checks in `QuantumQuarryActuatorBlockEntity`.
- **Now:** Ender Collectors load cleanly without dirtying chunks or losing default radius, and Quantum Quarry Actuators cannot infinitely recurse.

---

## 3. Gameplay, World, Loot, Quarries, Spikes, Items & Config/Tags

### Redstone Clock (Inverted Logic)
- **Before:** `RedstoneClockBlock` checked `if (!powered) return`, so it stayed completely off by default and only pulsed while receiving a redstone signal — the exact opposite of Extra Utilities 1/2.
- **What we did:** Inverted the signal condition so it schedules pulses when unpowered and stops when powered by an external signal.
- **Now:** Placing a Redstone Clock immediately pulses every 20 ticks, and applying a redstone signal (like a Lever) pauses it.

### Heating Coil (Infinite Free Fuel Exploit)
- **Before:** `HeatingCoilItem` built its `ComponentEnergyStorage` with `maxExtract = 0`, so `burnInFuelSlot()` calling `capability.extractEnergy(...)` always returned `0` and burned infinitely without consuming any FE. Its tooltip also read `ServerConfig` without checking `isLoaded`.
- **What we did:** Deducted fuel cost directly from `ModDataComponents.ENERGY` in `burnInFuelSlot()`, checked `ServerConfig.CONFIG_SPEC.isLoaded` in tooltips, and clamped tint color calculation.
- **Now:** The Heating Coil properly consumes stored FE when smelting in furnaces and displays safe tooltips even before server configs sync.

### Rainbow Stone Requires Active Rainbow Generator (#2)
- **Before:** Anyone could resonate Stoneburnt into Rainbow Stone in a Resonator without ever building or running a Rainbow Generator.
- **What we did:** Added an optional backwards-compatible `requires_rainbow_generator` boolean to `ResonatorRecipe` / `ResonatorRecipeBuilder` (set to `true` on `rainbow_stone.json`), checked `PlayerGeneratorNetwork.hasActiveRainbowGenerator()` in `ResonatorBlockEntity`, and displayed `"Requires active Rainbow Generator"` in `ResonatorJeiCategory`.
- **Now:** Crafting Rainbow Stone requires an active Rainbow Generator on your network (matching EU2), while custom/existing Resonator recipes continue working seamlessly.

### The Last Millennium Villager (#11)
- **Before:** `"The Last Villager"` spawned in The Last Millennium immediately claimed the nearby cauldron as a Leatherworker job site and offered no special utility.
- **What we did:** Added `LastMillenniumHandler.tickLastVillager()` hooked into `CommonEvents` that locks `"The Last Villager"` to `VillagerProfession.NITWIT`, clears `JOB_SITE` / `POTENTIAL_JOB_SITE` brain memories, marks him persistent, and drops an Emerald every 5 minutes (self-healing existing worlds too).
- **Now:** The Last Villager stays a persistent Nitwit (never turning into a Leatherworker) and periodically gifts Emeralds in both newly generated and existing TLM dimensions.

### Enchantable Spikes (#32)
- **Before:** Spikes had no `BlockEntity`, could not be enchanted on an Anvil, and ignored all weapon enchantments.
- **What we did:** Added `SpikeBlockEntity` storing `minecraft:enchantments`, tagged all 7 Spike tiers under `#minecraft:enchantable/sword`, `sharp_weapon`, `weapon`, and `fire_aspect`, updated all 7 spike block loot tables (`ModBlockLootTablesSubProvider` + generated JSONs) to copy `minecraft:enchantments` on break, and applied stored enchantments during spike attacks via `EnchantmentHelper.modifyDamage` and `doPostAttackEffectsWithItemSource`.
- **Now:** You can enchant Spikes on an Anvil with Sharpness, Smite, Bane of Arthropods, Fire Aspect, Knockback, Looting, etc.; they apply those enchantments when hurting mobs and keep their enchantments when broken and picked up.

### Ender Quarry Visual Status & Stall Indicator (#79)
- **Before:** When an Ender Quarry's internal 27-slot buffer filled up, it silently paused with no visual change, even though `side_on`, `side_finished`, and `top_on` textures already existed in the mod's assets.
- **What we did:** Added a `STATE` blockstate property (`IDLE`, `ACTIVE`, `STALLED`, `FINISHED`) to `EnderQuarryBlock`, generated `ender_quarry_{on,stalled,finished}.json` models and updated `blockstates/ender_quarry.json`, tracked `StatusReason` in `EnderQuarryBlockEntity` (plus `setChanged()` on energy changes), and updated right-click chat status to show state, target coords, buffered items, and upgrades.
- **Now:** You can tell at a glance whether an Ender Quarry is Idle, Active, Stalled (output full), or Finished from its block texture, right-click message, or Jade tooltip.

### Resonating Redstone Crystal 0% Drop Fix & Division Sigil Loot Rebalance (#68)
- **Before:**
  - `resonating_crystal_from_redstone_ore.json` listed `REDSTONE_ORE` and `DEEPSLATE_REDSTONE_ORE` as sibling AND conditions, making it impossible for any block to match both (0% drop chance!).
  - Division Sigil loot tables had Mineshaft (`4.5%`) at 4.5x Dungeon (`1%`), and `ModGlobalLootModifierProvider` had Stronghold Corridor and Stronghold Crossing swapped.
- **What we did:** Wrapped the two Redstone Ore block checks in `AnyOfCondition`, fixed the swapped Stronghold modifiers, and rebalanced Division Sigil chances (Dungeon `8%`, Desert Temple `5%`, Stronghold Corridor/Crossing `4%`, Mineshaft `1.5%`) in both datagen providers and generated JSONs.
- **Now:** Mining Redstone Ore / Deepslate Redstone Ore actually drops Resonating Redstone Crystals, and Division Sigils spawn at well-balanced dungeon/structure rates.

### Entity Lasso, Watering Can, Anvil Stacking, Config & Tags
- **Before:**
  - `EntityLassoItem.useOn()` ran on both client and server (spawning ghost client entities & desyncing data) and used crashing `ResourceLocation.parse`.
  - `WateringCanItem` called `randomTick` on non-randomly-ticking blocks, had an off-by-one `<=` fill check, and read `ServerConfig` unsafely in tooltips.
  - `CommonEvents.onAnvilUpdate()` allowed empty enchanted books, ignored item renames, and calculated XP cost past Minecraft's 255 enchantment cap.
  - `ServerConfig.tlmChunkDistance` defaulted to `1024` outside its own range `2..100` (causing NeoForge warnings and clamping).
  - Tags had typos: `ItemTags.PLANKS` listed `MAGICAL_WOOD` instead of `MAGICAL_PLANKS`, `ATHENA_COMPATIBLE` used the `curios:` namespace instead of `excessive_utilities:`, `GLASS_BRICKS` was missing from `MINEABLE_WITH_PICKAXE` / `GLASS_BLOCKS`, `PAINTBRUSH_WOOLS` had duplicates, and GP HUD tags missed entries.
- **What we did:** Fixed every single one of those guards, ranges, datagen providers, and generated tag JSONs.
- **Now:** Lassos release mobs cleanly without ghosts, Watering Cans only tick valid blocks, Anvil infinite stacking preserves renames and ignores empty books, `ServerConfig` loads with zero range warnings, and all item/block tags resolve cleanly.

---

## 4. Client Rendering, Sound, HUD, GUIs, JEI, Jade & Models

### Block Entity & Entity Renderers (`EnderQuarryBER`, `FlatTransferNodeEntityRenderer`, `EnderCollectorBER`, `EnderPorcupineBER`, `AngelWingRenderer`)
- **Before:**
  - `EnderQuarryBER` drew up to 384 separate 1-block beacon beams per frame, returned `AABB.INFINITE`, `shouldRenderOffScreen = true`, and `getViewDistance = Int.MAX_VALUE`.
  - `FlatTransferNodeEntityRenderer` hardcoded `0xFFFFFF` lighting instead of world `packedLight` (wrong shading/fullbright artifacts).
  - `EnderCollectorBER` and `EnderPorcupineBER` used the default 1x1x1 bounding box, so range wireframes disappeared the moment the block left the camera frustum.
  - `AngelWingRenderer` computed `cos(ageInTicks / speed)`, causing wings to snap abruptly to a random angle whenever taking off or landing.
- **What we did:** Rendered a single continuous beacon beam with a bounded AABB and 256-block view distance; passed `packedLight` to `FlatTransferNodeEntityRenderer`; overrode `getRenderBoundingBox()` on `EnderCollectorBER` and `EnderPorcupineBER`; smoothly accumulated per-entity flap phase and lerped amplitude in `AngelWingRenderer`.
- **Now:** Quarry beams render in 1 draw call instead of hundreds, flat nodes match world lighting, range overlays stay visible while walking around them, and Angel Wings transition smoothly between ground and flight.

### Sound Muffler Global Sound Bug
- **Before:** `SoundMufflerBlockEntity.handleSoundSourceEvent()` muted any sound whose coordinates fell within radius — including UI clicks, background music, and global/boss sounds which Minecraft plays at `(0, 0, 0)`, silently muting all menus/music if a Sound Muffler was placed near world origin.
- **What we did:** Skipped sounds where `sound.isRelative || sound.attenuation == SoundInstance.Attenuation.NONE`.
- **Now:** Sound Mufflers only silence actual in-world positional sounds, never UI buttons, music, or global audio.

### HUD & Widget Clamping (`EnergyBar`, `ProgressArrow`, `RingRechargeGuiRenderer`)
- **Before:** `EnergyBar` and `ProgressArrow` could divide by zero (`NaN`/`Infinity`) and blit negative or overflowing heights/widths. `RingRechargeGuiRenderer` picked the first ring in the inventory even if it was full (hiding an actively recharging second ring in inventory or Curios) and multiplied by `183` instead of `182`.
- **What we did:** Added finite/range clamping (`[0f, 1f]`) and `> 0` blit guards to `EnergyBar` and `ProgressArrow`, checked `ServerConfig.CONFIG_SPEC.isLoaded`, preferred an actively recharging ring across inventory + Curios, and clamped `progressWidth` to `0..182`.
- **Now:** Progress bars, energy bars, and ring recharge HUD bars never glitch, overflow, or hide active ring recharge progress.

### Fluid Filter UI (#39), Item+Fluid Generator Slot Overlap, Menu Labels (#91) & Quantum Quarry Counter (#104)
- **Before:**
  - `FluidFilterScreen` was `176x223` (`addSlots(141)`), causing the `Inventory` label (`y=124`) to overlap the toggle buttons (`y=110..130`) (#39).
  - `ItemFluidGeneratorMenu` placed the item input slot at `x=68, y=46` — right on top of the fluid tank (`x=69, y=40`) instead of inside the drawn slot box at `x=47, y=46`.
  - Long GUI titles like `Disenchantment Generator` and `Heated Redstone Generator` extended into the top-right upgrade slot (`x=153, y=5`), `EnderFrequencyScreen` used plain label styling, and generator screens didn't display remaining burn time (#91).
  - `QuantumQuarryScreen` added `amountMined + progress` as 32-bit `Float`, losing decimal precision past 1M and skipping odd integers past 16,777,216 (#104).
- **What we did:** Extended `fluid_filter.png` to `176x241` and aligned `FluidFilterMenu` to `addSlots(159)`; moved `ItemFluidGeneratorMenu`'s input slot to `x=47, y=46`; added `maxTitleWidth` ellipsis truncation to `ExcessiveUtilitiesScreen` across all 12 screens with top-right slots; displayed remaining burn time on generator screens; used `TEAL_LABEL` on `EnderFrequencyScreen`; switched `QuantumQuarryScreen` formatting to 64-bit `Double`.
- **Now:** Every GUI aligns cleanly with zero overlapping buttons, slots, or labels, generators show live burn time, and the Quantum Quarry counter stays exact far beyond 16.7 million blocks.

### JEI Click Areas & Recipe Transfer Handlers
- **Before:** `ModJeiPlugin` registered recipe categories and catalysts, but did not implement `registerGuiHandlers()` (clicking progress arrows didn't open JEI recipes) or `registerRecipeTransferHandlers()` (the JEI `+` autofill button didn't work in any machine).
- **What we did:** Registered `addRecipeClickArea` and `addRecipeTransferHandler` for the QED, Enchanter, Crusher, Resonator, and EU Furnace — mapped accurately to `MenuWithInventory`'s slot layout (`0..35` player inventory, `36+` machine slots).
- **Now:** Clicking any machine's progress arrow opens its JEI recipes, and clicking JEI's `+` button cleanly transfers recipe ingredients straight into the machine.

### Optional Jade Tooltips Integration (#80)
- **Before:** Excessive Utilities had no Jade integration, leaving quarry status, Rainbow Generator network progress, Resonator progress/overload, GP generation, Filing Cabinet counts, and Creative Drum infinite status invisible when looking at blocks.
- **What we did:** Added `compileOnly "maven.modrinth:jade:15.10.6+neoforge"` and created `@WailaPlugin` `ModJadePlugin` with server-synced tooltips and localized config toggles for Ender Quarry, Quantum Quarry, Generators (including Rainbow Network `X / 16 active`), Resonator, GP Sources, Filing Cabinets, and Creative Drum.
- **Now:** When Jade is installed, looking at Excessive Utilities machines shows live, color-coded status, coordinates, upgrades, GP/FE output, and storage details (while remaining 100% optional when Jade is not installed).

### Block & Item Model Fixes
- **Before:** `models/item/transfer_pipe.json` had a self-referencing `"parent": "excessive_utilities:item/transfer_pipe"` loop (caused by calling `simpleBlockItem` on an already-named item model in `ModBlockStateProvider`), `models/block/spike.json` had an invalid `textures/` prefix in texture paths, `models/block/mini_chest.json` had a `//TODO` for its missing 3D front latch, and `blockstates/reinforced_glass.json` had no fallback block model.
- **What we did:** Fixed both `ModBlockStateProvider` and the generated JSONs: broke the `transfer_pipe` parent loop, fixed `spike.json` paths to `excessive_utilities:block/spike/iron/...`, added a 3D iron front latch to `mini_chest.json`, and added fallback `models/block/reinforced_glass.json`.
- **Now:** Zero missing-model / cyclic-parent log errors on startup, and Mini Chests feature a proper 3D chest latch.

---

## 5. Oracle Index In-Game Guide Book & Translations

- **Before:** Opening the Excessive Utilities guide book in Oracle Index showed an untranslated sidebar header (`oracle_index.title.excessive_utilities`), broken navigation links (`ores`, `advanced_filing_cabinet.mdx`, typo `flat_transfer_nodes.mdx`, missing `spikes.mdx`), 27 broken frontmatter `icon:` paths (`item/...` and `mob_effect/...`), nested `infobox:` YAML blocks that broke CommonMark's flat frontmatter parser, 80–224 icon walls above Compressed/Colored Blocks text, 24 broken internal wiki links, 158 raw `<PrefabObtaining/>` & 72 raw `<ProjectRecipe/>` tags rendered as blank/broken text, 42 stub pages, missing Getting Started / Machine Block / Pipe Wrench pages, and 8 factual/typo mismatches.
- **What we did:**
  - Translated `oracle_index.title.excessive_utilities` (plus all new Jade and Rainbow Stone keys) in `ModMenuLang.kt` and `en_us.json`.
  - Fixed all `_meta.json` navigation entries, 27 icon paths, nested `infobox:` YAML blocks, 24 broken links, and factual typos.
  - Moved large variant lists on Compressed Blocks and Colored Blocks to `related_items` so `[ALT]` tooltips still work on every variant without flooding page headers.
  - Replaced unsupported Sinytra web tags with valid single-line Oracle Index `<CraftingRecipe ... />` 3x3 recipe grids (resolving tags to concrete item IDs so Oracle Index never crashes).
  - Completed all 42 stub pages, added the 3 missing pages, and updated Trash Cans, Spikes, Ender Quarry, Rainbow Stone, and Redstone Clock docs to match the fixed mechanics.
- **Now:** Every single one of the 208 pages in the in-game Oracle Index book loads cleanly with working icons, links, 3x3 crafting recipes, and accurate documentation.

---

## Verification

- **Gradle Build:** `./gradlew build --no-daemon` completes cleanly (`BUILD SUCCESSFUL`).
- **JSON Validation:** All `4,380` JSON files packaged inside the built JAR parse with `0` errors.
- **Oracle Index Parser Validation:** All `208` MDX pages, `25` `_meta.json` files, and `201` `<CraftingRecipe>` widgets extracted from the compiled JAR verified with Oracle Index 1.4.1's `CommonMark` + `YamlFrontMatter` + `Jsoup` parser (`errors = 0`).
