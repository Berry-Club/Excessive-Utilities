package dev.aaronhowser.mods.excessive_utilities.block_entity.ender_porcupine

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toBlockPos
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModBlockTagsProvider
import dev.aaronhowser.mods.excessive_utilities.menu.ender_porcupine.EnderPorcupineMenu
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.HolderLookup
import net.minecraft.core.Vec3i
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.Tag
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ClientGamePacketListener
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.MenuProvider
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.capabilities.BlockCapability
import net.neoforged.neoforge.capabilities.BlockCapabilityCache
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.energy.IEnergyStorage
import net.neoforged.neoforge.fluids.capability.IFluidHandler
import net.neoforged.neoforge.items.IItemHandler
import kotlin.math.absoluteValue

@Suppress("TYPE_MISMATCH_BASED_ON_JAVA_ANNOTATIONS")
class EnderPorcupineBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : GpDrainBlockEntity(ModBlockEntityTypes.ENDER_PORCUPINE.get(), pos, blockState), MenuProvider {

	var minimumOffset: BlockPos = BlockPos(-2, -2, -2)
		private set

	var maximumOffset: BlockPos = BlockPos(2, 2, 2)
		private set


	private val itemHandlers: MutableMap<Direction?, IItemHandler> = mutableMapOf()
	private val fluidHandlers: MutableMap<Direction?, IFluidHandler> = mutableMapOf()
	private val energyHandlers: MutableMap<Direction?, IEnergyStorage> = mutableMapOf()

	@PublishedApi
	internal var isDelegating: Boolean = false

	inline fun <T> withDelegationGuard(fallback: T, block: () -> T): T {
		if (isDelegating) return fallback
		isDelegating = true
		return try {
			block()
		} finally {
			isDelegating = false
		}
	}

	private var lastOffset: Vec3i? = null

	override fun onLoad() {
		super.onLoad()
		if (level is ServerLevel && ServerConfig.CONFIG_SPEC.isLoaded) {
			lastOffset = getCurrentOffset()
		}
	}

	override fun serverTick(level: ServerLevel) {
		super.serverTick(level)

		val currentOffset = getCurrentOffset()
		if (lastOffset != currentOffset) {
			val hadPreviousOffset = lastOffset != null
			lastOffset = currentOffset
			if (hadPreviousOffset) {
				notifyTargetChanged(level)
			}
		}
	}

	private fun notifyTargetChanged(currentLevel: Level) {
		currentLevel.invalidateCapabilities(blockPos)
		currentLevel.updateNeighborsAt(blockPos, blockState.block)
	}

	private var cachedOffsetLevel: Level? = null
	private var cachedOffsetTicksPerStep: Int = -1
	private var cachedOffsetStep: Long = 0L
	private var cachedOffsetIsSingleBlock: Boolean = false
	private var cachedOffset: BlockPos? = null
	private var cachedLinkedPos: BlockPos? = null

	private var cachedTargetPos: BlockPos? = null
	private var cachedTargetLevel: ServerLevel? = null
	private val itemCapabilityCaches: MutableMap<Direction?, BlockCapabilityCache<IItemHandler, Direction?>> = mutableMapOf()
	private val fluidCapabilityCaches: MutableMap<Direction?, BlockCapabilityCache<IFluidHandler, Direction?>> = mutableMapOf()
	private val energyCapabilityCaches: MutableMap<Direction?, BlockCapabilityCache<IEnergyStorage, Direction?>> = mutableMapOf()

	private fun invalidateOffsetCache() {
		cachedOffsetLevel = null
		cachedOffsetTicksPerStep = -1
		cachedOffsetStep = 0L
		cachedOffsetIsSingleBlock = false
		cachedOffset = null
		cachedLinkedPos = null
	}

	private fun invalidateTargetCaches() {
		cachedTargetPos = null
		cachedTargetLevel = null
		itemCapabilityCaches.clear()
		fluidCapabilityCaches.clear()
		energyCapabilityCaches.clear()
	}

	override fun setRemoved() {
		super.setRemoved()
		invalidateOffsetCache()
		invalidateTargetCaches()
	}

