package dev.aaronhowser.mods.excessive_utilities.block_entity

import com.mojang.authlib.GameProfile
import dev.aaronhowser.mods.aaron.block_entity.SyncingBlockEntity
import dev.aaronhowser.mods.aaron.container.ContainerContainer
import dev.aaronhowser.mods.aaron.container.ExtractOnlyInvWrapper
import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.loadEnergy
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.saveEnergy
import dev.aaronhowser.mods.aaron.misc.ItemCatcher
import dev.aaronhowser.mods.excessive_utilities.block.EnderQuarryBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.EnderQuarryUpgradeType
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.MachineWithBuffer
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModBlockTagsProvider
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.HolderLookup
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.LongArrayTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.tags.BlockTags
import net.minecraft.util.Mth
import net.minecraft.util.StringRepresentable
import net.minecraft.world.ContainerHelper
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.FenceBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.loot.LootParams
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.neoforged.neoforge.capabilities.BlockCapabilityCache
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.common.util.FakePlayer
import net.neoforged.neoforge.common.util.FakePlayerFactory
import net.neoforged.neoforge.energy.EnergyStorage
import net.neoforged.neoforge.energy.IEnergyStorage
import net.neoforged.neoforge.items.IItemHandler
import java.lang.ref.WeakReference
import java.util.*

//TODO:
// Block States for inactive, active, and finished
// Make sure it works while the markers are unloaded, and make it load the chunk the target is in
class EnderQuarryBlockEntity(
	pos: BlockPos,
	state: BlockState
) : SyncingBlockEntity(ModBlockEntityTypes.ENDER_QUARRY.get(), pos, state), ContainerContainer, MachineWithBuffer {

	override val syncImmediately: Boolean = true

	private val energyStorage: EnergyStorage = object : EnergyStorage(1_000_000) {
		override fun receiveEnergy(toReceive: Int, simulate: Boolean): Int {
			val received = super.receiveEnergy(toReceive, simulate)
			if (!simulate && received > 0) setChanged()
			return received
		}

		override fun extractEnergy(toExtract: Int, simulate: Boolean): Int {
			val extracted = super.extractEnergy(toExtract, simulate)
			if (!simulate && extracted > 0) setChanged()
			return extracted
		}
	}
	private val bufferContainer: ImprovedSimpleContainer = ImprovedSimpleContainer(this, 27)
	private val bufferItemHandler: ExtractOnlyInvWrapper = ExtractOnlyInvWrapper(bufferContainer)

	fun getStoredEnergy(): Int = energyStorage.energyStored
	fun getMaxEnergy(): Int = energyStorage.maxEnergyStored
	fun getBufferedItemCount(): Int = bufferContainer.items.sumOf { it.count }
	fun isOutputStalled(): Boolean = !bufferContainer.isEmpty

	var lastStatusReason: StatusReason = StatusReason.NO_BOUNDARY
		private set

	fun getStatusSummary(): String = when (lastStatusReason) {
		StatusReason.ACTIVE -> "Active"
		StatusReason.STALLED_OUTPUT -> "Stalled (Output Full)"
		StatusReason.FINISHED -> "Finished"
		StatusReason.REDSTONE_PAUSED -> "Paused (Redstone Signal)"
		StatusReason.LOW_ENERGY -> "Idle (Not Enough Energy)"
		StatusReason.NO_BOUNDARY -> "Idle (No Boundary Set)"
	}

	enum class StatusReason(val id: String) {
		ACTIVE("active"),
		STALLED_OUTPUT("stalled_output"),
		FINISHED("finished"),
		REDSTONE_PAUSED("redstone_paused"),
		LOW_ENERGY("low_energy"),
		NO_BOUNDARY("no_boundary")
	}

	override fun getContainers(): List<ImprovedSimpleContainer> = listOf(bufferContainer)

	override fun clearContent() {
		super.clearContent()
		energyStorage.extractEnergy(energyStorage.energyStored, false)
	}

	private var fakePlayer: WeakReference<FakePlayer>? = null
	private var fakePlayerUuid = UUID.randomUUID()

	private val upgradePositions: MutableSet<BlockPos> = mutableSetOf()
	fun addUpgrade(upgradeBe: EnderQuarryUpgradeBlockEntity): Boolean {
		if (upgradeBe.blockPos in upgradePositions) return true

		val currentUpgrades = getUpgrades()
		val newUpgradeType = upgradeBe.upgradeType
		for (upgrade in currentUpgrades) {
			if (upgrade == newUpgradeType) return false
			if (upgrade in newUpgradeType.getIncompatibleUpgrades()) return false
		}

		upgradePositions.add(upgradeBe.blockPos)
		setChanged()
		return true
	}

	var boundaryType: BoundaryType? = null
		private set(value) {
			if (field == value) return

			field = value
			setChanged()
		}

	/**
	 * The exclusive minimum position of the mining area.
	 */
	var minBoundary: BlockPos? = null
		private set

	/**
	 * The exclusive maximum position of the mining area.
	 */
	var maxBoundary: BlockPos? = null
		private set

	/**
	 * The current target position that the Quarry is trying to mine.
	 * It will always stay less than the max boundary and more than the min boundary.
	 */
	var targetPos: BlockPos? = null
		private set(value) {
			if (field == value) return

			field = value
			setChanged()
		}

	fun getUpgrades(removeInvalid: Boolean = true): Set<EnderQuarryUpgradeType> {
		val level = level ?: return emptySet()
		val upgrades = mutableSetOf<EnderQuarryUpgradeType>()

		val iterator = upgradePositions.iterator()
		while (iterator.hasNext()) {
			val pos = iterator.next()
			if (!level.isLoaded(pos)) continue

			val be = level.getBlockEntity(pos)
			if (be is EnderQuarryUpgradeBlockEntity && be.getQuarryPos() == blockPos) {
				upgrades.add(be.upgradeType)
			} else if (removeInvalid) {
				iterator.remove()
				setChanged()
			}
		}

		return upgrades
	}

	private fun serverTick(level: ServerLevel) {
		if (fakePlayer?.get() == null) {
			initFakePlayer()
		}

		pushOutItems(level, bufferContainer, bufferItemHandler)
		if (!bufferContainer.isEmpty) {
			updateStatus(level, StatusReason.STALLED_OUTPUT)
			return
		}

		progressMine(level)
	}

	private fun updateStatus(level: ServerLevel, reason: StatusReason) {
		lastStatusReason = reason
		val visualState = when (reason) {
			StatusReason.ACTIVE -> EnderQuarryBlock.QuarryState.ACTIVE
			StatusReason.STALLED_OUTPUT -> EnderQuarryBlock.QuarryState.STALLED
			StatusReason.FINISHED -> EnderQuarryBlock.QuarryState.FINISHED
			else -> EnderQuarryBlock.QuarryState.IDLE
		}

		if (blockState.getValue(EnderQuarryBlock.STATE) != visualState) {
			level.setBlockAndUpdate(blockPos, blockState.setValue(EnderQuarryBlock.STATE, visualState))
		}
	}

	private var adjacentItemHandlerCaches: List<BlockCapabilityCache<IItemHandler, Direction?>>? = null

	private fun getAdjacentItemHandlerCaches(level: ServerLevel): List<BlockCapabilityCache<IItemHandler, Direction?>> {
		val existing = adjacentItemHandlerCaches
		if (existing != null) return existing

		val caches = Direction.entries.map { direction ->
			BlockCapabilityCache.create(
				Capabilities.ItemHandler.BLOCK,
				level,
				blockPos.relative(direction),
				direction.opposite
			)
		}

		adjacentItemHandlerCaches = caches
		return caches
	}

	override fun collectReceivingItemHandlers(level: ServerLevel): Collection<IItemHandler> {
		val adjacentItemHandlers = mutableSetOf<IItemHandler>()

		for (cache in getAdjacentItemHandlerCaches(level)) {
			val itemHandler = cache.capability
			if (itemHandler != null) adjacentItemHandlers.add(itemHandler)
		}

		return adjacentItemHandlers
	}

	private var progressThroughBlock = 0.0
	private var feProgress = 0.0

	private fun progressMine(level: ServerLevel) {
		if (level.hasNeighborSignal(blockPos)) {
			updateStatus(level, StatusReason.REDSTONE_PAUSED)
			return
		}

		if (confirmTarget(level) == null) {
			if (minBoundary != null && maxBoundary != null) {
				updateStatus(level, StatusReason.FINISHED)
			} else {
				updateStatus(level, StatusReason.NO_BOUNDARY)
			}
			return
		}

		val upgrades = getUpgrades()
		var fePerBlock = ServerConfig.CONFIG.enderQuarryFePerBlock.get()
		for (upgrade in upgrades) {
			fePerBlock *= upgrade.feMultiplierGetter.asDouble
		}

		if (energyStorage.energyStored < fePerBlock) {
			updateStatus(level, StatusReason.LOW_ENERGY)
			return
		}

		var blocksPerTick = ServerConfig.CONFIG.enderQuarryBlocksPerTick.get()

		when {
			EnderQuarryUpgradeType.SPEED_ONE in upgrades -> blocksPerTick *= ServerConfig.CONFIG.eqSpeedOneSpeedMultiplier.get()
			EnderQuarryUpgradeType.SPEED_TWO in upgrades -> blocksPerTick *= ServerConfig.CONFIG.eqSpeedTwoSpeedMultiplier.get()
			EnderQuarryUpgradeType.SPEED_THREE in upgrades -> blocksPerTick *= ServerConfig.CONFIG.eqSpeedThreeSpeedMultiplier.get()
		}

		progressThroughBlock += blocksPerTick

		while (progressThroughBlock >= 1.0 && targetPos != null) {
			if (energyStorage.energyStored < fePerBlock) {
				updateStatus(level, StatusReason.LOW_ENERGY)
				return
			}

			if (!bufferContainer.isEmpty) {
				pushOutItems(level, bufferContainer, bufferItemHandler)
				if (!bufferContainer.isEmpty) {
					updateStatus(level, StatusReason.STALLED_OUTPUT)
					return
				}
			}

			progressThroughBlock -= 1.0

			val target = targetPos ?: break
			actuallyMineBlock(level, target)
			advanceTargetPos(level)

			feProgress += fePerBlock
			val feToExtract = Mth.floor(feProgress)
			if (feToExtract > 0) {
				energyStorage.extractEnergy(feToExtract, false)
				feProgress -= feToExtract
			}
		}

		pushOutItems(level, bufferContainer, bufferItemHandler)
		val reason = when {
			!bufferContainer.isEmpty -> StatusReason.STALLED_OUTPUT
			targetPos == null -> StatusReason.FINISHED
			else -> StatusReason.ACTIVE
		}
		updateStatus(level, reason)
	}

	private fun confirmTarget(level: ServerLevel): BlockPos? {
		if (targetPos == null) {
			if (!checkBoundaries(level)) {
				trySetBoundaries(level)
			}

			advanceTargetPos(level)
		}

		return targetPos
	}

	private fun actuallyMineBlock(level: ServerLevel, target: BlockPos) {
		if (!canMineBlock(level, target)) return

		val hasWorldHoleUpgrade = getUpgrades().contains(EnderQuarryUpgradeType.WORLD_HOLE)
		val targetState = level.getBlockState(target)
		val discardDrops = hasWorldHoleUpgrade
				&& ServerConfig.CONFIG.eqWorldHoleIgnoresBlacklist.get()
				&& targetState.isBlock(ModBlockTagsProvider.ENDER_QUARRY_BLACKLIST)

		val naturalDrops = if (discardDrops) emptyList() else gatherDrops(level, target)
		val otherDrops = ItemCatcher.catchStacksDuring {
			val replacementState = if (hasWorldHoleUpgrade) {
				Blocks.AIR.defaultBlockState()
			} else {
				ServerConfig.CONFIG.enderQuarryReplacementBlock.defaultBlockState()
			}

			level.setBlock(target, replacementState, Block.UPDATE_CLIENTS or Block.UPDATE_KNOWN_SHAPE)
		}

		if (discardDrops) return

		val allDrops = naturalDrops + otherDrops

		for (drop in allDrops) {
			val remainder = bufferContainer.addItem(drop)
			if (!remainder.isEmpty) Block.popResource(level, blockPos, remainder)
		}
	}

	private fun gatherDrops(level: ServerLevel, target: BlockPos): List<ItemStack> {
		val targetState = level.getBlockState(target)

		var tool = Items.NETHERITE_PICKAXE.defaultInstance

		if (targetState.requiresCorrectToolForDrops()) {
			val shovel = Items.NETHERITE_SHOVEL.defaultInstance
			if (shovel.isCorrectToolForDrops(targetState)) {
				tool = shovel
			} else {
				val axe = Items.NETHERITE_AXE.defaultInstance
				if (axe.isCorrectToolForDrops(targetState)) {
					tool = axe
				}
			}
		}

		val upgrades = getUpgrades()
		val enchantmentRegistry = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)

		if (EnderQuarryUpgradeType.SILK_TOUCH in upgrades) {
			tool.enchant(enchantmentRegistry.getHolderOrThrow(Enchantments.SILK_TOUCH), 1)
		} else {
			val fortuneLevel = when {
				EnderQuarryUpgradeType.FORTUNE_THREE in upgrades -> 3
				EnderQuarryUpgradeType.FORTUNE_TWO in upgrades -> 2
				EnderQuarryUpgradeType.FORTUNE_ONE in upgrades -> 1
				else -> 0
			}

			if (fortuneLevel > 0) {
				tool.enchant(enchantmentRegistry.getHolderOrThrow(Enchantments.FORTUNE), fortuneLevel)
			}
		}

		val lootParams = LootParams.Builder(level)
			.withParameter(LootContextParams.ORIGIN, target.center)
			.withParameter(LootContextParams.TOOL, tool)
			.withParameter(LootContextParams.BLOCK_STATE, targetState)
			.withOptionalParameter(LootContextParams.THIS_ENTITY, fakePlayer?.get())
			.withOptionalParameter(LootContextParams.BLOCK_ENTITY, level.getBlockEntity(target))

		return targetState.getDrops(lootParams)
	}

	/**
	 * @return true if the Quarry should try to mine the block, false if it should skip it and move on to the next one
	 */
	private fun canMineBlock(level: ServerLevel, target: BlockPos): Boolean {
		val hasWorldHoleUpgrade = getUpgrades().contains(EnderQuarryUpgradeType.WORLD_HOLE)
		val state = level.getBlockState(target)
		val ignoresBlacklist = hasWorldHoleUpgrade
				&& ServerConfig.CONFIG.eqWorldHoleIgnoresBlacklist.get()

		if (state.isAir
			|| (!hasWorldHoleUpgrade && state == ServerConfig.CONFIG.enderQuarryReplacementBlock.defaultBlockState())
			|| state.isBlock(ModBlockTagsProvider.ENDER_QUARRY_WORLD_HOLE_BLACKLIST)
			|| (!ignoresBlacklist && state.isBlock(ModBlockTagsProvider.ENDER_QUARRY_BLACKLIST))
		) return false

		val unbreakable = state.getDestroySpeed(level, target) < 0
		if (unbreakable) return false

		val fakePlayer = fakePlayer?.get() ?: return false
		return level.mayInteract(fakePlayer, target)
	}

	// Start at minBoundary +1 to X and Z
	// Go +X until maxBoundary - 1
	// +Z, go back to minBoundary + 1 X
	// Repeat until maxBoundary - 1 Z, then +X until maxBoundary - 1 X
	// Then go down one Y and repeat the whole process until minBuildHeight is reached
	private fun advanceTargetPos(level: ServerLevel) {
		val currentTarget = targetPos ?: return
		val min = minBoundary ?: return
		val max = maxBoundary ?: return

		fun getNextPos(currentPos: BlockPos): BlockPos? {
			return when {
				currentPos.x < max.x - 1 ->
					currentPos.offset(1, 0, 0)

				currentPos.z < max.z - 1 ->
					BlockPos(min.x + 1, currentPos.y, currentPos.z + 1)

				currentPos.y > level.minBuildHeight + 1 ->
					BlockPos(min.x + 1, currentPos.y - 1, min.z + 1)

				else -> null
			}
		}

		var nextPos = getNextPos(currentTarget)

		while (nextPos != null) {
			if (canMineBlock(level, nextPos)) {
				targetPos = nextPos
				return
			}

			nextPos = getNextPos(nextPos)
		}

		targetPos = null
	}

	private fun checkBoundaries(level: ServerLevel): Boolean {
		val type = boundaryType ?: return false

		return when (type) {
			BoundaryType.FENCE -> checkFenceBoundary(level)
			BoundaryType.MARKER -> checkMarkerBoundary(level)
		}
	}

	private fun checkMarkerBoundary(level: ServerLevel): Boolean {
		val min = minBoundary ?: return false
		val max = maxBoundary ?: return false
		val y = blockPos.y

		val cornerPos = BlockPos.MutableBlockPos()
		var markers = 0

		if (level.getBlockState(cornerPos.set(min.x, y, min.z)).isBlock(ModBlocks.ENDER_MARKER)) markers++
		if (level.getBlockState(cornerPos.set(min.x, y, max.z)).isBlock(ModBlocks.ENDER_MARKER)) markers++
		if (level.getBlockState(cornerPos.set(max.x, y, min.z)).isBlock(ModBlocks.ENDER_MARKER)) markers++
		if (level.getBlockState(cornerPos.set(max.x, y, max.z)).isBlock(ModBlocks.ENDER_MARKER)) markers++

		return markers >= 3
	}

	private fun checkFenceBoundary(level: ServerLevel): Boolean {
		val min = minBoundary ?: return false
		val max = maxBoundary ?: return false
		val y = blockPos.y

		val mutablePos = BlockPos.MutableBlockPos()

		for (x in min.x..max.x) {
			mutablePos.set(x, y, min.z)
			val minState = level.getBlockState(mutablePos)
			if (!minState.isBlock(BlockTags.FENCES)) return false

			mutablePos.set(x, y, max.z)
			val maxState = level.getBlockState(mutablePos)
			if (!maxState.isBlock(BlockTags.FENCES)) return false
		}

		for (z in min.z..max.z) {
			mutablePos.set(min.x, y, z)
			val minState = level.getBlockState(mutablePos)
			if (!minState.isBlock(BlockTags.FENCES)) return false

			mutablePos.set(max.x, y, z)
			val maxState = level.getBlockState(mutablePos)
			if (!maxState.isBlock(BlockTags.FENCES)) return false
		}

		return true
	}

	fun trySetBoundaries(level: ServerLevel) {
		val horizontals = Direction.Plane.HORIZONTAL
		val checkPos = BlockPos.MutableBlockPos()

		for (dir in horizontals) {
			checkPos.setWithOffset(worldPosition, dir)
			val stateThere = level.getBlockState(checkPos)

			if (stateThere.isBlock(BlockTags.FENCES)) {
				val success = trySetBoundariesFromFences(level, checkPos.immutable())
				if (success) return
			}

			if (stateThere.isBlock(ModBlocks.ENDER_MARKER)) {
				val success = trySetBoundariesFromMarkers(level, checkPos.immutable())
				if (success) return
			}
		}

		if (minBoundary == null && maxBoundary == null && targetPos == null && boundaryType == null) return
		minBoundary = null
		maxBoundary = null
		targetPos = null
		boundaryType = null
		setChanged()
	}

	private fun trySetBoundariesFromFences(level: ServerLevel, fencePos: BlockPos): Boolean {
		val firstFenceState = level.getBlockState(fencePos)
		if (!firstFenceState.isBlock(BlockTags.FENCES)) return false

		fun isValidFence(level: Level, checkedPos: BlockPos): Boolean {
			val state = level.getBlockState(checkedPos)
			if (!state.isBlock(BlockTags.FENCES)) return false

			val hasProperties = state.hasProperty(FenceBlock.NORTH)
					&& state.hasProperty(FenceBlock.EAST)
					&& state.hasProperty(FenceBlock.SOUTH)
					&& state.hasProperty(FenceBlock.WEST)

			if (!hasProperties) return false

			val adjacentFences = Direction.Plane.HORIZONTAL
				.count { dir ->
					val stateThere = level.getBlockState(checkedPos.relative(dir))
					stateThere.isBlock(BlockTags.FENCES)
				}

			return adjacentFences == 2
		}

		val dirToProperty = mapOf(
			Direction.NORTH to FenceBlock.NORTH,
			Direction.EAST to FenceBlock.EAST,
			Direction.SOUTH to FenceBlock.SOUTH,
			Direction.WEST to FenceBlock.WEST
		)

		val firstDirection = dirToProperty
			.entries
			.firstOrNull { (_, property) -> firstFenceState.getValue(property) }
			?.key
			?: return false

		var currentDirection = firstDirection
		var amountTurns = 0

		val corners = mutableListOf(fencePos)

		val currentPos = fencePos.mutable()
		var iterations = 0

		val maxFences = ServerConfig.CONFIG.enderQuarryFencePerimeterLimit.get()

		while (iterations < maxFences) {
			iterations++

			currentPos.move(currentDirection)
			val currentState = level.getBlockState(currentPos)

			if (!isValidFence(level, currentPos)) return false

			val property = dirToProperty[currentDirection] ?: return false
			val canKeepGoing = currentState.getValue(property)

			if (!canKeepGoing) {
				val nextDirection = dirToProperty
					.entries
					.firstOrNull { (dir, property) ->
						dir != currentDirection.opposite && currentState.getValue(property)
					}
					?.key
					?: return false

				currentDirection = nextDirection
				amountTurns++

				if (amountTurns > 4) return false

				corners.add(currentPos.immutable())
			}

			if (currentPos == fencePos) break
		}

		if (corners.size < 4) return false

		val minX = corners.minOf(BlockPos::getX)
		val minZ = corners.minOf(BlockPos::getZ)
		val maxX = corners.maxOf(BlockPos::getX)
		val maxZ = corners.maxOf(BlockPos::getZ)

		if (minX == maxX || minZ == maxZ) return false
		if (minX + 1 == maxX || minZ + 1 == maxZ) return false

		val y = blockPos.y

		val min = BlockPos(minX, y, minZ)
		val max = BlockPos(maxX, y, maxZ)

		minBoundary = min
		maxBoundary = max

		targetPos = min.offset(1, 0, 1)
		advanceTargetPos(level)

		boundaryType = BoundaryType.FENCE

		return true
	}

	private fun trySetBoundariesFromMarkers(level: ServerLevel, markerPos: BlockPos): Boolean {
		val firstMarkerState = level.getBlockState(markerPos)
		if (!firstMarkerState.isBlock(ModBlocks.ENDER_MARKER)) return false

		val markers = mutableSetOf(markerPos)
		val searchDistance = ServerConfig.CONFIG.enderQuarryMarkerSearchDistance.get()

		// Skip this one, because that's where the quarry is
		val directionToQuarry = Direction.fromDelta(
			blockPos.x - markerPos.x,
			0,
			blockPos.z - markerPos.z
		) ?: return false

		val directions = Direction.Plane.HORIZONTAL.toMutableSet()
		directions.remove(directionToQuarry)

		val xMarkers = mutableListOf<BlockPos>()
		val zMarkers = mutableListOf<BlockPos>()

		val checkPos = markerPos.mutable()

		for (i in 1..searchDistance) {
			val directionIterator = directions.iterator()

			while (directionIterator.hasNext()) {
				val dir = directionIterator.next()
				checkPos.set(markerPos).move(dir, i)

				val checkState = level.getBlockState(checkPos)
				if (checkState.isBlock(ModBlocks.ENDER_MARKER)) {
					val foundPos = checkPos.immutable()
					markers.add(foundPos)
					if (dir.axis == Direction.Axis.X) {
						xMarkers.add(foundPos)
					} else {
						zMarkers.add(foundPos)
					}
					directionIterator.remove()
				}
			}

			if (directions.isEmpty()) break
		}

		if (xMarkers.size != 1 || zMarkers.size != 1 || markers.size != 3) return false

		val minX = markers.minOf(BlockPos::getX)
		val minZ = markers.minOf(BlockPos::getZ)
		val maxX = markers.maxOf(BlockPos::getX)
		val maxZ = markers.maxOf(BlockPos::getZ)

		if (minX == maxX || minZ == maxZ) return false
		if (minX + 1 == maxX || minZ + 1 == maxZ) return false

		val y = blockPos.y

		val min = BlockPos(minX, y, minZ)
		val max = BlockPos(maxX, y, maxZ)

		minBoundary = min
		maxBoundary = max

		targetPos = min.offset(1, 0, 1)

		advanceTargetPos(level)
		boundaryType = BoundaryType.MARKER

		return true
	}

	private fun initFakePlayer() {
		val level = level as? ServerLevel ?: return

		val gameProfile = GameProfile(fakePlayerUuid, "EU_EnderQuarry")
		val fakePlayer = FakePlayerFactory.get(level, gameProfile)

		fakePlayer.isSilent = true
		fakePlayer.setPos(blockPos.bottomCenter)
		fakePlayer.setOnGround(true)

		this.fakePlayer = WeakReference(fakePlayer)
		setChanged()
	}

	override fun setRemoved() {
		adjacentItemHandlerCaches = null
		super.setRemoved()
	}

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)

		ContainerHelper.saveAllItems(tag, bufferContainer.items, registries)

		tag.saveEnergy(STORED_ENERGY_NBT, energyStorage, registries)

		val min = minBoundary
		val max = maxBoundary

		if (min != null && max != null) {
			tag.putLong(MIN_BOUNDARY_NBT, min.asLong())
			tag.putLong(MAX_BOUNDARY_NBT, max.asLong())
		}

		val target = targetPos
		if (target != null) {
			tag.putLong(TARGET_POS_NBT, target.asLong())
		}

		val bType = boundaryType
		if (bType != null) {
			tag.putString(BOUNDARY_TYPE_NBT, bType.id)
		}

		val upgradePositionLongs = upgradePositions.map(BlockPos::asLong).toLongArray()
		tag.put(UPGRADE_POSITIONS_NBT, LongArrayTag(upgradePositionLongs))
		tag.putUUID(FAKE_PLAYER_UUID_NBT, fakePlayerUuid)
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)

		ContainerHelper.loadAllItems(tag, bufferContainer.items, registries)

		tag.loadEnergy(STORED_ENERGY_NBT, energyStorage, registries)

		minBoundary = null
		maxBoundary = null
		boundaryType = null
		if (tag.contains(MIN_BOUNDARY_NBT) && tag.contains(MAX_BOUNDARY_NBT)) {
			minBoundary = BlockPos.of(tag.getLong(MIN_BOUNDARY_NBT))
			maxBoundary = BlockPos.of(tag.getLong(MAX_BOUNDARY_NBT))
		}

		if (minBoundary != null && maxBoundary != null && tag.contains(TARGET_POS_NBT)) {
			targetPos = BlockPos.of(tag.getLong(TARGET_POS_NBT))
		} else {
			targetPos = null
		}

		if (tag.contains(BOUNDARY_TYPE_NBT)) {
			val bTypeString = tag.getString(BOUNDARY_TYPE_NBT)
			boundaryType = BoundaryType.entries.firstOrNull { it.id == bTypeString }
		}

		val upgradePositionsTag = tag.getLongArray(UPGRADE_POSITIONS_NBT)
		upgradePositions.clear()
		for (posLong in upgradePositionsTag) {
			upgradePositions.add(BlockPos.of(posLong))
		}

		if (tag.hasUUID(FAKE_PLAYER_UUID_NBT)) {
			fakePlayerUuid = tag.getUUID(FAKE_PLAYER_UUID_NBT)
		}
	}

	companion object {
		const val MIN_BOUNDARY_NBT = "MinBoundary"
		const val MAX_BOUNDARY_NBT = "MaxBoundary"
		const val TARGET_POS_NBT = "TargetPos"
		const val STORED_ENERGY_NBT = "StoredEnergy"
		const val BOUNDARY_TYPE_NBT = "BoundaryType"
		const val UPGRADE_POSITIONS_NBT = "UpgradePositions"
		const val FAKE_PLAYER_UUID_NBT = "FakePlayerUuid"

		fun tick(
			level: Level,
			blockPos: BlockPos,
			blockState: BlockState,
			blockEntity: EnderQuarryBlockEntity
		) {
			if (level is ServerLevel) {
				blockEntity.serverTick(level)
			}
		}

		fun getEnergyCapability(quarry: EnderQuarryBlockEntity, direction: Direction?): IEnergyStorage {
			return quarry.energyStorage
		}
	}

	enum class BoundaryType(val id: String) : StringRepresentable {
		FENCE("fence"),
		MARKER("marker")
		;

		override fun getSerializedName(): String = id
	}

}