	fun getCurrentOffset(): Vec3i {
		val minimumX = minOf(minimumOffset.x, maximumOffset.x)
		val minimumZ = minOf(minimumOffset.z, maximumOffset.z)
		val maximumY = maxOf(minimumOffset.y, maximumOffset.y)
		val width = (maximumOffset.x - minimumOffset.x).absoluteValue + 1
		val height = (maximumOffset.y - minimumOffset.y).absoluteValue + 1
		val depth = (maximumOffset.z - minimumOffset.z).absoluteValue + 1
		val layerSize = width * depth
		val volume = layerSize * height
		if (volume == 1) {
			val existingOffset = cachedOffset
			if (existingOffset != null && cachedOffsetIsSingleBlock) {
				return existingOffset
			}

			val singleOffset = BlockPos(minimumX, maximumY, minimumZ)
			cachedOffsetLevel = null
			cachedOffsetTicksPerStep = -1
			cachedOffsetStep = 0L
			cachedOffsetIsSingleBlock = true
			cachedOffset = singleOffset
			cachedLinkedPos = null
			return singleOffset
		}

		val currentLevel = level ?: return Vec3i.ZERO
		val ticksPerStep = ServerConfig.CONFIG.enderPorcupineMarchTime.get().coerceAtLeast(1)
		val step = currentLevel.gameTime / ticksPerStep

		val existingOffset = cachedOffset
		if (existingOffset != null &&
			!cachedOffsetIsSingleBlock &&
			cachedOffsetLevel === currentLevel &&
			cachedOffsetTicksPerStep == ticksPerStep &&
			cachedOffsetStep == step
		) {
			return existingOffset
		}

		val index = Math.floorMod(step, volume.toLong()).toInt()

		val newOffset = BlockPos(
			minimumX + index % width,
			maximumY - index / layerSize,
			minimumZ + (index % layerSize) / width
		)
		cachedOffsetLevel = currentLevel
		cachedOffsetTicksPerStep = ticksPerStep
		cachedOffsetStep = step
		cachedOffsetIsSingleBlock = false
		cachedOffset = newOffset
		cachedLinkedPos = null
		return newOffset
	}

	internal fun getLinkedPosition(offset: Vec3i): BlockPos {
		if (offset === cachedOffset) {
			return cachedLinkedPos ?: blockPos.offset(offset).also { cachedLinkedPos = it }
		}

		return blockPos.offset(offset)
	}

	fun getLinkedPosition(): BlockPos = getLinkedPosition(getCurrentOffset())

	internal fun getGpUsage(offset: Vec3i): Double {
		return offset.x.absoluteValue + offset.y.absoluteValue + offset.z.absoluteValue.toDouble()
	}

	override fun getGpUsage(): Double = getGpUsage(getCurrentOffset())

	internal fun canAccessTarget(linkedPosition: BlockPos, offset: Vec3i): Boolean {
		if (isRemoved) return false
		if (linkedPosition == blockPos) return false
		if (getGpUsage(offset) > 0.0 && isOverloaded()) return false
		val currentLevel = level ?: return false
		if (!currentLevel.isLoaded(linkedPosition)) return false
		val stateThere = currentLevel.getBlockState(linkedPosition)
		if (stateThere.block == blockState.block) return false
		if (stateThere.isBlock(ModBlockTagsProvider.ENDER_PORCUPINE_BLACKLIST)) return false
		return true
	}

	private fun <T : Any> findTargetCapability(
		capability: BlockCapability<T, Direction?>,
		cacheMap: MutableMap<Direction?, BlockCapabilityCache<T, Direction?>>,
		direction: Direction?
	): T? {
		if (isRemoved) return null
		val currentLevel = level ?: return null

		val offset = getCurrentOffset()
		val linkedPosition = getLinkedPosition(offset)
		if (!canAccessTarget(linkedPosition, offset)) {
			if (cachedTargetPos != null && !currentLevel.isLoaded(linkedPosition)) {
				invalidateTargetCaches()
			}
			return null
		}

		if (currentLevel !is ServerLevel) {
			return currentLevel.getCapability(capability, linkedPosition, direction)
		}

		if (cachedTargetPos != linkedPosition || cachedTargetLevel !== currentLevel) {
			invalidateTargetCaches()
			cachedTargetPos = linkedPosition
			cachedTargetLevel = currentLevel
		}

		val cache = cacheMap.getOrPut(direction) {
			BlockCapabilityCache.create(
				capability,
				currentLevel,
				linkedPosition,
				direction,
				{ !isRemoved && level === currentLevel && cachedTargetPos == linkedPosition },
				{}
			)
		}

		return cache.getCapability()
	}

	fun getItemHandler(direction: Direction?): IItemHandler {
		val existingHandler = itemHandlers[direction]
		if (existingHandler != null) return existingHandler

		val newHandler = EnderPorcupineItemHandler(this, direction)
		itemHandlers[direction] = newHandler
		return newHandler
	}

	@PublishedApi
	internal fun resolveTargetItemHandler(direction: Direction?): IItemHandler? {
		return findTargetCapability(Capabilities.ItemHandler.BLOCK, itemCapabilityCaches, direction)
	}

	fun findTargetItemHandler(direction: Direction?): IItemHandler? {
		return withDelegationGuard(null) {
			resolveTargetItemHandler(direction)
		}
	}

	inline fun <T> withTargetItemHandler(direction: Direction?, fallback: T, block: (IItemHandler) -> T): T {
		return withDelegationGuard(fallback) {
			val target = resolveTargetItemHandler(direction)
			if (target != null) block(target) else fallback
		}
	}

	fun getFluidHandler(direction: Direction?): IFluidHandler {
		val existingHandler = fluidHandlers[direction]
		if (existingHandler != null) return existingHandler

		val newHandler = EnderPorcupineFluidHandler(this, direction)
		fluidHandlers[direction] = newHandler
		return newHandler
	}

	@PublishedApi
	internal fun resolveTargetFluidHandler(direction: Direction?): IFluidHandler? {
		return findTargetCapability(Capabilities.FluidHandler.BLOCK, fluidCapabilityCaches, direction)
	}

	fun findTargetFluidHandler(direction: Direction?): IFluidHandler? {
		return withDelegationGuard(null) {
			resolveTargetFluidHandler(direction)
		}
	}

	inline fun <T> withTargetFluidHandler(direction: Direction?, fallback: T, block: (IFluidHandler) -> T): T {
		return withDelegationGuard(fallback) {
			val target = resolveTargetFluidHandler(direction)
			if (target != null) block(target) else fallback
		}
	}

	fun getEnergyHandler(direction: Direction?): IEnergyStorage {
		val existingHandler = energyHandlers[direction]
		if (existingHandler != null) return existingHandler

		val newHandler = EnderPorcupineEnergyStorage(this, direction)
		energyHandlers[direction] = newHandler
		return newHandler
	}

	@PublishedApi
	internal fun resolveTargetEnergyHandler(direction: Direction?): IEnergyStorage? {
		return findTargetCapability(Capabilities.EnergyStorage.BLOCK, energyCapabilityCaches, direction)
	}

	fun findTargetEnergyHandler(direction: Direction?): IEnergyStorage? {
		return withDelegationGuard(null) {
			resolveTargetEnergyHandler(direction)
		}
	}

	inline fun <T> withTargetEnergyHandler(direction: Direction?, fallback: T, block: (IEnergyStorage) -> T): T {
		return withDelegationGuard(fallback) {
			val target = resolveTargetEnergyHandler(direction)
			if (target != null) block(target) else fallback
		}
	}

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)

		tag.putLong(MINIMUM_OFFSET_NBT, minimumOffset.asLong())
		tag.putLong(MAXIMUM_OFFSET_NBT, maximumOffset.asLong())
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)

		minimumOffset = if (tag.contains(MINIMUM_OFFSET_NBT, Tag.TAG_LONG.toInt())) {
			clampOffset(tag.getLong(MINIMUM_OFFSET_NBT).toBlockPos())
		} else {
			BlockPos(-2, -2, -2)
		}

		maximumOffset = if (tag.contains(MAXIMUM_OFFSET_NBT, Tag.TAG_LONG.toInt())) {
			clampOffset(tag.getLong(MAXIMUM_OFFSET_NBT).toBlockPos())
		} else {
			BlockPos(2, 2, 2)
		}

		invalidateOffsetCache()
		invalidateTargetCaches()
	}

	private val containerData: ContainerData = EnderPorcupineContainerData()

	override fun getDisplayName(): Component = blockState.block.name

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		if (ownerUuid == null && player is ServerPlayer) {
			ownerUuid = player.uuid
			setChanged()
		}

		return EnderPorcupineMenu(containerId, containerData, this)
	}

	// Syncs with client
	override fun getUpdateTag(registries: HolderLookup.Provider): CompoundTag = saveWithoutMetadata(registries)
	override fun getUpdatePacket(): Packet<ClientGamePacketListener> = ClientboundBlockEntityDataPacket.create(this)

	// Update immediately
	override fun setChanged() {
		super.setChanged()
		level?.sendBlockUpdated(blockPos, blockState, blockState, Block.UPDATE_ALL_IMMEDIATE)
	}

	companion object {
		const val MAX_OFFSET_RANGE = 16

		private fun clampOffset(pos: BlockPos): BlockPos = BlockPos(
			pos.x.coerceIn(-MAX_OFFSET_RANGE, MAX_OFFSET_RANGE),
			pos.y.coerceIn(-MAX_OFFSET_RANGE, MAX_OFFSET_RANGE),
			pos.z.coerceIn(-MAX_OFFSET_RANGE, MAX_OFFSET_RANGE)
		)

		const val MINIMUM_OFFSET_NBT = "MinimumOffset"
		const val MAXIMUM_OFFSET_NBT = "MaximumOffset"

		const val CONTAINER_DATA_SIZE = 9
		const val MIN_X_DATA_INDEX = 0
		const val MIN_Y_DATA_INDEX = 1
		const val MIN_Z_DATA_INDEX = 2
		const val MAX_X_DATA_INDEX = 3
		const val MAX_Y_DATA_INDEX = 4
		const val MAX_Z_DATA_INDEX = 5
		const val CURRENT_OFFSET_X_DATA_INDEX = 6
		const val CURRENT_OFFSET_Y_DATA_INDEX = 7
		const val CURRENT_OFFSET_Z_DATA_INDEX = 8
	}

	private inner class EnderPorcupineContainerData : ContainerData {

		override fun getCount(): Int = CONTAINER_DATA_SIZE

		override fun get(index: Int): Int {
			return when (index) {
				MIN_X_DATA_INDEX -> minimumOffset.x
				MIN_Y_DATA_INDEX -> minimumOffset.y
				MIN_Z_DATA_INDEX -> minimumOffset.z
				MAX_X_DATA_INDEX -> maximumOffset.x
				MAX_Y_DATA_INDEX -> maximumOffset.y
				MAX_Z_DATA_INDEX -> maximumOffset.z
				CURRENT_OFFSET_X_DATA_INDEX -> getCurrentOffset().x
				CURRENT_OFFSET_Y_DATA_INDEX -> getCurrentOffset().y
				CURRENT_OFFSET_Z_DATA_INDEX -> getCurrentOffset().z
				else -> 0
			}
		}

		override fun set(index: Int, value: Int) {
			val boundedOffset = value.coerceIn(-MAX_OFFSET_RANGE, MAX_OFFSET_RANGE)
			if (get(index) == boundedOffset) return

			val previousOffset = lastOffset ?: getCurrentOffset()

			when (index) {
				MIN_X_DATA_INDEX -> minimumOffset = BlockPos(boundedOffset, minimumOffset.y, minimumOffset.z)
				MIN_Y_DATA_INDEX -> minimumOffset = BlockPos(minimumOffset.x, boundedOffset, minimumOffset.z)
				MIN_Z_DATA_INDEX -> minimumOffset = BlockPos(minimumOffset.x, minimumOffset.y, boundedOffset)
				MAX_X_DATA_INDEX -> maximumOffset = BlockPos(boundedOffset, maximumOffset.y, maximumOffset.z)
				MAX_Y_DATA_INDEX -> maximumOffset = BlockPos(maximumOffset.x, boundedOffset, maximumOffset.z)
				MAX_Z_DATA_INDEX -> maximumOffset = BlockPos(maximumOffset.x, maximumOffset.y, boundedOffset)
				else -> return
			}

			invalidateOffsetCache()
			invalidateTargetCaches()
			val currentOffset = getCurrentOffset()
			lastOffset = currentOffset
			if (currentOffset != previousOffset) {
				val currentLevel = level
				if (currentLevel != null && !currentLevel.isClientSide) {
					notifyTargetChanged(currentLevel)
				}
			}

			setChanged()
		}

	}

}